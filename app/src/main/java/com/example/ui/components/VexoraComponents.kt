package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.IptvFormat
import com.example.data.model.VerificationStatus
import com.example.ui.theme.VexoraBlueDeep
import com.example.ui.theme.VexoraCardBorder
import com.example.ui.theme.VexoraCardBorderBright
import com.example.ui.theme.VexoraCyanGlow
import com.example.ui.theme.VexoraDeepSpace
import com.example.ui.theme.VexoraElectricBlue
import com.example.ui.theme.VexoraNeonViolet
import com.example.ui.theme.VexoraSidebarBg
import com.example.ui.theme.VexoraStatusActive
import com.example.ui.theme.VexoraStatusActiveBg
import com.example.ui.theme.VexoraStatusInactive
import com.example.ui.theme.VexoraStatusInactiveBg
import com.example.ui.theme.VexoraStatusVerifying
import com.example.ui.theme.VexoraStatusVerifyingBg
import com.example.ui.theme.VexoraSurface
import com.example.ui.theme.VexoraSurfaceElevated
import com.example.ui.theme.VexoraTextMuted
import com.example.ui.theme.VexoraTextPrimary
import com.example.ui.theme.VexoraTextSecondary
import com.example.ui.theme.VexoraVioletDeep
import com.example.ui.theme.VexoraVoidBlack
import com.example.ui.viewmodel.VexoraSection

@Composable
fun VexoraBrandLogo(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (compact) Alignment.Start else Alignment.CenterHorizontally
    ) {
        if (compact) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.vexora_tv_icon_1797461861267),
                    contentDescription = "Logo VEXORA TV",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(
                            1.5.dp,
                            Brush.linearGradient(listOf(VexoraNeonViolet, VexoraElectricBlue)),
                            RoundedCornerShape(10.dp)
                        )
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = VexoraTextPrimary, fontWeight = FontWeight.ExtraBold)) {
                                append("VEXORA ")
                            }
                            withStyle(SpanStyle(color = VexoraNeonViolet, fontWeight = FontWeight.ExtraBold)) {
                                append("TV")
                            }
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Tu TV en un solo lugar",
                        style = MaterialTheme.typography.labelSmall,
                        color = VexoraTextSecondary
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .shadow(16.dp, RoundedCornerShape(18.dp), ambientColor = VexoraNeonViolet, spotColor = VexoraElectricBlue)
                    .clip(RoundedCornerShape(18.dp))
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(VexoraNeonViolet, VexoraCyanGlow)),
                        shape = RoundedCornerShape(18.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.vexora_tv_icon_1797461861267),
                    contentDescription = "Logo VEXORA TV",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = VexoraTextPrimary, fontWeight = FontWeight.ExtraBold)) {
                        append("VEXORA ")
                    }
                    withStyle(SpanStyle(color = VexoraNeonViolet, fontWeight = FontWeight.ExtraBold)) {
                        append("TV")
                    }
                },
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Tu TV en un solo lugar",
                style = MaterialTheme.typography.labelMedium,
                color = VexoraTextSecondary
            )
        }
    }
}

