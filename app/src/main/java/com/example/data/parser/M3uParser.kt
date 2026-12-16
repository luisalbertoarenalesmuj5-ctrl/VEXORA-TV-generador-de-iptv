package com.example.data.parser

import com.example.data.model.IptvFormat
import com.example.data.model.ParsedM3uChannel
import java.security.MessageDigest

object M3uParser {

    data class HlsInspection(
        val isValidPlaylist: Boolean,
        val isMultivariant: Boolean,
        val channelCount: Int,
        val resolutions: List<String>,
        val bestQuality: String?
    )

    private val resolutionRegex = Regex("""RESOLUTION=(\d+)x(\d+)""", RegexOption.IGNORE_CASE)
    private val bandwidthRegex = Regex("""BANDWIDTH=(\d+)""", RegexOption.IGNORE_CASE)
    private val tvgIdRegex = Regex("""tvg-id="([^"]*)"""")
    private val tvgLogoRegex = Regex("""tvg-logo="([^"]*)"""")
    private val groupTitleRegex = Regex("""group-title="([^"]*)"""")
    private val tvgCountryRegex = Regex("""tvg-country="([^"]*)"""")

    fun inspectContent(rawContent: String): HlsInspection {
        val trimmed = rawContent.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        if (trimmed.isEmpty()) {
            return HlsInspection(false, false, 0, emptyList(), null)
        }

        val upper = trimmed.uppercase()
        val hasExtM3u = upper.contains("#EXTM3U")
        val hasExtInf = upper.contains("#EXTINF:")
        val hasStreamInf = upper.contains("#EXT-X-STREAM-INF:")
        val hasTargetDuration = upper.contains("#EXT-X-TARGETDURATION") || upper.contains("#EXT-X-MEDIA-SEQUENCE")

        if (!hasExtM3u && !hasExtInf && !hasStreamInf && !hasTargetDuration) {
            return HlsInspection(false, false, 0, emptyList(), null)
        }

        val resolutions = linkedSetOf<String>()
        var highestHeight = 0
        var maxBandwidth = 0L
        var channelCount = 0

        trimmed.lineSequence().forEach { line ->
            val cleanLine = line.trim()
            if (cleanLine.startsWith("#EXTINF:", ignoreCase = true) && !hasStreamInf && !hasTargetDuration) {
                channelCount++
            }
            if (cleanLine.startsWith("#EXT-X-STREAM-INF:", ignoreCase = true)) {
                val resMatch = resolutionRegex.find(cleanLine)
                if (resMatch != null) {
                    val height = resMatch.groupValues[2].toIntOrNull() ?: 0
                    val label = mapHeightToQualityLabel(height)
                    if (label != null) {
                        resolutions.add(label)
                        if (height > highestHeight) highestHeight = height
                    }
                }
                val bwMatch = bandwidthRegex.find(cleanLine)
                val bw = bwMatch?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
                if (bw > maxBandwidth) maxBandwidth = bw
            }
        }

        val bestQuality = when {
            highestHeight > 0 -> mapHeightToQualityLabel(highestHeight)
            maxBandwidth >= 4_500_000L -> "1080p FHD (Est.)"
            maxBandwidth >= 2_000_000L -> "720p HD (Est.)"
            maxBandwidth >= 800_000L -> "480p SD (Est.)"
            maxBandwidth > 0L -> "${maxBandwidth / 1000} kbps"
            else -> null
        }

        return HlsInspection(
            isValidPlaylist = true,
            isMultivariant = hasStreamInf,
            channelCount = channelCount,
            resolutions = resolutions.toList(),
            bestQuality = bestQuality
        )
    }

    fun parseM3uPlaylist(
        rawContent: String,
        defaultCountry: String = "",
        maxChannels: Int = 600
    ): List<ParsedM3uChannel> {
        val channels = mutableListOf<ParsedM3uChannel>()
        val lines = rawContent.trimStart('\uFEFF').lines()

        var pendingName: String? = null
        var pendingGroup = "General"
        var pendingLogo: String? = null
        var pendingTvgId: String? = null
        var pendingCountry = defaultCountry
        var pendingUserAgent: String? = null
        var pendingReferrer: String? = null

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            when {
                line.startsWith("#EXTM3U", ignoreCase = true) -> continue
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    val commaIndex = line.indexOf(',')
                    val headerPart = if (commaIndex >= 0) line.substring(0, commaIndex) else line
                    val namePart = if (commaIndex >= 0) line.substring(commaIndex + 1).trim() else "Canal IPTV"

                    pendingName = namePart.ifBlank { "Canal IPTV" }
                    pendingTvgId = tvgIdRegex.find(headerPart)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
                    pendingLogo = tvgLogoRegex.find(headerPart)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
                    pendingGroup = groupTitleRegex.find(headerPart)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() } ?: "General"
                    val parsedCountry = tvgCountryRegex.find(headerPart)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
                    if (parsedCountry != null) pendingCountry = parsedCountry
                }
                line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                    val opt = line.substringAfter("#EXTVLCOPT:", "").trim()
                    when {
                        opt.startsWith("http-user-agent=", ignoreCase = true) ->
                            pendingUserAgent = opt.substringAfter("=")
                        opt.startsWith("http-referrer=", ignoreCase = true) ->
                            pendingReferrer = opt.substringAfter("=")
                    }
                }
                line.startsWith("#") -> continue
                line.startsWith("http://", ignoreCase = true) || line.startsWith("https://", ignoreCase = true) -> {
                    val cleanUrl = line.substringBefore('|').trim()
                    if (cleanUrl.isNotBlank()) {
                        val pipeParams = line.substringAfter('|', "")
                        var ua = pendingUserAgent
                        var ref = pendingReferrer
                        if (pipeParams.isNotBlank()) {
                            pipeParams.split('&').forEach { param ->
                                val key = param.substringBefore('=').lowercase()
                                val value = param.substringAfter('=', "")
                                if (key == "user-agent" && value.isNotBlank()) ua = value
                                if (key == "referer" || key == "referrer") if (value.isNotBlank()) ref = value
                            }
                        }

                        val channelName = pendingName ?: cleanUrl.substringAfterLast('/').substringBefore('?').ifBlank { "Stream" }
                        channels.add(
                            ParsedM3uChannel(
                                id = stableId(cleanUrl),
                                name = channelName,
                                streamUrl = cleanUrl,
                                groupTitle = pendingGroup,
                                logoUrl = pendingLogo,
                                country = pendingCountry,
                                tvgId = pendingTvgId,
                                userAgent = ua,
                                referrer = ref,
                                format = IptvFormat.fromUrl(cleanUrl),
                                quality = extractQualityHint(channelName)
                            )
                        )
                    }
                    pendingName = null
                    pendingGroup = "General"
                    pendingLogo = null
                    pendingTvgId = null
                    pendingUserAgent = null
                    pendingReferrer = null
                    pendingCountry = defaultCountry

                    if (channels.size >= maxChannels) break
                }
            }
        }
        return channels
    }

