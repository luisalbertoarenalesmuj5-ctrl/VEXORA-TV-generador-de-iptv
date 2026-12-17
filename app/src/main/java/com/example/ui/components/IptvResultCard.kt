package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.IptvSearchResult
import com.example.data.model.VerificationStatus
import com.example.ui.theme.VexoraCardBorder
import com.example.ui.theme.VexoraCardBorderBright
import com.example.ui.theme.VexoraCyanGlow
import com.example.ui.theme.VexoraElectricBlue
import com.example.ui.theme.VexoraNeonViolet
import com.example.ui.theme.VexoraStatusActive
import com.example.ui.theme.VexoraStatusInactive
import com.example.ui.theme.VexoraSurface
import com.example.ui.theme.VexoraSurfaceElevated
import com.example.ui.theme.VexoraTextMuted
import com.example.ui.theme.VexoraTextPrimary
import com.example.ui.theme.VexoraTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IptvResultCard(
    item: IptvSearchResult,
    onCopyUrl: (IptvSearchResult) -> Unit,
    onTestIptv: (IptvSearchResult) -> Unit,
    onRefresh: (IptvSearchResult) -> Unit,
    onViewInfo: (IptvSearchResult) -> Unit,
    onToggleFavorite: (IptvSearchResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val cardBorder = when (item.verificationStatus) {
        VerificationStatus.ACTIVE -> Brush.linearGradient(
            listOf(VexoraStatusActive.copy(alpha = 0.55f), VexoraElectricBlue.copy(alpha = 0.45f))
        )
        VerificationStatus.INACTIVE -> Brush.linearGradient(
            listOf(VexoraStatusInactive.copy(alpha = 0.45f), VexoraCardBorder)
        )
        else -> Brush.linearGradient(
            listOf(VexoraCardBorderBright.copy(alpha = 0.7f), VexoraCardBorder)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("iptv_result_card_${item.id}")
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(VexoraSurfaceElevated.copy(alpha = 0.92f), VexoraSurface.copy(alpha = 0.96f))
                )
            )
            .border(1.2.dp, cardBorder, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header row: Channel Logo / Format Badge + Title + Favorite
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChannelArtworkBadge(
                    logoUrl = item.logoUrl,
                    format = item.format,
                    isPlaylist = item.isPlaylist
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = VexoraTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = item.url,
                        style = MaterialTheme.typography.bodySmall,
                        color = VexoraCyanGlow.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { onToggleFavorite(item) },
                    modifier = Modifier.testTag("favorite_btn_${item.id}")
                ) {
                    Icon(
                        imageVector = if (item.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (item.isFavorite) "Quitar de favoritos" else "Agregar a favoritos",
                        tint = if (item.isFavorite) VexoraNeonViolet else VexoraTextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Metadata row: Status, Signal Meter, Country, Format, Quality (if available), Channels
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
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

                MetadataPill(
                    icon = Icons.Filled.Public,
                    text = item.countryName
                )

                val primaryTag = item.categories.firstOrNull { it.isNotBlank() }
                if (!primaryTag.isNullOrBlank()) {
                    MetadataPill(
                        text = primaryTag.replaceFirstChar { c -> c.uppercase() }
                    )
                }

                MetadataPill(
                    text = "Formato: ${item.format.badge}"
                )

                val qualityLabel = item.detectedResolutions.firstOrNull() ?: item.quality
                if (!qualityLabel.isNullOrBlank()) {
                    MetadataPill(
                        icon = Icons.Filled.Hd,
                        text = qualityLabel,
                        highlight = true
                    )
                }

                if (item.channelCount != null && item.channelCount > 0) {
                    MetadataPill(
                        text = "${item.channelCount}+ canales"
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = "${item.sourceName} • ${item.verificationDetail}",
                style = MaterialTheme.typography.labelMedium,
                color = VexoraTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(12.dp))

            // 4 Functional Action Buttons: COPIAR URL, PROBAR IPTV, ACTUALIZAR, VER INFORMACIÓN
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeonOutlinedButton(
                    text = "COPIAR URL",
                    icon = Icons.Filled.ContentCopy,
                    onClick = { onCopyUrl(item) },
                    modifier = Modifier.testTag("btn_copy_${item.id}")
                )

                NeonGlowButton(
                    text = "PROBAR IPTV",
                    icon = Icons.Filled.PlayArrow,
                    onClick = { onTestIptv(item) },
                    modifier = Modifier.testTag("btn_test_${item.id}")
                )

                NeonOutlinedButton(
                    text = "ACTUALIZAR",
                    icon = Icons.Filled.Refresh,
                    accentColor = VexoraElectricBlue.copy(alpha = 0.6f),
                    enabled = item.verificationStatus != VerificationStatus.VERIFYING,
                    onClick = { onRefresh(item) },
                    modifier = Modifier.testTag("btn_refresh_${item.id}")
                )

                NeonOutlinedButton(
                    text = "VER INFORMACIÓN",
                    icon = Icons.Filled.Info,
                    accentColor = VexoraNeonViolet.copy(alpha = 0.6f),
                    onClick = { onViewInfo(item) },
                    modifier = Modifier.testTag("btn_info_${item.id}")
                )
            }
        }
    }
}

@Composable
private fun MetadataPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    highlight: Boolean = false
) {
    Surface(
        color = if (highlight) VexoraNeonViolet.copy(alpha = 0.16f) else VexoraSurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (highlight) VexoraNeonViolet.copy(alpha = 0.55f) else VexoraCardBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlight) VexoraNeonViolet else VexoraTextSecondary,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = if (highlight) VexoraTextPrimary else VexoraTextSecondary,
                fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}
