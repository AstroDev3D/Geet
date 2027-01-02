package com.example.ui.settings

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.OnlineLyricsRepository
import com.example.data.settings.GeetSettingsRepository
import com.example.data.settings.LyricsAlignment
import com.example.ui.theme.MaterialTokens
import com.example.ui.theme.isMaterialAppearance
import com.example.ui.theme.materialGroupColor
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Mornye-inspired Lyrics settings screen (`Reading` | `Language` | `Sources`).
 * In Material mode, `SettingsSubScreenScaffold` supplies the pinned animated Lyrics canvas
 * and connected `PlaceTabs` via `LocalSettingsActiveTab`.
 */
@Composable
fun LyricsSettingsScreen(
    settingsRepository: GeetSettingsRepository,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    val lyricsRepo = remember(context) { OnlineLyricsRepository(context.applicationContext) }
    var cachedCount by remember { mutableIntStateOf(lyricsRepo.cachedEntryCount()) }
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        SettingsConfirmDialog(
            title = "Clear online lyrics cache?",
            message = "Removes $cachedCount cached online lyric ${if (cachedCount == 1) "file" else "files"}. Embedded tags and local .lrc files are never touched.",
            confirmLabel = "Clear",
            isDestructive = true,
            onConfirm = {
                lyricsRepo.clearCache()
                cachedCount = 0
                showClearDialog = false
                Toast.makeText(context, "Online lyrics cache cleared", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showClearDialog = false },
        )
    }

    SettingsSubScreenScaffold(
        title = "Lyrics",
        onNavigateBack = onNavigateBack,
    ) {
        val isMatUi = isMaterialAppearance
        val activeTab = LocalSettingsActiveTab.current
        val showReading = !isMatUi || activeTab == 0
        val showLanguage = !isMatUi || activeTab == 1
        val showSources = !isMatUi || activeTab == 2

        if (showReading) {
            Material3SettingsGroup(title = "Reading") {
                DottedDetentSliderPreference(
                    title = "Lyrics text size",
                    valueLabel = "${(settings.lyricsTextScale * 100f).roundToInt()}%",
                    value = settings.lyricsTextScale,
                    valueRange = 0.75f..1.50f,
                    detents = 7,
                    centeredOrigin = false,
                    testTag = "lyrics_text_size_slider",
                    onValueChange = { raw ->
                        val snapped = ((raw / 0.05f).roundToInt() * 0.05f).coerceIn(0.75f, 1.50f)
                        settingsRepository.setLyricsTextScale(snapped)
                    },
                )
                SettingsGroupDivider()
                DottedDetentSliderPreference(
                    title = "Lyrics blur",
                    valueLabel = "${(settings.lyricsBlur * 100f).roundToInt()}%",
                    value = settings.lyricsBlur,
                    valueRange = 0f..1.5f,
                    detents = 7,
                    centeredOrigin = false,
                    testTag = "lyrics_blur_slider",
                    onValueChange = { raw ->
                        val snapped = ((raw / 0.25f).roundToInt() * 0.25f).coerceIn(0f, 1.5f)
                        settingsRepository.setLyricsBlur(snapped)
                    },
                )
                SettingsGroupDivider()
                SegmentedPreference(
                    title = "Lyrics alignment",
                    subtitle = "Horizontal alignment for synced & plain lyrics",
                    options = LyricsAlignment.entries.map { it to it.label },
                    selected = settings.lyricsAlignment,
                    onSelect = { settingsRepository.setLyricsAlignment(it) },
                    testTagPrefix = "lyrics_settings_align",
                )
                SettingsGroupDivider()
                SwitchPreference(
                    title = "Keep screen on while viewing lyrics",
                    subtitle = "Prevent the display from sleeping while the lyrics panel is open",
                    icon = Icons.Outlined.LightMode,
                    checked = settings.lyricsKeepScreenOn,
                    onCheckedChange = { settingsRepository.setLyricsKeepScreenOn(it) },
                    testTag = "lyrics_keep_screen_on_toggle",
                )
                SettingsGroupDivider()
                val offsetLabel = when {
                    settings.lyricsOffsetMs == 0 -> "In sync"
                    settings.lyricsOffsetMs > 0 -> String.format(Locale.US, "+%.1fs", settings.lyricsOffsetMs / 1000f)
                    else -> String.format(Locale.US, "%.1fs", settings.lyricsOffsetMs / 1000f)
                }
                DottedDetentSliderPreference(
                    title = "Lyrics timing",
                    valueLabel = offsetLabel,
                    value = settings.lyricsOffsetMs / 1000f,
                    valueRange = -5.0f..5.0f,
                    detents = 21,
                    centeredOrigin = true,
                    testTag = "lyrics_timing_slider",
                    onValueChange = { rawSec ->
                        val snappedMs = ((rawSec * 2f).roundToInt() * 500).coerceIn(-5000, 5000)
                        settingsRepository.setLyricsOffsetMs(snappedMs)
                    },
                )
                SettingsGroupDivider()
                SwitchPreference(
                    title = "Lyric line in player",
                    subtitle = "Show the live synced lyric preview beneath the artist",
                    icon = Icons.Outlined.FormatQuote,
                    checked = settings.playerShowLyricLine,
                    onCheckedChange = { settingsRepository.setPlayerShowLyricLine(it) },
                    testTag = "lyrics_inline_line_toggle",
                )
                SettingsGroupDivider()
                SwitchPreference(
                    title = "Automatic fullscreen lyrics",
                    subtitle = "Hide controls after 5 seconds idle while playing synced lyrics",
                    icon = Icons.Outlined.Fullscreen,
                    checked = settings.autoFullscreenLyrics,
                    onCheckedChange = { settingsRepository.setAutoFullscreenLyrics(it) },
                    testTag = "lyrics_auto_fullscreen_toggle",
                )
            }
        }

        if (showLanguage) {
            Material3SettingsGroup(
                title = "Language",
                footer = "Secondary and romanized lines appear automatically whenever embedded or online lyrics provide them.",
            ) {
                SwitchPreference(
                    title = "Show romanization / secondary line",
                    subtitle = "Display transliteration or secondary lyric line underneath",
                    icon = Icons.Outlined.Translate,
                    checked = settings.lyricsShowRomanization,
                    onCheckedChange = { settingsRepository.setLyricsShowRomanization(it) },
                    testTag = "lyrics_romanization_toggle",
                )
                SettingsGroupDivider()
                SwitchPreference(
                    title = "Prefer synced lyrics",
                    subtitle = "Pick time-synced LRC over plain lyrics when searching online",
                    icon = Icons.Outlined.Sync,
                    checked = settings.lyricsPreferSynced,
                    onCheckedChange = { settingsRepository.setLyricsPreferSynced(it) },
                    testTag = "lyrics_prefer_synced_toggle",
                )
            }
        }

        if (showSources) {
            Material3SettingsGroup(
                title = "Online Sources",
                footer = "Embedded tags and local .lrc sidecar files are always used first and never hit the network. Fetched lyrics are cached offline.",
            ) {
                SwitchPreference(
                    title = "Fetch online lyrics automatically",
                    subtitle = "Only runs when a song has no embedded or local .lrc lyrics",
                    icon = Icons.Outlined.CloudDownload,
                    checked = settings.lyricsAutoFetchOnline,
                    onCheckedChange = { settingsRepository.setLyricsAutoFetchOnline(it) },
                    testTag = "lyrics_auto_fetch_toggle",
                )
                SettingsGroupDivider()
                SwitchPreference(
                    title = "Zarz-LRC (Apple Music)",
                    subtitle = "Priority 1 · Word- & line-synced catalog lyrics via lyrics.zarz.moe",
                    icon = Icons.Outlined.Language,
                    checked = settings.lyricsEnableZarzLrc,
                    enabled = settings.lyricsAutoFetchOnline,
                    onCheckedChange = { settingsRepository.setLyricsEnableZarzLrc(it) },
                    testTag = "lyrics_provider_zarz_toggle",
                )
                SettingsGroupDivider()
                SwitchPreference(
                    title = "LRCLIB",
                    subtitle = "Priority 2 · Community synced & plain database (lrclib.net)",
                    icon = Icons.Outlined.Language,
                    checked = settings.lyricsEnableLrcLib,
                    enabled = settings.lyricsAutoFetchOnline,
                    onCheckedChange = { settingsRepository.setLyricsEnableLrcLib(it) },
                    testTag = "lyrics_provider_lrclib_toggle",
                )
                SettingsGroupDivider()
                SwitchPreference(
                    title = "LyricsPlus",
                    subtitle = "Priority 3 · KPOE fallback mirrors for synced lyrics",
                    icon = Icons.Outlined.Language,
                    checked = settings.lyricsEnableLyricsPlus,
                    enabled = settings.lyricsAutoFetchOnline,
                    onCheckedChange = { settingsRepository.setLyricsEnableLyricsPlus(it) },
                    testTag = "lyrics_provider_lyricsplus_toggle",
                )
            }

            Material3SettingsGroup(title = "Cache") {
                PreferenceEntry(
                    title = "Clear online lyrics cache",
                    subtitle = if (cachedCount > 0) {
                        "$cachedCount cached ${if (cachedCount == 1) "song" else "songs"} stored for offline use"
                    } else {
                        "No cached online lyrics yet"
                    },
                    icon = Icons.Outlined.DeleteOutline,
                    isDestructive = cachedCount > 0,
                    showChevron = false,
                    enabled = cachedCount > 0,
                    testTag = "lyrics_clear_cache_row",
                    onClick = { showClearDialog = true },
                )
            }
        }
    }
}

