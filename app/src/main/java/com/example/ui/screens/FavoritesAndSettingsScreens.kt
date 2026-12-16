package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FavoriteChannelEntity
import com.example.data.local.ImportedPlaylistEntity
import com.example.data.local.VexoraSettings
import com.example.ui.components.NeonGlowButton
import com.example.ui.theme.VexoraCardBorder
import com.example.ui.theme.VexoraCardBorderBright
import com.example.ui.theme.VexoraCyanGlow
import com.example.ui.theme.VexoraElectricBlue
import com.example.ui.theme.VexoraNeonViolet
import com.example.ui.theme.VexoraStatusActive
import com.example.ui.theme.VexoraSurface
import com.example.ui.theme.VexoraSurfaceElevated
import com.example.ui.theme.VexoraTextMuted
import com.example.ui.theme.VexoraTextPrimary
import com.example.ui.theme.VexoraTextSecondary

@Composable
fun FavoritesScreen(
    favorites: List<FavoriteChannelEntity>,
    onPlayFavorite: (FavoriteChannelEntity) -> Unit,
    onCopyUrl: (String) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onNavigateToGenerator: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("favorites_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "fav_header") {
            Text(
                text = "Mis Favoritos (${favorites.size})",
                style = MaterialTheme.typography.headlineMedium,
                color = VexoraTextPrimary
            )
            Text(
                text = "Canales y listas IPTV guardadas localmente en VEXORA TV.",
                style = MaterialTheme.typography.bodyMedium,
                color = VexoraTextSecondary
            )
        }

        if (favorites.isEmpty()) {
            item(key = "fav_empty") {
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
                        imageVector = Icons.Filled.FavoriteBorder,
                        contentDescription = null,
                        tint = VexoraNeonViolet,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Aún no tienes favoritos guardados",
                        style = MaterialTheme.typography.titleMedium,
                        color = VexoraTextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Toca el corazón en cualquier canal o lista del Generador IPTV para guardarlo aquí.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VexoraTextSecondary
                    )
                    Spacer(Modifier.height(14.dp))
                    NeonGlowButton(
                        text = "EXPLORAR GENERADOR IPTV",
                        icon = Icons.Filled.Search,
                        onClick = onNavigateToGenerator
                    )
                }
            }
        } else {
            items(favorites, key = { it.url }) { fav ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(VexoraSurfaceElevated)
                        .border(1.dp, VexoraCardBorderBright, RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tv,
                        contentDescription = null,
                        tint = VexoraNeonViolet,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fav.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = VexoraTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${fav.countryName} • ${fav.formatBadge} • ${fav.categoryLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = VexoraTextSecondary
                        )
                        Text(
                            text = fav.url,
                            style = MaterialTheme.typography.bodySmall,
                            color = VexoraCyanGlow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onCopyUrl(fav.url) }) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copiar URL",
                            tint = VexoraTextSecondary
                        )
                    }
                    IconButton(onClick = { onPlayFavorite(fav) }) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Probar ${fav.name}",
                            tint = VexoraStatusActive
                        )
                    }
                    IconButton(onClick = { onRemoveFavorite(fav.url) }) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Eliminar favorito",
                            tint = VexoraTextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: VexoraSettings,
    importedPlaylists: List<ImportedPlaylistEntity>,
    onToggleAutoVerify: (Boolean) -> Unit,
    onToggleHideInactive: (Boolean) -> Unit,
    onTimeoutChange: (Long) -> Unit,
    onOpenImportDialog: () -> Unit,
    onRefreshPlaylist: (ImportedPlaylistEntity) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onOpenPlaylistInLiveTv: (ImportedPlaylistEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "settings_title") {
            Text(
                text = "Configuración VEXORA TV",
                style = MaterialTheme.typography.headlineMedium,
                color = VexoraTextPrimary
            )
            Text(
                text = "Ajusta la verificación HTTP en tiempo real y gestiona tus listas M3U importadas.",
                style = MaterialTheme.typography.bodyMedium,
                color = VexoraTextSecondary
            )
        }

        item(key = "verification_prefs") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(VexoraSurface)
                    .border(1.dp, VexoraCardBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Verificación automática al buscar",
                            style = MaterialTheme.typography.titleSmall,
                            color = VexoraTextPrimary
                        )
                        Text(
                            text = "Comprueba cada URL y su contenido M3U/HLS al instante.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VexoraTextSecondary
                        )
                    }
                    Switch(
                        checked = settings.autoVerifyResults,
                        onCheckedChange = onToggleAutoVerify,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = VexoraNeonViolet
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ocultar enlaces caídos",
                            style = MaterialTheme.typography.titleSmall,
                            color = VexoraTextPrimary
                        )
                        Text(
                            text = "Muestra únicamente enlaces comprobados como activos o pendientes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VexoraTextSecondary
                        )
                    }
                    Switch(
                        checked = settings.hideInactiveLinks,
                        onCheckedChange = onToggleHideInactive,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = VexoraStatusActive
                        )
                    )
                }

                Column {
                    Text(
                        text = "Tiempo máximo de comprobación: ${settings.verificationTimeoutSeconds}s",
                        style = MaterialTheme.typography.titleSmall,
                        color = VexoraTextPrimary
                    )
                    Slider(
                        value = settings.verificationTimeoutSeconds.toFloat(),
                        onValueChange = { onTimeoutChange(it.toLong()) },
                        valueRange = 4f..15f,
                        steps = 10,
                        colors = SliderDefaults.colors(
                            thumbColor = VexoraCyanGlow,
                            activeTrackColor = VexoraNeonViolet
                        )
                    )
                }
            }
        }

        item(key = "m3u_management") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(VexoraSurface)
                    .border(1.dp, VexoraCardBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Listas M3U importadas (${importedPlaylists.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = VexoraTextPrimary
                    )
                    NeonGlowButton(
                        text = "IMPORTAR M3U",
                        icon = Icons.Filled.AddLink,
                        onClick = onOpenImportDialog
                    )
                }

                if (importedPlaylists.isEmpty()) {
                    Text(
                        text = "No hay listas M3U importadas todavía. Importa una URL o archivo .m3u desde aquí.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VexoraTextSecondary
                    )
                } else {
                    importedPlaylists.forEach { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(VexoraSurfaceElevated)
                                .clickable { onOpenPlaylistInLiveTv(playlist) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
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
                            if (playlist.sourceUrl.startsWith("http", ignoreCase = true)) {
                                IconButton(onClick = { onRefreshPlaylist(playlist) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Actualizar lista ${playlist.name}",
                                        tint = VexoraCyanGlow
                                    )
                                }
                            }
                            IconButton(onClick = { onDeletePlaylist(playlist.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Eliminar lista ${playlist.name}",
                                    tint = VexoraTextMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "sources_notice") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(VexoraSurfaceElevated)
                    .border(1.dp, VexoraElectricBlue.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = VexoraCyanGlow,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Fuentes Públicas Autorizadas",
                        style = MaterialTheme.typography.titleSmall,
                        color = VexoraTextPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "VEXORA TV consulta exclusivamente directorios abiertos y públicos sin requerir claves privadas: IPTV-org Public API (iptv-org.github.io/api) y Free-TV Public GitHub. Ninguna URL es inventada ni marcada como activa sin respuesta HTTP real y validación de contenido M3U/M3U8.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VexoraTextSecondary
                    )
                }
            }
        }
    }
}