    fun extractQualityHint(title: String): String? {
        val upper = title.uppercase()
        return when {
            upper.contains("4K") || upper.contains("2160P") || upper.contains("UHD") -> "4K UHD"
            upper.contains("1080P") || upper.contains("FHD") -> "1080p FHD"
            upper.contains("720P") || upper.contains("HD") -> "720p HD"
            upper.contains("480P") || upper.contains("SD") -> "480p SD"
            else -> null
        }
    }

    fun mapHeightToQualityLabel(height: Int): String? = when {
        height >= 2160 -> "4K UHD (${height}p)"
        height >= 1080 -> "1080p FHD"
        height >= 720 -> "720p HD"
        height >= 480 -> "480p SD"
        height > 0 -> "${height}p"
        else -> null
    }

    fun buildM3uPlaylist(
        entries: List<com.example.data.model.IptvSearchResult>
    ): String = buildString {
        appendLine("#EXTM3U")
        entries.filter { !it.isPlaylist }.forEach { item ->
            val group = item.categories.firstOrNull()?.takeIf { it.isNotBlank() } ?: item.countryName
            val logoAttr = item.logoUrl?.takeIf { it.isNotBlank() }?.let { " tvg-logo=\"$it\"" }.orEmpty()
            val countryAttr = item.countryCode.takeIf { it.isNotBlank() }?.let { " tvg-country=\"$it\"" }.orEmpty()
            appendLine("#EXTINF:-1$logoAttr$countryAttr group-title=\"$group\",${item.name}")
            if (!item.userAgent.isNullOrBlank()) {
                appendLine("#EXTVLCOPT:http-user-agent=${item.userAgent}")
            }
            if (!item.referrer.isNullOrBlank()) {
                appendLine("#EXTVLCOPT:http-referrer=${item.referrer}")
            }
            appendLine(item.url)
        }
    }

    fun stableId(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
