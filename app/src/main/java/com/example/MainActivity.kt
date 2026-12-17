package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.VerificationStatus
import com.example.ui.components.GeneratedM3uModal
import com.example.ui.components.ImportM3uDialog
import com.example.ui.components.IptvInfoDialog
import com.example.ui.components.PlaylistPreviewDialog
import com.example.ui.components.VexoraBrandLogo
import com.example.ui.components.VexoraSidebar
import com.example.ui.components.VodDetailDialog
import com.example.ui.components.WorldCountryPickerDialog
import com.example.ui.components.sectionIcon
import com.example.ui.player.Media3PlayerOverlay
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.GeneratorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveChannelBrowserScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartSearchScreen
import com.example.ui.theme.VexoraDeepSpace
import com.example.ui.theme.VexoraNeonViolet
import com.example.ui.theme.VexoraSidebarBg
import com.example.ui.theme.VexoraTextPrimary
import com.example.ui.theme.VexoraTextSecondary
import com.example.ui.theme.VexoraTvTheme
import com.example.ui.theme.VexoraVoidBlack
import com.example.ui.viewmodel.VexoraSection
import com.example.ui.viewmodel.VexoraViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(VexoraVoidBlack.toArgb())
        )
        setContent {
            VexoraTvTheme {
                VexoraApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VexoraApp(
    viewModel: VexoraViewModel = viewModel()
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val importedPlaylists by viewModel.importedPlaylists.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val favoriteUrls by viewModel.favoriteUrls.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var showImportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBannerMessage()
        }
    }

    fun copyToClipboard(text: String, confirmation: String = "URL copiada al portapapeles") {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("VEXORA TV", text))
        scope.launch {
            snackbarHostState.showSnackbar(confirmation)
        }
    }

    fun openExternalPage(url: String) {
        val clean = url.trim()
        if (!clean.startsWith("http://", ignoreCase = true) && !clean.startsWith("https://", ignoreCase = true)) {
            return
        }
        runCatching { uriHandler.openUri(clean) }.onFailure {
            scope.launch {
                snackbarHostState.showSnackbar("No se pudo abrir la página en el navegador")
            }
        }
    }

    fun shareText(content: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Lista IPTV VEXORA TV (.m3u)")
            putExtra(Intent.EXTRA_TEXT, content)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir lista M3U verificada"))
    }

    BackHandler(enabled = uiState.currentSection != VexoraSection.SMART_SEARCH && uiState.activePlayback == null) {
        viewModel.selectSection(VexoraSection.SMART_SEARCH)
    }

    val backgroundBrush = Brush.radialGradient(
        colors = listOf(VexoraDeepSpace, VexoraVoidBlack)
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        val isWideScreen = maxWidth >= 600.dp

        if (isWideScreen) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    VexoraSidebar(
                        currentSection = uiState.currentSection,
                        onSelectSection = viewModel::selectSection,
                        favoritesCount = favorites.size,
                        playlistsCount = importedPlaylists.size
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        VexoraSectionContent(
                            uiState = uiState,
                            importedPlaylists = importedPlaylists,
                            favorites = favorites,
                            watchHistory = watchHistory,
                            searchHistory = searchHistory,
                            favoriteUrls = favoriteUrls,
                            settings = settings,
                            viewModel = viewModel,
                            onCopyText = { text, msg -> copyToClipboard(text, msg) },
                            onOpenPageUrl = ::openExternalPage,
                            onOpenImportDialog = { showImportDialog = true }
                        )
                    }
                }
            }
        } else {
            val drawerState = rememberDrawerState(DrawerValue.Closed)
            val bottomNavSections = remember {
                listOf(
                    VexoraSection.SMART_SEARCH,
                    VexoraSection.HOME,
                    VexoraSection.LIVE_TV,
                    VexoraSection.GENERATOR,
                    VexoraSection.FAVORITES
                )
            }

            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(drawerContainerColor = VexoraSidebarBg) {
                        VexoraSidebar(
                            currentSection = uiState.currentSection,
                            onSelectSection = { section ->
                                viewModel.selectSection(section)
                                scope.launch { drawerState.close() }
                            },
                            favoritesCount = favorites.size,
                            playlistsCount = importedPlaylists.size
                        )
                    }
                }
            ) {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = { VexoraBrandLogo(compact = true) },
                            navigationIcon = {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("btn_open_drawer")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Menu,
                                        contentDescription = "Abrir menú de VEXORA TV",
                                        tint = VexoraTextPrimary
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { viewModel.selectSection(VexoraSection.SETTINGS) },
                                    modifier = Modifier.testTag("btn_topbar_settings")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Settings,
                                        contentDescription = "Abrir configuración",
                                        tint = if (uiState.currentSection == VexoraSection.SETTINGS) VexoraNeonViolet else VexoraTextPrimary
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = VexoraSidebarBg.copy(alpha = 0.94f)
                            )
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = VexoraSidebarBg,
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            bottomNavSections.forEach { section ->
                                val selected = uiState.currentSection == section
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectSection(section) },
                                    icon = {
                                        Icon(
                                            imageVector = sectionIcon(section, selected),
                                            contentDescription = section.title
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = when (section) {
                                                VexoraSection.SMART_SEARCH -> "Buscar"
                                                VexoraSection.GENERATOR -> "IPTV"
                                                VexoraSection.FAVORITES -> "Favoritos"
                                                VexoraSection.SETTINGS -> "Ajustes"
                                                else -> section.title
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color.White,
                                        selectedTextColor = VexoraNeonViolet,
                                        indicatorColor = VexoraNeonViolet.copy(alpha = 0.3f),
                                        unselectedIconColor = VexoraTextSecondary,
                                        unselectedTextColor = VexoraTextSecondary
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        VexoraSectionContent(
                            uiState = uiState,
                            importedPlaylists = importedPlaylists,
                            favorites = favorites,
                            watchHistory = watchHistory,
                            searchHistory = searchHistory,
                            favoriteUrls = favoriteUrls,
                            settings = settings,
                            viewModel = viewModel,
                            onCopyText = { text, msg -> copyToClipboard(text, msg) },
                            onOpenPageUrl = ::openExternalPage,
                            onOpenImportDialog = { showImportDialog = true }
                        )
                    }
                }
            }
        }

        uiState.selectedUniversalItem?.let { universalItem ->
            VodDetailDialog(
                item = universalItem,
                episodeLookup = uiState.episodeLookup,
                onDismiss = viewModel::closeUniversalDetail,
                onPlaySource = viewModel::playPlayableSource,
                onCopyUrl = { url -> copyToClipboard(url) },
                onOpenPageUrl = ::openExternalPage,
                onRefreshSources = viewModel::openUniversalDetail,
                onSearchEpisodeSources = viewModel::searchEpisodeSources
            )
        }

        uiState.selectedInfoResult?.let { infoItem ->
            IptvInfoDialog(
                item = infoItem,
                onDismiss = viewModel::closeInfoModal,
                onCopyUrl = { copyToClipboard(it.url) },
                onTestIptv = viewModel::testIptvResult,
                onRefresh = viewModel::refreshSingleResult,
                onImportPlaylist = { item ->
                    viewModel.importM3uFromUrl(item.name, item.url, item.countryName)
                }
            )
        }

        uiState.playlistPreview?.let { preview ->
            PlaylistPreviewDialog(
                preview = preview,
                onDismiss = viewModel::closePlaylistPreview,
                onPlayChannel = { ch -> viewModel.playParsedChannel(ch, preview.channels) },
                onImportToLiveTv = {
                    viewModel.importM3uFromUrl(preview.sourceTitle, preview.sourceUrl)
                    viewModel.closePlaylistPreview()
                }
            )
        }

        uiState.generatedM3uPreview?.let { m3uText ->
            val activeDirectCount = uiState.results.count {
                !it.isPlaylist && it.verificationStatus == VerificationStatus.ACTIVE
            }
            GeneratedM3uModal(
                m3uContent = m3uText,
                activeCount = activeDirectCount,
                onDismiss = viewModel::closeGeneratedM3uModal,
                onCopyM3u = { copyToClipboard(it, "Lista M3U copiada al portapapeles") },
                onShareM3u = ::shareText,
                onSaveToLibrary = viewModel::saveGeneratedM3uToLibrary
            )
        }

        if (showImportDialog) {
            ImportM3uDialog(
                isImporting = uiState.isImportingM3u,
                onDismiss = { showImportDialog = false },
                onImportUrl = { name, url ->
                    viewModel.importM3uFromUrl(name, url)
                },
                onImportFileContent = { name, fileName, content ->
                    viewModel.importM3uFromRawText(name, fileName, content)
                }
            )
        }

        if (uiState.showWorldCountryPicker) {
            WorldCountryPickerDialog(
                countries = uiState.worldCountries,
                selectedContinent = uiState.selectedContinent,
                selectedCountry = uiState.selectedCountry,
                onSelectCountry = viewModel::selectWorldCountry,
                onDismiss = viewModel::closeWorldCountryPicker
            )
        }

        uiState.activePlayback?.let { playback ->
            Media3PlayerOverlay(
                playbackItem = playback,
                playbackQueue = uiState.playbackQueue,
                currentIndex = uiState.currentPlaybackIndex,
                okHttpClient = viewModel.repository.httpClient,
                onSelectQueueIndex = viewModel::playQueueItemAt,
                onPreviousChannel = viewModel::playPreviousInQueue,
                onNextChannel = viewModel::playNextInQueue,
                onCopyUrl = { url -> copyToClipboard(url) },
                onOpenPageUrl = ::openExternalPage,
                onClose = viewModel::closePlayer
            )
        }
    }
}

