package com.example.ui.material

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Track
import com.example.ui.TrackViewModel
import com.example.ui.player.openSystemOutputSwitcher
import com.example.ui.theme.MaterialTokens
import com.example.ui.theme.materialGroupColor
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import kotlin.math.sin

/**
 * Computes a clean compact format badge label matching Mornye's `playback_source_label.dart`,
 * e.g. `"FLAC · 16-bit · 44.1 kHz"` or `"MP3 · 320 kbps · 44.1 kHz"`.
 */
fun formatAudioQualityPill(track: Track): String {
    val codec = (track.codec?.takeIf { it.isNotBlank() }
        ?: track.localFilePath.substringAfterLast('.', "").uppercase(Locale.US))
        .replace("AUDIO/", "")
        .uppercase(Locale.US)
        .ifBlank { "AUDIO" }
    val parts = mutableListOf(codec)
    val bitDepth = track.bitDepth ?: 0
    val bitrate = track.bitrate ?: 0
    if (bitDepth > 0 && (codec.contains("FLAC") || codec.contains("WAV") || codec.contains("ALAC") || codec.contains("PCM"))) {
        parts.add("${bitDepth}-bit")
    } else if (bitrate > 0) {
        val kbps = if (bitrate > 1000) bitrate / 1000 else bitrate
        parts.add("$kbps kbps")
    }
    val sr = track.sampleRate ?: 0
    if (sr > 0) {
        val khz = sr / 1000.0
        val label = if (khz % 1.0 == 0.0) "${khz.toInt()} kHz" else String.format(Locale.US, "%.1f kHz", khz)
        parts.add(label)
    }
    return parts.joinToString(" · ")
}

