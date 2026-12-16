package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ImportedPlaylistEntity
import com.example.data.model.ParsedM3uChannel
import com.example.data.model.VerificationStatus
import com.example.ui.components.ChannelArtworkBadge
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.components.SignalStrengthMeter
import com.example.ui.components.VerificationStatusChip
import com.example.ui.theme.VexoraCardBorder
import com.example.ui.theme.VexoraCyanGlow
import com.example.ui.theme.VexoraDeepSpace
import com.example.ui.theme.VexoraNeonViolet
import com.example.ui.theme.VexoraStatusActive
import com.example.ui.theme.VexoraSurface
import com.example.ui.theme.VexoraSurfaceElevated
import com.example.ui.theme.VexoraTextPrimary
import com.example.ui.theme.VexoraTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveChannelBrowserScreen(
    sectionTitle: String,
    listTitle: String,
    channels: List<ParsedM3uChannel>,
    isLoading: Boolean,
    isVerifying: Boolean,
    filterQuery: String,
    selectedGroup: String,
    onlyActive: Boolean,
    favoriteUrls: Set<String>,
    importedPlaylists: List<ImportedPlaylistEntity>,
    onFilterChange: (String) -> Unit,
    onSelectGroup: (String) -> Unit,
    onToggleOnlyActive: (Boolean) -> Unit,
    onVerifyVisible: (List<ParsedM3uChannel>) -> Unit,
    onPlayChannel: (ParsedM3uChannel, List<ParsedM3uChannel>) -> Unit,
    onCopyUrl: (String) -> Unit,
    onToggleFavoriteChannel: (ParsedM3uChannel) -> Unit,
    onSelectImportedPlaylist: (ImportedPlaylistEntity) -> Unit,
    onOpenImportDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val availableGroups = remember(channels) {
        val groups = channels.map { it.groupTitle.ifBlank { "General" } }.distinct().take(15)
        listOf("Todos") + groups
    }

    val filtered = remember(channels, filterQuery, selectedGroup, onlyActive) {
        channels.filter { ch ->
            val matchesGroup = selectedGroup == "Todos" || ch.groupTitle.equals(selectedGroup, ignoreCase = true)
            val matchesText = filterQuery.isBlank() ||
                ch.name.contains(filterQuery, ignoreCase = true) ||
                ch.groupTitle.contains(filterQuery, ignoreCase = true)
            val matchesActive = !onlyActive || ch.verificationStatus == VerificationStatus.ACTIVE
            matchesGroup && matchesText && matchesActive
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("live_channel_browser"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "live_header") {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = VexoraTextPrimary
                    )
                    Text(
                        text = "$listTitle • ${filtered.size} canales disponibles",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VexoraCyanGlow
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (channels.isNotEmpty()) {
                        FilterChip(
                            selected = onlyActive,
                            onClick = { onToggleOnlyActive(!onlyActive) },
                            label = { Text("Activos", style = MaterialTheme.typography.labelMedium) },
                            leadingIcon = if (onlyActive) {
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
                                containerColor = VexoraSurface,
                                labelColor = VexoraTextSecondary
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                    if (filtered.isNotEmpty()) {
                        NeonOutlinedButton(
                            text = if (isVerifying) "Verificando..." else "Verificar visibles",
                            icon = Icons.Filled.VerifiedUser,
                            accentColor = VexoraStatusActive.copy(alpha = 0.7f),
                            textColor = VexoraStatusActive,
                            enabled = !isVerifying,
                            onClick = { onVerifyVisible(filtered) }
                        )
                    }
                    NeonOutlinedButton(
                        text = "Importar M3U",
                        icon = Icons.Filled.AddLink,
                        onClick = onOpenImportDialog
                    )
                }
            }
        }

        if (importedPlaylists.isNotEmpty()) {
            item(key = "imported_switcher") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Listas importadas:",
                        style = MaterialTheme.typography.labelMedium,
                        color = VexoraTextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        importedPlaylists.forEach { playlist ->
                            NeonOutlinedButton(
                                text = "${playlist.name} (${playlist.channelCount})",
                                icon = Icons.Filled.PlaylistPlay,
                                accentColor = VexoraCyanGlow.copy(alpha = 0.6f),
                                onClick = { onSelectImportedPlaylist(playlist) }
                            )
                        }
                    }
                }
            }
        }

        item(key = "live_filter") {
            OutlinedTextField(
                value = filterQuery,
                onValueChange = onFilterChange,
                placeholder = { Text("Filtrar canal por nombre o grupo...") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = VexoraNeonViolet)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = VexoraDeepSpace,
                    unfocusedContainerColor = VexoraDeepSpace,
                    focusedBorderColor = VexoraNeonViolet,
                    unfocusedBorderColor = VexoraCardBorder,
                    focusedTextColor = VexoraTextPrimary,
                    unfocusedTextColor = VexoraTextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (availableGroups.size > 2) {
            item(key = "group_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableGroups.forEach { group ->
                        val selected = group == selectedGroup
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectGroup(group) },
                            label = { Text(group, style = MaterialTheme.typography.labelMedium) },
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
        }

        if (isLoading) {
            item(key = "live_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = VexoraNeonViolet)
                }
            }
        } else if (filtered.isEmpty()) {
            item(key = "live_empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(VexoraSurface)
                        .border(1.dp, VexoraCardBorder, RoundedCornerShape(16.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.LiveTv,
                        contentDescription = null,
                        tint = VexoraNeonViolet,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "No se encontraron canales en esta vista",
                        style = MaterialTheme.typography.titleMedium,
                        color = VexoraTextPrimary
                    )
                }
            }
        } else {
            items(filtered.take(120), key = { "${it.id}_${it.name}" }) { channel ->
                var isFocused by remember { mutableStateOf(false) }
                val isFav = favoriteUrls.contains(channel.streamUrl)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(VexoraSurfaceElevated)
                        .border(
                            width = if (isFocused) 1.8.dp else 1.dp,
                            color = if (isFocused) VexoraCyanGlow else VexoraCardBorder,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .onFocusChanged { isFocused = it.isFocused }
                        .focusable()
                        .clickable { onPlayChannel(channel, filtered) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChannelArtworkBadge(
                        logoUrl = channel.logoUrl,
                        format = channel.format,
                        isPlaylist = false
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = VexoraTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(channel.groupTitle)
                                if (!channel.quality.isNullOrBlank()) append(" • ${channel.quality}")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = VexoraTextSecondary,
                            maxLines = 1
                        )
                        if (channel.verificationStatus != VerificationStatus.PENDING) {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VerificationStatusChip(
                                    status = channel.verificationStatus,
                                    latencyMs = channel.latencyMs
                                )
                                SignalStrengthMeter(
                                    latencyMs = channel.latencyMs,
                                    status = channel.verificationStatus
                                )
                            }
                        }
                    }
                    IconButton(onClick = { onCopyUrl(channel.streamUrl) }) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copiar URL ${channel.name}",
                            tint = VexoraTextSecondary
                        )
                    }
                    IconButton(onClick = { onToggleFavoriteChannel(channel) }) {
                        Icon(
                            imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isFav) "Quitar favorito" else "Guardar favorito",
                            tint = if (isFav) VexoraNeonViolet else VexoraTextSecondary
                        )
                    }
                    IconButton(onClick = { onPlayChannel(channel, filtered) }) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Reproducir ${channel.name}",
                            tint = VexoraCyanGlow
                        )
                    }
                }
            }
        }
    }
}
