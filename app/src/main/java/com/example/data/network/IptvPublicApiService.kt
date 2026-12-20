package com.example.data.network

import com.example.data.model.IptvCategory
import com.example.data.model.IptvContinent
import com.example.data.model.IptvFormat
import com.example.data.model.IptvSearchResult
import com.example.data.model.ParsedM3uChannel
import com.example.data.model.WorldContinentEntry
import com.example.data.model.WorldCountryEntry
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
        val logo: String?,
        val network: String? = null,
        val altNames: List<String> = emptyList()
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
    private var cachedCountries: List<WorldCountryEntry> = PublicIptvDirectory.fallbackWorldCountries
    private var cachedContinents: List<WorldContinentEntry> = emptyList()
    private var lastCacheTimestampMs: Long = 0L

    private val m3uCacheMutex = Mutex()
    private val m3uCache = mutableMapOf<String, Pair<Long, List<ParsedM3uChannel>>>()

    private val cacheTtlMs = 20L * 60L * 1000L

    suspend fun getWorldDirectory(forceRefresh: Boolean = false): Pair<List<WorldContinentEntry>, List<WorldCountryEntry>> =
        withContext(Dispatchers.IO) {
            runCatching { loadIndexIfNeeded(forceRefresh) }
            cacheMutex.withLock {
                cachedContinents to cachedCountries
            }
        }

    suspend fun searchPublicIptv(
        query: String,
        category: IptvCategory,
        favoriteUrls: Set<String>,
        continent: IptvContinent = IptvContinent.ALL,
        countryCode: String? = null,
        forceRefreshIndex: Boolean = false
    ): Result<List<IptvSearchResult>> = withContext(Dispatchers.IO) {
        try {
            val rawNormalizedQuery = normalizeText(query)
            val normalizedQuery = PublicIptvDirectory.resolveSportsQueryAlias(rawNormalizedQuery)
            val queryContinent = detectContinentFromQuery(normalizedQuery)
            val effectiveContinent = if (continent != IptvContinent.ALL) continent else queryContinent
            val isSportsQuery = PublicIptvDirectory.isSportsQuery(rawNormalizedQuery) ||
                PublicIptvDirectory.isSportsQuery(normalizedQuery)
            val isSportsMode = category == IptvCategory.DEPORTES || isSportsQuery
            val forcedCountryFromCategory = when {
                isSportsMode && category == IptvCategory.GUATEMALA -> "GT"
                isSportsMode && category == IptvCategory.MEXICO -> "MX"
                else -> null
            }
            val latamOnlyInSportsMode = isSportsMode && category == IptvCategory.LATINOAMERICA
            val effectiveCategory = if (isSportsMode) IptvCategory.DEPORTES else category

            // Load API index (channels, streams, countries, regions) first or in parallel
            val apiLoadResult = runCatching { loadIndexIfNeeded(forceRefreshIndex) }

            val allCountries = cacheMutex.withLock { cachedCountries }
            val continentRegions = cacheMutex.withLock { cachedContinents }

            // Detect explicit country match from parameter or query
            val matchedCountries = allCountries.filter { c ->
                val matchesContinent = effectiveContinent == IptvContinent.ALL || c.continent == effectiveContinent
                val matchesExplicitCode = countryCode != null && c.code.equals(countryCode, ignoreCase = true)
                val matchesText = normalizedQuery.isNotBlank() && (
                    normalizeText(c.spanishName).contains(normalizedQuery) ||
                        normalizeText(c.name).contains(normalizedQuery) ||
                        c.code.equals(normalizedQuery, ignoreCase = true)
                    )
                when {
                    countryCode != null -> matchesExplicitCode
                    normalizedQuery.isNotBlank() -> matchesContinent && matchesText
                    effectiveContinent != IptvContinent.ALL -> matchesContinent
                    else -> false
                }
            }

            // Pick direct country M3U URL if user selected a country or searched a country name
            val targetCountryCode = countryCode?.uppercase()
                ?: forcedCountryFromCategory
                ?: matchedCountries.firstOrNull {
                    normalizedQuery.isNotBlank() && (
                        normalizeText(it.spanishName) == normalizedQuery ||
                            normalizeText(it.name) == normalizedQuery ||
                            it.code.equals(normalizedQuery, ignoreCase = true)
                        )
                }?.code
                ?: matchedCountries.firstOrNull()?.takeIf { normalizedQuery.isNotBlank() }?.code

            val m3uEndpoint = if (isSportsMode) {
                // In sports mode ALWAYS fetch the dedicated sports-only playlist (never general TV mixes)
                "https://iptv-org.github.io/iptv/categories/sports.m3u"
            } else if (targetCountryCode != null) {
                "https://iptv-org.github.io/iptv/countries/${targetCountryCode.lowercase()}.m3u"
            } else {
                PublicIptvDirectory.m3uEndpointForCategory(effectiveCategory, effectiveContinent)
            }

            val defaultCountryLabel = targetCountryCode?.let { code ->
                allCountries.firstOrNull { it.code == code }?.spanishName ?: code
            } ?: defaultCountryForCategory(effectiveCategory, effectiveContinent)

            val categoryM3uChannels = coroutineScope {
                val primaryM3uDeferred = async {
                    if (m3uEndpoint.endsWith("/index.m3u") && apiLoadResult.isSuccess) {
                        emptyList()
                    } else if (isSportsMode && (targetCountryCode != null || effectiveContinent != IptvContinent.ALL || latamOnlyInSportsMode) && apiLoadResult.isSuccess) {
                        // When a country/continent filter is active in sports mode with live API metadata,
                        // rely on channels.json + streams.json for accurate country/continent sports filtering.
                        emptyList()
                    } else {
                        runCatching { fetchAndParseM3u(m3uEndpoint, defaultCountryLabel, forceRefreshIndex) }
                            .getOrDefault(emptyList())
                    }
                }
                val primaryList = primaryM3uDeferred.await()
                val filteredPrimary = if (isSportsMode) {
                    primaryList.filter { ch ->
                        PublicIptvDirectory.isStrictSportsChannel(ch.name, listOf(ch.groupTitle))
                    }
                } else {
                    primaryList
                }
                filteredPrimary.distinctBy { it.streamUrl }
            }

            val resultsByUrl = LinkedHashMap<String, IptvSearchResult>()

            // 1. Official curated global/continent/category M3U playlists
            PublicIptvDirectory.authorizedPlaylists
                .filter { entry ->
                    val matchesCategory = effectiveCategory == IptvCategory.TODAS || entry.appCategories.contains(effectiveCategory)
                    val matchesContinent = effectiveContinent == IptvContinent.ALL ||
                        entry.continent == effectiveContinent ||
                        entry.continent == IptvContinent.ALL
                    val matchesQuery = normalizedQuery.isBlank() ||
                        isSportsQuery && entry.appCategories.contains(IptvCategory.DEPORTES) ||
                        normalizeText(entry.name).contains(normalizedQuery) ||
                        normalizeText(entry.countryName).contains(normalizedQuery) ||
                        normalizeText(entry.countryCode).contains(normalizedQuery) ||
                        entry.categories.any { normalizeText(it).contains(normalizedQuery) } ||
                        normalizeText(entry.url).contains(normalizedQuery) ||
                        normalizedQuery.contains("global") ||
                        normalizedQuery.contains("mundo") ||
                        (normalizedQuery.contains("m3u") && !normalizedQuery.contains("m3u8"))
                    matchesCategory && matchesContinent && matchesQuery
                }
                .take(8)
                .forEach { playlist ->
                    resultsByUrl[playlist.url] = PublicIptvDirectory.toSearchResult(playlist, favoriteUrls)
                }

            // 2. Dynamic World Country M3U Playlists (skipped in sports mode so mixed general TV like Canal 27 never appears)
            val countryPlaylistCandidates = if (isSportsMode) {
                emptyList()
            } else {
                when {
                    matchedCountries.isNotEmpty() -> matchedCountries.take(10)
                    effectiveContinent != IptvContinent.ALL && effectiveCategory == IptvCategory.TODAS && normalizedQuery.isBlank() -> {
                        allCountries.filter { it.continent == effectiveContinent }.take(8)
                    }
                    effectiveContinent == IptvContinent.ALL && effectiveCategory == IptvCategory.TODAS && normalizedQuery.isBlank() -> {
                        // Showcase representative countries across all 5 continents when browsing Global
                        val sampleCodes = listOf("GT", "MX", "US", "BR", "AR", "ES", "FR", "DE", "GB", "JP", "KR", "IN", "EG", "ZA", "AU")
                        allCountries.filter { it.code in sampleCodes }
                    }
                    else -> emptyList()
                }
            }
            countryPlaylistCandidates.forEach { worldCountry ->
                val countryItem = PublicIptvDirectory.countryToPlaylistResult(worldCountry, favoriteUrls)
                resultsByUrl.putIfAbsent(countryItem.url, countryItem)
            }

            // 3. Channels parsed directly from the targeted M3U (country, continent, or sports.m3u)
            val effectiveFilterQuery = when {
                targetCountryCode != null && matchedCountries.any {
                    normalizeText(it.spanishName).contains(normalizedQuery) || normalizeText(it.name).contains(normalizedQuery)
                } -> ""
                isSportsQuery && targetCountryCode == null -> normalizedQuery
                else -> normalizedQuery
            }

            val exactM3uMatches = categoryM3uChannels.filter { ch ->
                matchesChannelQuery(ch.name, ch.groupTitle, ch.country, ch.streamUrl, effectiveFilterQuery)
            }
            // In global sports mode, prioritize exact matches from sports.m3u and supplement only with strictly sports channels
            val m3uSelection = if (isSportsMode && exactM3uMatches.size < 15 && targetCountryCode == null && effectiveContinent == IptvContinent.ALL && !latamOnlyInSportsMode) {
                (exactM3uMatches + categoryM3uChannels).distinctBy { it.streamUrl }.take(60)
            } else {
                exactM3uMatches.take(120)
            }

            m3uSelection.forEach { ch ->
                val code = targetCountryCode ?: ch.country.ifBlank { defaultCountryCodeForCategory(effectiveCategory) }
                val rawCountryName = allCountries.firstOrNull { it.code.equals(code, ignoreCase = true) }?.spanishName
                    ?: PublicIptvDirectory.countrySpanishNames[code.uppercase()]
                    ?: defaultCountryLabel
                val flagPrefix = if (code.length == 2) "${PublicIptvDirectory.countryCodeToFlag(code)} " else ""
                val countryName = "$flagPrefix$rawCountryName"
                val continentTag = allCountries.firstOrNull { it.code.equals(code, ignoreCase = true) }?.continent
                    ?.takeIf { it != IptvContinent.ALL }?.label
                val cats = listOfNotNull(ch.groupTitle.ifBlank { if (isSportsMode) "Deportes" else "General" }, continentTag)
                resultsByUrl.putIfAbsent(
                    ch.streamUrl,
                    IptvSearchResult(
                        id = ch.id,
                        name = ch.name,
                        url = ch.streamUrl,
                        format = ch.format,
                        countryCode = code,
                        countryName = countryName,
                        categories = cats,
                        sourceName = "IPTV-org M3U ($countryName)",
                        logoUrl = ch.logoUrl,
                        userAgent = ch.userAgent,
                        referrer = ch.referrer,
                        isPlaylist = false,
                        quality = ch.quality,
                        isFavorite = favoriteUrls.contains(ch.streamUrl)
                    )
                )
            }

            // 4. Live streams from IPTV-org global JSON API across ALL countries & continents
            if (apiLoadResult.isSuccess) {
                val channelsMap = cachedChannels
                val streams = cachedStreams
                val regionCountrySets = continentRegions.associate { it.code to it.countryCodes }
                val continentCounts = mutableMapOf<IptvContinent, Int>()
                val exactMatchResults = mutableListOf<IptvSearchResult>()
                val broadSportsResults = mutableListOf<IptvSearchResult>()

                for (stream in streams) {
                    if (exactMatchResults.size >= 80 && broadSportsResults.size >= 60) break
                    val meta = stream.channelId?.let { channelsMap[it] }
                    if (meta?.isNsfw == true) continue

                    val channelName = meta?.name?.takeIf { it.isNotBlank() }
                        ?: stream.title?.takeIf { it.isNotBlank() }
                        ?: continue
                    val cc = meta?.country?.uppercase().orEmpty()
                    val matchedWorldCountry = allCountries.firstOrNull { it.code == cc }
                    val channelContinent = matchedWorldCountry?.continent
                        ?: continentFromRegions(cc, regionCountrySets)
                        ?: PublicIptvDirectory.continentForCountryCode(cc)

                    if (targetCountryCode != null && !cc.equals(targetCountryCode, ignoreCase = true)) {
                        continue
                    }
                    if (latamOnlyInSportsMode && cc !in PublicIptvDirectory.latamCountryCodes) {
                        continue
                    }
                    if (effectiveContinent != IptvContinent.ALL && channelContinent != effectiveContinent) {
                        continue
                    }

                    val countryName = matchedWorldCountry?.spanishName
                        ?: PublicIptvDirectory.countrySpanishNames[cc]
                        ?: cc.ifBlank { "Internacional" }
                    val cats = meta?.categories ?: emptyList()

                    if (!matchesCategoryFilter(effectiveCategory, cc, cats)) continue
                    if (isSportsMode && !PublicIptvDirectory.isStrictSportsChannel(channelName, cats)) continue

                    val isExactQueryMatch = normalizedQuery.isBlank() ||
                        normalizeText(channelName).contains(normalizedQuery) ||
                        (meta?.network != null && normalizeText(meta.network).contains(normalizedQuery)) ||
                        (meta?.altNames?.any { normalizeText(it).contains(normalizedQuery) } == true) ||
                        (stream.title != null && normalizeText(stream.title).contains(normalizedQuery)) ||
                        normalizeText(countryName).contains(normalizedQuery) ||
                        (matchedWorldCountry != null && normalizeText(matchedWorldCountry.name).contains(normalizedQuery)) ||
                        normalizeText(cc).contains(normalizedQuery) ||
                        normalizeText(channelContinent.label).contains(normalizedQuery) ||
                        cats.any { normalizeText(it).contains(normalizedQuery) } ||
                        normalizeText(stream.url).contains(normalizedQuery) ||
                        matchesSpanishSynonyms(normalizedQuery, cats, cc) ||
                        normalizedQuery.contains("global") ||
                        normalizedQuery.contains("mundo")

                    val isSportsFallback = isSportsMode &&
                        cats.any { it.contains("sport", ignoreCase = true) }

                    if (!isExactQueryMatch && !isSportsFallback) continue
                    if (isExactQueryMatch && exactMatchResults.size >= 80) continue
                    if (!isExactQueryMatch && broadSportsResults.size >= 60) continue

                    // When browsing Global (or Global Sports) with no specific country/continent,
                    // balance channels across ALL 5 continents (up to 12 per continent)
                    val shouldBalanceContinents = effectiveContinent == IptvContinent.ALL &&
                        targetCountryCode == null &&
                        !latamOnlyInSportsMode &&
                        (normalizedQuery.isBlank() || (isSportsMode && !isExactQueryMatch))

                    if (shouldBalanceContinents) {
                        val cCount = continentCounts[channelContinent] ?: 0
                        if (cCount >= 12) continue
                        continentCounts[channelContinent] = cCount + 1
                    }

                    val qualityHint = stream.quality?.takeIf { it.isNotBlank() }
                        ?: M3uParser.extractQualityHint(channelName)

                    val flagPrefix = if (cc.length == 2) "${PublicIptvDirectory.countryCodeToFlag(cc)} " else ""
                    val entry = IptvSearchResult(
                        id = M3uParser.stableId("stream:${stream.url}"),
                        name = channelName,
                        url = stream.url,
                        format = IptvFormat.fromUrl(stream.url),
                        countryCode = cc.ifBlank { "INT" },
                        countryName = "$flagPrefix$countryName",
                        categories = (cats + listOfNotNull(channelContinent.takeIf { it != IptvContinent.ALL }?.label)).ifEmpty { listOf("general") },
                        sourceName = "IPTV-org Global API",
                        logoUrl = meta?.logo,
                        userAgent = stream.userAgent,
                        referrer = stream.referrer,
                        isPlaylist = false,
                        quality = qualityHint,
                        isFavorite = favoriteUrls.contains(stream.url)
                    )
                    if (!resultsByUrl.containsKey(entry.url)) {
                        if (isExactQueryMatch) exactMatchResults.add(entry) else broadSportsResults.add(entry)
                    }
                }

                (exactMatchResults + broadSportsResults).forEach { entry ->
                    resultsByUrl.putIfAbsent(entry.url, entry)
                }
            }

            val finalResults = resultsByUrl.values.toList()
            if (finalResults.isEmpty() && apiLoadResult.isFailure && categoryM3uChannels.isEmpty()) {
                val err = apiLoadResult.exceptionOrNull()
                return@withContext Result.failure(
                    IOException("No se pudo conectar con las fuentes IPTV globales: ${err?.message ?: "Verifica tu conexión"}")
                )
            }

            val sorted = finalResults
                .sortedWith(
                    compareByDescending<IptvSearchResult> {
                        normalizedQuery.isNotBlank() && (
                            normalizeText(it.name).contains(normalizedQuery) ||
                                normalizeText(it.url).contains(normalizedQuery)
                            )
                    }.thenByDescending {
                        targetCountryCode != null && it.countryCode.equals(targetCountryCode, ignoreCase = true) && it.isPlaylist
                    }.thenByDescending {
                        it.isPlaylist && (normalizedQuery.isBlank() || normalizedQuery.contains("lista") || normalizedQuery.contains("m3u") || normalizedQuery.contains("global") || isSportsMode || matchedCountries.isNotEmpty())
                    }.thenByDescending {
                        it.quality != null
                    }
                )
                .take(60)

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
            val regionsDeferred = async { runCatching { fetchRegionsJson() }.getOrDefault(emptyList()) }
            val countriesDeferred = async { runCatching { fetchCountriesJson() }.getOrDefault(emptyList()) }

            val channels = channelsDeferred.await()
            val streams = streamsDeferred.await()
            val regions = regionsDeferred.await()
            val rawCountries = countriesDeferred.await()

            val regionCountryMap = regions.associate { it.code.uppercase() to it.countryCodes }
            val mergedCountries = if (rawCountries.isNotEmpty()) {
                rawCountries.map { c ->
                    val continent = continentFromRegions(c.code, regionCountryMap)
                        ?: PublicIptvDirectory.continentForCountryCode(c.code)
                    c.copy(continent = continent)
                }.sortedBy { it.spanishName }
            } else {
                PublicIptvDirectory.fallbackWorldCountries
            }

            cacheMutex.withLock {
                cachedChannels = channels
                cachedStreams = streams
                cachedContinents = regions
                cachedCountries = mergedCountries
                lastCacheTimestampMs = System.currentTimeMillis()
            }
        }
    }

    private fun continentFromRegions(
        countryCode: String,
        regionCountryMap: Map<String, Set<String>>
    ): IptvContinent? {
        val cc = countryCode.uppercase()
        return when {
            regionCountryMap["EUR"]?.contains(cc) == true -> IptvContinent.EUROPE
            regionCountryMap["AMER"]?.contains(cc) == true || regionCountryMap["AMR"]?.contains(cc) == true -> IptvContinent.AMERICAS
            regionCountryMap["ASIA"]?.contains(cc) == true -> IptvContinent.ASIA
            regionCountryMap["AFR"]?.contains(cc) == true -> IptvContinent.AFRICA
            regionCountryMap["OCE"]?.contains(cc) == true -> IptvContinent.OCEANIA
            else -> null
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

    private fun fetchRegionsJson(): List<WorldContinentEntry> {
        val request = Request.Builder()
            .url("https://iptv-org.github.io/api/regions.json")
            .header("User-Agent", "VexoraTV/1.0 (Android)")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code} regions.json")
            val source = response.body?.source() ?: throw IOException("Empty regions.json")
            val list = mutableListOf<WorldContinentEntry>()
            JsonReader.of(source).use { reader ->
                reader.beginArray()
                while (reader.hasNext()) {
                    var code = ""
                    var name = ""
                    val countryCodes = mutableSetOf<String>()
                    reader.beginObject()
                    while (reader.hasNext()) {
                        when (reader.nextName()) {
                            "code" -> code = reader.nextStringOrNull().orEmpty()
                            "name" -> name = reader.nextStringOrNull().orEmpty()
                            "countries" -> {
                                if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                                    reader.beginArray()
                                    while (reader.hasNext()) {
                                        reader.nextStringOrNull()?.uppercase()?.let { countryCodes.add(it) }
                                    }
                                    reader.endArray()
                                } else reader.skipValue()
                            }
                            else -> reader.skipValue()
                        }
                    }
                    reader.endObject()
                    if (code.isNotBlank() && name.isNotBlank()) {
                        val spanishName = when (code.uppercase()) {
                            "EUR" -> "Europa"
                            "AMER", "AMR" -> "América"
                            "ASIA" -> "Asia"
                            "AFR" -> "África"
                            "OCE" -> "Oceanía"
                            "LATAM" -> "Latinoamérica"
                            else -> name
                        }
                        list.add(
                            WorldContinentEntry(
                                code = code.uppercase(),
                                name = name,
                                spanishName = spanishName,
                                countryCodes = countryCodes,
                                m3uUrl = "https://iptv-org.github.io/iptv/regions/${code.lowercase()}.m3u"
                            )
                        )
                    }
                }
                reader.endArray()
            }
            return list
        }
    }

    private fun fetchCountriesJson(): List<WorldCountryEntry> {
        val request = Request.Builder()
            .url("https://iptv-org.github.io/api/countries.json")
            .header("User-Agent", "VexoraTV/1.0 (Android)")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code} countries.json")
            val source = response.body?.source() ?: throw IOException("Empty countries.json")
            val list = mutableListOf<WorldCountryEntry>()
            JsonReader.of(source).use { reader ->
                reader.beginArray()
                while (reader.hasNext()) {
                    var code = ""
                    var name = ""
                    var flag = ""
                    reader.beginObject()
                    while (reader.hasNext()) {
                        when (reader.nextName()) {
                            "code" -> code = reader.nextStringOrNull().orEmpty().uppercase()
                            "name" -> name = reader.nextStringOrNull().orEmpty()
                            "flag" -> flag = reader.nextStringOrNull().orEmpty()
                            else -> reader.skipValue()
                        }
                    }
                    reader.endObject()
                    if (code.isNotBlank() && name.isNotBlank()) {
                        val spanish = PublicIptvDirectory.countrySpanishNames[code] ?: name
                        list.add(
                            WorldCountryEntry(
                                code = code,
                                name = name,
                                spanishName = spanish,
                                flag = flag.ifBlank { PublicIptvDirectory.countryCodeToFlag(code) },
                                continent = PublicIptvDirectory.continentForCountryCode(code),
                                m3uUrl = "https://iptv-org.github.io/iptv/countries/${code.lowercase()}.m3u"
                            )
                        )
                    }
                }
                reader.endArray()
            }
            return list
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
                var network: String? = null
                val altNames = mutableListOf<String>()

                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "id" -> id = reader.nextStringOrNull().orEmpty()
                        "name" -> name = reader.nextStringOrNull().orEmpty()
                        "country" -> country = reader.nextStringOrNull().orEmpty()
                        "network" -> network = reader.nextStringOrNull()
                        "is_nsfw" -> isNsfw = if (reader.peek() == JsonReader.Token.BOOLEAN) reader.nextBoolean() else {
                            reader.skipValue()
                            false
                        }
                        "logo" -> logo = reader.nextStringOrNull()
                        "alt_names" -> {
                            if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                                reader.beginArray()
                                while (reader.hasNext()) {
                                    reader.nextStringOrNull()?.takeIf { it.isNotBlank() }?.let { altNames.add(it) }
                                }
                                reader.endArray()
                            } else {
                                reader.skipValue()
                            }
                        }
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
                    map[id] = ApiChannelMeta(id, name, country, categories, false, logo, network, altNames)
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

    private fun detectContinentFromQuery(normalizedQuery: String): IptvContinent {
        return when {
            normalizedQuery.isBlank() -> IptvContinent.ALL
            normalizedQuery.contains("europa") || normalizedQuery.contains("europe") -> IptvContinent.EUROPE
            normalizedQuery.contains("asia") -> IptvContinent.ASIA
            normalizedQuery.contains("africa") -> IptvContinent.AFRICA
            normalizedQuery.contains("oceania") -> IptvContinent.OCEANIA
            normalizedQuery == "america" || normalizedQuery == "americas" -> IptvContinent.AMERICAS
            else -> IptvContinent.ALL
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
            IptvCategory.INTERNACIONAL -> true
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

    private fun defaultCountryForCategory(category: IptvCategory, continent: IptvContinent = IptvContinent.ALL): String {
        if (continent != IptvContinent.ALL) return continent.label
        return when (category) {
            IptvCategory.GUATEMALA -> "Guatemala"
            IptvCategory.MEXICO -> "México"
            IptvCategory.LATINOAMERICA -> "Latinoamérica"
            else -> "Global"
        }
    }

    private fun defaultCountryCodeForCategory(category: IptvCategory): String = when (category) {
        IptvCategory.GUATEMALA -> "GT"
        IptvCategory.MEXICO -> "MX"
        IptvCategory.LATINOAMERICA -> "LATAM"
        else -> "GLOBAL"
    }

    private fun normalizeText(input: String): String {
        val decomposed = Normalizer.normalize(input.trim().lowercase(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }
}
