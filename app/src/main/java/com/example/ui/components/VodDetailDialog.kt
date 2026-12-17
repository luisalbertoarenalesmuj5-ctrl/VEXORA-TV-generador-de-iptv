package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.PlayableSourceOption
import com.example.data.model.SeriesEpisode
import com.example.data.model.UniversalContentType
import com.example.data.model.UniversalSearchItem
import com.example.ui.theme.VexoraBlueDeep
import com.example.ui.theme.VexoraCardBorder
import com.example.ui.theme.VexoraCardBorderBright
import com.example.ui.theme.VexoraCyanGlow
import com.example.ui.theme.VexoraDeepSpace
import com.example.ui.theme.VexoraNeonViolet
import com.example.ui.theme.VexoraStatusActive
import com.example.ui.theme.VexoraSurface
import com.example.ui.theme.VexoraSurfaceElevated
import com.example.ui.theme.VexoraTextMuted
import com.example.ui.theme.VexoraTextPrimary
import com.example.ui.theme.VexoraTextSecondary
import com.example.ui.viewmodel.EpisodeSourcesLookupState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VodDetailDialog(
    item: UniversalSearchItem,
    episodeLookup: EpisodeSourcesLookupState?,
    onDismiss: () -> Unit,
    onPlaySource: (title: String, subtitle: String, posterUrl: String?, source: PlayableSourceOption) -> Unit,
    onCopyUrl: (String) -> Unit,
    onOpenPageUrl: (String) -> Unit,
    onRefreshSources: (UniversalSearchItem) -> Unit,
    onSearchEpisodeSources: (seriesTitle: String, episode: SeriesEpisode) -> Unit
) {
    var selectedSeasonNumber by remember(item.id, item.seasons.size) {
        mutableIntStateOf(item.seasons.firstOrNull()?.seasonNumber ?: 1)
    }
    var selectedSourcePageIndex by remember(item.id, item.playableSources.size) {
        mutableIntStateOf(0)
    }
    var showAllSources by remember(item.id) { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 720.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(VexoraSurface)
                .border(1.5.dp, VexoraCardBorderBright, RoundedCornerShape(24.dp))
                .padding(18.dp)
                .testTag("vod_detail_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Header with Cover + Metadata + Close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 92.dp, height = 132.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(VexoraNeonViolet.copy(alpha = 0.25f), VexoraDeepSpace)
                                )
                            )
                            .border(1.dp, VexoraCardBorderBright, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!item.posterUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = item.posterUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                        } else {
                            Icon(
                                imageVector = if (item.contentType == UniversalContentType.SERIES) Icons.Filled.Tv else Icons.Filled.Movie,
                                contentDescription = null,
                                tint = VexoraCyanGlow,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = VexoraTextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = VexoraCyanGlow
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = VexoraNeonViolet.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = item.contentType.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VexoraTextPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            item.genres.take(3).forEach { genre ->
                                Surface(
                                    color = VexoraSurfaceElevated,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = genre,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VexoraTextSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Fuente: ${item.sourceName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = VexoraTextMuted
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cerrar ficha",
                            tint = VexoraTextSecondary
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = VexoraTextSecondary
                )

                if (!item.pageUrl.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(VexoraDeepSpace)
                            .border(1.dp, VexoraNeonViolet.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = null,
                                tint = VexoraCyanGlow,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "URL de página (Origen Seekee)",
                                style = MaterialTheme.typography.labelMedium,
                                color = VexoraTextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = item.pageUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = VexoraCyanGlow,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NeonOutlinedButton(
                                text = "COPIAR PÁGINA",
                                icon = Icons.Filled.ContentCopy,
                                onClick = { onCopyUrl(item.pageUrl) }
                            )
                            NeonOutlinedButton(
                                text = "ABRIR PÁGINA",
                                icon = Icons.AutoMirrored.Filled.OpenInNew,
                                accentColor = VexoraNeonViolet.copy(alpha = 0.7f),
                                onClick = { onOpenPageUrl(item.pageUrl) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = VexoraCardBorder)
                Spacer(Modifier.height(14.dp))

                // Authorized Playable Sources Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Fuentes de reproducción autorizadas",
                        style = MaterialTheme.typography.titleMedium,
                        color = VexoraTextPrimary
                    )
                    IconButton(
                        onClick = { onRefreshSources(item) },
                        enabled = !item.isLoadingDetails
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Actualizar y verificar fuentes",
                            tint = VexoraCyanGlow
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (item.isLoadingDetails) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(VexoraDeepSpace)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = VexoraNeonViolet,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Consultando fuentes públicas y verificando formatos compatibles...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VexoraTextPrimary
                        )
                    }
                } else if (item.playableSources.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(VexoraDeepSpace)
                            .border(1.dp, VexoraCardBorder, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "No se detectaron streams públicos directos abiertos para este título.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VexoraTextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (item.contentType == UniversalContentType.SERIES) {
                                "VEXORA TV solo reproduce fuentes públicas autorizadas (Archive.org / IPTV-org). Puedes buscar fuentes individuales por episodio abajo."
                            } else {
                                "VEXORA TV no genera enlaces inventados ni usa fuentes protegidas o privadas."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = VexoraTextSecondary
                        )
                    }
                } else {
                    val safeSourceIndex = selectedSourcePageIndex.coerceIn(0, item.playableSources.lastIndex)
                    if (item.playableSources.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showAllSources) {
                                    "Mostrando ${item.playableSources.size} fuentes"
                                } else {
                                    "URL ${safeSourceIndex + 1} de ${item.playableSources.size} (1 por página)"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = VexoraCyanGlow
                            )
                            FilterChip(
                                selected = showAllSources,
                                onClick = { showAllSources = !showAllSources },
                                label = {
                                    Text(
                                        text = if (showAllSources) "1 por página" else "Ver todas",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }

                    if (showAllSources || item.playableSources.size == 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            item.playableSources.forEach { src ->
                                SourceOptionRow(
                                    source = src,
                                    onPlay = {
                                        onDismiss()
                                        onPlaySource(item.title, item.subtitle, item.posterUrl, src)
                                    },
                                    onCopy = { onCopyUrl(src.url) },
                                    onOpenPageUrl = onOpenPageUrl
                                )
                            }
                        }
                    } else {
                        val activeSource = item.playableSources[safeSourceIndex]
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SourceOptionRow(
                                source = activeSource,
                                onPlay = {
                                    onDismiss()
                                    onPlaySource(item.title, item.subtitle, item.posterUrl, activeSource)
                                },
                                onCopy = { onCopyUrl(activeSource.url) },
                                onOpenPageUrl = onOpenPageUrl
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NeonOutlinedButton(
                                    text = "ANTERIOR",
                                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    enabled = safeSourceIndex > 0,
                                    onClick = { selectedSourcePageIndex = (safeSourceIndex - 1).coerceAtLeast(0) }
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    item.playableSources.forEachIndexed { idx, _ ->
                                        FilterChip(
                                            selected = idx == safeSourceIndex,
                                            onClick = { selectedSourcePageIndex = idx },
                                            label = { Text("${idx + 1}") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = VexoraNeonViolet.copy(alpha = 0.35f),
                                                selectedLabelColor = Color.White,
                                                containerColor = VexoraDeepSpace,
                                                labelColor = VexoraTextSecondary
                                            ),
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        )
                                    }
                                }
                                NeonOutlinedButton(
                                    text = "SIGUIENTE",
                                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    enabled = safeSourceIndex < item.playableSources.lastIndex,
                                    onClick = {
                                        selectedSourcePageIndex = (safeSourceIndex + 1).coerceAtMost(item.playableSources.lastIndex)
                                    }
                                )
                            }
                        }
                    }
                }

                // Seasons & Episodes Section (for Series)
                if (item.seasons.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = VexoraCardBorder)
                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = "Temporadas y Episodios (${item.seasons.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = VexoraTextPrimary
                    )
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item.seasons.forEach { season ->
                            val selected = season.seasonNumber == selectedSeasonNumber
                            FilterChip(
                                selected = selected,
                                onClick = { selectedSeasonNumber = season.seasonNumber },
                                label = {
                                    Text(
                                        text = "Temporada ${season.seasonNumber}",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VexoraNeonViolet.copy(alpha = 0.35f),
                                    selectedLabelColor = Color.White,
                                    containerColor = VexoraDeepSpace,
                                    labelColor = VexoraTextSecondary
                                ),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }

                    // Active Episode Lookup Result Panel
                    if (episodeLookup != null) {
                        Spacer(Modifier.height(10.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(VexoraBlueDeep.copy(alpha = 0.16f))
                                .border(1.dp, VexoraCyanGlow.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "Fuentes para T${episodeLookup.episode.seasonNumber}•E${episodeLookup.episode.episodeNumber}: ${episodeLookup.episode.title}",
                                style = MaterialTheme.typography.titleSmall,
                                color = VexoraCyanGlow
                            )
                            Spacer(Modifier.height(8.dp))
                            when {
                                episodeLookup.isSearching -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(
                                            color = VexoraCyanGlow,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "Buscando y verificando enlaces públicos autorizados...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = VexoraTextPrimary
                                        )
                                    }
                                }
                                episodeLookup.error != null -> {
                                    Text(
                                        text = episodeLookup.error,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VexoraTextSecondary
                                    )
                                }
                                else -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        episodeLookup.sources.forEach { epSource ->
                                            SourceOptionRow(
                                                source = epSource,
                                                onPlay = {
                                                    onDismiss()
                                                    onPlaySource(
                                                        "${item.title} • E${episodeLookup.episode.episodeNumber}",
                                                        episodeLookup.episode.title,
                                                        episodeLookup.episode.thumbnailUrl ?: item.posterUrl,
                                                        epSource
                                                    )
                                                },
                                                onCopy = { onCopyUrl(epSource.url) },
                                                onOpenPageUrl = onOpenPageUrl
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    val currentSeason = item.seasons.firstOrNull { it.seasonNumber == selectedSeasonNumber }
                    val episodes = currentSeason?.episodes.orEmpty()
                    if (episodes.isEmpty()) {
                        Text(
                            text = "No hay episodios listados para esta temporada.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VexoraTextSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            episodes.forEach { ep ->
                                EpisodeRowCard(
                                    episode = ep,
                                    onSearchSources = { onSearchEpisodeSources(item.title, ep) },
                                    onOpenPageUrl = onOpenPageUrl
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourceOptionRow(
    source: PlayableSourceOption,
    onPlay: () -> Unit,
    onCopy: () -> Unit,
    onOpenPageUrl: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(VexoraSurfaceElevated)
            .border(1.dp, VexoraCardBorder, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = source.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = VexoraTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val infoLine = listOfNotNull(
                    source.sourceProvider,
                    source.sizeLabel,
                    source.verificationDetail
                ).joinToString(" • ")
                Text(
                    text = infoLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = VexoraTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            VerificationStatusChip(
                status = source.verificationStatus,
                latencyMs = source.latencyMs
            )
        }

        if (!source.pageUrl.isNullOrBlank() && source.pageUrl != source.url) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Página: ${source.pageUrl}",
                style = MaterialTheme.typography.labelSmall,
                color = VexoraTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = source.url,
            style = MaterialTheme.typography.bodySmall,
            color = VexoraCyanGlow,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NeonGlowButton(
                text = "REPRODUCIR",
                icon = Icons.Filled.PlayArrow,
                onClick = onPlay
            )
            NeonOutlinedButton(
                text = "COPIAR URL",
                icon = Icons.Filled.ContentCopy,
                onClick = onCopy
            )
            if (!source.pageUrl.isNullOrBlank()) {
                NeonOutlinedButton(
                    text = "ABRIR PÁGINA",
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    accentColor = VexoraNeonViolet.copy(alpha = 0.65f),
                    onClick = { onOpenPageUrl(source.pageUrl) }
                )
            }
        }
    }
}

@Composable
private fun EpisodeRowCard(
    episode: SeriesEpisode,
    onSearchSources: () -> Unit,
    onOpenPageUrl: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(VexoraDeepSpace)
            .border(1.dp, VexoraCardBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onSearchSources)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!episode.thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = episode.thumbnailUrl,
                contentDescription = episode.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 96.dp, height = 62.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "T${episode.seasonNumber}•E${episode.episodeNumber} — ${episode.title}",
                style = MaterialTheme.typography.titleSmall,
                color = VexoraTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = listOfNotNull(
                episode.airDate,
                episode.runtimeMinutes?.let { "$it min" }
            ).joinToString(" • ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = VexoraStatusActive
                )
            }
            if (!episode.pageUrl.isNullOrBlank()) {
                Text(
                    text = episode.pageUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = VexoraCyanGlow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = episode.overview,
                style = MaterialTheme.typography.bodySmall,
                color = VexoraTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(4.dp))
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NeonOutlinedButton(
                text = "FUENTES",
                icon = Icons.Filled.Search,
                accentColor = VexoraNeonViolet.copy(alpha = 0.7f),
                onClick = onSearchSources
            )
            if (!episode.pageUrl.isNullOrBlank()) {
                IconButton(onClick = { onOpenPageUrl(episode.pageUrl) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Abrir página del episodio",
                        tint = VexoraCyanGlow
                    )
                }
            }
        }
    }
}
