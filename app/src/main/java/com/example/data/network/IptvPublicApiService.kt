package com.example.data.network

import com.example.data.model.IptvCategory
import com.example.data.model.IptvFormat
import com.example.data.model.IptvSearchResult
import com.example.data.model.ParsedM3uChannel
import com.example.data.parser.M3uParser
import com.squareup.moshi.JsonReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.BufferedSource
import java.io.IOException
import java.text.Normalizer

class IptvPublicApiService(
    private val client: OkHttpClient
) {
    data class ApiChannelMeta(
        val id: String,
        val name: String,
        val country: String,
        val categories: List<String>,
        val isNsfw: Boolean,
        val logo: String?
    )

    data class ApiStreamEntry(
        val channelId: String?,
        val title: String?,
        val url: String,
        val quality: String?,
        val userAgent: String?,
        val referrer: String?
    )

    private val cacheMutex = Mutex()
    private var cachedChannels: Map<String, ApiChannelMeta> = emptyMap()
    private var cachedStreams: List<ApiStreamEntry> = emptyList()
    private var lastCacheTimestampMs: Long = 0L

    private val m3uCacheMutex = Mutex()
    private val m3uCache = mutableMapOf<String, Pair<Long, List<ParsedM3uChannel>>>()

    private val cacheTtlMs = 20L * 60L * 1000L

    suspend fun searchPublicIptv(
        query: String,
        category: IptvCategory,
        favoriteUrls: Set<String>,
        forceRefreshIndex: Boolean = false
    ): Result<List<IptvSearchResult>> = withContext(Dispatchers.IO) {
        try {
            val normalizedQuery = normalizeText(query)

            // 1. Gather matching official public .m3u / .m3u8 playlist URLs
            val playlistMatches = PublicIptvDirectory.authorizedPlaylists
                .filter { entry ->
                    val matchesCategory = category == IptvCategory.TODAS || entry.appCategories.contains(category)
                    val matchesQuery = normalizedQuery.isBlank() ||
                        normalizeText(entry.name).contains(normalizedQuery) ||
                        normalizeText(entry.countryName).contains(normalizedQuery) ||
                        normalizeText(entry.countryCode).contains(normalizedQuery) ||
                        entry.categories.any { normalizeText(it).contains(normalizedQuery) } ||
                        normalizeText(entry.url).contains(normalizedQuery) ||
                        (normalizedQuery.contains("m3u") && !normalizedQuery.contains("m3u8"))
                    matchesCategory && matchesQuery
                }
                .map { PublicIptvDirectory.toSearchResult(it, favoriteUrls) }

            // 2. Fetch both the category-specific M3U playlist AND the IPTV-org public JSON index
            val (categoryM3uChannels, apiJoinedResults) = coroutineScope {
                val categoryM3uDeferred = async {
                    val m3uUrl = PublicIptvDirectory.m3uEndpointForCategory(category)
                    runCatching { fetchAndParseM3u(m3uUrl, defaultCountryForCategory(category), forceRefreshIndex) }
                        .getOrDefault(emptyList())
                }
                val apiIndexDeferred = async {
                    runCatching { loadIndexIfNeeded(forceRefreshIndex) }
                }
                categoryM3uDeferred.await() to apiIndexDeferred.await()
            }

            val resultsByUrl = LinkedHashMap<String, IptvSearchResult>()

            // Add public M3U playlist entries first if user wants lists or matching country/category
            playlistMatches.take(8).forEach { playlist ->
                resultsByUrl[playlist.url] = playlist
            }

            // Add channels from IPTV-org category M3U endpoint
            categoryM3uChannels.forEach { ch ->
                if (matchesChannelQuery(ch.name, ch.groupTitle, ch.country, ch.streamUrl, normalizedQuery)) {
                    val countryCode = ch.country.ifBlank { defaultCountryCodeForCategory(category) }
                    val countryName = PublicIptvDirectory.countrySpanishNames[countryCode.uppercase()]
                        ?: countryCode.ifBlank { defaultCountryForCategory(category) }
                    resultsByUrl.putIfAbsent(
                        ch.streamUrl,
                        IptvSearchResult(
                            id = ch.id,
                            name = ch.name,
                            url = ch.streamUrl,
                            format = ch.format,
                            countryCode = countryCode,
                            countryName = countryName,
                            categories = listOf(ch.groupTitle),
                            sourceName = "IPTV-org M3U",
                            logoUrl = ch.logoUrl,
                            userAgent = ch.userAgent,
                            referrer = ch.referrer,
                            isPlaylist = false,
                            quality = ch.quality,
                            isFavorite = favoriteUrls.contains(ch.streamUrl)
                        )
                    )
                }
            }

            // Add channels from IPTV-org public JSON API (streams.json + channels.json)
            if (apiJoinedResults.isSuccess) {
                val channelsMap = cachedChannels
                val streams = cachedStreams
                var addedFromApi = 0
                for (stream in streams) {
                    if (addedFromApi >= 60) break
                    val meta = stream.channelId?.let { channelsMap[it] }
                    if (meta?.isNsfw == true) continue

                    val channelName = meta?.name?.takeIf { it.isNotBlank() }
                        ?: stream.title?.takeIf { it.isNotBlank() }
                        ?: continue
                    val countryCode = meta?.country?.uppercase().orEmpty()
                    val countryName = PublicIptvDirectory.countrySpanishNames[countryCode]
                        ?: countryCode.ifBlank { "Internacional" }
                    val cats = meta?.categories ?: emptyList()

                    if (!matchesCategoryFilter(category, countryCode, cats)) continue

                    val matchesQuery = normalizedQuery.isBlank() ||
                        normalizeText(channelName).contains(normalizedQuery) ||
                        normalizeText(countryName).contains(normalizedQuery) ||
                        normalizeText(countryCode).contains(normalizedQuery) ||
                        cats.any { normalizeText(it).contains(normalizedQuery) } ||
                        normalizeText(stream.url).contains(normalizedQuery) ||
                        matchesSpanishSynonyms(normalizedQuery, cats, countryCode)

                    if (!matchesQuery) continue

                    val qualityHint = stream.quality?.takeIf { it.isNotBlank() }
                        ?: M3uParser.extractQualityHint(channelName)

                    val entry = IptvSearchResult(
                        id = M3uParser.stableId("stream:${stream.url}"),
                        name = channelName,
                        url = stream.url,
                        format = IptvFormat.fromUrl(stream.url),
                        countryCode = countryCode.ifBlank { "INT" },
                        countryName = countryName,
                        categories = cats.ifEmpty { listOf("general") },
                        sourceName = "IPTV-org Public API",
                        logoUrl = meta?.logo,
                        userAgent = stream.userAgent,
                        referrer = stream.referrer,
                        isPlaylist = false,
                        quality = qualityHint,
                        isFavorite = favoriteUrls.contains(stream.url)
                    )
                    if (!resultsByUrl.containsKey(entry.url)) {
                        resultsByUrl[entry.url] = entry
                        addedFromApi++
                    }
                }
            }

            val finalResults = resultsByUrl.values.toList()
            if (finalResults.isEmpty() && apiJoinedResults.isFailure && categoryM3uChannels.isEmpty()) {
                val err = apiJoinedResults.exceptionOrNull()
                return@withContext Result.failure(
                    IOException("No se pudo conectar con las fuentes IPTV públicas: ${err?.message ?: "Verifica tu conexión"}")
                )
            }

            // Prioritize: exact title matches first, then playlists/streams up to 36 entries per search
            val sorted = finalResults
                .sortedWith(
                    compareByDescending<IptvSearchResult> {
                        normalizedQuery.isNotBlank() && normalizeText(it.name).contains(normalizedQuery)
                    }.thenByDescending {
                        it.isPlaylist && (normalizedQuery.isBlank() || normalizedQuery.contains("lista") || normalizedQuery.contains("m3u"))
                    }.thenByDescending {
                        it.quality != null
                    }
                )
                .take(32)

            Result.success(sorted)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchAndParseM3u(
        playlistUrl: String,
        defaultCountry: String = "",
        forceRefresh: Boolean = false
    ): List<ParsedM3uChannel> = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            m3uCacheMutex.withLock {
                val cached = m3uCache[playlistUrl]
                if (cached != null && System.currentTimeMillis() - cached.first < cacheTtlMs) {
                    return@withContext cached.second
                }
            }
        }

        val request = Request.Builder()
            .url(playlistUrl)
            .header("User-Agent", "VexoraTV/1.0 (Android)")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} al descargar lista M3U")
            }
            val raw = response.body?.string()
                ?: throw IOException("Lista M3U vacía")
            val parsed = M3uParser.parseM3uPlaylist(raw, defaultCountry = defaultCountry)
            m3uCacheMutex.withLock {
                m3uCache[playlistUrl] = System.currentTimeMillis() to parsed
            }
            parsed
        }
    }

    private suspend fun loadIndexIfNeeded(forceRefresh: Boolean) {
        cacheMutex.withLock {
            val isFresh = System.currentTimeMillis() - lastCacheTimestampMs < cacheTtlMs
            if (!forceRefresh && isFresh && cachedStreams.isNotEmpty() && cachedChannels.isNotEmpty()) {
                return
            }
        }

        coroutineScope {
            val channelsDeferred = async { fetchChannelsJson() }
            val streamsDeferred = async { fetchStreamsJson() }
            val channels = channelsDeferred.await()
            val streams = streamsDeferred.await()
            cacheMutex.withLock {
                cachedChannels = channels
                cachedStreams = streams
                lastCacheTimestampMs = System.currentTimeMillis()
            }
        }
    }

    private fun fetchChannelsJson(): Map<String, ApiChannelMeta> {
        val request = Request.Builder()
            .url("https://iptv-org.github.io/api/channels.json")
            .header("User-Agent", "VexoraTV/1.0 (Android)")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code} channels.json")
            val source = response.body?.source() ?: throw IOException("Empty channels.json")
            return parseChannelsStream(source)
        }
    }

    private fun fetchStreamsJson(): List<ApiStreamEntry> {
        val request = Request.Builder()
            .url("https://iptv-org.github.io/api/streams.json")
            .header("User-Agent", "VexoraTV/1.0 (Android)")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code} streams.json")
            val source = response.body?.source() ?: throw IOException("Empty streams.json")
            return parseStreamsStream(source)
        }
    }

    private fun parseChannelsStream(source: BufferedSource): Map<String, ApiChannelMeta> {
        val map = HashMap<String, ApiChannelMeta>(16_384)
        JsonReader.of(source).use { reader ->
            reader.beginArray()
            while (reader.hasNext()) {
                var id = ""
                var name = ""
                var country = ""
                val categories = mutableListOf<String>()
                var isNsfw = false
                var logo: String? = null

                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "id" -> id = reader.nextStringOrNull().orEmpty()
                        "name" -> name = reader.nextStringOrNull().orEmpty()
                        "country" -> country = reader.nextStringOrNull().orEmpty()
                        "is_nsfw" -> isNsfw = if (reader.peek() == JsonReader.Token.BOOLEAN) reader.nextBoolean() else {
                            reader.skipValue()
                            false
                        }
                        "logo" -> logo = reader.nextStringOrNull()
                        "categories" -> {
                            if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                                reader.beginArray()
                                while (reader.hasNext()) {
                                    reader.nextStringOrNull()?.let { categories.add(it) }
                                }
                                reader.endArray()
                            } else {
                                reader.skipValue()
                            }
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
                if (id.isNotBlank() && !isNsfw) {
                    map[id] = ApiChannelMeta(id, name, country, categories, false, logo)
                }
            }
            reader.endArray()
        }
        return map
    }

    private fun parseStreamsStream(source: BufferedSource): List<ApiStreamEntry> {
        val list = ArrayList<ApiStreamEntry>(12_000)
        JsonReader.of(source).use { reader ->
            reader.beginArray()
            while (reader.hasNext()) {
                var channelId: String? = null
                var title: String? = null
                var url = ""
                var quality: String? = null
                var userAgent: String? = null
                var referrer: String? = null

                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "channel" -> channelId = reader.nextStringOrNull()
                        "title" -> title = reader.nextStringOrNull()
                        "url" -> url = reader.nextStringOrNull().orEmpty()
                        "quality" -> quality = reader.nextStringOrNull()
                        "user_agent" -> userAgent = reader.nextStringOrNull()
                        "referrer" -> referrer = reader.nextStringOrNull()
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
                if (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
                    list.add(ApiStreamEntry(channelId, title, url, quality, userAgent, referrer))
                }
            }
            reader.endArray()
        }
        return list
    }

    private fun JsonReader.nextStringOrNull(): String? {
        return if (peek() == JsonReader.Token.NULL) {
            nextNull<Unit>()
            null
        } else if (peek() == JsonReader.Token.STRING) {
            nextString()
        } else {
            skipValue()
            null
        }
    }

    private fun matchesCategoryFilter(
        category: IptvCategory,
        countryCode: String,
        cats: List<String>
    ): Boolean {
        val lowerCats = cats.map { it.lowercase() }
        return when (category) {
            IptvCategory.TODAS -> true
            IptvCategory.LATINOAMERICA -> countryCode in PublicIptvDirectory.latamCountryCodes
            IptvCategory.GUATEMALA -> countryCode == "GT"
            IptvCategory.MEXICO -> countryCode == "MX"
            IptvCategory.DEPORTES -> lowerCats.any { it.contains("sport") }
            IptvCategory.PELICULAS -> lowerCats.any { it.contains("movie") || it.contains("cinema") }
            IptvCategory.SERIES -> lowerCats.any { it.contains("series") || it.contains("entertainment") || it.contains("drama") }
            IptvCategory.INTERNACIONAL -> countryCode !in PublicIptvDirectory.latamCountryCodes || lowerCats.contains("news")
        }
    }

    private fun matchesChannelQuery(
        name: String,
        group: String,
        country: String,
        url: String,
        normalizedQuery: String
    ): Boolean {
        if (normalizedQuery.isBlank()) return true
        return normalizeText(name).contains(normalizedQuery) ||
            normalizeText(group).contains(normalizedQuery) ||
            normalizeText(country).contains(normalizedQuery) ||
            normalizeText(url).contains(normalizedQuery)
    }

    private fun matchesSpanishSynonyms(
        normalizedQuery: String,
        cats: List<String>,
        countryCode: String
    ): Boolean {
        val lowerCats = cats.map { it.lowercase() }
        return when {
            normalizedQuery.contains("deporte") -> lowerCats.any { it.contains("sport") }
            normalizedQuery.contains("pelicula") || normalizedQuery.contains("cine") ->
                lowerCats.any { it.contains("movie") || it.contains("cinema") }
            normalizedQuery.contains("serie") || normalizedQuery.contains("novela") ->
                lowerCats.any { it.contains("series") || it.contains("entertainment") }
            normalizedQuery.contains("noticia") -> lowerCats.any { it.contains("news") }
            normalizedQuery.contains("musica") -> lowerCats.any { it.contains("music") }
            normalizedQuery.contains("infantil") || normalizedQuery.contains("nino") ->
                lowerCats.any { it.contains("kids") || it.contains("animation") }
            normalizedQuery.contains("latino") || normalizedQuery.contains("espanol") ->
                countryCode in PublicIptvDirectory.latamCountryCodes || countryCode == "ES"
            else -> false
        }
    }

    private fun defaultCountryForCategory(category: IptvCategory): String = when (category) {
        IptvCategory.GUATEMALA -> "Guatemala"
        IptvCategory.MEXICO -> "México"
        IptvCategory.LATINOAMERICA -> "Latinoamérica"
        else -> "Internacional"
    }

    private fun defaultCountryCodeForCategory(category: IptvCategory): String = when (category) {
        IptvCategory.GUATEMALA -> "GT"
        IptvCategory.MEXICO -> "MX"
        IptvCategory.LATINOAMERICA -> "LATAM"
        else -> "INT"
    }

    private fun normalizeText(input: String): String {
        val decomposed = Normalizer.normalize(input.trim().lowercase(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }
}