@Composable
fun NeonGlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
) {
    var isFocused by remember { mutableStateOf(false) }
    val gradient = Brush.horizontalGradient(
        colors = if (enabled) {
            listOf(VexoraNeonViolet, VexoraBlueDeep)
        } else {
            listOf(VexoraSurfaceElevated, VexoraSurfaceElevated)
        }
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .shadow(
                elevation = if (isFocused) 18.dp else 10.dp,
                shape = RoundedCornerShape(14.dp),
                ambientColor = VexoraNeonViolet,
                spotColor = VexoraElectricBlue
            )
            .clip(RoundedCornerShape(14.dp))
            .background(gradient)
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) VexoraCyanGlow else Color.White.copy(alpha = 0.22f),
                shape = RoundedCornerShape(14.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable(enabled)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) Color.White else VexoraTextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) Color.White else VexoraTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NeonOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = VexoraCardBorderBright,
    textColor: Color = VexoraTextPrimary,
    enabled: Boolean = true
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) VexoraCyanGlow else accentColor,
        label = "outlined_btn_border"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(VexoraSurfaceElevated.copy(alpha = 0.85f))
            .border(
                width = if (isFocused) 1.8.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable(enabled)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) textColor else VexoraTextMuted,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) textColor else VexoraTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VexoraSidebar(
    currentSection: VexoraSection,
    onSelectSection: (VexoraSection) -> Unit,
    favoritesCount: Int,
    playlistsCount: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(236.dp)
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    colors = listOf(VexoraSidebarBg, VexoraVoidBlack)
                )
            )
            .drawBehind {
                drawLine(
                    color = VexoraCardBorder.copy(alpha = 0.7f),
                    start = androidx.compose.ui.geometry.Offset(size.width, 0f),
                    end = androidx.compose.ui.geometry.Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .padding(horizontal = 14.dp, vertical = 20.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        VexoraBrandLogo(compact = false)
        Spacer(Modifier.height(22.dp))

        VexoraSection.entries.forEach { section ->
            val selected = section == currentSection
            val badgeCount = when (section) {
                VexoraSection.FAVORITES -> favoritesCount
                VexoraSection.LIVE_TV -> playlistsCount
                else -> 0
            }
            SidebarNavItem(
                section = section,
                selected = selected,
                badgeCount = badgeCount,
                onClick = { onSelectSection(section) }
            )
            Spacer(Modifier.height(6.dp))
        }

        Spacer(Modifier.weight(1f, fill = true))
        Spacer(Modifier.height(16.dp))

        // Verified engine card at bottom of sidebar (no dead-end buttons)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            VexoraVioletDeep.copy(alpha = 0.25f),
                            VexoraBlueDeep.copy(alpha = 0.22f)
                        )
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(listOf(VexoraNeonViolet, VexoraElectricBlue)),
                    RoundedCornerShape(16.dp)
                )
                .padding(12.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LiveTv,
                        contentDescription = null,
                        tint = VexoraCyanGlow,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Media3 + HTTP Check",
                        style = MaterialTheme.typography.titleSmall,
                        color = VexoraTextPrimary
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Fuentes públicas autorizadas con validación real M3U/M3U8.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VexoraTextSecondary
                )
            }
        }
    }
}

