package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ImportedPlaylistEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.IptvCategory
import com.example.data.model.IptvFormat
import com.example.data.model.IptvSearchResult
import com.example.ui.components.ChannelArtworkBadge
import com.example.ui.components.NeonGlowButton
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.theme.VexoraBlueDeep
import com.example.ui.theme.VexoraCardBorder
import com.example.ui.theme.VexoraCardBorderBright
import com.example.ui.theme.VexoraCyanGlow
import com.example.ui.theme.VexoraNeonViolet
import com.example.ui.theme.VexoraStatusActive
import com.example.ui.theme.VexoraSurface
import com.example.ui.theme.VexoraSurfaceElevated
import com.example.ui.theme.VexoraTextMuted
import com.example.ui.theme.VexoraTextPrimary
import com.example.ui.theme.VexoraTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    activeVerifiedStreams: List<IptvSearchResult>,
    importedPlaylists: List<ImportedPlaylistEntity>,
    watchHistory: List<WatchHistoryEntity>,
    favoritesCount: Int,
    onNavigateToGenerator: () -> Unit,
    onQuickCategorySearch: (IptvCategory) -> Unit,
    onOpenImportDialog: () -> Unit,
    onPlayResult: (IptvSearchResult) -> Unit,
    onPlayHistoryItem: (WatchHistoryEntity) -> Unit,
    onClearWatchHistory: () -> Unit,
    onOpenPlaylistInLiveTv: (ImportedPlaylistEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                VexoraNeonViolet.copy(alpha = 0.25f),
                                VexoraBlueDeep.copy(alpha = 0.22f),
                                VexoraSurface
                            )
                        )
                    )
                    .border(1.5.dp, VexoraCardBorderBright, RoundedCornerShape(22.dp))
                    .padding(20.dp)
            ) {
                Column {
                    Text(
                        text = "Bienvenido a VEXORA TV",
                        style = MaterialTheme.typography.headlineMedium,
                        color = VexoraTextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Busca URLs IPTV M3U y M3U8 públicas autorizadas, verifica su estado HTTP en tiempo real y reprodúcelas al instante con AndroidX Media3.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = VexoraTextSecondary
                    )
                    Spacer(Modifier.height(16.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeonGlowButton(
                            text = "IR AL GENERADOR IPTV",
                            icon = Icons.Filled.Search,
                            onClick = onNavigateToGenerator,
                            modifier = Modifier.testTag("home_btn_generator")
                        )
                        NeonOutlinedButton(
                            text = "IMPORTAR LISTA M3U",
                            icon = Icons.Filled.AddLink,
                            accentColor = VexoraCyanGlow.copy(alpha = 0.7f),
                            onClick = onOpenImportDialog
                        )
                    }
                }
            }
        }

        item(key = "stats") {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeStatCard(
                    title = "Activas verificadas",
                    value = activeVerifiedStreams.size.toString(),
                    accent = VexoraStatusActive,
                    modifier = Modifier.weight(1f, fill = false)
                )
                HomeStatCard(
                    title = "Listas importadas",
                    value = importedPlaylists.size.toString(),
                    accent = VexoraCyanGlow,
                    modifier = Modifier.weight(1f, fill = false)
                )
                HomeStatCard(
                    title = "Mis favoritos",
                    value = favoritesCount.toString(),
                    accent = VexoraNeonViolet,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }

        item(key = "quick_regions") {
            Column {
                Text(
                    text = "Explorar fuentes públicas por región o tema",
                    style = MaterialTheme.typography.titleLarge,
                    color = VexoraTextPrimary
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        IptvCategory.GUATEMALA,
                        IptvCategory.MEXICO,
                        IptvCategory.LATINOAMERICA,
                        IptvCategory.DEPORTES,
                        IptvCategory.PELICULAS,
                        IptvCategory.SERIES
                    ).forEach { cat ->
                        NeonOutlinedButton(
                            text = cat.label,
                            icon = Icons.Filled.Public,
                            accentColor = VexoraNeonViolet.copy(alpha = 0.55f),
                            onClick = { onQuickCategorySearch(cat) }
                        )
                    }
                }
            }
        }

        if (watchHistory.isNotEmpty()) {
            item(key = "watch_history_section") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Vistos recientemente",
                            style = MaterialTheme.typography.titleLarge,
                            color = VexoraTextPrimary
                        )
                        androidx.compose.material3.IconButton(onClick = onClearWatchHistory) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = "Limpiar historial reciente",
                                tint = VexoraTextMuted
                            )
                        }
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(watchHistory, key = { "hist_${it.url}" }) { entry ->
                            Row(
                                modifier = Modifier
                                    .width(240.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(VexoraSurfaceElevated)
                                    .border(1.dp, VexoraCardBorderBright, RoundedCornerShape(16.dp))
                                    .clickable { onPlayHistoryItem(entry) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ChannelArtworkBadge(
                                    logoUrl = entry.logoUrl,
                                    format = IptvFormat.fromUrl(entry.url),
                                    isPlaylist = false
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = VexoraTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = entry.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VexoraCyanGlow,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (activeVerifiedStreams.isNotEmpty()) {
            item(key = "verified_header") {
                Text(
                    text = "Canales y listas verificadas en esta sesión",
                    style = MaterialTheme.typography.titleLarge,
                    color = VexoraTextPrimary
                )
            }
            items(activeVerifiedStreams.take(6), key = { "home_${it.id}" }) { stream ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(VexoraSurfaceElevated)
                        .border(1.dp, VexoraCardBorder, RoundedCornerShape(16.dp))
                        .clickable { onPlayResult(stream) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChannelArtworkBadge(
                        logoUrl = stream.logoUrl,
                        format = stream.format,
                        isPlaylist = stream.isPlaylist
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stream.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = VexoraTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${stream.countryName} • ${stream.verificationDetail}",
                            style = MaterialTheme.typography.labelMedium,
                            color = VexoraStatusActive,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Probar ${stream.name}",
                        tint = VexoraNeonViolet,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }

        if (importedPlaylists.isNotEmpty()) {
            item(key = "imported_header") {
                Text(
                    text = "Tus listas M3U importadas",
                    style = MaterialTheme.typography.titleLarge,
                    color = VexoraTextPrimary
                )
            }
            items(importedPlaylists, key = { "imp_${it.id}" }) { playlist ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(VexoraSurface)
                        .border(1.dp, VexoraCardBorderBright, RoundedCornerShape(16.dp))
                        .clickable { onOpenPlaylistInLiveTv(playlist) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlaylistPlay,
                        contentDescription = null,
                        tint = VexoraCyanGlow,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = VexoraTextPrimary
                        )
                        Text(
                            text = "${playlist.channelCount} canales • ${playlist.sourceUrl}",
                            style = MaterialTheme.typography.labelMedium,
                            color = VexoraTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    NeonGlowButton(
                        text = "VER",
                        onClick = { onOpenPlaylistInLiveTv(playlist) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeStatCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(VexoraSurface)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = accent
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = VexoraTextSecondary
        )
    }
}
