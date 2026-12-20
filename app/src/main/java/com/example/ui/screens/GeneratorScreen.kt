package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.Close
import com.example.data.model.IptvCategory
import com.example.data.model.IptvContinent
import com.example.data.model.IptvFormat
import com.example.data.model.IptvSearchResult
import com.example.data.model.VerificationStatus
import com.example.data.network.PublicIptvDirectory
import com.example.ui.components.IptvResultCard
import com.example.ui.components.NeonGlowButton
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.theme.VexoraBlueDeep
import com.example.ui.theme.VexoraCardBorder
import com.example.ui.theme.VexoraCardBorderBright
import com.example.ui.theme.VexoraCyanGlow
import com.example.ui.theme.VexoraDeepSpace
import com.example.ui.theme.VexoraNeonViolet
import com.example.ui.theme.VexoraStatusActive
import com.example.ui.theme.VexoraStatusInactive
import com.example.ui.theme.VexoraSurface
import com.example.ui.theme.VexoraSurfaceElevated
import com.example.ui.theme.VexoraTextMuted
import com.example.ui.theme.VexoraTextPrimary
import com.example.ui.theme.VexoraTextSecondary
import com.example.ui.viewmodel.IptvFormatFilter
import com.example.ui.viewmodel.IptvSortOption
import com.example.ui.viewmodel.VexoraUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeneratorScreen(
    uiState: VexoraUiState,
    hideInactiveLinks: Boolean,
    recentSearches: List<com.example.data.local.SearchHistoryEntity>,
    onQueryChange: (String) -> Unit,
    onCategorySelected: (IptvCategory) -> Unit,
    onContinentSelected: (IptvContinent) -> Unit,
    onOpenCountryPicker: () -> Unit,
    onClearSelectedCountry: () -> Unit,
    onSortOptionSelected: (IptvSortOption) -> Unit,
    onFormatFilterSelected: (IptvFormatFilter) -> Unit,
    onSearchSubmit: (forceRefresh: Boolean) -> Unit,
    onClearSearchHistory: () -> Unit,
    onVerifyAll: () -> Unit,
    onToggleHideInactive: (Boolean) -> Unit,
    onCopyUrl: (IptvSearchResult) -> Unit,
    onCopyActiveUrls: (List<IptvSearchResult>) -> Unit,
    onTestIptv: (IptvSearchResult) -> Unit,
    onRefreshResult: (IptvSearchResult) -> Unit,
    onViewInfo: (IptvSearchResult) -> Unit,
    onToggleFavorite: (IptvSearchResult) -> Unit,
    onOpenImportDialog: () -> Unit,
    onOpenGenerateM3u: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboard = LocalSoftwareKeyboardController.current

    val displayedResults = remember(
        uiState.results,
        hideInactiveLinks,
        uiState.sortOption,
        uiState.formatFilter
    ) {
        val base = uiState.results.filter { item ->
            val passActive = !hideInactiveLinks || item.verificationStatus != VerificationStatus.INACTIVE
            val passFormat = when (uiState.formatFilter) {
                IptvFormatFilter.ALL -> true
                IptvFormatFilter.M3U8_ONLY -> item.format == IptvFormat.M3U8
                IptvFormatFilter.M3U_ONLY -> item.format == IptvFormat.M3U
            }
            passActive && passFormat
        }
        when (uiState.sortOption) {
            IptvSortOption.RELEVANCE -> base
            IptvSortOption.ACTIVE_FIRST -> base.sortedWith(
                compareBy<IptvSearchResult> {
                    when (it.verificationStatus) {
                        VerificationStatus.ACTIVE -> 0
                        VerificationStatus.VERIFYING -> 1
                        VerificationStatus.PENDING -> 2
                        VerificationStatus.INACTIVE -> 3
                    }
                }.thenBy { it.latencyMs ?: Long.MAX_VALUE }
            )
            IptvSortOption.LOWEST_LATENCY -> base.sortedBy { it.latencyMs ?: Long.MAX_VALUE }
            IptvSortOption.BEST_QUALITY -> base.sortedByDescending { qualityRank(it) }
        }
    }

    val activeStreams = remember(uiState.results) {
        uiState.results.filter { it.verificationStatus == VerificationStatus.ACTIVE }
    }
    val activeDirectCount = remember(activeStreams) {
        activeStreams.count { !it.isPlaylist }
    }
    val inactiveCount = remember(uiState.results) {
        uiState.results.count { it.verificationStatus == VerificationStatus.INACTIVE }
    }
    val avgLatencyMs = remember(activeStreams) {
        val latencies = activeStreams.mapNotNull { it.latencyMs }
        if (latencies.isEmpty()) null else latencies.average().toLong()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("generator_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Hero Header
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .shadow(12.dp, RoundedCornerShape(14.dp), ambientColor = VexoraNeonViolet)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(VexoraNeonViolet, VexoraBlueDeep))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = VexoraTextPrimary)) { append("Buscar ") }
                                withStyle(SpanStyle(color = VexoraNeonViolet)) { append("IPTV") }
                                withStyle(SpanStyle(color = VexoraTextPrimary)) { append(" URL") }
                            },
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Fuentes públicas autorizadas con verificación HTTP real y generador M3U.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VexoraTextSecondary
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                NeonOutlinedButton(
                    text = "Importar M3U",
                    icon = Icons.Filled.AddLink,
                    accentColor = VexoraCyanGlow.copy(alpha = 0.7f),
                    onClick = onOpenImportDialog,
                    modifier = Modifier.testTag("btn_open_import_m3u")
                )
            }
        }

        // 2. Modern Neon Search Bar + BUSCAR IPTV Primary Button
        item(key = "search_bar") {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 540.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IptvSearchInput(
                            query = uiState.searchQuery,
                            onQueryChange = onQueryChange,
                            onSearch = {
                                keyboard?.hide()
                                onSearchSubmit(false)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        NeonGlowButton(
                            text = if (uiState.isSearching) "BUSCANDO..." else "🔍 BUSCAR IPTV",
                            enabled = !uiState.isSearching,
                            onClick = {
                                keyboard?.hide()
                                onSearchSubmit(false)
                            },
                            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
                            modifier = Modifier
                                .height(56.dp)
                                .testTag("btn_search_iptv")
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IptvSearchInput(
                            query = uiState.searchQuery,
                            onQueryChange = onQueryChange,
                            onSearch = {
                                keyboard?.hide()
                                onSearchSubmit(false)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        NeonGlowButton(
                            text = if (uiState.isSearching) "BUSCANDO EN FUENTES PÚBLICAS..." else "🔍 BUSCAR IPTV",
                            enabled = !uiState.isSearching,
                            onClick = {
                                keyboard?.hide()
                                onSearchSubmit(false)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_search_iptv")
                        )
                    }
                }
            }
        }

        // 2b. Recent Search History Chips
        if (recentSearches.isNotEmpty()) {
            item(key = "recent_searches") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = VexoraTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    recentSearches.forEach { item ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                onQueryChange(item.query)
                                onSearchSubmit(false)
                            },
                            label = {
                                Text(item.query, style = MaterialTheme.typography.labelMedium)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = VexoraSurface,
                                labelColor = VexoraTextSecondary
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                    IconButton(onClick = onClearSearchHistory) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "Limpiar historial de búsquedas",
                            tint = VexoraTextMuted
                        )
                    }
                }
            }
        }

        // 3. Category Filter Pills
        item(key = "categories") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IptvCategory.entries.forEach { category ->
                    CategoryPill(
                        category = category,
                        selected = category == uiState.selectedCategory,
                        onClick = { onCategorySelected(category) }
                    )
                }
            }
        }

        // 3b. Global Continents & World Country Picker Strip
        item(key = "global_continents") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeCountry = uiState.selectedCountry
                FilterChip(
                    selected = activeCountry != null,
                    onClick = onOpenCountryPicker,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Public,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (activeCountry != null) {
                                "${activeCountry.flag} ${activeCountry.spanishName}"
                            } else {
                                "Países (${uiState.worldCountries.size})"
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    trailingIcon = if (activeCountry != null) {
                        {
                            IconButton(onClick = onClearSelectedCountry) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Quitar filtro de país",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VexoraCyanGlow.copy(alpha = 0.24f),
                        selectedLabelColor = VexoraCyanGlow,
                        selectedLeadingIconColor = VexoraCyanGlow,
                        selectedTrailingIconColor = VexoraCyanGlow,
                        containerColor = VexoraSurfaceElevated,
                        labelColor = VexoraCyanGlow,
                        iconColor = VexoraCyanGlow
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .focusable()
                        .testTag("btn_open_world_country_picker")
                )

                IptvContinent.entries.forEach { continent ->
                    val selected = activeCountry == null && uiState.selectedContinent == continent
                    FilterChip(
                        selected = selected,
                        onClick = { onContinentSelected(continent) },
                        label = {
                            Text(
                                text = continent.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VexoraNeonViolet.copy(alpha = 0.34f),
                            selectedLabelColor = Color.White,
                            containerColor = VexoraSurface,
                            labelColor = VexoraTextSecondary
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .focusable()
                            .testTag("continent_chip_${continent.name.lowercase()}")
                    )
                }
            }
        }

        // 3c. Global Sports Quick Filters (Networks & Disciplines)
        if (uiState.selectedCategory == IptvCategory.DEPORTES ||
            PublicIptvDirectory.isSportsQuery(uiState.searchQuery.lowercase())
        ) {
            item(key = "sports_quick_filters") {
                val sportsChips = remember {
                    listOf(
                        "Todos Deportes" to "",
                        "ESPN" to "ESPN",
                        "DAZN" to "DAZN",
                        "Red Bull TV" to "Red Bull",
                        "FIFA" to "FIFA",
                        "Teledeporte" to "Teledeporte",
                        "Fútbol" to "futbol",
                        "Fox Sports" to "fox",
                        "beIN / Eurosport" to "bein",
                        "NBA / Basket" to "nba",
                        "F1 / Motor" to "f1",
                        "Boxeo / UFC" to "ufc"
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    sportsChips.forEach { (label, queryToken) ->
                        val selected = if (queryToken.isEmpty()) {
                            uiState.searchQuery.isBlank()
                        } else {
                            uiState.searchQuery.equals(queryToken, ignoreCase = true)
                        }
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onQueryChange(queryToken)
                                onSearchSubmit(false)
                            },
                            label = {
                                Text(label, style = MaterialTheme.typography.labelMedium)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VexoraCyanGlow.copy(alpha = 0.24f),
                                selectedLabelColor = VexoraCyanGlow,
                                containerColor = VexoraSurface,
                                labelColor = VexoraTextSecondary
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .focusable()
                                .testTag("sports_chip_${queryToken.ifEmpty { "all" }.lowercase()}")
                        )
                    }
                }
            }
        }

        // 4. Pro Format & Sorting Controls
        item(key = "pro_controls") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IptvFormatFilter.entries.forEach { fmtFilter ->
                    val selected = fmtFilter == uiState.formatFilter
                    FilterChip(
                        selected = selected,
                        onClick = { onFormatFilterSelected(fmtFilter) },
                        label = { Text(fmtFilter.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VexoraBlueDeep.copy(alpha = 0.38f),
                            selectedLabelColor = VexoraCyanGlow,
                            containerColor = VexoraSurface,
                            labelColor = VexoraTextSecondary
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }

                IptvSortOption.entries.forEach { sortOpt ->
                    val selected = sortOpt == uiState.sortOption
                    FilterChip(
                        selected = selected,
                        onClick = { onSortOptionSelected(sortOpt) },
                        label = { Text(sortOpt.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VexoraNeonViolet.copy(alpha = 0.28f),
                            selectedLabelColor = VexoraTextPrimary,
                            containerColor = VexoraSurface,
                            labelColor = VexoraTextSecondary
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
        }

        // 5. Verification Telemetry Summary + Generate M3U Button
        item(key = "summary_bar") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(VexoraSurface.copy(alpha = 0.88f))
                    .border(1.dp, VexoraCardBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column {
                        Text(
                            text = "Resultados (${displayedResults.size} encontrados)",
                            style = MaterialTheme.typography.titleMedium,
                            color = VexoraTextPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = VexoraStatusActive,
                                modifier = Modifier.size(15.dp)
                            )
                            val latencyLabel = avgLatencyMs?.let { " • ~${it}ms" }.orEmpty()
                            Text(
                                text = "${activeStreams.size} activas • $inactiveCount caídas$latencyLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (activeStreams.isNotEmpty()) VexoraStatusActive else VexoraTextSecondary
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (activeStreams.isNotEmpty()) {
                            NeonOutlinedButton(
                                text = "Copiar activas",
                                icon = Icons.Filled.ContentCopy,
                                accentColor = VexoraCyanGlow.copy(alpha = 0.65f),
                                onClick = { onCopyActiveUrls(activeStreams) },
                                modifier = Modifier.testTag("btn_copy_active_urls")
                            )
                        }
                        if (activeDirectCount > 0) {
                            NeonOutlinedButton(
                                text = "Generar M3U ($activeDirectCount)",
                                icon = Icons.Filled.PlaylistAddCheck,
                                accentColor = VexoraStatusActive.copy(alpha = 0.7f),
                                textColor = VexoraStatusActive,
                                onClick = onOpenGenerateM3u,
                                modifier = Modifier.testTag("btn_generate_m3u_list")
                            )
                        }

                        FilterChip(
                            selected = hideInactiveLinks,
                            onClick = { onToggleHideInactive(!hideInactiveLinks) },
                            label = {
                                Text("Solo activas", style = MaterialTheme.typography.labelMedium)
                            },
                            leadingIcon = if (hideInactiveLinks) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VexoraStatusActive.copy(alpha = 0.2f),
                                selectedLabelColor = VexoraStatusActive,
                                selectedLeadingIconColor = VexoraStatusActive,
                                containerColor = VexoraSurfaceElevated,
                                labelColor = VexoraTextSecondary
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("chip_only_active")
                        )

                        IconButton(
                            onClick = { onSearchSubmit(true) },
                            enabled = !uiState.isSearching,
                            modifier = Modifier.testTag("btn_force_refresh_all")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Actualizar resultados y re-verificar",
                                tint = VexoraCyanGlow
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = uiState.isVerifyingBatch && uiState.totalToVerify > 0) {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        val progress = if (uiState.totalToVerify > 0) {
                            uiState.verifiedCount.toFloat() / uiState.totalToVerify.toFloat()
                        } else 0f
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = VexoraCyanGlow,
                            trackColor = VexoraDeepSpace
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Verificando enlaces en tiempo real (${uiState.verifiedCount}/${uiState.totalToVerify})...",
                            style = MaterialTheme.typography.labelSmall,
                            color = VexoraCyanGlow
                        )
                    }
                }
            }
        }

        // 6. Loading / Error / Empty / Real Results
        when {
            uiState.isSearching -> {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = VexoraNeonViolet)
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Consultando fuentes públicas autorizadas (IPTV-org / Free-TV)...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = VexoraTextPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Se comprobará la respuesta HTTP real de cada enlace.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VexoraTextSecondary
                            )
                        }
                    }
                }
            }

            uiState.searchError != null -> {
                item(key = "error") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(VexoraSurface)
                            .border(1.dp, VexoraStatusInactive.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No se pudieron obtener resultados",
                            style = MaterialTheme.typography.titleLarge,
                            color = VexoraTextPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = uiState.searchError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = VexoraTextSecondary
                        )
                        Spacer(Modifier.height(14.dp))
                        NeonGlowButton(
                            text = "REINTENTAR BÚSQUEDA",
                            icon = Icons.Filled.Refresh,
                            onClick = { onSearchSubmit(true) }
                        )
                    }
                }
            }

            displayedResults.isEmpty() -> {
                item(key = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(VexoraSurface)
                            .border(1.dp, VexoraCardBorder, RoundedCornerShape(18.dp))
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = VexoraNeonViolet,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (hideInactiveLinks && uiState.results.isNotEmpty()) {
                                "Ningún enlace pasó la verificación en este filtro"
                            } else {
                                "Sin coincidencias para esta búsqueda"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = VexoraTextPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (hideInactiveLinks && uiState.results.isNotEmpty()) {
                                "Desactiva 'Solo activas' o presiona Actualizar para volver a comprobar."
                            } else {
                                "Prueba buscando 'ESPN', 'Fútbol', país (Guatemala, Japón), continente o selecciona 'Todas'."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = VexoraTextSecondary
                        )
                        if (uiState.results.isNotEmpty() && !uiState.isVerifyingBatch) {
                            Spacer(Modifier.height(12.dp))
                            NeonOutlinedButton(
                                text = "Re-verificar enlaces",
                                icon = Icons.Filled.Refresh,
                                onClick = onVerifyAll
                            )
                        }
                    }
                }
            }

            else -> {
                items(displayedResults, key = { it.id }) { item ->
                    IptvResultCard(
                        item = item,
                        onCopyUrl = onCopyUrl,
                        onTestIptv = onTestIptv,
                        onRefresh = onRefreshResult,
                        onViewInfo = onViewInfo,
                        onToggleFavorite = onToggleFavorite
                    )
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun qualityRank(item: IptvSearchResult): Int {
    val label = (item.detectedResolutions.firstOrNull() ?: item.quality).orEmpty().uppercase()
    return when {
        label.contains("2160") || label.contains("4K") -> 4
        label.contains("1080") || label.contains("FHD") -> 3
        label.contains("720") || label.contains("HD") -> 2
        label.contains("480") || label.contains("SD") -> 1
        else -> 0
    }
}

@Composable
private fun IptvSearchInput(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = {
            Text(
                text = "Buscar ESPN, deportes, país, continente, canal o m3u8...",
                color = VexoraTextMuted
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Language,
                contentDescription = null,
                tint = VexoraNeonViolet
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = "Limpiar búsqueda",
                        tint = VexoraTextSecondary
                    )
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = VexoraDeepSpace,
            unfocusedContainerColor = VexoraDeepSpace,
            focusedBorderColor = VexoraNeonViolet,
            unfocusedBorderColor = VexoraCardBorderBright,
            focusedTextColor = VexoraTextPrimary,
            unfocusedTextColor = VexoraTextPrimary,
            cursorColor = VexoraCyanGlow
        ),
        modifier = modifier.testTag("search_iptv_input")
    )
}

@Composable
private fun CategoryPill(
    category: IptvCategory,
    selected: Boolean,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val icon: ImageVector = when (category) {
        IptvCategory.TODAS -> Icons.Filled.GridView
        IptvCategory.LATINOAMERICA -> Icons.Filled.Language
        IptvCategory.GUATEMALA -> Icons.Filled.Public
        IptvCategory.MEXICO -> Icons.Filled.Public
        IptvCategory.DEPORTES -> Icons.Filled.SportsSoccer
        IptvCategory.PELICULAS -> Icons.Filled.Movie
        IptvCategory.SERIES -> Icons.Filled.Tv
        IptvCategory.INTERNACIONAL -> Icons.Filled.Public
    }

    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(VexoraNeonViolet, VexoraBlueDeep))
    } else {
        Brush.horizontalGradient(listOf(VexoraSurfaceElevated, VexoraSurface))
    }

    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("category_chip_${category.name.lowercase()}")
            .clip(RoundedCornerShape(14.dp))
            .background(bgBrush)
            .border(
                width = if (isFocused) 1.8.dp else if (selected) 1.2.dp else 1.dp,
                color = when {
                    isFocused -> VexoraCyanGlow
                    selected -> VexoraNeonViolet
                    else -> VexoraCardBorder
                },
                shape = RoundedCornerShape(14.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else VexoraTextSecondary,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = category.label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else VexoraTextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
