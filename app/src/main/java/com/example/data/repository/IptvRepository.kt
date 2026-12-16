package com.example.data.repository

import com.example.data.local.FavoriteChannelEntity
import com.example.data.local.ImportedPlaylistEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.SettingsPreferences
import com.example.data.local.VexoraDao
import com.example.data.local.VexoraSettings
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.IptvCategory
import com.example.data.model.IptvFormat
import com.example.data.model.IptvSearchResult
import com.example.data.model.ParsedM3uChannel
import com.example.data.model.VerificationReport
import com.example.data.network.IptvPublicApiService
import com.example.data.network.StreamVerifier
import com.example.data.parser.M3uParser
import kotlinx.coroutines.Dispatchers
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
    private val streamVerifier = StreamVerifier(httpClient)

    val importedPlaylists: Flow<List<ImportedPlaylistEntity>> = dao.observeImportedPlaylists()
    val favorites: Flow<List<FavoriteChannelEntity>> = dao.observeFavorites()
    val watchHistory: Flow<List<WatchHistoryEntity>> = dao.observeWatchHistory()
    val searchHistory: Flow<List<SearchHistoryEntity>> = dao.observeSearchHistory()
    val settings: Flow<VexoraSettings> = settingsPreferences.settingsFlow

    suspend fun searchPublicIptv(
        query: String,
        category: IptvCategory,
        favoriteUrls: Set<String>,
        forceRefresh: Boolean = false
    ): Result<List<IptvSearchResult>> {
        return apiService.searchPublicIptv(
            query = query,
            category = category,
            favoriteUrls = favoriteUrls,
            forceRefreshIndex = forceRefresh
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