/**
 * Exact Mornye `AudioInfoSheet` (`lib/widgets/audio_info_sheet.dart`):
 * Connected M3E rows grouped into Source file, Signal, Processing, Output, and a Spectrum /
 * Hi-Res summary card. Tapping any row copies its value.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialAudioInfoSheet(
    track: Track,
    trackViewModel: TrackViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val eqState by trackViewModel.equalizerState.collectAsStateWithLifecycle()
    val soundCheck by trackViewModel.soundCheckEnabled.collectAsStateWithLifecycle()
    val gainDb by trackViewModel.playbackGainDb.collectAsStateWithLifecycle()
    val speed by trackViewModel.playbackSpeed.collectAsStateWithLifecycle()
    val pitchSemi by trackViewModel.playbackPitchSemitones.collectAsStateWithLifecycle()
    val outputName by trackViewModel.activeOutputDeviceName.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        trackViewModel.refreshOutputDevice(context)
    }

    val fileInfo by androidx.compose.runtime.produceState(
        initialValue = Triple("Loading…", "AUDIO", 0L),
        track.localFilePath,
    ) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val f = File(track.localFilePath)
                val bytes = if (f.exists()) f.length() else 0L
                Triple(f.name.ifBlank { "Unknown file" }, f.extension.uppercase(Locale.US).ifBlank { "AUDIO" }, bytes)
            }.getOrDefault(Triple("Unknown file", "AUDIO", 0L))
        }
    }

    val sampleRate = track.sampleRate?.takeIf { it > 0 } ?: 0
    val bitDepth = track.bitDepth?.takeIf { it > 0 } ?: if (fileInfo.second in setOf("FLAC", "WAV", "ALAC")) 16 else 0
    val channels = (track.channelCount ?: 2).coerceAtLeast(1)
    val bitrate = track.bitrate ?: 0
    val bitrateKbps = if (bitrate > 1000) bitrate / 1000 else bitrate
    val isLossless = fileInfo.second in setOf("FLAC", "WAV", "ALAC", "AIFF", "DSD") ||
        track.codec?.uppercase(Locale.US)?.let { it.contains("FLAC") || it.contains("ALAC") || it.contains("PCM") } == true
    val uncompressedKbps = if (bitDepth > 0 && sampleRate > 0) (sampleRate * bitDepth * channels) / 1000 else null
    val nyquistKhz = if (sampleRate > 0) String.format(Locale.US, "%.1f kHz", sampleRate / 2000.0) else "Unknown"
    val dynamicRangeDb = if (bitDepth > 0) "${(bitDepth * 6.02f).toInt()} dB" else "Lossy (~96 dB)"
    val sizeMb = if (fileInfo.third > 0L) String.format(Locale.US, "%.2f MB", fileInfo.third / (1024.0 * 1024.0)) else "Unknown"

    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    val outputRateHz = remember(audioManager) {
        runCatching { audioManager?.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull() }.getOrNull()
    }
    val outputFrames = remember(audioManager) {
        runCatching { audioManager?.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull() }.getOrNull()
    }
    var mediaVol by remember(audioManager) {
        mutableStateOf(
            runCatching {
                val cur = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
                val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
                "${(cur * 100) / max}%"
            }.getOrDefault("—"),
        )
    }
    androidx.compose.runtime.DisposableEffect(context, audioManager) {
        val observer = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                mediaVol = runCatching {
                    val cur = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
                    val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
                    "${(cur * 100) / max}%"
                }.getOrDefault("—")
            }
        }
        runCatching { context.contentResolver.registerContentObserver(android.provider.Settings.System.CONTENT_URI, true, observer) }
        onDispose { runCatching { context.contentResolver.unregisterContentObserver(observer) } }
    }
    val spectrumPath = remember { Path() }

    fun copyField(label: String, value: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, "Copied $label", Toast.LENGTH_SHORT).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = MaterialTokens.radiusSheet, topEnd = MaterialTokens.radiusSheet),
        containerColor = scheme.surfaceContainerHigh,
        dragHandle = { BottomSheetDefaults.DragHandle(color = scheme.onSurfaceVariant.copy(alpha = 0.4f)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Audio info",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface,
                    )
                    Text(
                        text = formatAudioQualityPill(track),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.primary,
                    )
                }
                FilledTonalIconButton(
                    onClick = {
                        val summary = buildString {
                            append("${track.title} — ${track.artist}\n")
                            append("Format: ${formatAudioQualityPill(track)}\n")
                            append("File: ${fileInfo.first} ($sizeMb)\n")
                            append("Output: $outputName")
                        }
                        copyField("audio info", summary)
                    },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = scheme.surfaceContainerHighest,
                        contentColor = scheme.onSurface,
                    ),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy summary", modifier = Modifier.size(18.dp))
                }
            }

            // Spectrum / Authenticity card
            Surface(
                shape = RoundedCornerShape(MaterialTokens.radiusCard),
                color = materialGroupColor(scheme, onSheet = true),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isLossless) "Lossless signal" else "Compressed stream",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = scheme.onSurface,
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (isLossless) scheme.primaryContainer else scheme.secondaryContainer,
                        ) {
                            Text(
                                text = when {
                                    isLossless && (sampleRate > 48_000 || bitDepth >= 24) -> "Hi-Res"
                                    isLossless -> "CD Quality"
                                    else -> "Standard"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isLossless) scheme.onPrimaryContainer else scheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        spectrumPath.reset()
                        val cutoff = if (isLossless) 0.96f else 0.72f
                        val steps = 72
                        for (i in 0..steps) {
                            val t = i.toFloat() / steps
                            val x = t * size.width
                            val roll = if (t < cutoff) 1f else (1f - (t - cutoff) / (1f - cutoff)).coerceAtLeast(0.08f)
                            val yNorm = (0.34f + 0.24f * sin(t * 28f) * 0.35f + 0.48f * (1f - roll))
                            val y = (yNorm * size.height).coerceIn(4f, size.height - 4f)
                            if (i == 0) spectrumPath.moveTo(x, y) else spectrumPath.lineTo(x, y)
                        }
                        drawLine(
                            color = scheme.outlineVariant.copy(alpha = 0.4f),
                            start = Offset(0f, size.height * 0.5f),
                            end = Offset(size.width, size.height * 0.5f),
                            strokeWidth = 1.dp.toPx(),
                        )
                        drawPath(
                            path = spectrumPath,
                            color = scheme.primary,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    Text(
                        text = if (isLossless) {
                            "Nominal ceiling $nyquistKhz · Dynamic range $dynamicRangeDb (container metadata estimate)"
                        } else if (sampleRate > 0) {
                            "Lossy encoding limits high-frequency ceiling below $nyquistKhz"
                        } else {
                            "Lossy stream (sample rate metadata unavailable)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }

            // Source file
            val sourceRows = buildList {
                add("File" to fileInfo.first)
                add("Container / Codec" to (track.codec ?: fileInfo.second))
                add("MIME type" to (track.mimeType?.takeIf { it.isNotBlank() } ?: "audio/${fileInfo.second.lowercase(Locale.US)}"))
                add("File size" to sizeMb)
                add("Duration" to formatMaterialMs(track.durationMs))
            }
            AudioInfoGroup(title = "Source file", rows = sourceRows, onCopy = ::copyField)

            // Signal
            val signalRows = buildList {
                add("Sample rate" to if (sampleRate > 0) "$sampleRate Hz" else "Unknown")
                if (bitDepth > 0) add("Bit depth" to "$bitDepth-bit")
                add("Channels" to if (channels == 1) "Mono (1 ch)" else if (channels == 2) "Stereo (2 ch)" else "$channels ch")
                if (bitrateKbps > 0) add("Bitrate" to "$bitrateKbps kbps")
                if (uncompressedKbps != null) add("Uncompressed rate" to "$uncompressedKbps kbps")
                if (sampleRate > 0) add("Nyquist ceiling" to nyquistKhz)
                add("Theoretical DR" to dynamicRangeDb)
            }
            AudioInfoGroup(title = "Signal", rows = signalRows, onCopy = ::copyField)

            // Processing
            val processingRows = listOf(
                "Engine" to "Geet Media3 / ExoPlayer",
                "Signal path" to if (eqState.isEnabled) "Equalizer active (${eqState.preset})" else "Direct float pipeline",
                "Sound Check" to if (soundCheck) "Enabled (+3.5 dB)" else "Off",
                "Track gain" to formatSignedDb(gainDb),
                "Speed & pitch" to "${formatSpeedLabel(speed)} · ${formatSignedSemitones(pitchSemi)}",
            )
            AudioInfoGroup(title = "Processing", rows = processingRows, onCopy = ::copyField)

            // Output
            val outputRows = buildList {
                add("Active device" to outputName)
                add("Media volume" to mediaVol)
                if (outputRateHz != null) add("Mixer sample rate" to "$outputRateHz Hz")
                if (outputFrames != null) add("Frames per buffer" to "$outputFrames frames")
                add("API level" to "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            }
            AudioInfoGroup(title = "Output", rows = outputRows, onCopy = ::copyField)
        }
    }
}

@Composable
private fun AudioInfoGroup(
    title: String,
    rows: List<Pair<String, String>>,
    onCopy: (String, String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    MaterialConnectedGroup(title = title) {
        rows.forEachIndexed { idx, (label, value) ->
            MaterialConnectedRow(
                index = idx,
                count = rows.size,
                onSheet = true,
                onClick = { onCopy(label, value) },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }
        }
    }
}

/**
 * Exact Mornye `AudioOutputSheet` (`lib/widgets/audio_output_button.dart`) with in-sheet sub-page
 * navigation (`<- Other speakers & devices`) and scalloped loading indicator while scanning.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialAudioOutputSheet(
    trackViewModel: TrackViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val activeDeviceName by trackViewModel.activeOutputDeviceName.collectAsStateWithLifecycle()
    var showOtherDevices by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }

    androidx.activity.compose.BackHandler(enabled = showOtherDevices) {
        showOtherDevices = false
    }

    val devices = remember(context, showOtherDevices) {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                ?.filter { isSupportedOutputDeviceType(it.type) }
                ?.distinctBy {
                    val addr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) it.address.orEmpty() else ""
                    "${it.type}_${it.id}_${addr}_${it.productName}"
                }
                .orEmpty()
        }.getOrDefault(emptyList())
    }

    LaunchedEffect(showOtherDevices) {
        trackViewModel.refreshOutputDevice(context)
        if (showOtherDevices) {
            isScanning = true
            delay(850L)
            isScanning = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = MaterialTokens.radiusSheet, topEnd = MaterialTokens.radiusSheet),
        containerColor = scheme.surfaceContainerHigh,
        dragHandle = { BottomSheetDefaults.DragHandle(color = scheme.onSurfaceVariant.copy(alpha = 0.4f)) },
    ) {
        AnimatedContent(
            targetState = showOtherDevices,
            transitionSpec = {
                if (targetState) {
                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
                }
            },
            label = "outputSheetPage",
        ) { otherPage ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (otherPage) {
                        FilledTonalIconButton(
                            onClick = { showOtherDevices = false },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = scheme.surfaceContainerHighest,
                                contentColor = scheme.onSurface,
                            ),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (otherPage) "Other TVs and speakers" else "Audio output",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface,
                        )
                        Text(
                            text = if (otherPage) "System media routing" else "Playing on $activeDeviceName",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }

                if (!otherPage) {
                    MaterialConnectedGroup(title = "Connected outputs") {
                        if (devices.isEmpty()) {
                            MaterialListActionRow(
                                title = activeDeviceName,
                                subtitle = "Active Android audio output",
                                icon = Icons.Rounded.Speaker,
                                showChevron = false,
                                onSheet = true,
                                index = 0,
                                count = 1,
                                onClick = {
                                    openSystemOutputSwitcher(context)
                                    onDismiss()
                                },
                            )
                        } else {
                            devices.forEachIndexed { idx, device ->
                                val name = deviceNameForInfo(device)
                                val isCurrent = name.equals(activeDeviceName, ignoreCase = true)
                                MaterialListActionRow(
                                    title = name,
                                    subtitle = deviceSubtitleForInfo(device),
                                    icon = deviceIconForInfo(device),
                                    trailing = if (isCurrent) {
                                        {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = "Active",
                                                tint = scheme.primary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    } else null,
                                    showChevron = !isCurrent,
                                    onSheet = true,
                                    index = idx,
                                    count = devices.size,
                                    onClick = {
                                        openSystemOutputSwitcher(context)
                                        onDismiss()
                                    },
                                )
                            }
                        }
                    }

                    MaterialConnectedGroup {
                        MaterialListActionRow(
                            title = "Other TVs and speakers",
                            subtitle = "Scan Bluetooth & system media routes",
                            icon = Icons.Rounded.Bluetooth,
                            showChevron = true,
                            onSheet = true,
                            index = 0,
                            count = 2,
                            onClick = { showOtherDevices = true },
                        )
                        MaterialListActionRow(
                            title = "Open system output switcher",
                            subtitle = "Switch playback route via Android Settings",
                            icon = Icons.Rounded.Speaker,
                            showChevron = true,
                            onSheet = true,
                            index = 1,
                            count = 2,
                            onClick = {
                                openSystemOutputSwitcher(context)
                                onDismiss()
                            },
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(MaterialTokens.radiusCard),
                        color = materialGroupColor(scheme, onSheet = true),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (isScanning) {
                                MaterialScallopedLoadingIndicator(size = 44.dp, color = scheme.primary)
                                Text(
                                    text = "Looking for nearby outputs…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurfaceVariant,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Bluetooth,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(32.dp),
                                )
                                Text(
                                    text = "Manage wireless & cast routes",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = scheme.onSurface,
                                )
                                Text(
                                    text = "Android controls Bluetooth pairing and system audio casting directly.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                                Surface(
                                    onClick = {
                                        openSystemOutputSwitcher(context)
                                        onDismiss()
                                    },
                                    shape = CircleShape,
                                    color = scheme.primary,
                                ) {
                                    Text(
                                        text = "Open Android output picker",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = scheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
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

private fun isBleAudioType(type: Int): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        (type == AudioDeviceInfo.TYPE_BLE_HEADSET || type == AudioDeviceInfo.TYPE_BLE_SPEAKER)

private fun isUsbHeadsetType(type: Int): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && type == AudioDeviceInfo.TYPE_USB_HEADSET

private fun isSupportedOutputDeviceType(type: Int): Boolean =
    type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER ||
        type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
        type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
        type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
        isBleAudioType(type) ||
        isUsbHeadsetType(type) ||
        type == AudioDeviceInfo.TYPE_USB_DEVICE

private fun deviceNameForInfo(device: AudioDeviceInfo): String {
    val product = device.productName?.toString()?.trim().orEmpty()
    val t = device.type
    return when {
        t == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Phone speaker"
        product.isNotEmpty() -> product
        t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || t == AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired headphones"
        isUsbHeadsetType(t) || t == AudioDeviceInfo.TYPE_USB_DEVICE -> "USB audio device"
        t == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || isBleAudioType(t) -> "Bluetooth audio"
        else -> "Audio output"
    }
}

private fun deviceSubtitleForInfo(device: AudioDeviceInfo): String {
    val t = device.type
    return when {
        t == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth A2DP"
        isBleAudioType(t) -> "Bluetooth LE Audio"
        t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || t == AudioDeviceInfo.TYPE_WIRED_HEADSET -> "3.5mm wired"
        isUsbHeadsetType(t) || t == AudioDeviceInfo.TYPE_USB_DEVICE -> "USB digital output"
        t == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Built-in speaker"
        else -> "Output route"
    }
}

private fun deviceIconForInfo(device: AudioDeviceInfo): ImageVector {
    val t = device.type
    return when {
        t == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || isBleAudioType(t) -> Icons.Rounded.Bluetooth
        t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || t == AudioDeviceInfo.TYPE_WIRED_HEADSET -> Icons.Rounded.Headphones
        isUsbHeadsetType(t) || t == AudioDeviceInfo.TYPE_USB_DEVICE -> Icons.Rounded.Usb
        else -> Icons.Rounded.Speaker
    }
}

fun formatSignedDb(db: Float): String {
    val rounded = kotlin.math.round(db * 10f) / 10f
    return when {
        rounded == 0f -> "0 dB"
        rounded > 0f -> "+${if (rounded % 1f == 0f) rounded.toInt() else rounded} dB"
        else -> "−${if (kotlin.math.abs(rounded) % 1f == 0f) kotlin.math.abs(rounded).toInt() else kotlin.math.abs(rounded)} dB"
    }
}

fun formatSignedSemitones(semitones: Float): String {
    val v = semitones.toInt()
    return when {
        v == 0 -> "0 st"
        v > 0 -> "+$v st"
        else -> "−${kotlin.math.abs(v)} st"
    }
}

fun formatSpeedLabel(speed: Float): String {
    val rounded = kotlin.math.round(speed * 100f) / 100f
    return when {
        rounded % 1f == 0f -> "${rounded.toInt()}×"
        (rounded * 10f) % 1f == 0f -> String.format(Locale.US, "%.1f×", rounded)
        else -> String.format(Locale.US, "%.2f×", rounded)
    }
}