@Composable
private fun VexoraSectionContent(
    uiState: com.example.ui.viewmodel.VexoraUiState,
    importedPlaylists: List<com.example.data.local.ImportedPlaylistEntity>,
    favorites: List<com.example.data.local.FavoriteChannelEntity>,
    watchHistory: List<com.example.data.local.WatchHistoryEntity>,
    searchHistory: List<com.example.data.local.SearchHistoryEntity>,
    favoriteUrls: Set<String>,
    settings: com.example.data.local.VexoraSettings,
    viewModel: VexoraViewModel,
    onCopyText: (String, String) -> Unit,
    onOpenPageUrl: (String) -> Unit,
    onOpenImportDialog: () -> Unit
) {
    when (uiState.currentSection) {
        VexoraSection.SMART_SEARCH,
        VexoraSection.MOVIES,
        VexoraSection.SERIES -> {
            SmartSearchScreen(
                uiState = uiState,
                recentSearches = searchHistory,
                onQueryChange = viewModel::updateUniversalQuery,
                onFilterSelected = viewModel::selectUniversalFilter,
                onContinentSelected = viewModel::selectContinent,
                onOpenCountryPicker = viewModel::openWorldCountryPicker,
                onClearSelectedCountry = { viewModel.selectWorldCountry(null) },
                onSearchSubmit = { forceRefresh -> viewModel.performUniversalSearch(forceRefresh) },
                onClearSearchHistory = viewModel::clearSearchHistory,
                onPlayItem = viewModel::playUniversalItem,
                onOpenDetail = viewModel::openUniversalDetail,
                onVerifyItem = viewModel::verifyUniversalItem,
                onCopyUrl = { url -> onCopyText(url, "URL copiada al portapapeles") },
                onOpenPageUrl = onOpenPageUrl,
                onPreviousPage = viewModel::previousUniversalPage,
                onNextPage = viewModel::nextUniversalPage
            )
        }

        VexoraSection.HOME -> {
            val activeStreams = uiState.results.filter {
                it.verificationStatus == VerificationStatus.ACTIVE
            }
            HomeScreen(
                activeVerifiedStreams = activeStreams,
                importedPlaylists = importedPlaylists,
                watchHistory = watchHistory,
                favoritesCount = favorites.size,
                onNavigateToGenerator = { viewModel.selectSection(VexoraSection.SMART_SEARCH) },
                onQuickCategorySearch = { cat ->
                    viewModel.selectSection(VexoraSection.GENERATOR)
                    viewModel.selectCategory(cat)
                },
                onOpenImportDialog = onOpenImportDialog,
                onPlayResult = viewModel::testIptvResult,
                onPlayHistoryItem = viewModel::playWatchHistoryEntry,
                onClearWatchHistory = viewModel::clearWatchHistory,
                onOpenPlaylistInLiveTv = viewModel::openImportedPlaylistInLiveTv
            )
        }

        VexoraSection.LIVE_TV -> {
            LiveChannelBrowserScreen(
                sectionTitle = uiState.currentSection.title,
                listTitle = uiState.liveTvTitle,
                channels = uiState.liveTvChannels,
                isLoading = uiState.liveTvLoading,
                isVerifying = uiState.liveTvVerifying,
                filterQuery = uiState.liveTvFilter,
                selectedGroup = uiState.selectedLiveGroup,
                onlyActive = uiState.liveTvOnlyActive,
                favoriteUrls = favoriteUrls,
                importedPlaylists = importedPlaylists,
                onFilterChange = viewModel::updateLiveTvFilter,
                onSelectGroup = viewModel::selectLiveGroup,
                onToggleOnlyActive = viewModel::toggleLiveOnlyActive,
                onVerifyVisible = viewModel::verifyVisibleLiveChannels,
                onPlayChannel = viewModel::playParsedChannel,
                onCopyUrl = { url -> onCopyText(url, "URL copiada al portapapeles") },
                onToggleFavoriteChannel = viewModel::toggleFavoriteChannel,
                onSelectImportedPlaylist = viewModel::openImportedPlaylistInLiveTv,
                onOpenImportDialog = onOpenImportDialog
            )
        }

        VexoraSection.FAVORITES -> {
            FavoritesScreen(
                favorites = favorites,
                onPlayFavorite = { fav ->
                    if (fav.isPlaylist) {
                        viewModel.openPlaylistPreview(fav.name, fav.url, fav.countryName)
                    } else {
                        viewModel.testIptvResult(viewModel.repository.favoriteToSearchResult(fav))
                    }
                },
                onCopyUrl = { url -> onCopyText(url, "URL copiada al portapapeles") },
                onRemoveFavorite = viewModel::removeFavorite,
                onNavigateToGenerator = { viewModel.selectSection(VexoraSection.GENERATOR) }
            )
        }

        VexoraSection.GENERATOR -> {
            GeneratorScreen(
                uiState = uiState,
                hideInactiveLinks = settings.hideInactiveLinks,
                recentSearches = searchHistory,
                onQueryChange = viewModel::updateSearchQuery,
                onCategorySelected = viewModel::selectCategory,
                onContinentSelected = viewModel::selectContinent,
                onOpenCountryPicker = viewModel::openWorldCountryPicker,
                onClearSelectedCountry = { viewModel.selectWorldCountry(null) },
                onSortOptionSelected = viewModel::selectSortOption,
                onFormatFilterSelected = viewModel::selectFormatFilter,
                onSearchSubmit = { forceRefresh -> viewModel.performSearch(forceRefresh) },
                onClearSearchHistory = viewModel::clearSearchHistory,
                onVerifyAll = { viewModel.verifyAllResults() },
                onToggleHideInactive = viewModel::setHideInactiveLinks,
                onCopyUrl = { onCopyText(it.url, "URL copiada al portapapeles") },
                onCopyActiveUrls = { activeItems ->
                    val joined = activeItems.joinToString("\n") { it.url }
                    onCopyText(joined, "${activeItems.size} URLs activas copiadas")
                },
                onTestIptv = viewModel::testIptvResult,
                onRefreshResult = viewModel::refreshSingleResult,
                onViewInfo = viewModel::openInfoModal,
                onToggleFavorite = viewModel::toggleFavorite,
                onOpenImportDialog = onOpenImportDialog,
                onOpenGenerateM3u = viewModel::openGeneratedM3uModal
            )
        }

        VexoraSection.SETTINGS -> {
            SettingsScreen(
                settings = settings,
                importedPlaylists = importedPlaylists,
                onToggleAutoVerify = viewModel::setAutoVerifyResults,
                onToggleHideInactive = viewModel::setHideInactiveLinks,
                onTimeoutChange = viewModel::setVerificationTimeoutSeconds,
                onOpenImportDialog = onOpenImportDialog,
                onRefreshPlaylist = viewModel::refreshImportedPlaylist,
                onDeletePlaylist = viewModel::deleteImportedPlaylist,
                onOpenPlaylistInLiveTv = viewModel::openImportedPlaylistInLiveTv
            )
        }
    }
}