/**
 * Mornye-style dotted detent slider with pill value readout and optional center zero origin.
 */
@Composable
private fun DottedDetentSliderPreference(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    detents: Int,
    centeredOrigin: Boolean,
    testTag: String,
    onValueChange: (Float) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isMat = isMaterialAppearance
    val latestOnChange by rememberUpdatedState(onValueChange)
    var widthPx by remember { mutableFloatStateOf(0f) }
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isMat) {
                    Modifier
                        .clip(RoundedCornerShape(MaterialTokens.connectedRowInnerRadius))
                        .background(materialGroupColor(scheme))
                } else Modifier
            )
            .padding(horizontal = if (isMat) 20.dp else 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            Surface(
                shape = CircleShape,
                color = if (centeredOrigin && abs(value) < 0.05f) scheme.surfaceContainerHighest else scheme.primaryContainer,
            ) {
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (centeredOrigin && abs(value) < 0.05f) scheme.onSurfaceVariant else scheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .testTag(testTag)
                .onSizeChanged { widthPx = it.width.toFloat() }
                .semantics {
                    contentDescription = "$title $valueLabel"
                    progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange)
                }
                .pointerInput(valueRange) {
                    detectTapGestures { offset ->
                        if (widthPx > 0f) {
                            val next = valueRange.start + (offset.x / widthPx).coerceIn(0f, 1f) * span
                            latestOnChange(next)
                        }
                    }
                }
                .pointerInput(valueRange) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        if (widthPx > 0f) {
                            val next = valueRange.start + (change.position.x / widthPx).coerceIn(0f, 1f) * span
                            latestOnChange(next)
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val cy = size.height * 0.5f
                val trackH = 8.dp.toPx()
                val thumbW = 4.dp.toPx()
                val thumbH = 26.dp.toPx()
                val padX = thumbW * 0.5f + 2.dp.toPx()
                val usableW = (w - padX * 2f).coerceAtLeast(1f)
                val hx = padX + frac * usableW

                // Inactive track
                drawRoundRect(
                    color = scheme.surfaceContainerHighest,
                    topLeft = Offset(padX, cy - trackH * 0.5f),
                    size = Size(usableW, trackH),
                    cornerRadius = CornerRadius(trackH * 0.5f, trackH * 0.5f),
                )

                // Active track fill (from center when centeredOrigin, else from start)
                val fillStart = if (centeredOrigin) padX + usableW * 0.5f else padX
                val leftEdge = minOf(fillStart, hx)
                val rightEdge = maxOf(fillStart, hx)
                if (rightEdge - leftEdge > 1f) {
                    drawRoundRect(
                        color = scheme.primary,
                        topLeft = Offset(leftEdge, cy - trackH * 0.5f),
                        size = Size(rightEdge - leftEdge, trackH),
                        cornerRadius = CornerRadius(trackH * 0.5f, trackH * 0.5f),
                    )
                }

                // Dotted detents
                val dotCount = detents.coerceAtLeast(2)
                for (i in 0 until dotCount) {
                    val t = i.toFloat() / (dotCount - 1)
                    val dx = padX + t * usableW
                    if (abs(dx - hx) < 8.dp.toPx()) continue
                    val isCenterDot = centeredOrigin && i == dotCount / 2
                    val insideActive = dx in leftEdge..rightEdge
                    drawCircle(
                        color = if (insideActive) scheme.onPrimary.copy(alpha = 0.72f) else scheme.onSurfaceVariant.copy(alpha = if (isCenterDot) 0.75f else 0.40f),
                        radius = if (isCenterDot) 2.6.dp.toPx() else 1.8.dp.toPx(),
                        center = Offset(dx, cy),
                    )
                }

                // Vertical stadium handle thumb
                drawRoundRect(
                    color = scheme.primary,
                    topLeft = Offset(hx - thumbW * 0.5f, cy - thumbH * 0.5f),
                    size = Size(thumbW, thumbH),
                    cornerRadius = CornerRadius(thumbW * 0.5f, thumbW * 0.5f),
                )
            }
        }
    }
}
