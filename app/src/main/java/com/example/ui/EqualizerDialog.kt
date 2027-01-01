package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun EqualizerDialog(
    trackViewModel: TrackViewModel,
    onDismissRequest: () -> Unit
) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialEqualizerDialog(
            trackViewModel = trackViewModel,
            onDismissRequest = onDismissRequest,
        )
        return
    }
    val eqState by trackViewModel.equalizerState.collectAsStateWithLifecycle()
    val view = LocalView.current
    
    fun triggerHaptic() {
        try {
            view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
        } catch (e: Exception) {}
    }

    val isMaterial = com.example.ui.theme.isMaterialAppearance
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(if (isMaterial) com.example.ui.theme.MaterialTokens.radiusSheet else 24.dp),
            color = if (isMaterial) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
            tonalElevation = if (isMaterial) 0.dp else 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Equalizer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "5-Band Equalizer",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = onDismissRequest) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Power Switch Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (eqState.isEnabled) "Equalizer Active" else "Equalizer Bypassed",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = eqState.isEnabled,
                        onCheckedChange = {
                            triggerHaptic()
                            trackViewModel.toggleEqualizer(it)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Preset Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PRESETS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    var showSavePresetDialog by remember { mutableStateOf(false) }
                    var newPresetName by remember { mutableStateOf("") }
                    
                    TextButton(
                        onClick = { showSavePresetDialog = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(24.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save Custom", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    if (showSavePresetDialog) {
                        AlertDialog(
                            onDismissRequest = { showSavePresetDialog = false },
                            title = { Text("Save Custom Preset") },
                            text = {
                                OutlinedTextField(
                                    value = newPresetName,
                                    onValueChange = { newPresetName = it },
                                    label = { Text("Preset Name") },
                                    singleLine = true
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    val trimmed = newPresetName.trim()
                                    if (trimmed.isNotEmpty()) {
                                        trackViewModel.saveCustomEqualizerPreset(trimmed)
                                        showSavePresetDialog = false
                                        newPresetName = ""
                                    }
                                }) {
                                    Text("Save")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showSavePresetDialog = false }) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                val presets = listOf("Normal", "Bass Boost", "Vocal", "Rock", "Pop", "Jazz") + eqState.customPresets.keys.toList()
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(presets) { preset ->
                        val isSelected = eqState.preset == preset
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                triggerHaptic()
                                trackViewModel.applyEqualizerPreset(preset)
                            },
                            label = { Text(preset, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 5 Frequency Bands
                val bands = listOf(
                    Triple("60 Hz", "Bass", eqState.band60Hz),
                    Triple("230 Hz", "Low-Mid", eqState.band230Hz),
                    Triple("910 Hz", "Mid", eqState.band910Hz),
                    Triple("3.6 kHz", "High-Mid", eqState.band36kHz),
                    Triple("14 kHz", "Treble", eqState.band14kHz)
                )

                bands.forEachIndexed { index, (freq, label, value) ->
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$freq ($label)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val roundedDb = kotlin.math.round(value).toInt()
                            Text(
                                text = "${if (roundedDb > 0) "+" else ""}$roundedDb dB",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (roundedDb != 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Slider(
                            value = value,
                            onValueChange = {
                                trackViewModel.updateEqualizerBand(index, it)
                            },
                            valueRange = -12f..12f,
                            steps = 23,
                            enabled = eqState.isEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismissRequest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
