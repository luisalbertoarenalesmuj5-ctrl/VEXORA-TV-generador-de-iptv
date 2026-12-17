package com.example.data.repository

import com.example.data.local.FavoriteChannelEntity
import com.example.data.local.ImportedPlaylistEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.SettingsPreferences
import com.example.data.local.VexoraDao
import com.example.data.local.VexoraSettings
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.IptvCategory
import com.example.data.model.IptvContinent
import com.example.data.model.IptvFormat
import com.example.data.model.IptvSearchResult
import com.example.data.model.ParsedM3uChannel
import com.example.data.model.PlayableSourceOption
import com.example.data.model.SeriesEpisode
import com.example.data.model.UniversalContentType
import com.example.data.model.UniversalSearchItem
import com.example.data.model.VerificationReport
import com.example.data.model.VerificationStatus
import com.example.data.model.WorldContinentEntry
import com.example.data.model.WorldCountryEntry
import com.example.data.network.IptvPublicApiService
import com.example.data.network.PublicIptvDirectory
import com.example.data.network.StreamVerifier
import com.example.data.network.VodPublicApiService
import com.example.data.parser.M3uParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class IptvRepository(
    private val dao: VexoraDao,
    private val settingsPreferences: SettingsPreferences
) {
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(9, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val apiService = IptvPublicApiService(httpClient)
    private val vodApiService = VodPublicApiService(httpClient)
    private val streamVerifier = StreamVerifier(httpClient)

    val importedPlaylists: Flow<List<ImportedPlaylistEntity>> = dao.observeImportedPlaylists()
    val favorites: Flow<List<FavoriteChannelEntity>> = dao.observeFavorites()
    val watchHistory: Flow<List<WatchHistoryEntity>> = dao.observeWatchHistory()
    val searchHistory: Flow<List<SearchHistoryEntity>> = dao.observeSearchHistory()
    val settings: Flow<VexoraSettings> = settingsPreferences.settingsFlow

    suspend fun getWorldDirectory(forceRefresh: Boolean = false): Pair<List<WorldContinentEntry>, List<WorldCountryEntry>> {
        return apiService.getWorldDirectory(forceRefresh)
    }

    suspend fun searchPublicIptv(
        query: String,
        category: IptvCategory,
        favoriteUrls: Set<String>,
        continent: IptvContinent = IptvContinent.ALL,
        countryCode: String? = null,
        forceRefresh: Boolean = false
    ): Result<List<IptvSearchResult>> {
        return apiService.searchPublicIptv(
            query = query,
            category = category,
            favoriteUrls = favoriteUrls,
            continent = continent,
            countryCode = countryCode,
            forceRefreshIndex = forceRefresh
        )
    }

    suspend fun searchUniversalContent(
        query: String,
        filter: UniversalContentType,
        favoriteUrls: Set<String>,
        continent: IptvContinent = IptvContinent.ALL,
        countryCode: String? = null,
        page: Int = 1,
        forceRefresh: Boolean = false
    ): Result<List<UniversalSearchItem>> = withContext(Dispatchers.IO) {
        try {
            val cleanQuery = query.trim()
            val safePage = page.coerceAtLeast(1)

            coroutineScope {
                val moviesDeferred = if (filter == UniversalContentType.ALL || filter == UniversalContentType.MOVIES) {
                    async {
                        runCatching {
                            vodApiService.searchArchiveOrg(
                                query = cleanQuery,
                                contentType = UniversalContentType.MOVIES,
                                limit = if (filter == UniversalContentType.MOVIES) 18 else 8,
                                page = safePage
                            )
                        }.getOrDefault(emptyList())
                    }
                } else null

                val nasaDeferred = if ((filter == UniversalContentType.ALL || filter == UniversalContentType.MOVIES) && cleanQuery.isNotBlank()) {
                    async {
                        runCatching { vodApiService.searchNasaVideos(cleanQuery, limit = 4, page = safePage) }
                            .getOrDefault(emptyList())
                    }
                } else null

                val tvMazeDeferred = if (filter == UniversalContentType.ALL || filter == UniversalContentType.SERIES) {
                    async {
                        val tvQuery = cleanQuery.ifBlank { "cosmos" }
                        runCatching {
                            vodApiService.searchTvMazeSeries(
                                query = tvQuery,
                                limit = if (filter == UniversalContentType.SERIES) 12 else 6,
                                page = safePage
                            )
                        }.getOrDefault(emptyList())
                    }
                } else null

                val archiveSeriesDeferred = if (filter == UniversalContentType.SERIES) {
                    async {
                        runCatching {
                            vodApiService.searchArchiveOrg(
                                query = cleanQuery,
                                contentType = UniversalContentType.SERIES,
                                limit = 8,
                                page = safePage
                            )
                        }.getOrDefault(emptyList())
                    }
                } else null

                val archiveSportsDeferred = if (filter == UniversalContentType.SPORTS && cleanQuery.isNotBlank()) {
                    async {
                        runCatching {
                            vodApiService.searchArchiveOrg(
                                query = cleanQuery,
                                contentType = UniversalContentType.SPORTS,
                                limit = 6,
                                page = safePage
                            )
                        }.getOrDefault(emptyList())
                    }
                } else null

                val iptvCategory = when (filter) {
                    UniversalContentType.MOVIES -> IptvCategory.PELICULAS
                    UniversalContentType.SERIES -> IptvCategory.SERIES
                    UniversalContentType.SPORTS -> IptvCategory.DEPORTES
                    else -> IptvCategory.TODAS
                }

                val iptvDeferred = async {
                    apiService.searchPublicIptv(
                        query = cleanQuery,
                        category = iptvCategory,
                        favoriteUrls = favoriteUrls,
                        continent = continent,
                        countryCode = countryCode,
                        forceRefreshIndex = forceRefresh
                    ).getOrDefault(emptyList())
                }

                val movieHits = moviesDeferred?.await().orEmpty()
                val nasaHits = nasaDeferred?.await().orEmpty()
                val seriesHits = tvMazeDeferred?.await().orEmpty() + archiveSeriesDeferred?.await().orEmpty()
                val sportsVodHits = archiveSportsDeferred?.await().orEmpty()
                val iptvHits = iptvDeferred.await()
                    .filter { iptv ->
                        when (filter) {
                            UniversalContentType.PLAYLISTS -> iptv.isPlaylist
                            UniversalContentType.LIVE_TV -> !iptv.isPlaylist
                            else -> true
                        }
                    }
                    .map { it.toUniversalItem(filter) }

                val isSportsIntent = PublicIptvDirectory.isSportsQuery(cleanQuery.lowercase())
                val combined = when {
                    filter == UniversalContentType.MOVIES -> movieHits + nasaHits + iptvHits
                    filter == UniversalContentType.SERIES -> seriesHits + iptvHits
                    filter == UniversalContentType.SPORTS -> iptvHits + sportsVodHits
                    filter == UniversalContentType.LIVE_TV ||
                        filter == UniversalContentType.PLAYLISTS -> iptvHits
                    filter == UniversalContentType.ALL && isSportsIntent ->
                        iptvHits + movieHits + nasaHits + seriesHits
                    else -> interleaveResults(
                        movieHits + nasaHits,
                        seriesHits,
                        iptvHits
                    )
                }

                val distinct = combined
                    .distinctBy { it.id }
                    .map { item ->
                        item.copy(
                            isFavorite = item.primaryStreamUrl != null && favoriteUrls.contains(item.primaryStreamUrl)
                        )
                    }

                Result.success(distinct)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resolveUniversalItemDetails(
        item: UniversalSearchItem,
        timeoutSeconds: Long = 7L
    ): UniversalSearchItem = withContext(Dispatchers.IO) {
        val extId = item.externalDetailId.orEmpty()
        when {
            extId.startsWith("archive:") -> {
                val archiveId = extId.removePrefix("archive:")
                val sources = runCatching { vodApiService.resolveArchiveOrgSources(archiveId) }
                    .getOrDefault(emptyList())
                val verifiedSources = verifyTopSources(sources, maxToVerify = 2, timeoutSeconds = timeoutSeconds)
                val best = verifiedSources.firstOrNull { it.verificationStatus == VerificationStatus.ACTIVE }
                    ?: verifiedSources.firstOrNull()
                item.copy(
                    primaryStreamUrl = best?.url,
                    format = best?.format ?: item.format,
                    quality = best?.quality ?: item.quality,
                    verificationStatus = best?.verificationStatus ?: VerificationStatus.INACTIVE,
                    latencyMs = best?.latencyMs,
                    verificationDetail = best?.verificationDetail
                        ?: if (verifiedSources.isEmpty()) "No se encontraron archivos MP4/HLS reproducibles" else "Verificado",
                    playableSources = verifiedSources,
                    isLoadingDetails = false
                )
            }
            extId.startsWith("nasa:") -> {
                val collectionUrl = extId.removePrefix("nasa:")
                val sources = runCatching { vodApiService.resolveNasaAssetSources(collectionUrl, item.pageUrl) }
                    .getOrDefault(emptyList())
                val verifiedSources = verifyTopSources(sources, maxToVerify = 2, timeoutSeconds = timeoutSeconds)
                val best = verifiedSources.firstOrNull { it.verificationStatus == VerificationStatus.ACTIVE }
                    ?: verifiedSources.firstOrNull()
                item.copy(
                    primaryStreamUrl = best?.url,
                    format = best?.format ?: item.format,
                    quality = best?.quality ?: item.quality,
                    verificationStatus = best?.verificationStatus ?: VerificationStatus.INACTIVE,
                    latencyMs = best?.latencyMs,
                    verificationDetail = best?.verificationDetail ?: "Sin archivo de video accesible",
                    playableSources = verifiedSources,
                    isLoadingDetails = false
                )
            }
            extId.startsWith("tvmaze:") -> {
                val showId = extId.removePrefix("tvmaze:")
                coroutineScope {
                    val seasonsDef = async {
                        runCatching { vodApiService.fetchTvMazeSeasonsAndEpisodes(showId) }
                            .getOrDefault(emptyList())
                    }
                    val archiveDef = async {
                        runCatching {
                            vodApiService.searchArchiveOrg(item.title, UniversalContentType.SERIES, limit = 3)
                        }.getOrDefault(emptyList())
                    }
                    val iptvDef = async {
                        apiService.searchPublicIptv(item.title, IptvCategory.SERIES, emptySet())
                            .getOrDefault(emptyList())
                            .filter { !it.isPlaylist }
                            .take(4)
                    }

                    val seasons = seasonsDef.await()
                    val archiveMatches = archiveDef.await()
                    val archiveSources = archiveMatches.take(2).map { match ->
                        async {
                            val id = match.externalDetailId?.removePrefix("archive:").orEmpty()
                            if (id.isBlank()) emptyList()
                            else runCatching { vodApiService.resolveArchiveOrgSources(id) }.getOrDefault(emptyList())
                        }
                    }.awaitAll().flatten()

                    val iptvSources = iptvDef.await().map { ch ->
                        PlayableSourceOption(
                            id = ch.id,
                            label = "${ch.name} (${ch.format.badge})",
                            url = ch.url,
                            format = ch.format,
                            sourceProvider = ch.sourceName,
                            pageUrl = item.pageUrl ?: ch.url,
                            quality = ch.quality,
                            userAgent = ch.userAgent,
                            referrer = ch.referrer,
                            isLiveStream = true,
                            isPlaylist = false
                        )
                    }

                    val combinedSources = (archiveSources + iptvSources).distinctBy { it.url }.take(8)
                    val verifiedSources = verifyTopSources(combinedSources, maxToVerify = 4, timeoutSeconds = timeoutSeconds)
                    val bestActive = verifiedSources.firstOrNull { it.verificationStatus == VerificationStatus.ACTIVE }

                    item.copy(
                        seasons = seasons,
                        playableSources = verifiedSources,
                        primaryStreamUrl = bestActive?.url ?: verifiedSources.firstOrNull()?.url,
                        format = bestActive?.format ?: verifiedSources.firstOrNull()?.format ?: item.format,
                        verificationStatus = when {
                            bestActive != null -> VerificationStatus.ACTIVE
                            verifiedSources.isNotEmpty() -> VerificationStatus.INACTIVE
                            else -> VerificationStatus.PENDING
                        },
                        latencyMs = bestActive?.latencyMs,
                        verificationDetail = when {
                            bestActive != null -> "${seasons.size} temporadas • Fuente pública activa (${bestActive.latencyMs}ms)"
                            seasons.isNotEmpty() -> "${seasons.size} temporadas encontradas • Busca fuente por episodio o canal"
                            else -> "Sin transmisión pública abierta disponible"
                        },
                        isLoadingDetails = false
                    )
                }
            }
            item.primaryStreamUrl != null -> {
                val report = verifyStream(item.primaryStreamUrl, timeoutSeconds = timeoutSeconds)
                val updatedSources = if (item.playableSources.isEmpty()) {
                    listOf(
                        PlayableSourceOption(
                            id = item.id,
                            label = "${item.title} (${item.format.badge})",
                            url = item.primaryStreamUrl,
                            format = item.format,
                            sourceProvider = item.sourceName,
                            quality = report.bestQuality ?: item.quality,
                            isLiveStream = item.contentType == UniversalContentType.LIVE_TV || item.contentType == UniversalContentType.SPORTS,
                            isPlaylist = item.format == IptvFormat.M3U,
                            verificationStatus = report.status,
                            latencyMs = report.latencyMs,
                            httpStatusCode = report.httpStatusCode,
                            verificationDetail = report.detail
                        )
                    )
                } else {
                    item.playableSources.mapIndexed { idx, src ->
                        if (idx == 0) src.copy(
                            verificationStatus = report.status,
                            latencyMs = report.latencyMs,
                            httpStatusCode = report.httpStatusCode,
                            quality = report.bestQuality ?: src.quality,
                            verificationDetail = report.detail
                        ) else src
                    }
                }
                item.copy(
                    verificationStatus = report.status,
                    latencyMs = report.latencyMs,
                    quality = report.bestQuality ?: item.quality,
                    verificationDetail = report.detail,
                    playableSources = updatedSources,
                    isLoadingDetails = false
                )
            }
            else -> item.copy(isLoadingDetails = false)
        }
    }

    suspend fun searchAuthorizedEpisodeSources(
        seriesTitle: String,
        episode: SeriesEpisode,
        timeoutSeconds: Long = 7L
    ): List<PlayableSourceOption> = withContext(Dispatchers.IO) {
        coroutineScope {
            val specificQuery = "$seriesTitle ${episode.title}"
            val archiveSpecificDef = async {
                runCatching { vodApiService.searchArchiveOrg(specificQuery, UniversalContentType.SERIES, limit = 3) }
                    .getOrDefault(emptyList())
            }
            val archiveBroadDef = async {
                runCatching { vodApiService.searchArchiveOrg(seriesTitle, UniversalContentType.SERIES, limit = 3) }
                    .getOrDefault(emptyList())
            }
            val iptvSeriesDef = async {
                apiService.searchPublicIptv(seriesTitle, IptvCategory.SERIES, emptySet())
                    .getOrDefault(emptyList())
                    .filter { !it.isPlaylist }
                    .take(3)
            }

            val archiveItems = (archiveSpecificDef.await() + archiveBroadDef.await()).distinctBy { it.id }.take(3)
            val resolvedArchiveSources = archiveItems.map { arch ->
                async {
                    val aid = arch.externalDetailId?.removePrefix("archive:").orEmpty()
                    if (aid.isBlank()) emptyList()
                    else runCatching { vodApiService.resolveArchiveOrgSources(aid) }.getOrDefault(emptyList())
                }
            }.awaitAll().flatten()

            val iptvSources = iptvSeriesDef.await().map { ch ->
                PlayableSourceOption(
                    id = ch.id,
                    label = "${ch.name} (Canal en vivo)",
                    url = ch.url,
                    format = ch.format,
                    sourceProvider = ch.sourceName,
                    pageUrl = episode.pageUrl ?: ch.url,
                    quality = ch.quality,
                    userAgent = ch.userAgent,
                    referrer = ch.referrer,
                    isLiveStream = true
                )
            }

            val combined = (resolvedArchiveSources + iptvSources)
                .map { src -> if (src.pageUrl == null) src.copy(pageUrl = episode.pageUrl) else src }
                .distinctBy { it.url }
                .take(6)
            verifyTopSources(combined, maxToVerify = 4, timeoutSeconds = timeoutSeconds)
        }
    }

    private suspend fun verifyTopSources(
        sources: List<PlayableSourceOption>,
        maxToVerify: Int,
        timeoutSeconds: Long
    ): List<PlayableSourceOption> = coroutineScope {
        val toVerify = sources.take(maxToVerify)
        val rest = sources.drop(maxToVerify)
        val verified = toVerify.map { src ->
            async {
                val report = verifyStream(
                    url = src.url,
                    userAgent = src.userAgent,
                    referrer = src.referrer,
                    timeoutSeconds = timeoutSeconds
                )
                src.copy(
                    verificationStatus = report.status,
                    latencyMs = report.latencyMs,
                    httpStatusCode = report.httpStatusCode,
                    quality = report.bestQuality ?: src.quality,
                    verificationDetail = report.detail
                )
            }
        }.awaitAll()
        verified + rest
    }

    private fun interleaveResults(
        movies: List<UniversalSearchItem>,
        series: List<UniversalSearchItem>,
        iptv: List<UniversalSearchItem>
    ): List<UniversalSearchItem> {
        val result = mutableListOf<UniversalSearchItem>()
        val maxLen = maxOf(movies.size, series.size, iptv.size)
        for (i in 0 until maxLen) {
            if (i < movies.size) result.add(movies[i])
            if (i < series.size) result.add(series[i])
            if (i < iptv.size) result.add(iptv[i])
        }
        return result
    }

    private fun IptvSearchResult.toUniversalItem(currentFilter: UniversalContentType): UniversalSearchItem {
        val lowerCats = categories.map { it.lowercase() }
        val resolvedType = when {
            isPlaylist -> UniversalContentType.PLAYLISTS
            lowerCats.any { it.contains("sport") || it.contains("deport") } -> UniversalContentType.SPORTS
            lowerCats.any { it.contains("movie") || it.contains("cine") || it.contains("pelicul") } -> UniversalContentType.MOVIES
            lowerCats.any { it.contains("series") || it.contains("drama") } -> UniversalContentType.SERIES
            currentFilter == UniversalContentType.SPORTS -> UniversalContentType.SPORTS
            else -> UniversalContentType.LIVE_TV
        }
        val catSummary = categories.joinToString(", ").ifBlank { "TV Pública" }
        val sourceOption = PlayableSourceOption(
            id = id,
            label = if (isPlaylist) "Lista ${format.badge}" else "Stream directo ${format.badge}",
            url = url,
            format = format,
            sourceProvider = sourceName,
            pageUrl = url,
            quality = quality,
            userAgent = userAgent,
            referrer = referrer,
            isLiveStream = !isPlaylist,
            isPlaylist = isPlaylist,
            verificationStatus = verificationStatus,
            latencyMs = latencyMs,
            httpStatusCode = httpStatusCode,
            verificationDetail = verificationDetail
        )
        return UniversalSearchItem(
            id = id,
            title = name,
            subtitle = "$countryName • ${format.badge}" + (quality?.let { " • $it" } ?: ""),
            description = "$sourceName • Categoría: $catSummary • País: $countryName",
            posterUrl = logoUrl,
            pageUrl = url,
            countryName = countryName,
            contentType = resolvedType,
            sourceName = sourceName,
            genres = categories.take(3),
            primaryStreamUrl = url,
            format = format,
            verificationStatus = verificationStatus,
            latencyMs = latencyMs,
            quality = quality,
            verificationDetail = verificationDetail,
            playableSources = listOf(sourceOption),
            isFavorite = isFavorite
        )
    }

    suspend fun verifyStream(
        url: String,
        userAgent: String? = null,
        referrer: String? = null,
        timeoutSeconds: Long = 7L
    ): VerificationReport {
        return streamVerifier.verifyUrl(
            url = url,
            userAgent = userAgent,
            referrer = referrer,
            timeoutSeconds = timeoutSeconds
        )
    }

    suspend fun fetchPlaylistChannels(
        playlistUrl: String,
        defaultCountry: String = "",
        forceRefresh: Boolean = false
    ): Result<List<ParsedM3uChannel>> {
        return runCatching {
            apiService.fetchAndParseM3u(playlistUrl, defaultCountry, forceRefresh)
        }
    }

    suspend fun importPlaylistFromUrl(
        name: String,
        url: String,
        countryName: String = "Personalizada"
    ): Result<ImportedPlaylistEntity> = withContext(Dispatchers.IO) {
        try {
            val cleanUrl = url.trim()
            if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
                !cleanUrl.startsWith("https://", ignoreCase = true)
            ) {
                return@withContext Result.failure(IllegalArgumentException("La URL debe iniciar con http:// o https://"))
            }

            val request = Request.Builder()
                .url(cleanUrl)
                .header("User-Agent", "VexoraTV/1.0 (Android)")
                .build()

            val raw = httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("El servidor respondió HTTP ${response.code}")
                }
                response.body?.string() ?: throw IOException("La lista está vacía")
            }

            val channels = M3uParser.parseM3uPlaylist(raw, defaultCountry = countryName)
            if (channels.isEmpty()) {
                return@withContext Result.failure(IOException("No se encontraron canales válidos (#EXTINF) en la lista"))
            }

            val entity = ImportedPlaylistEntity(
                id = M3uParser.stableId("imported:$cleanUrl"),
                name = name.ifBlank { "Lista M3U Importada" },
                sourceUrl = cleanUrl,
                countryName = countryName,
                channelCount = channels.size,
                rawContent = raw
            )
            dao.insertPlaylist(entity)
            Result.success(entity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importPlaylistFromRawText(
        name: String,
        sourceLabel: String,
        rawContent: String
    ): Result<ImportedPlaylistEntity> = withContext(Dispatchers.IO) {
        val channels = M3uParser.parseM3uPlaylist(rawContent)
        if (channels.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("El archivo no contiene canales M3U válidos"))
        }
        val entity = ImportedPlaylistEntity(
            id = M3uParser.stableId("local:${name}:${rawContent.hashCode()}"),
            name = name.ifBlank { "Lista Local M3U" },
            sourceUrl = sourceLabel,
            countryName = "Local",
            channelCount = channels.size,
            rawContent = rawContent
        )
        dao.insertPlaylist(entity)
        Result.success(entity)
    }

    suspend fun deletePlaylist(id: String) {
        dao.deletePlaylistById(id)
    }

    suspend fun toggleFavorite(item: IptvSearchResult) {
        if (item.isFavorite) {
            dao.deleteFavoriteByUrl(item.url)
        } else {
            dao.insertFavorite(
                FavoriteChannelEntity(
                    url = item.url,
                    name = item.name,
                    formatBadge = item.format.badge,
                    countryName = item.countryName,
                    categoryLabel = item.categories.firstOrNull() ?: "General",
                    quality = item.quality,
                    logoUrl = item.logoUrl,
                    userAgent = item.userAgent,
                    referrer = item.referrer,
                    isPlaylist = item.isPlaylist
                )
            )
        }
    }

    suspend fun toggleFavoriteUniversal(item: UniversalSearchItem) {
        val streamUrl = item.primaryStreamUrl ?: return
        if (item.isFavorite) {
            dao.deleteFavoriteByUrl(streamUrl)
        } else {
            dao.insertFavorite(
                FavoriteChannelEntity(
                    url = streamUrl,
                    name = item.title,
                    formatBadge = item.format.badge,
                    countryName = item.countryName,
                    categoryLabel = item.contentType.label,
                    quality = item.quality,
                    logoUrl = item.posterUrl,
                    userAgent = item.playableSources.firstOrNull()?.userAgent,
                    referrer = item.playableSources.firstOrNull()?.referrer,
                    isPlaylist = item.format == IptvFormat.M3U
                )
            )
        }
    }

    suspend fun removeFavorite(url: String) {
        dao.deleteFavoriteByUrl(url)
    }

    suspend fun toggleFavoriteChannel(channel: ParsedM3uChannel, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.deleteFavoriteByUrl(channel.streamUrl)
        } else {
            dao.insertFavorite(
                FavoriteChannelEntity(
                    url = channel.streamUrl,
                    name = channel.name,
                    formatBadge = channel.format.badge,
                    countryName = channel.country.ifBlank { "Internacional" },
                    categoryLabel = channel.groupTitle,
                    quality = channel.quality,
                    logoUrl = channel.logoUrl,
                    userAgent = channel.userAgent,
                    referrer = channel.referrer,
                    isPlaylist = false
                )
            )
        }
    }

    suspend fun recordWatchHistory(
        title: String,
        url: String,
        subtitle: String,
        logoUrl: String?,
        userAgent: String?,
        referrer: String?,
        quality: String?
    ) {
        dao.insertWatchHistory(
            WatchHistoryEntity(
                url = url,
                title = title,
                subtitle = subtitle,
                logoUrl = logoUrl,
                userAgent = userAgent,
                referrer = referrer,
                quality = quality
            )
        )
    }

    suspend fun clearWatchHistory() = dao.clearWatchHistory()

    suspend fun saveSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.length >= 2) {
            dao.insertSearchHistory(SearchHistoryEntity(query = clean))
        }
    }

    suspend fun clearSearchHistory() = dao.clearSearchHistory()

    suspend fun setHideInactiveLinks(hide: Boolean) = settingsPreferences.setHideInactiveLinks(hide)
    suspend fun setAutoVerifyResults(autoVerify: Boolean) = settingsPreferences.setAutoVerifyResults(autoVerify)
    suspend fun setVerificationTimeoutSeconds(seconds: Long) = settingsPreferences.setVerificationTimeoutSeconds(seconds)

    fun favoriteToSearchResult(fav: FavoriteChannelEntity): IptvSearchResult {
        return IptvSearchResult(
            id = M3uParser.stableId("fav:${fav.url}"),
            name = fav.name,
            url = fav.url,
            format = IptvFormat.fromUrl(fav.url),
            countryCode = "",
            countryName = fav.countryName,
            categories = listOf(fav.categoryLabel),
            sourceName = "Favoritos VEXORA TV",
            logoUrl = fav.logoUrl,
            userAgent = fav.userAgent,
            referrer = fav.referrer,
            isPlaylist = fav.isPlaylist,
            quality = fav.quality,
            isFavorite = true
        )
    }
}
