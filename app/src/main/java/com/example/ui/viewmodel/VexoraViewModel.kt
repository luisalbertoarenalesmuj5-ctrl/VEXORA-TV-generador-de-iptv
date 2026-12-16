package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FavoriteChannelEntity
import com.example.data.local.ImportedPlaylistEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.SettingsPreferences
import com.example.data.local.VexoraDatabase
import com.example.data.local.VexoraSettings
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.IptvCategory
import com.example.data.model.IptvFormat
import com.example.data.model.IptvSearchResult
import com.example.data.model.ParsedM3uChannel
import com.example.data.model.VerificationStatus
import com.example.data.parser.M3uParser
import com.example.data.repository.IptvRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

enum class VexoraSection(val title: String) {
    HOME("Inicio"),
    LIVE_TV("TV en Vivo"),
    MOVIES("Películas"),
    SERIES("Series"),
    FAVORITES("Mis Favoritos"),
    GENERATOR("Generador IPTV"),
    SETTINGS("Configuración")
}

enum class IptvSortOption(val label: String) {
    RELEVANCE("Relevancia"),
    ACTIVE_FIRST("Activas primero"),
    LOWEST_LATENCY("Menor latencia"),
    BEST_QUALITY("Mayor calidad")
}

enum class IptvFormatFilter(val label: String) {
    ALL("M3U + M3U8"),
    M3U8_ONLY("Solo M3U8"),
    M3U_ONLY("Solo M3U")
}

data class ActivePlaybackItem(
    val title: String,
    val url: String,
    val subtitle: String,
    val userAgent: String? = null,
    val referrer: String? = null,
    val quality: String? = null,
    val logoUrl: String? = null
)

data class PlaylistPreviewState(
    val sourceTitle: String,
    val sourceUrl: String,
    val isLoading: Boolean = false,
    val error: String? = null,
    val channels: List<ParsedM3uChannel> = emptyList()
)

data class VexoraUiState(
    val currentSection: VexoraSection = VexoraSection.GENERATOR,
    val searchQuery: String = "",
    val selectedCategory: IptvCategory = IptvCategory.TODAS,
    val sortOption: IptvSortOption = IptvSortOption.ACTIVE_FIRST,
    val formatFilter: IptvFormatFilter = IptvFormatFilter.ALL,
    val isSearching: Boolean = false,
    val isVerifyingBatch: Boolean = false,
    val verifiedCount: Int = 0,
    val totalToVerify: Int = 0,
    val searchError: String? = null,
    val hasSearchedOnce: Boolean = false,
    val results: List<IptvSearchResult> = emptyList(),
    val selectedInfoResult: IptvSearchResult? = null,
    val playlistPreview: PlaylistPreviewState? = null,
    val activePlayback: ActivePlaybackItem? = null,
    val playbackQueue: List<ActivePlaybackItem> = emptyList(),
    val currentPlaybackIndex: Int = 0,
    val liveTvChannels: List<ParsedM3uChannel> = emptyList(),
    val liveTvLoading: Boolean = false,
    val liveTvVerifying: Boolean = false,
    val liveTvTitle: String = "Canales Públicos en Vivo",
    val liveTvFilter: String = "",
    val selectedLiveGroup: String = "Todos",
    val liveTvOnlyActive: Boolean = false,
    val isImportingM3u: Boolean = false,
    val generatedM3uPreview: String? = null,
    val statusBannerMessage: String? = null
)

class VexoraViewModel(application: Application) : AndroidViewModel(application) {

    private val database = VexoraDatabase.getInstance(application)
    private val settingsPreferences = SettingsPreferences(application)
    val repository = IptvRepository(database.vexoraDao(), settingsPreferences)

    private val _uiState = MutableStateFlow(VexoraUiState())
    val uiState: StateFlow<VexoraUiState> = _uiState.asStateFlow()

