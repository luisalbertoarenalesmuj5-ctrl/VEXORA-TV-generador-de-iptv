package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.IptvSearchResult
import com.example.data.model.ParsedM3uChannel
import com.example.ui.theme.VexoraCardBorder
import com.example.ui.theme.VexoraCardBorderBright
import com.example.ui.theme.VexoraCyanGlow
import com.example.ui.theme.VexoraElectricBlue
import com.example.ui.theme.VexoraNeonViolet
import com.example.ui.theme.VexoraSurface
import com.example.ui.theme.VexoraSurfaceElevated
import com.example.ui.theme.VexoraTextMuted
import com.example.ui.theme.VexoraTextPrimary
import com.example.ui.theme.VexoraTextSecondary
import com.example.ui.theme.VexoraVoidBlack
import com.example.ui.viewmodel.PlaylistPreviewState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IptvInfoDialog(
    item: IptvSearchResult,
    onDismiss: () -> Unit,
    onCopyUrl: (IptvSearchResult) -> Unit,
    onTestIptv: (IptvSearchResult) -> Unit,
    onRefresh: (IptvSearchResult) -> Unit,
    onImportPlaylist: (IptvSearchResult) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(22.dp))
                .background(VexoraSurface)
                .border(1.5.dp, VexoraCardBorderBright, RoundedCornerShape(22.dp))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FormatBadgeBox(format = item.format, isPlaylist = item.isPlaylist)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = VexoraTextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        VerificationStatusChip(
                            status = item.verificationStatus,
                            latencyMs = item.latencyMs
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cerrar información",
                            tint = VexoraTextSecondary
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = VexoraCardBorder)
                Spacer(Modifier.height(14.dp))

                InfoFieldRow("URL del enlace", item.url, monospace = true)
                InfoFieldRow("Formato", "${item.format.badge} (${if (item.isPlaylist) "Lista M3U" else "Stream directo"})")
                InfoFieldRow("País / Región", item.countryName)
                InfoFieldRow("Categorías", item.categories.joinToString(", "))
                InfoFieldRow("Fuente autorizada", item.sourceName)
                InfoFieldRow("Estado HTTP", item.httpStatusCode?.toString() ?: "Pendiente")
                InfoFieldRow("Latencia", item.latencyMs?.let { "$it ms" } ?: "Sin medir")
                InfoFieldRow("Content-Type", item.contentType ?: "Desconocido")
                InfoFieldRow(
                    "Calidad verificada",
                    item.detectedResolutions.takeIf { it.isNotEmpty() }?.joinToString(" • ")
                        ?: item.quality
                        ?: "No declarada en el manifiesto"
                )
                if (item.channelCount != null) {
                    InfoFieldRow("Canales detectados", "${item.channelCount}+ canales")
                }
                InfoFieldRow("Diagnóstico", item.verificationDetail)
                item.lastCheckedAt?.let { ts ->
                    val formatted = SimpleDateFormat("HH:mm:ss dd/MM/yyyy", Locale.getDefault()).format(Date(ts))
                    InfoFieldRow("Última comprobación", formatted)
                }

                Spacer(Modifier.height(16.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeonGlowButton(
                        text = "PROBAR IPTV",
                        icon = Icons.Filled.PlayArrow,
                        onClick = {
                            onDismiss()
                            onTestIptv(item)
                        }
                    )
                    NeonOutlinedButton(
                        text = "COPIAR URL",
                        icon = Icons.Filled.ContentCopy,
                        onClick = { onCopyUrl(item) }
                    )
                    NeonOutlinedButton(
                        text = "ACTUALIZAR",
                        icon = Icons.Filled.Refresh,
                        onClick = { onRefresh(item) }
                    )
                    if (item.isPlaylist) {
                        NeonOutlinedButton(
                            text = "IMPORTAR A TV EN VIVO",
                            icon = Icons.Filled.Download,
                            accentColor = VexoraCyanGlow,
                            onClick = {
                                onImportPlaylist(item)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoFieldRow(
    label: String,
    value: String,
    monospace: Boolean = false
) {
    Column(modifier = Modifier.padding(vertical = 5.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = VexoraTextMuted
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = if (monospace) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
            color = if (monospace) VexoraCyanGlow else VexoraTextPrimary
        )
    }
}

@Composable
fun PlaylistPreviewDialog(
    preview: PlaylistPreviewState,
    onDismiss: () -> Unit,
    onPlayChannel: (ParsedM3uChannel) -> Unit,
    onImportToLiveTv: () -> Unit
) {
    var filterQuery by remember { mutableStateOf("") }
    val filtered = remember(preview.channels, filterQuery) {
        if (filterQuery.isBlank()) preview.channels
        else preview.channels.filter {
            it.name.contains(filterQuery, ignoreCase = true) ||
                it.groupTitle.contains(filterQuery, ignoreCase = true)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(VexoraSurface)
                .border(1.5.dp, VexoraCardBorderBright, RoundedCornerShape(22.dp))
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = preview.sourceTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = VexoraTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${preview.channels.size} canales encontrados",
                            style = MaterialTheme.typography.labelMedium,
                            color = VexoraCyanGlow
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cerrar vista previa",
                            tint = VexoraTextSecondary
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (preview.channels.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = filterQuery,
                            onValueChange = { filterQuery = it },
                            placeholder = { Text("Filtrar canal dentro de la lista...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VexoraNeonViolet,
                                unfocusedBorderColor = VexoraCardBorder,
                                focusedTextColor = VexoraTextPrimary,
                                unfocusedTextColor = VexoraTextPrimary
                            )
                        )
                        NeonGlowButton(
                            text = "IMPORTAR",
                            icon = Icons.Filled.Download,
                            onClick = onImportToLiveTv
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }

                when {
                    preview.isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = VexoraNeonViolet)
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Descargando y analizando canales M3U...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VexoraTextSecondary
                                )
                            }
                        }
                    }
                    preview.error != null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preview.error,
                                style = MaterialTheme.typography.bodyLarge,
                                color = VexoraTextSecondary
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtered, key = { it.id + it.name }) { ch ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(VexoraSurfaceElevated)
                                        .border(1.dp, VexoraCardBorder, RoundedCornerShape(14.dp))
                                        .clickable { onPlayChannel(ch) }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Tv,
                                        contentDescription = null,
                                        tint = VexoraElectricBlue,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ch.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = VexoraTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${ch.groupTitle} • ${ch.format.badge}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = VexoraTextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Reproducir ${ch.name}",
                                        tint = VexoraNeonViolet,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ImportM3uDialog(
    isImporting: Boolean,
    onDismiss: () -> Unit,
    onImportUrl: (name: String, url: String) -> Unit,
    onImportFileContent: (name: String, fileName: String, content: String) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!content.isNullOrBlank()) {
                    val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "lista.m3u"
                    onImportFileContent(name.ifBlank { fileName.substringBeforeLast('.') }, fileName, content)
                    onDismiss()
                } else {
                    localError = "El archivo seleccionado está vacío."
                }
            } catch (e: Exception) {
                localError = "No se pudo leer el archivo: ${e.message}"
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(VexoraSurface)
                .border(1.5.dp, VexoraCardBorderBright, RoundedCornerShape(22.dp))
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Importar Lista M3U / M3U8",
                        style = MaterialTheme.typography.titleLarge,
                        color = VexoraTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = VexoraTextSecondary)
                    }
                }

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre de la lista") },
                    placeholder = { Text("Ej: IPTV Latinoamérica") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VexoraNeonViolet,
                        unfocusedBorderColor = VexoraCardBorder,
                        focusedTextColor = VexoraTextPrimary,
                        unfocusedTextColor = VexoraTextPrimary
                    )
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it; localError = null },
                    label = { Text("URL de lista M3U o M3U8") },
                    placeholder = { Text("https://iptv-org.github.io/iptv/countries/gt.m3u") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_url_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VexoraNeonViolet,
                        unfocusedBorderColor = VexoraCardBorder,
                        focusedTextColor = VexoraTextPrimary,
                        unfocusedTextColor = VexoraTextPrimary
                    )
                )

                if (localError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(Modifier.height(16.dp))

                NeonGlowButton(
                    text = if (isImporting) "IMPORTANDO..." else "IMPORTAR DESDE URL",
                    icon = Icons.Filled.Download,
                    enabled = !isImporting,
                    onClick = {
                        if (url.isBlank()) {
                            localError = "Ingresa una URL M3U/M3U8 válida"
                        } else {
                            onImportUrl(name.ifBlank { "Lista IPTV Importada" }, url.trim())
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_confirm_import_url")
                )

                Spacer(Modifier.height(10.dp))

                NeonOutlinedButton(
                    text = "SELECCIONAR ARCHIVO .M3U / .M3U8",
                    icon = Icons.Filled.FileOpen,
                    accentColor = VexoraCyanGlow.copy(alpha = 0.7f),
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_pick_m3u_file")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeneratedM3uModal(
    m3uContent: String,
    activeCount: Int,
    onDismiss: () -> Unit,
    onCopyM3u: (String) -> Unit,
    onShareM3u: (String) -> Unit,
    onSaveToLibrary: (name: String, content: String) -> Unit
) {
    var playlistName by remember { mutableStateOf("VEXORA Verificada") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 620.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(VexoraSurface)
                .border(1.5.dp, VexoraCardBorderBright, RoundedCornerShape(22.dp))
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lista M3U Verificada Generada",
                            style = MaterialTheme.typography.titleLarge,
                            color = VexoraTextPrimary
                        )
                        Text(
                            text = "$activeCount canales activos comprobados",
                            style = MaterialTheme.typography.labelMedium,
                            color = VexoraCyanGlow
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = VexoraTextSecondary)
                    }
                }

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = playlistName,
                    onValueChange = { playlistName = it },
                    label = { Text("Nombre para guardar en TV en Vivo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VexoraNeonViolet,
                        unfocusedBorderColor = VexoraCardBorder,
                        focusedTextColor = VexoraTextPrimary,
                        unfocusedTextColor = VexoraTextPrimary
                    )
                )

                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 240.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(VexoraVoidBlack)
                        .border(1.dp, VexoraCardBorder, RoundedCornerShape(12.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = m3uContent,
                        style = MaterialTheme.typography.bodySmall,
                        color = VexoraCyanGlow
                    )
                }

                Spacer(Modifier.height(14.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeonGlowButton(
                        text = "GUARDAR EN TV EN VIVO",
                        icon = Icons.Filled.Download,
                        onClick = { onSaveToLibrary(playlistName, m3uContent) }
                    )
                    NeonOutlinedButton(
                        text = "COPIAR M3U",
                        icon = Icons.Filled.ContentCopy,
                        onClick = { onCopyM3u(m3uContent) }
                    )
                    NeonOutlinedButton(
                        text = "COMPARTIR",
                        icon = Icons.Filled.Tv,
                        accentColor = VexoraCyanGlow,
                        onClick = { onShareM3u(m3uContent) }
                    )
                }
            }
        }
    }
}
