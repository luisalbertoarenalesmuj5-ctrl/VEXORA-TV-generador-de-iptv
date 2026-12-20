package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.SearchHistoryEntity
import com.example.data.model.IptvContinent
import com.example.data.model.UniversalContentType
import com.example.data.model.UniversalSearchItem
import com.example.data.model.VerificationStatus
import com.example.data.network.PublicIptvDirectory
import com.example.ui.components.NeonGlowButton
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.components.SignalStrengthMeter
import com.example.ui.components.VerificationStatusChip
import com.example.ui.theme.VexoraBlueDeep
import com.example.ui.theme.VexoraCardBorder
import com.example.ui.theme.VexoraCardBorderBright
import com.example.ui.theme.VexoraCyanGlow
import com.example.ui.theme.VexoraDeepSpace
import com.example.ui.theme.VexoraElectricBlue
import com.example.ui.theme.VexoraNeonViolet
import com.example.ui.theme.VexoraStatusActive
import com.example.ui.theme.VexoraStatusInactive
import com.example.ui.theme.VexoraSurface
import com.example.ui.theme.VexoraSurfaceElevated
import com.example.ui.theme.VexoraTextMuted
import com.example.ui.theme.VexoraTextPrimary
import com.example.ui.theme.VexoraTextSecondary
import com.example.ui.viewmodel.VexoraUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartSearchScreen(
    uiState: VexoraUiState,
    recentSearches: List<SearchHistoryEntity>,
    onQueryChange: (String) -> Unit,
    onFilterSelected: (UniversalContentType) -> Unit,
    onContinentSelected: (IptvContinent) -> Unit,
    onOpenCountryPicker: () -> Unit,
    onClearSelectedCountry: () -> Unit,
    onSearchSubmit: (forceRefresh: Boolean) -> Unit,
    onClearSearchHistory: () -> Unit,
    onPlayItem: (UniversalSearchItem) -> Unit,
    onOpenDetail: (UniversalSearchItem) -> Unit,
    onVerifyItem: (UniversalSearchItem) -> Unit,
    onCopyUrl: (String) -> Unit,
    onOpenPageUrl: (String) -> Unit,
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val quickTopics = remember {
        listOf("ESPN", "DAZN", "Deportes", "Red Bull", "FIFA", "Fútbol", "Europa", "Asia")
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("smart_search_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Seekee-Inspired Hero Search Header
        item(key = "seekee_hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                VexoraNeonViolet.copy(alpha = 0.22f),
                                VexoraBlueDeep.copy(alpha = 0.22f),
                                VexoraSurface
                            )
                        )
                    )
                    .border(1.3.dp, VexoraCardBorderBright, RoundedCornerShape(22.dp))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .shadow(14.dp, RoundedCornerShape(13.dp), ambientColor = VexoraNeonViolet)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Brush.linearGradient(listOf(VexoraNeonViolet, VexoraElectricBlue))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = VexoraTextPrimary)) { append("Buscador Inteligente ") }
                                    withStyle(SpanStyle(color = VexoraNeonViolet)) { append("VEXORA") }
                                },
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "Películas, series con temporadas, deportes y canales IPTV desde fuentes públicas autorizadas.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VexoraTextSecondary
                            )
                        }
                    }

                    // Large Seekee-Style Search Bar
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val isWide = maxWidth >= 520.dp
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SeekeeSearchField(
                                    query = uiState.universalQuery,
                                    onQueryChange = onQueryChange,
                                    onSearch = {
                                        keyboard?.hide()
                                        onSearchSubmit(false)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                NeonGlowButton(
                                    text = if (uiState.isUniversalSearching) "BUSCANDO..." else "BUSCAR",
                                    icon = Icons.Filled.Search,
                                    enabled = !uiState.isUniversalSearching,
                                    onClick = {
                                        keyboard?.hide()
                                        onSearchSubmit(false)
                                    },
                                    modifier = Modifier
                                        .height(56.dp)
                                        .testTag("btn_universal_search")
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SeekeeSearchField(
                                    query = uiState.universalQuery,
                                    onQueryChange = onQueryChange,
                                    onSearch = {
                                        keyboard?.hide()
                                        onSearchSubmit(false)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                NeonGlowButton(
                                    text = if (uiState.isUniversalSearching) "BUSCANDO EN FUENTES..." else "BUSCAR PELÍCULAS, SERIES E IPTV",
                                    icon = Icons.Filled.Search,
                                    enabled = !uiState.isUniversalSearching,
                                    onClick = {
                                        keyboard?.hide()
                                        onSearchSubmit(false)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("btn_universal_search")
                                )
                            }
                        }
                    }

                    // Quick suggestions & recent history
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (recentSearches.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = VexoraCyanGlow,
                                modifier = Modifier.size(16.dp)
                            )
                            recentSearches.take(5).forEach { hist ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        onQueryChange(hist.query)
                                        onSearchSubmit(false)
                                    },
                                    label = { Text(hist.query, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = VexoraDeepSpace,
                                        labelColor = VexoraCyanGlow
                                    ),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                            IconButton(onClick = onClearSearchHistory) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = "Limpiar búsquedas recientes",
                                    tint = VexoraTextMuted
                                )
                            }
                        } else {
                            quickTopics.forEach { topic ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        onQueryChange(topic)
                                        onSearchSubmit(false)
                                    },
                                    label = { Text(topic, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = VexoraDeepSpace,
                                        labelColor = VexoraTextSecondary
                                    ),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Category Tabs: Todo, Películas, Series, Deportes, TV en Vivo, Listas M3U
        item(key = "universal_categories") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UniversalContentType.entries.forEach { type ->
                    UniversalCategoryChip(
                        type = type,
                        selected = uiState.universalFilter == type,
                        onClick = { onFilterSelected(type) }
                    )
                }
            }
        }

        // 2b. Global Continents & World Country Picker Strip
        item(key = "universal_continents") {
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
                                "Países del Mundo (${uiState.worldCountries.size})"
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
                        .testTag("btn_universal_world_picker")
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
                            .testTag("universal_continent_${continent.name.lowercase()}")
                    )
                }
            }
        }

        // 2c. Sports Quick Sub-Filters
        if (uiState.universalFilter == UniversalContentType.SPORTS ||
            PublicIptvDirectory.isSportsQuery(uiState.universalQuery.lowercase())
        ) {
            item(key = "universal_sports_filters") {
                val sportsChips = remember {
                    listOf(
                        "Todos Deportes" to "",
                        "ESPN" to "ESPN",
                        "DAZN" to "DAZN",
                        "Red Bull TV" to "Red Bull",
                        "FIFA" to "FIFA",
                        "Teledeporte" to "Teledeporte",
                        "Fútbol" to "futbol",
                        "Motor / F1" to "f1",
                        "NBA / Basket" to "nba",
                        "Boxeo / UFC" to "ufc",
                        "beIN / Gol" to "bein"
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
                            uiState.universalQuery.isBlank()
                        } else {
                            uiState.universalQuery.equals(queryToken, ignoreCase = true)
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
                                .testTag("universal_sports_${queryToken.ifEmpty { "all" }.lowercase()}")
                        )
                    }
                }
            }
        }

        // 3. Results Summary Strip
        item(key = "universal_summary") {
            val activeCount = uiState.universalResults.count { it.verificationStatus == VerificationStatus.ACTIVE }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${uiState.universalResults.size} resultados • ${uiState.universalFilter.label} • Pág. ${uiState.universalPage}",
                        style = MaterialTheme.typography.titleMedium,
                        color = VexoraTextPrimary
                    )
                    Text(
                        text = if (activeCount > 0) {
                            "$activeCount enlaces verificados activos • Fuentes públicas reales"
                        } else {
                            "Archive.org • TVMaze • IPTV-org • NASA Open Video"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (activeCount > 0) VexoraStatusActive else VexoraTextSecondary
                    )
                }
                IconButton(
                    onClick = { onSearchSubmit(true) },
                    enabled = !uiState.isUniversalSearching
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Actualizar resultados",
                        tint = VexoraCyanGlow
                    )
                }
            }
        }

        // 4. Content List States
        when {
            uiState.isUniversalSearching -> {
                item(key = "loading_universal") {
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
                                text = "Buscando películas, series, deportes y canales IPTV...",
                                style = MaterialTheme.typography.titleSmall,
                                color = VexoraTextPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Consultando Archive.org, TVMaze, NASA Video e IPTV-org.",
                                style = MaterialTheme.typography.bodySmall,
                                color = VexoraTextSecondary
                            )
                        }
                    }
                }
            }

            uiState.universalSearchError != null -> {
                item(key = "error_universal") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(VexoraSurface)
                            .border(1.dp, VexoraStatusInactive.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No se pudo completar la búsqueda",
                            style = MaterialTheme.typography.titleMedium,
                            color = VexoraTextPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = uiState.universalSearchError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = VexoraTextSecondary
                        )
                        Spacer(Modifier.height(12.dp))
                        NeonGlowButton(
                            text = "REINTENTAR",
                            icon = Icons.Filled.Refresh,
                            onClick = { onSearchSubmit(true) }
                        )
                    }
                }
            }

            uiState.universalResults.isEmpty() -> {
                item(key = "empty_universal") {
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
                            text = "Sin coincidencias en las fuentes autorizadas",
                            style = MaterialTheme.typography.titleMedium,
                            color = VexoraTextPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Intenta buscar por título en inglés o español, país (Guatemala, México), deporte o selecciona la pestaña 'Todo'.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VexoraTextSecondary
                        )
                    }
                }
            }

            else -> {
                items(uiState.universalResults, key = { it.id }) { item ->
                    UniversalResultCard(
                        item = item,
                        onPlay = { onPlayItem(item) },
                        onOpenDetail = { onOpenDetail(item) },
                        onVerify = { onVerifyItem(item) },
                        onCopyUrl = onCopyUrl,
                        onOpenPageUrl = onOpenPageUrl
                    )
                }

                item(key = "universal_pagination") {
                    UniversalPaginationBar(
                        currentPage = uiState.universalPage,
                        hasResults = uiState.universalResults.isNotEmpty(),
                        isLoading = uiState.isUniversalSearching,
                        onPreviousPage = onPreviousPage,
                        onNextPage = onNextPage
                    )
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UniversalResultCard(
    item: UniversalSearchItem,
    onPlay: () -> Unit,
    onOpenDetail: () -> Unit,
    onVerify: () -> Unit,
    onCopyUrl: (String) -> Unit,
    onOpenPageUrl: (String) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderBrush = when {
        isFocused -> Brush.linearGradient(listOf(VexoraCyanGlow, VexoraNeonViolet))
        item.verificationStatus == VerificationStatus.ACTIVE -> Brush.linearGradient(
            listOf(VexoraStatusActive.copy(alpha = 0.6f), VexoraElectricBlue.copy(alpha = 0.5f))
        )
        else -> Brush.linearGradient(listOf(VexoraCardBorderBright.copy(alpha = 0.65f), VexoraCardBorder))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("universal_card_${item.id}")
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(VexoraSurfaceElevated.copy(alpha = 0.94f), VexoraSurface.copy(alpha = 0.98f))
                )
            )
            .border(if (isFocused) 1.8.dp else 1.2.dp, borderBrush, RoundedCornerShape(18.dp))
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onOpenDetail)
            .padding(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // Poster / Cover / Channel Logo
                Box(
                    modifier = Modifier
                        .size(width = 76.dp, height = 104.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(VexoraDeepSpace)
                        .border(1.dp, VexoraCardBorderBright, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!item.posterUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.posterUrl,
                            contentDescription = item.title,
                            contentScale = if (item.contentType == UniversalContentType.MOVIES || item.contentType == UniversalContentType.SERIES) {
                                ContentScale.Crop
                            } else {
                                ContentScale.Fit
                            },
                            modifier = Modifier.matchParentSize()
                        )
                    } else {
                        Icon(
                            imageVector = typeIcon(item.contentType),
                            contentDescription = null,
                            tint = VexoraCyanGlow,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    // Format Pill in corner
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .clip(RoundedCornerShape(topStart = 8.dp))
                            .background(VexoraNeonViolet.copy(alpha = 0.92f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = item.format.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = VexoraBlueDeep.copy(alpha = 0.35f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = item.contentType.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = VexoraCyanGlow,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        item.year?.let { yr ->
                            Text(
                                text = yr,
                                style = MaterialTheme.typography.labelSmall,
                                color = VexoraTextMuted
                            )
                        }
                        item.rating?.let { rt ->
                            Text(
                                text = "★ $rt",
                                style = MaterialTheme.typography.labelSmall,
                                color = VexoraStatusActive
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = VexoraTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = VexoraTextSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Seekee-style URL bar (Page URL + Direct Video URL)
            val displayPageUrl = item.pageUrl
            val displayStreamUrl = item.primaryStreamUrl
            if (!displayPageUrl.isNullOrBlank() || !displayStreamUrl.isNullOrBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(VexoraDeepSpace.copy(alpha = 0.9f))
                        .border(1.dp, VexoraCardBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!displayPageUrl.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = null,
                                tint = VexoraNeonViolet,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Página: $displayPageUrl",
                                style = MaterialTheme.typography.labelSmall,
                                color = VexoraTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (!displayStreamUrl.isNullOrBlank() && displayStreamUrl != displayPageUrl) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = VexoraCyanGlow,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Video ${item.format.badge}: $displayStreamUrl",
                                style = MaterialTheme.typography.labelSmall,
                                color = VexoraCyanGlow,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            // Availability Status & Source Metadata
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VerificationStatusChip(
                    status = item.verificationStatus,
                    latencyMs = item.latencyMs
                )
                SignalStrengthMeter(
                    latencyMs = item.latencyMs,
                    status = item.verificationStatus
                )
                Surface(
                    color = VexoraDeepSpace,
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, VexoraCardBorder)
                ) {
                    Text(
                        text = item.sourceName,
                        style = MaterialTheme.typography.labelMedium,
                        color = VexoraTextSecondary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = item.verificationDetail,
                style = MaterialTheme.typography.labelSmall,
                color = VexoraTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(12.dp))

            // Action Buttons: REPRODUCIR + DETALLES + COPIAR URL + ABRIR PÁGINA + VERIFICAR
            val copyTargetUrl = item.primaryStreamUrl ?: item.pageUrl
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeonGlowButton(
                    text = when {
                        item.contentType == UniversalContentType.SERIES && item.primaryStreamUrl == null -> "TEMPORADAS Y FUENTES"
                        else -> "REPRODUCIR"
                    },
                    icon = if (item.contentType == UniversalContentType.SERIES && item.primaryStreamUrl == null) {
                        Icons.Filled.Tv
                    } else {
                        Icons.Filled.PlayArrow
                    },
                    onClick = if (item.contentType == UniversalContentType.SERIES && item.primaryStreamUrl == null) {
                        onOpenDetail
                    } else {
                        onPlay
                    }
                )

                NeonOutlinedButton(
                    text = "DETALLES",
                    icon = Icons.Filled.Info,
                    accentColor = VexoraNeonViolet.copy(alpha = 0.6f),
                    onClick = onOpenDetail
                )

                if (!copyTargetUrl.isNullOrBlank()) {
                    NeonOutlinedButton(
                        text = "COPIAR URL",
                        icon = Icons.Filled.ContentCopy,
                        accentColor = VexoraCyanGlow.copy(alpha = 0.65f),
                        onClick = { onCopyUrl(copyTargetUrl) }
                    )
                }

                if (!item.pageUrl.isNullOrBlank() &&
                    (item.contentType == UniversalContentType.MOVIES ||
                        item.contentType == UniversalContentType.SERIES ||
                        item.pageUrl.contains("archive.org/details") ||
                        item.pageUrl.contains("tvmaze.com") ||
                        item.pageUrl.contains("images.nasa.gov"))
                ) {
                    NeonOutlinedButton(
                        text = "ABRIR PÁGINA",
                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                        accentColor = VexoraNeonViolet.copy(alpha = 0.75f),
                        onClick = { onOpenPageUrl(item.pageUrl) }
                    )
                }

                IconButton(
                    onClick = onVerify,
                    enabled = item.verificationStatus != VerificationStatus.VERIFYING
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Verificar enlace o fuentes",
                        tint = VexoraCyanGlow
                    )
                }
            }
        }
    }
}

@Composable
private fun UniversalPaginationBar(
    currentPage: Int,
    hasResults: Boolean,
    isLoading: Boolean,
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(VexoraSurface)
            .border(1.dp, VexoraCardBorderBright, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NeonOutlinedButton(
            text = "ANTERIOR",
            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            enabled = currentPage > 1 && !isLoading,
            onClick = onPreviousPage,
            modifier = Modifier.testTag("btn_universal_prev_page")
        )

        Surface(
            color = VexoraNeonViolet.copy(alpha = 0.24f),
            shape = CircleShape,
            border = androidx.compose.foundation.BorderStroke(1.dp, VexoraNeonViolet)
        ) {
            Text(
                text = "Página $currentPage",
                style = MaterialTheme.typography.titleSmall,
                color = VexoraTextPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        NeonOutlinedButton(
            text = "SIGUIENTE",
            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            enabled = hasResults && !isLoading,
            onClick = onNextPage,
            modifier = Modifier.testTag("btn_universal_next_page")
        )
    }
}

@Composable
private fun SeekeeSearchField(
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
                text = "Película, serie, ESPN, deportes, canal IPTV o país...",
                color = VexoraTextMuted
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = VexoraCyanGlow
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
            focusedBorderColor = VexoraCyanGlow,
            unfocusedBorderColor = VexoraNeonViolet.copy(alpha = 0.7f),
            focusedTextColor = VexoraTextPrimary,
            unfocusedTextColor = VexoraTextPrimary,
            cursorColor = VexoraCyanGlow
        ),
        modifier = modifier.testTag("seekee_search_input")
    )
}

@Composable
private fun UniversalCategoryChip(
    type: UniversalContentType,
    selected: Boolean,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val bg = if (selected) {
        Brush.horizontalGradient(listOf(VexoraNeonViolet, VexoraBlueDeep))
    } else {
        Brush.horizontalGradient(listOf(VexoraSurfaceElevated, VexoraSurface))
    }

    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("universal_cat_${type.name.lowercase()}")
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(
                width = if (isFocused) 1.8.dp else 1.dp,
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
            imageVector = typeIcon(type),
            contentDescription = null,
            tint = if (selected) Color.White else VexoraTextSecondary,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = type.label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else VexoraTextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

private fun typeIcon(type: UniversalContentType): ImageVector = when (type) {
    UniversalContentType.ALL -> Icons.Filled.GridView
    UniversalContentType.MOVIES -> Icons.Filled.Movie
    UniversalContentType.SERIES -> Icons.Filled.Tv
    UniversalContentType.SPORTS -> Icons.Filled.SportsSoccer
    UniversalContentType.LIVE_TV -> Icons.Filled.LiveTv
    UniversalContentType.PLAYLISTS -> Icons.Filled.PlaylistPlay
}