@Composable
private fun SidebarNavItem(
    section: VexoraSection,
    selected: Boolean,
    badgeCount: Int,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val icon = sectionIcon(section, selected)

    val bgModifier = if (selected) {
        Modifier.background(
            Brush.horizontalGradient(listOf(VexoraNeonViolet, VexoraBlueDeep)),
            RoundedCornerShape(14.dp)
        )
    } else {
        Modifier.background(
            if (isFocused) VexoraSurfaceElevated else Color.Transparent,
            RoundedCornerShape(14.dp)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("nav_${section.name.lowercase()}")
            .clip(RoundedCornerShape(14.dp))
            .then(bgModifier)
            .border(
                width = if (isFocused && !selected) 1.5.dp else if (selected) 1.dp else 0.dp,
                color = when {
                    isFocused -> VexoraCyanGlow
                    selected -> Color.White.copy(alpha = 0.2f)
                    else -> Color.Transparent
                },
                shape = RoundedCornerShape(14.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else VexoraTextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = section.title,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) Color.White else VexoraTextSecondary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (badgeCount > 0) {
            Surface(
                color = if (selected) Color.White.copy(alpha = 0.22f) else VexoraSurfaceElevated,
                shape = CircleShape
            ) {
                Text(
                    text = badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = VexoraTextPrimary,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

fun sectionIcon(section: VexoraSection, selected: Boolean): ImageVector = when (section) {
    VexoraSection.SMART_SEARCH -> if (selected) Icons.Filled.Search else Icons.Outlined.Search
    VexoraSection.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    VexoraSection.LIVE_TV -> if (selected) Icons.Filled.LiveTv else Icons.Outlined.LiveTv
    VexoraSection.MOVIES -> if (selected) Icons.Filled.Movie else Icons.Outlined.Movie
    VexoraSection.SERIES -> if (selected) Icons.Filled.VideoLibrary else Icons.Outlined.VideoLibrary
    VexoraSection.FAVORITES -> if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
    VexoraSection.GENERATOR -> if (selected) Icons.Filled.PlaylistPlay else Icons.Filled.PlaylistPlay
    VexoraSection.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}

@Composable
fun FormatBadgeBox(
    format: IptvFormat,
    isPlaylist: Boolean,
    modifier: Modifier = Modifier
) {
    val startColor = when (format) {
        IptvFormat.M3U -> VexoraVioletDeep
        IptvFormat.M3U8 -> VexoraBlueDeep
        IptvFormat.MPD -> Color(0xFF0E7490)
        IptvFormat.MP4 -> Color(0xFF7C3AED)
        IptvFormat.WEBM -> Color(0xFF2563EB)
        IptvFormat.STREAM -> Color(0xFF4F46E5)
    }

    Column(
        modifier = modifier
            .size(width = 58.dp, height = 58.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(startColor.copy(alpha = 0.55f), VexoraDeepSpace)
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(VexoraNeonViolet.copy(alpha = 0.7f), VexoraElectricBlue.copy(alpha = 0.7f))),
                RoundedCornerShape(14.dp)
            )
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (isPlaylist) Icons.Filled.PlaylistPlay else Icons.Filled.Tv,
            contentDescription = null,
            tint = VexoraCyanGlow,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = format.badge,
            style = MaterialTheme.typography.labelSmall,
            color = VexoraTextPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun VerificationStatusChip(
    status: VerificationStatus,
    latencyMs: Long?,
    modifier: Modifier = Modifier
) {
    val (bgColor, strokeColor, textColor, label) = when (status) {
        VerificationStatus.ACTIVE -> Quadruple(
            VexoraStatusActiveBg,
            VexoraStatusActive.copy(alpha = 0.65f),
            VexoraStatusActive,
            if (latencyMs != null) "Activa • ${latencyMs}ms" else "Activa"
        )
        VerificationStatus.INACTIVE -> Quadruple(
            VexoraStatusInactiveBg,
            VexoraStatusInactive.copy(alpha = 0.65f),
            VexoraStatusInactive,
            "Caída"
        )
        VerificationStatus.VERIFYING -> Quadruple(
            VexoraStatusVerifyingBg,
            VexoraStatusVerifying.copy(alpha = 0.65f),
            VexoraStatusVerifying,
            "Verificando..."
        )
        VerificationStatus.PENDING -> Quadruple(
            VexoraSurfaceElevated,
            VexoraCardBorder,
            VexoraTextSecondary,
            "Pendiente"
        )
    }

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, strokeColor, CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (status) {
            VerificationStatus.ACTIVE -> Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Estado activo",
                tint = textColor,
                modifier = Modifier.size(14.dp)
            )
            VerificationStatus.INACTIVE -> Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "Enlace caído",
                tint = textColor,
                modifier = Modifier.size(14.dp)
            )
            VerificationStatus.VERIFYING -> CircularProgressIndicator(
                color = textColor,
                strokeWidth = 2.dp,
                modifier = Modifier.size(13.dp)
            )
            VerificationStatus.PENDING -> Icon(
                imageVector = Icons.Filled.Schedule,
                contentDescription = "Pendiente de comprobar",
                tint = textColor,
                modifier = Modifier.size(14.dp)
            )
        }
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun ChannelArtworkBadge(
    logoUrl: String?,
    format: IptvFormat,
    isPlaylist: Boolean,
    modifier: Modifier = Modifier
) {
    if (logoUrl.isNullOrBlank()) {
        FormatBadgeBox(format = format, isPlaylist = isPlaylist, modifier = modifier)
        return
    }

    var loadFailed by remember(logoUrl) { mutableStateOf(false) }
    if (loadFailed) {
        FormatBadgeBox(format = format, isPlaylist = isPlaylist, modifier = modifier)
        return
    }

    Box(
        modifier = modifier
            .size(width = 58.dp, height = 58.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(VexoraDeepSpace)
            .border(
                1.dp,
                Brush.linearGradient(listOf(VexoraNeonViolet.copy(alpha = 0.75f), VexoraElectricBlue.copy(alpha = 0.75f))),
                RoundedCornerShape(14.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        coil.compose.AsyncImage(
            model = logoUrl,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            onError = { loadFailed = true },
            modifier = Modifier
                .size(44.dp)
                .padding(4.dp)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .clip(RoundedCornerShape(topStart = 6.dp))
                .background(VexoraVioletDeep.copy(alpha = 0.92f))
                .padding(horizontal = 4.dp, vertical = 1.dp)
        ) {
            Text(
                text = format.badge,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SignalStrengthMeter(
    latencyMs: Long?,
    status: VerificationStatus,
    modifier: Modifier = Modifier
) {
    if (status != VerificationStatus.ACTIVE || latencyMs == null) return

    val (activeBars, barColor) = when {
        latencyMs < 250L -> 4 to VexoraStatusActive
        latencyMs < 600L -> 3 to VexoraCyanGlow
        latencyMs < 1200L -> 2 to VexoraStatusVerifying
        else -> 1 to VexoraStatusInactive
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(VexoraDeepSpace)
            .border(1.dp, barColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        for (i in 1..4) {
            val barHeight = (5 + i * 3).dp
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(if (i <= activeBars) barColor else VexoraCardBorder)
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
