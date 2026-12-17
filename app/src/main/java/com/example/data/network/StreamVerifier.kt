package com.example.data.network

import com.example.data.model.VerificationReport
import com.example.data.model.VerificationStatus
import com.example.data.parser.M3uParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class StreamVerifier(
    private val baseClient: OkHttpClient
) {
    suspend fun verifyUrl(
        url: String,
        userAgent: String? = null,
        referrer: String? = null,
        timeoutSeconds: Long = 7L
    ): VerificationReport = withContext(Dispatchers.IO) {
        val startNs = System.nanoTime()
        val client = if (timeoutSeconds == 7L) {
            baseClient
        } else {
            baseClient.newBuilder()
                .connectTimeout(timeoutSeconds, TimeUnit.SECONDS)
                .readTimeout(timeoutSeconds, TimeUnit.SECONDS)
                .build()
        }

        val cleanLower = url.substringBefore('?').lowercase()
        val isProgressiveVod = cleanLower.endsWith(".mp4") ||
            cleanLower.endsWith(".m4v") ||
            cleanLower.endsWith(".webm") ||
            cleanLower.endsWith(".mkv") ||
            cleanLower.endsWith(".mov")

        val requestBuilder = Request.Builder()
            .url(url)
            .get()
            .header(
                "User-Agent",
                userAgent?.takeIf { it.isNotBlank() }
                    ?: "VexoraTV/1.0 (Android; Media3 ExoPlayer)"
            )
            .header("Accept", "*/*")

        if (isProgressiveVod) {
            requestBuilder.header("Range", "bytes=0-65535")
        }

        if (!referrer.isNullOrBlank()) {
            requestBuilder.header("Referer", referrer)
        }

        try {
            client.newCall(requestBuilder.build()).execute().use { response ->
                val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                val code = response.code
                val contentType = response.header("Content-Type")

                if (!response.isSuccessful) {
                    return@withContext VerificationReport(
                        status = VerificationStatus.INACTIVE,
                        httpStatusCode = code,
                        latencyMs = elapsedMs,
                        contentType = contentType,
                        detectedResolutions = emptyList(),
                        bestQuality = null,
                        channelCount = null,
                        detail = "Enlace caído (HTTP $code)",
                        checkedAt = System.currentTimeMillis()
                    )
                }

                val body = response.body
                if (body == null) {
                    return@withContext VerificationReport(
                        status = VerificationStatus.INACTIVE,
                        httpStatusCode = code,
                        latencyMs = elapsedMs,
                        contentType = contentType,
                        detectedResolutions = emptyList(),
                        bestQuality = null,
                        channelCount = null,
                        detail = "Respuesta vacía del servidor",
                        checkedAt = System.currentTimeMillis()
                    )
                }

                // Read up to 96 KB (or 64 KB for ranged VOD) to inspect manifest or binary container header
                val maxRead = if (isProgressiveVod) 64L * 1024L else 96L * 1024L
                val source = body.source()
                source.request(maxRead)
                val buffer = source.buffer.clone()
                val byteCount = minOf(buffer.size, maxRead).toInt()
                val bytes = buffer.readByteArray(byteCount.toLong())

                if (bytes.isEmpty()) {
                    return@withContext VerificationReport(
                        status = VerificationStatus.INACTIVE,
                        httpStatusCode = code,
                        latencyMs = elapsedMs,
                        contentType = contentType,
                        detectedResolutions = emptyList(),
                        bestQuality = null,
                        channelCount = null,
                        detail = "Flujo sin datos accesibles",
                        checkedAt = System.currentTimeMillis()
                    )
                }

                val textPreview = bytes.decodeToString()
                val inspection = M3uParser.inspectContent(textPreview)

                if (inspection.isValidPlaylist) {
                    val detailParts = buildList {
                        add("HTTP $code")
                        add("${elapsedMs} ms")
                        if (inspection.channelCount > 0) {
                            add("${inspection.channelCount}+ canales")
                        } else if (inspection.isMultivariant) {
                            add("HLS Multivariante")
                        } else {
                            add("HLS Activo")
                        }
                        if (inspection.bestQuality != null) {
                            add(inspection.bestQuality)
                        }
                    }

                    return@withContext VerificationReport(
                        status = VerificationStatus.ACTIVE,
                        httpStatusCode = code,
                        latencyMs = elapsedMs,
                        contentType = contentType,
                        detectedResolutions = inspection.resolutions,
                        bestQuality = inspection.bestQuality,
                        channelCount = if (inspection.channelCount > 0) inspection.channelCount else null,
                        detail = detailParts.joinToString(" • "),
                        checkedAt = System.currentTimeMillis()
                    )
                }

                // Check MP4/WebM/MPEG-TS or video MIME stream
                val isMediaMime = contentType?.lowercase()?.let {
                    it.contains("mpegurl") ||
                        it.contains("video/") ||
                        it.contains("audio/") ||
                        it.contains("mp2t") ||
                        it.contains("octet-stream")
                } ?: false
                val looksLikeHtml = textPreview.trimStart().startsWith("<", ignoreCase = true)
                val isTsSync = bytes.isNotEmpty() && bytes[0] == 0x47.toByte()
                val isMp4Box = bytes.size >= 8 &&
                    bytes[4] == 'f'.code.toByte() &&
                    bytes[5] == 't'.code.toByte() &&
                    bytes[6] == 'y'.code.toByte() &&
                    bytes[7] == 'p'.code.toByte()
                val isWebmHeader = bytes.size >= 4 &&
                    bytes[0] == 0x1A.toByte() &&
                    bytes[1] == 0x45.toByte() &&
                    bytes[2] == 0xDF.toByte() &&
                    bytes[3] == 0xA3.toByte()

                if ((isMediaMime || isTsSync || isMp4Box || isWebmHeader) && !looksLikeHtml) {
                    val containerTag = when {
                        isMp4Box -> "MP4 verificado"
                        isWebmHeader -> "WebM verificado"
                        else -> "Flujo binario accesible"
                    }
                    return@withContext VerificationReport(
                        status = VerificationStatus.ACTIVE,
                        httpStatusCode = code,
                        latencyMs = elapsedMs,
                        contentType = contentType,
                        detectedResolutions = emptyList(),
                        bestQuality = null,
                        channelCount = null,
                        detail = "$containerTag • HTTP $code • $elapsedMs ms",
                        checkedAt = System.currentTimeMillis()
                    )
                }

                VerificationReport(
                    status = VerificationStatus.INACTIVE,
                    httpStatusCode = code,
                    latencyMs = elapsedMs,
                    contentType = contentType,
                    detectedResolutions = emptyList(),
                    bestQuality = null,
                    channelCount = null,
                    detail = if (looksLikeHtml) {
                        "Respuesta HTML no reproducible (HTTP $code)"
                    } else {
                        "Contenido no reproducible o formato desconocido"
                    },
                    checkedAt = System.currentTimeMillis()
                )
            }
        } catch (e: IOException) {
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            val reason = when {
                e.message?.contains("timeout", ignoreCase = true) == true -> "Tiempo de espera agotado"
                e.message?.contains("Unable to resolve host", ignoreCase = true) == true -> "Sin conexión o dominio inaccesible"
                else -> e.javaClass.simpleName
            }
            VerificationReport(
                status = VerificationStatus.INACTIVE,
                httpStatusCode = null,
                latencyMs = elapsedMs,
                contentType = null,
                detectedResolutions = emptyList(),
                bestQuality = null,
                channelCount = null,
                detail = "Error de conexión: $reason",
                checkedAt = System.currentTimeMillis()
            )
        } catch (e: IllegalArgumentException) {
            VerificationReport(
                status = VerificationStatus.INACTIVE,
                httpStatusCode = null,
                latencyMs = 0L,
                contentType = null,
                detectedResolutions = emptyList(),
                bestQuality = null,
                channelCount = null,
                detail = "URL malformada",
                checkedAt = System.currentTimeMillis()
            )
        }
    }
}
