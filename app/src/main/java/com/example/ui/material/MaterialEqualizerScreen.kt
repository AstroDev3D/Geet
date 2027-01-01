package com.example.ui.material

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RemoveRedEye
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import com.example.service.DspConfig
import com.example.service.EqBandTables
import com.example.service.EqFilterType
import com.example.service.ParametricFilter
import com.example.ui.PEAR_EQ_PRESETS
import com.example.ui.TrackViewModel
import com.example.ui.player.openSystemOutputSwitcher
import com.example.ui.theme.MaterialTokens
import com.example.ui.theme.materialGroupColor
import com.example.ui.utils.LocalReduceMotion
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Full-screen Material 3 Expressive Pullable-Shape Equalizer recreating Mornye's
 * `screens/equalizer/shape_page.dart`, `sound_shape.dart`, and `equalizer_line.dart`.
 *
 * Connected directly to Geet's zero-allocation 64-bit Media3 biquad DSP cascade
 * (`GeetEqualizerAudioSink` inside `PlaybackService`) across 5, 10, 15, 31 graphic
 * ISO bands AND full Parametric mode (Peak / Low Shelf / High Shelf, Freq, Gain, Q).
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
    val globalGainDb by trackViewModel.globalGainDb.collectAsStateWithLifecycle()
    val bassBoost by trackViewModel.bassBoostStrength.collectAsStateWithLifecycle()
    val virtualizer by trackViewModel.virtualizerStrength.collectAsStateWithLifecycle()
    val bypassedHold by trackViewModel.eqBypassedTemporarily.collectAsStateWithLifecycle()
    val outputName by trackViewModel.activeOutputDeviceName.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        trackViewModel.refreshOutputDevice(context)
    }

    var showWithoutCurve by remember { mutableStateOf(true) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }
    var draggingBand by remember { mutableIntStateOf(-1) }
    var selectedParamFilter by remember { mutableIntStateOf(0) }

    val activeCount = EqBandTables.normalizeCount(eqState.bandCount)
    val bandGains = remember(eqState.activeBands, activeCount) {
        EqBandTables.interpolateGains(eqState.activeBands, activeCount)
    }
    val bandFreqs = remember(activeCount) { EqBandTables.frequenciesForCount(activeCount) }
    val paramFilters = eqState.parametricFilters.ifEmpty { EqBandTables.DEFAULT_PARAMETRIC_FILTERS }
    val safeParamIdx = selectedParamFilter.coerceIn(0, paramFilters.lastIndex)

    // True biquad response model matching PlaybackService audio output 1:1
    val liveDspConfig = remember(
        eqState.isEnabled,
        bypassedHold,
        activeCount,
        bandGains,
        eqState.parametricMode,
        paramFilters,
        preampDb,
    ) {
        DspConfig(
            enabled = eqState.isEnabled,
            bypassHold = bypassedHold,
            bandCount = activeCount,
            bandGains = bandGains,
            parametricMode = eqState.parametricMode,
            parametricFilters = paramFilters,
            preampDb = preampDb,
        )
    }

    val curveSamples = remember(liveDspConfig) {
        val sampleCount = 72
        val minLog = ln(20.0)
        val maxLog = ln(20000.0)
        FloatArray(sampleCount) { i ->
            val t = i.toDouble() / (sampleCount - 1).toDouble()
            val freq = exp(minLog + (maxLog - minLog) * t)
            EqBandTables.totalMagnitudeDb(liveDspConfig, freq).toFloat().coerceIn(-12f, 12f)
        }
    }

    androidx.activity.compose.BackHandler(onBack = onBack)
    DisposableEffect(Unit) {
        onDispose { trackViewModel.setEqBypassHold(false) }
    }

    val animProgressState = animateFloatAsState(
        targetValue = if (!eqState.isEnabled || bypassedHold) 0f else 1f,
        animationSpec = if (reduceMotion || draggingBand >= 0) tween(0) else spring(stiffness = 280f, dampingRatio = 0.78f),
        label = "eqCurveEnable",
    )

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
        // Header bar: Back + Equalizer [DSP] + M3E master switch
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
                        text = "64-bit DSP",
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

            // Legend row: With equalizer / Without toggle / Reset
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
                    text = "Flat",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.primary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            trackViewModel.resetEqualizerFlat()
                            trackViewModel.setEqPreampDb(0f)
                            trackViewModel.setGlobalGainDb(0f)
                            trackViewModel.setBassBoostStrength(0)
                            trackViewModel.setVirtualizerStrength(0)
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            // Large Pullable Glowing SoundShape Canvas (plots true biquad response)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = scheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val compareBg by animateColorAsState(
                            targetValue = if (bypassedHold) scheme.tertiaryContainer else scheme.surfaceContainerHighest,
                            animationSpec = if (reduceMotion) snap() else tween(180),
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
                                    try {
                                        do {
                                            val event = awaitPointerEvent()
                                        } while (event.changes.any { it.pressed })
                                    } finally {
                                        trackViewModel.setEqBypassHold(false)
                                    }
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
                                text = "Preamp ${formatSignedDb(preampDb)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    val latestParamFilters by rememberUpdatedState(paramFilters)
                    val latestSafeParamIdx by rememberUpdatedState(safeParamIdx)
                    val latestActiveCount by rememberUpdatedState(activeCount)
                    val latestParamMode by rememberUpdatedState(eqState.parametricMode)
                    val gridDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) }
                    val flatDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) }
                    val linePath = remember { Path() }
                    val fillPath = remember { Path() }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .pointerInput(eqState.parametricMode) {
                                detectTapGestures { offset ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val padX = 16.dp.toPx()
                                    val usableW = (w - padX * 2f).coerceAtLeast(1f)
                                    val normX = ((offset.x - padX) / usableW).coerceIn(0f, 1f)
                                    val db = ((0.5f - (offset.y / h)) / 0.42f * 12f).coerceIn(-12f, 12f)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (latestParamMode) {
                                        val filters = latestParamFilters
                                        if (filters.isEmpty()) return@detectTapGestures
                                        val freq = logPosToFreq(normX)
                                        val nearest = filters.indices.minByOrNull { idx ->
                                            val fx = freqToLogPos(filters[idx].frequency)
                                            kotlin.math.abs(fx - normX)
                                        } ?: latestSafeParamIdx.coerceIn(0, filters.lastIndex)
                                        selectedParamFilter = nearest
                                        val cur = filters[nearest]
                                        trackViewModel.upsertParametricFilter(
                                            nearest,
                                            cur.copy(frequency = freq, gainDb = db.toDouble()),
                                        )
                                    } else {
                                        val count = latestActiveCount.coerceAtLeast(1)
                                        val bandIdx = (normX * (count - 1)).roundToInt().coerceIn(0, count - 1)
                                        trackViewModel.updateEqualizerBand(bandIdx, db)
                                    }
                                }
                            }
                            .pointerInput(eqState.parametricMode) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val padX = 16.dp.toPx()
                                        val usableW = (w - padX * 2f).coerceAtLeast(1f)
                                        val normX = ((start.x - padX) / usableW).coerceIn(0f, 1f)
                                        if (latestParamMode) {
                                            val filters = latestParamFilters
                                            if (filters.isEmpty()) return@detectDragGestures
                                            val nearest = filters.indices.minByOrNull { idx ->
                                                kotlin.math.abs(freqToLogPos(filters[idx].frequency) - normX)
                                            } ?: 0
                                            draggingBand = nearest
                                            selectedParamFilter = nearest
                                        } else {
                                            val count = latestActiveCount.coerceAtLeast(1)
                                            draggingBand = (normX * (count - 1)).roundToInt().coerceIn(0, count - 1)
                                        }
                                    },
                                    onDragEnd = { draggingBand = -1 },
                                    onDragCancel = { draggingBand = -1 },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        val padX = 16.dp.toPx()
                                        val usableW = (w - padX * 2f).coerceAtLeast(1f)
                                        val normX = ((change.position.x - padX) / usableW).coerceIn(0f, 1f)
                                        val db = ((0.5f - (change.position.y / h)) / 0.42f * 12f).coerceIn(-12f, 12f)
                                        if (latestParamMode) {
                                            val filters = latestParamFilters
                                            if (filters.isEmpty()) return@detectDragGestures
                                            val idx = draggingBand.coerceIn(0, filters.lastIndex)
                                            val cur = filters[idx]
                                            trackViewModel.upsertParametricFilter(
                                                idx,
                                                cur.copy(frequency = logPosToFreq(normX), gainDb = db.toDouble()),
                                            )
                                        } else {
                                            val count = latestActiveCount.coerceAtLeast(1)
                                            val bandIdx = (normX * (count - 1)).roundToInt().coerceIn(0, count - 1)
                                            draggingBand = bandIdx
                                            trackViewModel.updateEqualizerBand(bandIdx, db)
                                        }
                                    },
                                )
                            },
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val animProgress = animProgressState.value
                            val w = size.width
                            val h = size.height
                            val midY = h * 0.5f
                            val padX = 16.dp.toPx()
                            val usableW = (w - padX * 2f).coerceAtLeast(1f)

                            val dbLines = floatArrayOf(-12f, -6f, 0f, 6f, 12f)
                            for (db in dbLines) {
                                val y = midY - (db / 12f) * (h * 0.42f)
                                drawLine(
                                    color = if (db == 0f) scheme.outline.copy(alpha = 0.35f) else scheme.outlineVariant.copy(alpha = 0.22f),
                                    start = Offset(0f, y),
                                    end = Offset(w, y),
                                    strokeWidth = if (db == 0f) 1.2.dp.toPx() else 0.75.dp.toPx(),
                                    pathEffect = if (db == 0f) null else gridDashEffect,
                                )
                            }

                            if (showWithoutCurve) {
                                drawLine(
                                    color = scheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    start = Offset(padX, midY),
                                    end = Offset(w - padX, midY),
                                    strokeWidth = 2.dp.toPx(),
                                    pathEffect = flatDashEffect,
                                )
                            }

                            val count = curveSamples.size
                            if (count == 0) return@Canvas
                            val denom = (count - 1).coerceAtLeast(1).toFloat()
                            linePath.reset()
                            var prevX = padX
                            var prevY = midY
                            for (idx in 0 until count) {
                                val x = padX + (idx.toFloat() / denom) * usableW
                                val y = midY - ((curveSamples[idx] * animProgress) / 12f) * (h * 0.42f)
                                if (idx == 0) {
                                    linePath.moveTo(x, y)
                                } else {
                                    val midX = (prevX + x) * 0.5f
                                    linePath.cubicTo(midX, prevY, midX, y, x, y)
                                }
                                prevX = x
                                prevY = y
                            }
                            fillPath.reset()
                            fillPath.addPath(linePath)
                            fillPath.lineTo(prevX, midY)
                            fillPath.lineTo(padX, midY)
                            fillPath.close()

                            val curveColor = if (!eqState.isEnabled || bypassedHold) {
                                scheme.onSurfaceVariant.copy(alpha = 0.5f)
                            } else {
                                scheme.primary
                            }

                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(curveColor.copy(alpha = 0.30f), curveColor.copy(alpha = 0.06f)),
                                ),
                            )
                            drawPath(
                                path = linePath,
                                color = curveColor.copy(alpha = 0.22f),
                                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
                            )
                            drawPath(
                                path = linePath,
                                color = curveColor,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                            )

                            // Interactive control nodes
                            if (eqState.parametricMode) {
                                paramFilters.forEachIndexed { idx, f ->
                                    val pt = Offset(
                                        x = padX + freqToLogPos(f.frequency) * usableW,
                                        y = midY - ((f.gainDb.toFloat() * animProgress) / 12f) * (h * 0.42f),
                                    )
                                    val activeNode = idx == safeParamIdx || draggingBand == idx
                                    drawCircle(
                                        color = curveColor.copy(alpha = if (activeNode) 0.35f else 0.14f),
                                        radius = if (activeNode) 16.dp.toPx() else 10.dp.toPx(),
                                        center = pt,
                                    )
                                    drawCircle(
                                        color = if (activeNode) scheme.tertiary else curveColor,
                                        radius = if (activeNode) 7.5.dp.toPx() else 5.dp.toPx(),
                                        center = pt,
                                    )
                                    drawCircle(color = scheme.surface, radius = 2.4.dp.toPx(), center = pt)
                                }
                            } else {
                                val dotRadius = when {
                                    activeCount >= 31 -> 2.8.dp.toPx()
                                    activeCount >= 15 -> 4.dp.toPx()
                                    else -> 5.5.dp.toPx()
                                }
                                bandGains.forEachIndexed { idx, db ->
                                    val x = padX + (idx.toFloat() / (bandGains.lastIndex.coerceAtLeast(1))) * usableW
                                    val y = midY - ((db * animProgress) / 12f) * (h * 0.42f)
                                    val isDragging = draggingBand == idx
                                    if (activeCount >= 15) {
                                        drawLine(
                                            color = curveColor.copy(alpha = if (isDragging) 0.7f else 0.25f),
                                            start = Offset(x, midY),
                                            end = Offset(x, y),
                                            strokeWidth = if (isDragging) 3.dp.toPx() else 1.5.dp.toPx(),
                                            cap = StrokeCap.Round,
                                        )
                                    }
                                    drawCircle(
                                        color = curveColor.copy(alpha = if (isDragging) 0.35f else 0.16f),
                                        radius = if (isDragging) 13.dp.toPx() else dotRadius * 1.9f,
                                        center = Offset(x, y),
                                    )
                                    drawCircle(
                                        color = curveColor,
                                        radius = if (isDragging) 6.5.dp.toPx() else dotRadius,
                                        center = Offset(x, y),
                                    )
                                    if (activeCount < 31 || isDragging) {
                                        drawCircle(color = scheme.surface, radius = (dotRadius * 0.44f).coerceAtLeast(1.4.dp.toPx()), center = Offset(x, y))
                                    }
                                }
                            }
                        }
                    }

                    // Dynamic non-overlapping frequency axis
                    val axisLabels = remember(eqState.parametricMode, bandFreqs) {
                        if (eqState.parametricMode || bandFreqs.size > 7) {
                            listOf("20", "63", "200", "630", "2k", "6.3k", "20k")
                        } else {
                            bandFreqs.map { EqBandTables.formatFrequency(it) }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        axisLabels.forEach { freq ->
                            Text(freq, fontSize = 10.sp, color = scheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        listOf("Deep", "Bass", "Warmth", "Voices", "Clarity", "Air").forEach { lbl ->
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

            // Shape mode selector: 5 | 10 | 15 | 31 | Para
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Shape mode",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.primary,
                    modifier = Modifier.padding(start = 12.dp),
                )
                val modes = listOf("5" to 5, "10" to 10, "15" to 15, "31" to 31, "Para" to -1)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MaterialTokens.connectedRowGap),
                ) {
                    modes.forEachIndexed { idx, (label, countVal) ->
                        val selected = if (countVal == -1) eqState.parametricMode else (!eqState.parametricMode && activeCount == countVal)
                        val shape = when {
                            selected -> CircleShape
                            idx == 0 -> RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                            idx == modes.lastIndex -> RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 18.dp, bottomEnd = 18.dp)
                            else -> RoundedCornerShape(6.dp)
                        }
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (countVal == -1) {
                                    trackViewModel.setEqParametricMode(true)
                                } else {
                                    trackViewModel.setEqBandCountMode(countVal)
                                }
                            },
                            shape = shape,
                            color = if (selected) scheme.primary else materialGroupColor(scheme),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) scheme.onPrimary else scheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = if (eqState.parametricMode) {
                        "Direct 64-bit Audio EQ Cookbook biquad cascade running inside ExoPlayer (${paramFilters.size} filters)."
                    } else {
                        "All $activeCount ISO bands run natively in ExoPlayer's 64-bit biquad DSP with 5 ms ramp smoothing & peak limiter."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }

            // Parametric filter editor panel
            if (eqState.parametricMode) {
                val activeFilter = paramFilters[safeParamIdx]
                MaterialConnectedGroup(title = "Parametric filters") {
                    MaterialConnectedRow(index = 0, count = 4) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            paramFilters.forEachIndexed { idx, f ->
                                val isSel = idx == safeParamIdx
                                Surface(
                                    onClick = { selectedParamFilter = idx },
                                    shape = CircleShape,
                                    color = if (isSel) scheme.primary else scheme.surfaceContainerHighest,
                                ) {
                                    Text(
                                        text = "${idx + 1} · ${EqBandTables.formatFrequency(f.frequency.roundToInt())}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isSel) scheme.onPrimary else scheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    )
                                }
                            }
                            if (paramFilters.size < ParametricFilter.MAX_FILTERS) {
                                Surface(
                                    onClick = {
                                        trackViewModel.addParametricFilter()
                                        selectedParamFilter = paramFilters.size
                                    },
                                    shape = CircleShape,
                                    color = scheme.secondaryContainer,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add filter",
                                        tint = scheme.onSecondaryContainer,
                                        modifier = Modifier.padding(6.dp).size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                    MaterialConnectedRow(index = 1, count = 4) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            EqFilterType.entries.forEach { fType ->
                                val selected = activeFilter.type == fType
                                Surface(
                                    onClick = {
                                        trackViewModel.upsertParametricFilter(safeParamIdx, activeFilter.copy(type = fType))
                                    },
                                    shape = CircleShape,
                                    color = if (selected) scheme.primaryContainer else scheme.surfaceContainerHighest,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    ) {
                                        Text(
                                            fType.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                            if (paramFilters.size > 1) {
                                FilledTonalIconButton(
                                    onClick = {
                                        trackViewModel.removeParametricFilter(safeParamIdx)
                                        selectedParamFilter = (safeParamIdx - 1).coerceAtLeast(0)
                                    },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove filter", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    MaterialConnectedRow(index = 2, count = 4) {
                        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Frequency", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                                Text(
                                    "${activeFilter.frequency.roundToInt()} Hz",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = scheme.primary,
                                )
                            }
                            Slider(
                                value = freqToLogPos(activeFilter.frequency),
                                onValueChange = { pos ->
                                    trackViewModel.upsertParametricFilter(
                                        safeParamIdx,
                                        activeFilter.copy(frequency = logPosToFreq(pos)),
                                    )
                                },
                                valueRange = 0f..1f,
                            )
                        }
                    }
                    MaterialConnectedRow(index = 3, count = 4) {
                        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Gain · Q", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                                Text(
                                    "${formatSignedDb(activeFilter.gainDb.toFloat())}  ·  Q ${String.format(java.util.Locale.US, "%.2f", activeFilter.q)}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = scheme.primary,
                                )
                            }
                            Slider(
                                value = activeFilter.gainDb.toFloat(),
                                onValueChange = { db ->
                                    trackViewModel.upsertParametricFilter(
                                        safeParamIdx,
                                        activeFilter.copy(gainDb = db.toDouble()),
                                    )
                                },
                                valueRange = -12f..12f,
                            )
                            Slider(
                                value = activeFilter.q.toFloat().coerceIn(0.1f, 12f),
                                onValueChange = { q ->
                                    trackViewModel.upsertParametricFilter(
                                        safeParamIdx,
                                        activeFilter.copy(q = q.toDouble()),
                                    )
                                },
                                valueRange = 0.1f..12f,
                            )
                        }
                    }
                }
            }

            // Preset cards with live mini curve preview (multi-band accurate)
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
                        val selected = !eqState.parametricMode && eqState.preset.equals(preset.label, ignoreCase = true)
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
                        val selected = !eqState.parametricMode && eqState.preset == name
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

            // Tone & stereo (Preamp, Global Gain, Bass Boost, Spatial Width)
            MaterialConnectedGroup(title = "Tone & stereo") {
                MaterialConnectedRow(index = 0, count = 4) {
                    EqSliderRow(
                        label = "Preamp",
                        valueLabel = formatSignedDb(preampDb),
                        value = preampDb,
                        valueRange = -12f..12f,
                        steps = 23,
                        enabled = eqState.isEnabled,
                        onValueChange = { trackViewModel.setEqPreampDb(it) },
                    )
                }
                MaterialConnectedRow(index = 1, count = 4) {
                    EqSliderRow(
                        label = "Global gain",
                        valueLabel = formatSignedDb(globalGainDb),
                        value = globalGainDb,
                        valueRange = -12f..12f,
                        steps = 23,
                        enabled = true,
                        onValueChange = { trackViewModel.setGlobalGainDb(it) },
                    )
                }
                MaterialConnectedRow(index = 2, count = 4) {
                    EqSliderRow(
                        label = "Bass boost",
                        valueLabel = "${bassBoost / 10}%",
                        value = bassBoost.toFloat(),
                        valueRange = 0f..1000f,
                        steps = 0,
                        enabled = eqState.isEnabled,
                        onValueChange = { trackViewModel.setBassBoostStrength(it.roundToInt()) },
                    )
                }
                MaterialConnectedRow(index = 3, count = 4) {
                    EqSliderRow(
                        label = "Spatial width",
                        valueLabel = "${virtualizer / 10}%",
                        value = virtualizer.toFloat(),
                        valueRange = 0f..1000f,
                        steps = 0,
                        enabled = eqState.isEnabled,
                        onValueChange = { trackViewModel.setVirtualizerStrength(it.roundToInt()) },
                    )
                }
            }
        }
    }
}

@Composable
private fun EqSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
            Text(
                valueLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = scheme.primary,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = scheme.primary,
                activeTrackColor = scheme.primary,
                inactiveTrackColor = scheme.surfaceContainerHighest,
            ),
        )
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
                val safe = if (gains.isNotEmpty()) gains else List(5) { 0f }
                val denom = (safe.lastIndex).coerceAtLeast(1).toFloat()
                val pts = safe.mapIndexed { idx, db ->
                    Offset(
                        x = (idx.toFloat() / denom) * size.width,
                        y = midY - (db.coerceIn(-12f, 12f) / 12f) * (size.height * 0.42f),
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

private fun freqToLogPos(freqHz: Double): Float {
    val minLog = ln(20.0)
    val maxLog = ln(20000.0)
    val f = freqHz.coerceIn(20.0, 20000.0)
    return ((ln(f) - minLog) / (maxLog - minLog)).toFloat().coerceIn(0f, 1f)
}

private fun logPosToFreq(normX: Float): Double {
    val minLog = ln(20.0)
    val maxLog = ln(20000.0)
    return exp(minLog + (maxLog - minLog) * normX.coerceIn(0f, 1f).toDouble()).coerceIn(20.0, 20000.0)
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
