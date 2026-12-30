package com.example.ui.material

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.PEAR_EQ_PRESETS
import com.example.ui.TrackViewModel
import com.example.ui.player.openSystemOutputSwitcher
import com.example.ui.theme.MaterialTokens
import com.example.ui.theme.materialGroupColor
import com.example.ui.utils.LocalReduceMotion
import kotlin.math.roundToInt

/**
 * Full-screen Material 3 Expressive Pullable-Shape Equalizer recreating Mornye's
 * `screens/equalizer/shape_page.dart`, `sound_shape.dart`, and `equalizer_line.dart`.
 *
 * Wired directly to Geet's native Android `Equalizer`, `LoudnessEnhancer` (preamp),
 * `BassBoost`, and `Virtualizer` effects via [TrackViewModel].
 */
@Composable
fun MaterialEqualizerDialog(
    trackViewModel: TrackViewModel,
    onDismissRequest: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        MaterialEqualizerScreen(
            trackViewModel = trackViewModel,
            onBack = onDismissRequest,
        )
    }
}

@Composable
fun MaterialEqualizerScreen(
    trackViewModel: TrackViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current

    val eqState by trackViewModel.equalizerState.collectAsStateWithLifecycle()
    val preampDb by trackViewModel.eqPreampDb.collectAsStateWithLifecycle()
    val bassBoost by trackViewModel.bassBoostStrength.collectAsStateWithLifecycle()
    val virtualizer by trackViewModel.virtualizerStrength.collectAsStateWithLifecycle()
    val bypassedHold by trackViewModel.eqBypassedTemporarily.collectAsStateWithLifecycle()
    val bandCountMode by trackViewModel.eqBandCount.collectAsStateWithLifecycle()
    val outputName by trackViewModel.activeOutputDeviceName.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        trackViewModel.refreshOutputDevice(context)
    }

    var showWithoutCurve by remember { mutableStateOf(true) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }
    var draggingBand by remember { mutableIntStateOf(-1) }

    val activeBands = listOf(
        eqState.band60Hz,
        eqState.band230Hz,
        eqState.band910Hz,
        eqState.band36kHz,
        eqState.band14kHz,
    )
    val animatedBands = activeBands.mapIndexed { idx, v ->
        val target = if (!eqState.isEnabled || bypassedHold) 0f else v
        animateFloatAsState(
            targetValue = target,
            animationSpec = if (reduceMotion || draggingBand == idx) tween(0) else spring(stiffness = 280f, dampingRatio = 0.72f),
            label = "eqBand$idx",
        ).value
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            shape = RoundedCornerShape(MaterialTokens.radiusSheet),
            containerColor = scheme.surfaceContainerHigh,
            title = { Text("Save custom preset", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = presetNameInput,
                    onValueChange = { presetNameInput = it },
                    label = { Text("Preset name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (presetNameInput.isNotBlank()) {
                            trackViewModel.saveCustomEqualizerPreset(presetNameInput)
                            presetNameInput = ""
                            showSaveDialog = false
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(scheme.surface)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding(),
    ) {
        // Header bar: Back + Equalizer [Beta] + M3E master switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FilledTonalIconButton(
                onClick = onBack,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = scheme.surfaceContainerHigh,
                    contentColor = scheme.onSurface,
                ),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "Equalizer",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = scheme.secondaryContainer,
                ) {
                    Text(
                        text = "Beta",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Switch(
                checked = eqState.isEnabled,
                onCheckedChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    trackViewModel.toggleEqualizer(it)
                },
                thumbContent = if (eqState.isEnabled) {
                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                } else null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = scheme.onPrimary,
                    checkedTrackColor = scheme.primary,
                ),
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top connected output + Save preset pair
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MaterialTokens.connectedRowGap),
            ) {
                Surface(
                    onClick = { openSystemOutputSwitcher(context) },
                    shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                    color = materialGroupColor(scheme),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Speaker, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Output", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                            Text(
                                text = outputName,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Surface(
                    onClick = { showSaveDialog = true },
                    shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp),
                    color = materialGroupColor(scheme),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Preset", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                            Text(
                                text = eqState.preset,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Legend row: With equalizer / Without toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(scheme.primary))
                        Text("With equalizer", style = MaterialTheme.typography.labelMedium, color = scheme.onSurface)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showWithoutCurve = !showWithoutCurve }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Icon(
                            imageVector = if (showWithoutCurve) Icons.Rounded.RemoveRedEye else Icons.Rounded.VisibilityOff,
                            contentDescription = "Toggle reference curve",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text("Without", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    }
                }
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.primary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            trackViewModel.applyEqualizerPreset("Off")
                            trackViewModel.setEqPreampDb(0f)
                            trackViewModel.setBassBoostStrength(0)
                            trackViewModel.setVirtualizerStrength(0)
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            // Large Pullable Glowing SoundShape Canvas
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = scheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Floating pills over top of curve
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Hold to compare A/B bypass pill
                        val compareBg by animateColorAsState(
                            targetValue = if (bypassedHold) scheme.tertiaryContainer else scheme.surfaceContainerHighest,
                            label = "compareBg",
                        )
                        Surface(
                            shape = CircleShape,
                            color = compareBg,
                            modifier = Modifier.pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    trackViewModel.setEqBypassHold(true)
                                    do {
                                        val event = awaitPointerEvent()
                                    } while (event.changes.any { it.pressed })
                                    trackViewModel.setEqBypassHold(false)
                                }
                            },
                        ) {
                            Text(
                                text = if (bypassedHold) "Bypassed (A)" else "Hold to compare",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (bypassedHold) scheme.onTertiaryContainer else scheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = scheme.surfaceContainerHighest,
                        ) {
                            Text(
                                text = "Input ${formatSignedDb(preampDb)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    val bandLabels = listOf("60", "230", "910", "3.6k", "14k")
                    val plainLabels = listOf("Deep", "Bass", "Warmth", "Voices", "Clarity", "Air")
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val bandIdx = ((offset.x / w) * 5f).toInt().coerceIn(0, 4)
                                    val db = ((0.5f - (offset.y / h)) * 24f).roundToInt().toFloat().coerceIn(-12f, 12f)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    trackViewModel.updateEqualizerBand(bandIdx, db)
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        draggingBand = ((start.x / w) * 5f).toInt().coerceIn(0, 4)
                                    },
                                    onDragEnd = { draggingBand = -1 },
                                    onDragCancel = { draggingBand = -1 },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        val bandIdx = ((change.position.x / w) * 5f).toInt().coerceIn(0, 4)
                                        draggingBand = bandIdx
                                        val db = ((0.5f - (change.position.y / h)) * 24f).coerceIn(-12f, 12f)
                                        trackViewModel.updateEqualizerBand(bandIdx, db)
                                    },
                                )
                            },
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val midY = h * 0.5f
                            val padX = 18.dp.toPx()
                            val usableW = (w - padX * 2f).coerceAtLeast(1f)

                            // Horizontal dB grid lines
                            listOf(-12f, -6f, 0f, 6f, 12f).forEach { db ->
                                val y = midY - (db / 12f) * (h * 0.42f)
                                drawLine(
                                    color = if (db == 0f) scheme.outline.copy(alpha = 0.35f) else scheme.outlineVariant.copy(alpha = 0.22f),
                                    start = Offset(0f, y),
                                    end = Offset(w, y),
                                    strokeWidth = if (db == 0f) 1.2.dp.toPx() else 0.75.dp.toPx(),
                                    pathEffect = if (db == 0f) null else PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                                )
                            }

                            // Ghost flat bypass line ("Without")
                            if (showWithoutCurve) {
                                drawLine(
                                    color = scheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    start = Offset(padX, midY),
                                    end = Offset(w - padX, midY),
                                    strokeWidth = 2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                                )
                            }

                            // Compute band node points
                            val pts = animatedBands.mapIndexed { idx, db ->
                                val x = padX + (idx.toFloat() / (animatedBands.lastIndex.coerceAtLeast(1))) * usableW
                                val y = midY - (db / 12f) * (h * 0.42f)
                                Offset(x, y)
                            }

                            val linePath = buildSmoothCurvePath(pts)
                            val fillPath = Path().apply {
                                addPath(linePath)
                                lineTo(pts.last().x, midY)
                                lineTo(pts.first().x, midY)
                                close()
                            }

                            val curveColor = if (!eqState.isEnabled || bypassedHold) scheme.onSurfaceVariant.copy(alpha = 0.5f) else scheme.primary

                            // Glowing gradient fill under/over curve relative to 0 dB line
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        curveColor.copy(alpha = 0.32f),
                                        curveColor.copy(alpha = 0.08f),
                                    ),
                                ),
                            )
                            // Soft outer glow
                            drawPath(
                                path = linePath,
                                color = curveColor.copy(alpha = 0.22f),
                                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
                            )
                            // Crisp main curve
                            drawPath(
                                path = linePath,
                                color = curveColor,
                                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
                            )

                            // Interactive control handles
                            pts.forEachIndexed { idx, pt ->
                                val isDragging = draggingBand == idx
                                drawCircle(
                                    color = curveColor.copy(alpha = if (isDragging) 0.35f else 0.16f),
                                    radius = if (isDragging) 16.dp.toPx() else 11.dp.toPx(),
                                    center = pt,
                                )
                                drawCircle(
                                    color = curveColor,
                                    radius = if (isDragging) 7.5.dp.toPx() else 5.5.dp.toPx(),
                                    center = pt,
                                )
                                drawCircle(
                                    color = scheme.surface,
                                    radius = 2.4.dp.toPx(),
                                    center = pt,
                                )
                            }
                        }
                    }

                    // Frequency axis
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        listOf("20", "60", "230", "910", "3.6k", "14k", "20k").forEach { freq ->
                            Text(freq, fontSize = 10.sp, color = scheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    // Plain-English band labels
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        plainLabels.forEach { lbl ->
                            Text(
                                lbl,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.primary.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            // Connected band-mode selector (Android hardware EQ safely supports 5 bands on most devices)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Shape mode",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.primary,
                    modifier = Modifier.padding(start = 12.dp),
                )
                val modes = listOf(5, 10, 15, 31)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MaterialTokens.connectedRowGap),
                ) {
                    modes.forEachIndexed { idx, count ->
                        val selected = bandCountMode == count
                        val shape = when {
                            selected -> CircleShape
                            idx == 0 -> RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                            idx == modes.lastIndex -> RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 18.dp, bottomEnd = 18.dp)
                            else -> RoundedCornerShape(6.dp)
                        }
                        Surface(
                            onClick = { trackViewModel.setEqBandCountMode(count) },
                            shape = shape,
                            color = if (selected) scheme.primary else materialGroupColor(scheme),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) scheme.onPrimary else scheme.onSurface,
                                )
                            }
                        }
                    }
                }
                if (bandCountMode > 5) {
                    Text(
                        text = "Android's built-in DSP applies the curve across device-supported hardware bands (usually 5).",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }

            // Preset cards with live mini curve preview
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Presets",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.primary,
                    modifier = Modifier.padding(start = 12.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PEAR_EQ_PRESETS.forEach { preset ->
                        val selected = eqState.preset.equals(preset.label, ignoreCase = true)
                        EqPresetMiniCard(
                            label = preset.label,
                            gains = preset.gains,
                            selected = selected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                trackViewModel.applyEqualizerPreset(preset.label)
                            },
                        )
                    }
                    eqState.customPresets.forEach { (name, gains) ->
                        val selected = eqState.preset == name
                        EqPresetMiniCard(
                            label = name,
                            gains = gains,
                            selected = selected,
                            onDelete = { trackViewModel.deleteCustomEqualizerPreset(name) },
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                trackViewModel.applyEqualizerPreset(name)
                            },
                        )
                    }
                }
            }

            // Tone & stereo (Preamp, Bass Boost, Virtualizer)
            MaterialConnectedGroup(title = "Tone & stereo") {
                MaterialConnectedRow(index = 0, count = 3) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Preamp", style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
                            Text(
                                formatSignedDb(preampDb),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.primary,
                            )
                        }
                        Slider(
                            value = preampDb,
                            onValueChange = { trackViewModel.setEqPreampDb(it) },
                            valueRange = -12f..12f,
                            steps = 23,
                            enabled = eqState.isEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = scheme.primary,
                                activeTrackColor = scheme.primary,
                                inactiveTrackColor = scheme.surfaceContainerHighest,
                            ),
                        )
                    }
                }
                MaterialConnectedRow(index = 1, count = 3) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Bass boost", style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
                            Text(
                                "${bassBoost / 10}%",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.primary,
                            )
                        }
                        Slider(
                            value = bassBoost.toFloat(),
                            onValueChange = { trackViewModel.setBassBoostStrength(it.roundToInt()) },
                            valueRange = 0f..1000f,
                            enabled = eqState.isEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = scheme.primary,
                                activeTrackColor = scheme.primary,
                                inactiveTrackColor = scheme.surfaceContainerHighest,
                            ),
                        )
                    }
                }
                MaterialConnectedRow(index = 2, count = 3) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Spatial width", style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
                            Text(
                                "${virtualizer / 10}%",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.primary,
                            )
                        }
                        Slider(
                            value = virtualizer.toFloat(),
                            onValueChange = { trackViewModel.setVirtualizerStrength(it.roundToInt()) },
                            valueRange = 0f..1000f,
                            enabled = eqState.isEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = scheme.primary,
                                activeTrackColor = scheme.primary,
                                inactiveTrackColor = scheme.surfaceContainerHighest,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EqPresetMiniCard(
    label: String,
    gains: List<Float>,
    selected: Boolean,
    onDelete: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) scheme.primaryContainer else materialGroupColor(scheme),
        modifier = Modifier.width(114.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (onDelete != null) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete preset",
                        tint = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = onDelete),
                    )
                }
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
            ) {
                val midY = size.height * 0.5f
                val safe = if (gains.size >= 5) gains.take(5) else List(5) { 0f }
                val pts = safe.mapIndexed { idx, db ->
                    Offset(
                        x = (idx.toFloat() / 4f) * size.width,
                        y = midY - (db / 12f) * (size.height * 0.42f),
                    )
                }
                val path = buildSmoothCurvePath(pts)
                drawLine(
                    color = scheme.outlineVariant.copy(alpha = 0.4f),
                    start = Offset(0f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 1.dp.toPx(),
                )
                drawPath(
                    path = path,
                    color = if (selected) scheme.primary else scheme.onSurfaceVariant,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
    }
}

private fun buildSmoothCurvePath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points[0].x, points[0].y)
    if (points.size == 1) return path
    for (i in 0 until points.lastIndex) {
        val p0 = points[i]
        val p1 = points[i + 1]
        val midX = (p0.x + p1.x) * 0.5f
        path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
    }
    return path
}
