package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.IptvContinent
import com.example.data.model.WorldCountryEntry
import com.example.ui.theme.VexoraCardBorder
import com.example.ui.theme.VexoraCardBorderBright
import com.example.ui.theme.VexoraCyanGlow
import com.example.ui.theme.VexoraDeepSpace
import com.example.ui.theme.VexoraNeonViolet
import com.example.ui.theme.VexoraSurface
import com.example.ui.theme.VexoraSurfaceElevated
import com.example.ui.theme.VexoraTextMuted
import com.example.ui.theme.VexoraTextPrimary
import com.example.ui.theme.VexoraTextSecondary

@Composable
fun WorldCountryPickerDialog(
    countries: List<WorldCountryEntry>,
    selectedContinent: IptvContinent,
    selectedCountry: WorldCountryEntry?,
    onSelectCountry: (WorldCountryEntry?) -> Unit,
    onDismiss: () -> Unit
) {
    var activeContinent by remember(selectedContinent) { mutableStateOf(selectedContinent) }
    var search by remember { mutableStateOf("") }

    val filteredCountries = remember(countries, activeContinent, search) {
        val q = search.trim()
        countries.filter { c ->
            val passContinent = activeContinent == IptvContinent.ALL || c.continent == activeContinent
            val passQuery = q.isBlank() ||
                c.spanishName.contains(q, ignoreCase = true) ||
                c.name.contains(q, ignoreCase = true) ||
                c.code.equals(q, ignoreCase = true)
            passContinent && passQuery
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(VexoraSurface)
                .border(1.5.dp, VexoraCardBorderBright, RoundedCornerShape(22.dp))
                .padding(18.dp)
                .testTag("world_country_picker_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Public,
                        contentDescription = null,
                        tint = VexoraCyanGlow
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "IPTV Global • Continentes y Países",
                            style = MaterialTheme.typography.titleLarge,
                            color = VexoraTextPrimary
                        )
                        Text(
                            text = "${countries.size} países públicos disponibles",
                            style = MaterialTheme.typography.labelMedium,
                            color = VexoraCyanGlow
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar selector global", tint = VexoraTextSecondary)
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    placeholder = { Text("Buscar país (Brasil, Japón, Alemania, Egipto...)", color = VexoraTextMuted) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = VexoraNeonViolet) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = VexoraDeepSpace,
                        unfocusedContainerColor = VexoraDeepSpace,
                        focusedBorderColor = VexoraNeonViolet,
                        unfocusedBorderColor = VexoraCardBorder,
                        focusedTextColor = VexoraTextPrimary,
                        unfocusedTextColor = VexoraTextPrimary
                    )
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IptvContinent.entries.forEach { cont ->
                        val selected = cont == activeContinent
                        FilterChip(
                            selected = selected,
                            onClick = { activeContinent = cont },
                            label = { Text(cont.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VexoraNeonViolet.copy(alpha = 0.32f),
                                selectedLabelColor = Color.White,
                                containerColor = VexoraDeepSpace,
                                labelColor = VexoraTextSecondary
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                NeonOutlinedButton(
                    text = "EXPLORAR TODO EL MUNDO (SIN FILTRO DE PAÍS)",
                    icon = Icons.Filled.Public,
                    accentColor = VexoraCyanGlow.copy(alpha = 0.65f),
                    onClick = { onSelectCountry(null) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredCountries, key = { it.code }) { country ->
                        val isSelected = selectedCountry?.code == country.code
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) VexoraNeonViolet.copy(alpha = 0.22f) else VexoraSurfaceElevated)
                                .border(
                                    1.dp,
                                    if (isSelected) VexoraCyanGlow else VexoraCardBorder,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectCountry(country) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = country.flag,
                                fontSize = 22.sp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = country.spanishName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VexoraTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${country.continent.label} • ${country.code} • ${country.m3uUrl}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VexoraCyanGlow,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Seleccionado",
                                    tint = VexoraCyanGlow
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