    val importedPlaylists: StateFlow<List<ImportedPlaylistEntity>> = repository.importedPlaylists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<FavoriteChannelEntity>> = repository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchHistory: StateFlow<List<WatchHistoryEntity>> = repository.watchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchHistory: StateFlow<List<SearchHistoryEntity>> = repository.searchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<VexoraSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VexoraSettings())

    val favoriteUrls: StateFlow<Set<String>> = favorites
        .combine(_uiState) { favs, _ -> favs.map { it.url }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private var searchJob: Job? = null
    private var batchVerifyJob: Job? = null
    private var liveVerifyJob: Job? = null

    init {
        viewModelScope.launch {
            favorites.collect { favList ->
                val urls = favList.map { it.url }.toSet()
                _uiState.update { state ->
                    state.copy(
                        results = state.results.map { it.copy(isFavorite = urls.contains(it.url)) },
                        selectedInfoResult = state.selectedInfoResult?.let {
                            it.copy(isFavorite = urls.contains(it.url))
                        }
                    )
                }
            }
        }
        performSearch(forceRefresh = false)
    }

    fun selectSection(section: VexoraSection) {
        _uiState.update { it.copy(currentSection = section) }
        when (section) {
            VexoraSection.LIVE_TV -> {
                if (_uiState.value.liveTvChannels.isEmpty()) {
                    loadLiveChannelsFromEndpoint(
                        title = "TV en Vivo • Español / Latam",
                        url = "https://iptv-org.github.io/iptv/languages/spa.m3u"
                    )
                }
            }
            VexoraSection.MOVIES -> {
                loadLiveChannelsFromEndpoint(
                    title = "Películas y Cine en Vivo",
                    url = "https://iptv-org.github.io/iptv/categories/movies.m3u"
                )
            }
            VexoraSection.SERIES -> {
                loadLiveChannelsFromEndpoint(
                    title = "Series y Entretenimiento",
                    url = "https://iptv-org.github.io/iptv/categories/series.m3u"
                )
            }
            else -> Unit
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: IptvCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
        performSearch(forceRefresh = false)
    }

    fun selectSortOption(option: IptvSortOption) {
        _uiState.update { it.copy(sortOption = option) }
    }

    fun selectFormatFilter(filter: IptvFormatFilter) {
        _uiState.update { it.copy(formatFilter = filter) }
    }

    fun performSearch(forceRefresh: Boolean = false) {
        searchJob?.cancel()
        batchVerifyJob?.cancel()

        val query = _uiState.value.searchQuery
        val category = _uiState.value.selectedCategory
        val favs = favorites.value.map { it.url }.toSet()

        searchJob = viewModelScope.launch {
            if (query.isNotBlank()) {
                repository.saveSearchQuery(query)
            }
            _uiState.update {
                it.copy(
                    isSearching = true,
                    searchError = null,
                    hasSearchedOnce = true,
                    isVerifyingBatch = false,
                    verifiedCount = 0,
                    totalToVerify = 0
                )
            }

            val result = repository.searchPublicIptv(
                query = query,
                category = category,
                favoriteUrls = favs,
                forceRefresh = forceRefresh
            )

            result.fold(
                onSuccess = { items ->
                    _uiState.update {
                        it.copy(
                            isSearching = false,
                            results = items,
                            searchError = null
                        )
                    }
                    if (items.isNotEmpty() && settings.value.autoVerifyResults) {
                        verifyAllResults(items)
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSearching = false,
                            results = emptyList(),
                            searchError = error.message ?: "Error al consultar las fuentes públicas IPTV."
                        )
                    }
                }
            )
        }
    }

    fun verifyAllResults(targetItems: List<IptvSearchResult> = _uiState.value.results) {
        batchVerifyJob?.cancel()
        if (targetItems.isEmpty()) return

        batchVerifyJob = viewModelScope.launch {
            val timeout = settings.value.verificationTimeoutSeconds
            val semaphore = Semaphore(6)
            _uiState.update { state ->
                state.copy(
                    isVerifyingBatch = true,
                    verifiedCount = 0,
                    totalToVerify = targetItems.size,
                    results = state.results.map { item ->
                        if (targetItems.any { it.id == item.id }) {
                            item.copy(
                                verificationStatus = VerificationStatus.VERIFYING,
                                verificationDetail = "Comprobando respuesta HTTP y flujo..."
                            )
                        } else item
                    }
                )
            }

            targetItems.map { item ->
                async {
                    semaphore.withPermit {
                        val report = repository.verifyStream(
                            url = item.url,
                            userAgent = item.userAgent,
                            referrer = item.referrer,
                            timeoutSeconds = timeout
                        )
                        _uiState.update { state ->
                            val updatedList = state.results.map { current ->
                                if (current.id == item.id) {
                                    current.copy(
                                        verificationStatus = report.status,
                                        httpStatusCode = report.httpStatusCode,
                                        latencyMs = report.latencyMs,
                                        contentType = report.contentType,
                                        detectedResolutions = report.detectedResolutions,
                                        quality = report.bestQuality ?: current.quality,
                                        channelCount = report.channelCount ?: current.channelCount,
                                        verificationDetail = report.detail,
                                        lastCheckedAt = report.checkedAt
                                    )
                                } else current
                            }
                            val updatedInfo = state.selectedInfoResult?.let { info ->
                                if (info.id == item.id) {
                                    updatedList.firstOrNull { it.id == info.id } ?: info
                                } else info
                            }
                            state.copy(
                                results = updatedList,
                                selectedInfoResult = updatedInfo,
                                verifiedCount = (state.verifiedCount + 1).coerceAtMost(state.totalToVerify)
                            )
                        }
                    }
                }
            }.awaitAll()

            _uiState.update { it.copy(isVerifyingBatch = false) }
        }
    }

    fun refreshSingleResult(item: IptvSearchResult) {
        viewModelScope.launch {
            val timeout = settings.value.verificationTimeoutSeconds
            _uiState.update { state ->
                state.copy(
                    results = state.results.map {
                        if (it.id == item.id) {
                            it.copy(
                                verificationStatus = VerificationStatus.VERIFYING,
                                verificationDetail = "Actualizando verificación en vivo..."
                            )
                        } else it
                    }
                )
            }

            val report = repository.verifyStream(
                url = item.url,
                userAgent = item.userAgent,
                referrer = item.referrer,
                timeoutSeconds = timeout
            )

            _uiState.update { state ->
                val updated = state.results.map { current ->
                    if (current.id == item.id) {
                        current.copy(
                            verificationStatus = report.status,
                            httpStatusCode = report.httpStatusCode,
                            latencyMs = report.latencyMs,
                            contentType = report.contentType,
                            detectedResolutions = report.detectedResolutions,
                            quality = report.bestQuality ?: current.quality,
                            channelCount = report.channelCount ?: current.channelCount,
                            verificationDetail = report.detail,
                            lastCheckedAt = report.checkedAt
                        )
                    } else current
                }
                val updatedInfo = state.selectedInfoResult?.let { info ->
                    if (info.id == item.id) updated.firstOrNull { it.id == item.id } ?: info else info
                }
                state.copy(results = updated, selectedInfoResult = updatedInfo)
            }
        }
    }

    fun testIptvResult(item: IptvSearchResult) {
        if (item.isPlaylist || item.format == IptvFormat.M3U) {
            openPlaylistPreview(item.name, item.url, item.countryName)
        } else {
            val streamQueue = _uiState.value.results
                .filter { !it.isPlaylist && it.format != IptvFormat.M3U }
                .map { it.toPlaybackItem() }
            val target = item.toPlaybackItem()
            val idx = streamQueue.indexOfFirst { it.url == target.url }.takeIf { it >= 0 } ?: 0
            val queue = if (streamQueue.isNotEmpty()) streamQueue else listOf(target)
            recordPlayback(target)
            _uiState.update {
                it.copy(
                    activePlayback = target,
                    playbackQueue = queue,
                    currentPlaybackIndex = idx
                )
            }
        }
    }

    fun playParsedChannel(
        channel: ParsedM3uChannel,
        sourceList: List<ParsedM3uChannel> = _uiState.value.liveTvChannels
    ) {
        val queue = sourceList.map { it.toPlaybackItem() }
        val target = channel.toPlaybackItem()
        val idx = queue.indexOfFirst { it.url == target.url }.takeIf { it >= 0 } ?: 0
        recordPlayback(target)
        _uiState.update {
            it.copy(
                activePlayback = target,
                playbackQueue = if (queue.isNotEmpty()) queue else listOf(target),
                currentPlaybackIndex = idx
            )
        }
    }

    fun playWatchHistoryEntry(entry: WatchHistoryEntity) {
        val target = ActivePlaybackItem(
            title = entry.title,
            url = entry.url,
            subtitle = entry.subtitle,
            userAgent = entry.userAgent,
            referrer = entry.referrer,
            quality = entry.quality,
            logoUrl = entry.logoUrl
        )
        recordPlayback(target)
        _uiState.update {
            it.copy(
                activePlayback = target,
                playbackQueue = listOf(target),
                currentPlaybackIndex = 0
            )
        }
    }

    fun playQueueItemAt(index: Int) {
        val queue = _uiState.value.playbackQueue
        if (index in queue.indices) {
            recordPlayback(queue[index])
            _uiState.update {
                it.copy(
                    activePlayback = queue[index],
                    currentPlaybackIndex = index
                )
            }
        }
    }

    private fun recordPlayback(item: ActivePlaybackItem) {
        viewModelScope.launch {
            repository.recordWatchHistory(
                title = item.title,
                url = item.url,
                subtitle = item.subtitle,
                logoUrl = item.logoUrl,
                userAgent = item.userAgent,
                referrer = item.referrer,
                quality = item.quality
            )
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch { repository.clearWatchHistory() }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repository.clearSearchHistory() }
    }

    fun playNextInQueue() {
        val state = _uiState.value
        if (state.playbackQueue.size > 1) {
            val nextIdx = (state.currentPlaybackIndex + 1) % state.playbackQueue.size
            playQueueItemAt(nextIdx)
        }
    }

    fun playPreviousInQueue() {
        val state = _uiState.value
        if (state.playbackQueue.size > 1) {
            val prevIdx = if (state.currentPlaybackIndex - 1 < 0) {
                state.playbackQueue.lastIndex
            } else {
                state.currentPlaybackIndex - 1
            }
            playQueueItemAt(prevIdx)
        }
    }

    fun closePlayer() {
        _uiState.update { it.copy(activePlayback = null) }
    }

    fun openInfoModal(item: IptvSearchResult) {
        _uiState.update { it.copy(selectedInfoResult = item) }
    }

    fun closeInfoModal() {
        _uiState.update { it.copy(selectedInfoResult = null) }
    }

    fun openPlaylistPreview(title: String, url: String, countryName: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    playlistPreview = PlaylistPreviewState(
                        sourceTitle = title,
                        sourceUrl = url,
                        isLoading = true
                    )
                )
            }
            val parsed = repository.fetchPlaylistChannels(url, defaultCountry = countryName)
            parsed.fold(
                onSuccess = { channels ->
                    _uiState.update {
                        it.copy(
                            playlistPreview = PlaylistPreviewState(
                                sourceTitle = title,
                                sourceUrl = url,
                                isLoading = false,
                                error = if (channels.isEmpty()) "No se detectaron canales en la lista" else null,
                                channels = channels
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            playlistPreview = PlaylistPreviewState(
                                sourceTitle = title,
                                sourceUrl = url,
                                isLoading = false,
                                error = err.message ?: "No se pudo leer la lista M3U"
                            )
                        )
                    }
                }
            )
        }
    }

    fun closePlaylistPreview() {
        _uiState.update { it.copy(playlistPreview = null) }
    }

    fun openGeneratedM3uModal() {
        val activeStreams = _uiState.value.results.filter {
            !it.isPlaylist && it.verificationStatus == VerificationStatus.ACTIVE
        }
        if (activeStreams.isEmpty()) {
            _uiState.update {
                it.copy(statusBannerMessage = "Primero verifica enlaces directos activos (.m3u8) para generar la lista M3U")
            }
            return
        }
        val m3uContent = M3uParser.buildM3uPlaylist(activeStreams)
        _uiState.update { it.copy(generatedM3uPreview = m3uContent) }
    }

    fun closeGeneratedM3uModal() {
        _uiState.update { it.copy(generatedM3uPreview = null) }
    }

    fun saveGeneratedM3uToLibrary(playlistName: String, rawM3u: String) {
        importM3uFromRawText(
            name = playlistName.ifBlank { "VEXORA Verificada" },
            sourceLabel = "Generador IPTV (${_uiState.value.selectedCategory.label})",
            rawText = rawM3u
        )
        closeGeneratedM3uModal()
    }

    fun loadLiveChannelsFromEndpoint(title: String, url: String) {
        liveVerifyJob?.cancel()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    liveTvLoading = true,
                    liveTvVerifying = false,
                    liveTvTitle = title,
                    selectedLiveGroup = "Todos"
                )
            }
            val result = repository.fetchPlaylistChannels(url)
            result.fold(
                onSuccess = { channels ->
                    _uiState.update {
                        it.copy(
                            liveTvLoading = false,
                            liveTvChannels = channels
                        )
                    }
                },
                onFailure = {
                    _uiState.update { it.copy(liveTvLoading = false) }
                }
            )
        }
    }

    fun verifyVisibleLiveChannels(channelsToVerify: List<ParsedM3uChannel>) {
        liveVerifyJob?.cancel()
        val subset = channelsToVerify.take(20)
        if (subset.isEmpty()) return

        liveVerifyJob = viewModelScope.launch {
            val timeout = settings.value.verificationTimeoutSeconds
            val semaphore = Semaphore(6)
            _uiState.update { state ->
                state.copy(
                    liveTvVerifying = true,
                    liveTvChannels = state.liveTvChannels.map { ch ->
                        if (subset.any { it.id == ch.id }) {
                            ch.copy(verificationStatus = VerificationStatus.VERIFYING)
                        } else ch
                    }
                )
            }

            subset.map { ch ->
                async {
                    semaphore.withPermit {
                        val report = repository.verifyStream(
                            url = ch.streamUrl,
                            userAgent = ch.userAgent,
                            referrer = ch.referrer,
                            timeoutSeconds = timeout
                        )
                        _uiState.update { state ->
                            state.copy(
                                liveTvChannels = state.liveTvChannels.map { current ->
                                    if (current.id == ch.id) {
                                        current.copy(
                                            verificationStatus = report.status,
                                            quality = report.bestQuality ?: current.quality,
                                            latencyMs = report.latencyMs
                                        )
                                    } else current
                                }
                            )
                        }
                    }
                }
            }.awaitAll()

            _uiState.update { it.copy(liveTvVerifying = false) }
        }
    }

    fun openImportedPlaylistInLiveTv(playlist: ImportedPlaylistEntity) {
        liveVerifyJob?.cancel()
        val channels = M3uParser.parseM3uPlaylist(playlist.rawContent, defaultCountry = playlist.countryName)
        _uiState.update {
            it.copy(
                currentSection = VexoraSection.LIVE_TV,
                liveTvTitle = playlist.name,
                liveTvChannels = channels,
                liveTvLoading = false,
                selectedLiveGroup = "Todos",
                playlistPreview = null
            )
        }
    }

    fun refreshImportedPlaylist(playlist: ImportedPlaylistEntity) {
        if (!playlist.sourceUrl.startsWith("http", ignoreCase = true)) {
            _uiState.update { it.copy(statusBannerMessage = "Las listas locales se actualizan re-importando el archivo") }
            return
        }
        importM3uFromUrl(playlist.name, playlist.sourceUrl, playlist.countryName)
    }

    fun updateLiveTvFilter(filter: String) {
        _uiState.update { it.copy(liveTvFilter = filter) }
    }

    fun selectLiveGroup(group: String) {
        _uiState.update { it.copy(selectedLiveGroup = group) }
    }

    fun toggleLiveOnlyActive(onlyActive: Boolean) {
        _uiState.update { it.copy(liveTvOnlyActive = onlyActive) }
    }

    fun importM3uFromUrl(name: String, url: String, country: String = "Personalizada") {
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingM3u = true, statusBannerMessage = null) }
            val res = repository.importPlaylistFromUrl(name, url, country)
            res.fold(
                onSuccess = { entity ->
                    _uiState.update {
                        it.copy(
                            isImportingM3u = false,
                            statusBannerMessage = "Lista '${entity.name}' importada (${entity.channelCount} canales)"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isImportingM3u = false,
                            statusBannerMessage = "Error al importar: ${err.message}"
                        )
                    }
                }
            )
        }
    }

    fun importM3uFromRawText(name: String, sourceLabel: String, rawText: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingM3u = true, statusBannerMessage = null) }
            val res = repository.importPlaylistFromRawText(name, sourceLabel, rawText)
            res.fold(
                onSuccess = { entity ->
                    _uiState.update {
                        it.copy(
                            isImportingM3u = false,
                            statusBannerMessage = "Lista '${entity.name}' guardada (${entity.channelCount} canales)"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isImportingM3u = false,
                            statusBannerMessage = "Error al guardar lista: ${err.message}"
                        )
                    }
                }
            )
        }
    }

    fun deleteImportedPlaylist(id: String) {
        viewModelScope.launch { repository.deletePlaylist(id) }
    }

    fun toggleFavorite(item: IptvSearchResult) {
        viewModelScope.launch { repository.toggleFavorite(item) }
    }

    fun toggleFavoriteChannel(channel: ParsedM3uChannel) {
        viewModelScope.launch {
            val isFav = favorites.value.any { it.url == channel.streamUrl }
            repository.toggleFavoriteChannel(channel, isFav)
        }
    }

    fun removeFavorite(url: String) {
        viewModelScope.launch { repository.removeFavorite(url) }
    }

    fun setHideInactiveLinks(hide: Boolean) {
        viewModelScope.launch { repository.setHideInactiveLinks(hide) }
    }

    fun setAutoVerifyResults(auto: Boolean) {
        viewModelScope.launch { repository.setAutoVerifyResults(auto) }
    }

    fun setVerificationTimeoutSeconds(seconds: Long) {
        viewModelScope.launch { repository.setVerificationTimeoutSeconds(seconds) }
    }

    fun clearBannerMessage() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    private fun IptvSearchResult.toPlaybackItem() = ActivePlaybackItem(
        title = name,
        url = url,
        subtitle = "$countryName • ${format.badge}" + (quality?.let { q -> " • $q" } ?: ""),
        userAgent = userAgent,
        referrer = referrer,
        quality = quality,
        logoUrl = logoUrl
    )

    private fun ParsedM3uChannel.toPlaybackItem() = ActivePlaybackItem(
        title = name,
        url = streamUrl,
        subtitle = "$groupTitle • ${format.badge}" + (quality?.let { q -> " • $q" } ?: ""),
        userAgent = userAgent,
        referrer = referrer,
        quality = quality,
        logoUrl = logoUrl
    )
}
