package com.example.ui.settings

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.outlined.BlurOff
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LensBlur
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.settings.GeetSettingsRepository
import com.example.data.settings.GeetSettingsState
import com.example.data.settings.argbIntToColor
import com.example.ui.components.DevicePerformanceTier
import com.example.ui.components.GlassEffectConfig
import com.example.ui.components.GlassStyle
import com.example.ui.components.LocalAppBackdrop
import com.example.ui.components.backdrop.backdrops.layerBackdrop
import com.example.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.example.ui.components.glassContentColorFor
import com.example.ui.components.isGlassSupported
import com.example.ui.components.liquidGlass
import com.example.ui.components.rememberDevicePerformanceTier
import com.example.ui.theme.ThemePreferences
import kotlin.math.roundToInt

private val GlassSurfaceSwatches = listOf(
    Color(0xFF1A1A22),
    Color(0xFF101828),
    Color(0xFF1F162A),
    Color(0xFF11231C),
    Color(0xFF281915),
    Color(0xFFF6F7FB),
    Color(0xFFEAF2FF),
    Color(0xFFFFF4EC),
)

private val GlassAccentSwatches = listOf(
    Color(0xFFFFFFFF),
    Color(0xFF8B9DFF),
    Color(0xFF38BDF8),
    Color(0xFF34D399),
    Color(0xFFF472B6),
    Color(0xFFFF8A50),
    Color(0xFFFACC15),
    Color(0xFFC084FC),
)

private val GlassTextSwatches = listOf(
    Color(0xFFFFFFFF),
    Color(0xFF141418),
    Color(0xFFE2E8F0),
    Color(0xFFFDE68A),
    Color(0xFFBAE6FD),
)

/**
 * Dedicated BeatWave-derived Liquid Glass customization screen with a REAL live
 * `Modifier.liquidGlass` + `LayerBackdrop` interactive preview card at the top.
 */
@Composable
fun GlassEffectSettingsScreen(
    settingsRepository: GeetSettingsRepository,
    themePreferences: ThemePreferences,
    onNavigateBack: () -> Unit,
) {
    val state by settingsRepository.settings.collectAsStateWithLifecycle()
    val reduceBlur by themePreferences.reduceBlur.collectAsStateWithLifecycle()
    val liveConfig = remember(state, reduceBlur) { state.toGlassEffectConfig(reduceBlurOverride = reduceBlur) }
    val glassSupported = isGlassSupported()
    val deviceTier = rememberDevicePerformanceTier()
    val supportsAgslLens = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    var showResetDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        SettingsConfirmDialog(
            title = "Reset Liquid Glass?",
            message = "Restore all glass style, blur, vibrancy, refraction, tint, puck, and highlight parameters back to GEET defaults?",
            confirmLabel = "Reset",
            onConfirm = {
                themePreferences.setReduceBlur(false)
                settingsRepository.resetGlassToDefaults()
                showResetDialog = false
            },
            onDismiss = { showResetDialog = false },
        )
    }

    SettingsSubScreenScaffold(
        title = "Liquid Glass",
        onNavigateBack = onNavigateBack,
        actions = {
            IconButton(
                onClick = { showResetDialog = true },
                modifier = Modifier.testTag("glass_reset_icon_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.RestartAlt,
                    contentDescription = "Reset Liquid Glass defaults",
                )
            }
        },
    ) {
        // 1. REAL LIVE INTERACTIVE LIQUID GLASS PREVIEW
        LiveLiquidGlassPreviewCard(
            config = liveConfig,
            settings = state,
            reduceBlur = reduceBlur,
        )

        if (!glassSupported) {
            SettingsInfoBanner(
                title = "Android 12+ Required for Live Backdrop Blur",
                body = "This device runs below Android 12 (API 31). GEET automatically uses clean translucent tint rendering while preserving your chosen colors and opacity.",
                icon = Icons.Outlined.BlurOff,
            )
        } else if (reduceBlur) {
            SettingsInfoBanner(
                title = "Reduce Dynamic Blur is Active",
                body = "Dynamic backdrop capture is paused for battery and accessibility. Turn off Reduce Dynamic Blur below to inspect live Liquid or Blur shaders.",
                icon = Icons.Outlined.BlurOff,
            )
        }

        // 2. Master Controls & Style
        Material3SettingsGroup(title = "Glass Engine") {
            SwitchPreference(
                title = "Enable Liquid Glass",
                subtitle = "Master switch for translucent glass chrome across GEET",
                icon = Icons.Default.AutoAwesome,
                checked = state.glassGlobalEnabled,
                onCheckedChange = { settingsRepository.setGlassGlobalEnabled(it) },
                testTag = "glass_master_toggle",
            )
            SettingsGroupDivider()
            SwitchPreference(
                title = "Reduce Dynamic Blur",
                subtitle = "Force lightweight translucent fill to save GPU & battery",
                icon = Icons.Outlined.BlurOff,
                checked = reduceBlur,
                onCheckedChange = { enabled ->
                    themePreferences.setReduceBlur(enabled)
                },
                testTag = "glass_reduce_blur_toggle",
            )
            SettingsGroupDivider()
            SegmentedPreference(
                title = "Glass Rendering Style",
                subtitle = when (liveConfig.style) {
                    GlassStyle.LIQUID -> "Full refraction lens, specular edge rim, vibrancy, and blur"
                    GlassStyle.BLUR -> "Clean frosted backdrop blur without lens refraction"
                    GlassStyle.TRANSPARENT -> "Zero-capture translucent tint fill at configured opacity"
                },
                options = listOf(
                    GlassStyle.LIQUID to "Liquid",
                    GlassStyle.BLUR to "Frosted Blur",
                    GlassStyle.TRANSPARENT to "Transparent",
                ),
                selected = if (reduceBlur) GlassStyle.TRANSPARENT else state.glassStyle,
                enabled = state.glassGlobalEnabled,
                testTagPrefix = "glass_style",
                onSelect = { style ->
                    if (style != GlassStyle.TRANSPARENT && reduceBlur) {
                        themePreferences.setReduceBlur(false)
                    } else if (style == GlassStyle.TRANSPARENT) {
                        themePreferences.setReduceBlur(true)
                    }
                    settingsRepository.setGlassStyle(style)
                },
            )
        }

        // 3. Curated default: tuck raw shader sliders behind Developer / Advanced toggle
        var showAdvancedShaderControls by remember { mutableStateOf(false) }
        Material3SettingsGroup(title = "Advanced / Labs") {
            SwitchPreference(
                title = "Developer Shader Controls",
                subtitle = "Expose raw blur, vibrancy, refraction lens, and tint overrides",
                icon = Icons.Outlined.Tune,
                checked = showAdvancedShaderControls,
                onCheckedChange = { showAdvancedShaderControls = it },
                testTag = "glass_advanced_toggle",
            )
        }

        if (showAdvancedShaderControls) {
            val opticsEnabled = state.glassGlobalEnabled && !reduceBlur && state.glassStyle != GlassStyle.TRANSPARENT
            val lensControlsEnabled = opticsEnabled && state.glassStyle == GlassStyle.LIQUID && supportsAgslLens
            Material3SettingsGroup(title = "Optics & Refraction") {
            SliderPreference(
                title = "Blur Radius",
                subtitle = "Gaussian backdrop blur radius in dp",
                value = state.glassBlurRadius,
                valueRange = 0f..12f,
                onValueChange = { settingsRepository.setGlassBlurRadius(it) },
                valueLabel = "${String.format("%.1f", state.glassBlurRadius)} dp",
                enabled = opticsEnabled,
                icon = Icons.Default.BlurOn,
                testTag = "glass_blur_slider",
            )
            SettingsGroupDivider()
            SliderPreference(
                title = "Vibrancy",
                subtitle = "Color saturation boost sampled from behind the glass",
                value = state.glassVibrancy,
                valueRange = 0f..2f,
                onValueChange = { settingsRepository.setGlassVibrancy(it) },
                valueLabel = "${(state.glassVibrancy * 100f).roundToInt()}%",
                enabled = opticsEnabled,
                icon = Icons.Outlined.Tune,
                testTag = "glass_vibrancy_slider",
            )
            SettingsGroupDivider()
            SliderPreference(
                title = "Surface Opacity",
                subtitle = "Tint fill density layered over the refracted backdrop",
                value = state.glassSurfaceOpacity,
                valueRange = 0.15f..0.90f,
                onValueChange = { settingsRepository.setGlassSurfaceOpacity(it) },
                valueLabel = "${(state.glassSurfaceOpacity * 100f).roundToInt()}%",
                enabled = state.glassGlobalEnabled,
                icon = Icons.Outlined.Layers,
                testTag = "glass_opacity_slider",
            )
            SettingsGroupDivider()
            SliderPreference(
                title = "Lens Height",
                subtitle = if (supportsAgslLens) {
                    "Curved glass refraction rim height (Android 13+ AGSL)"
                } else {
                    "Requires Android 13+ (API 33) RuntimeShader"
                },
                value = state.glassLensHeight,
                valueRange = 0f..1f,
                onValueChange = { settingsRepository.setGlassLensHeight(it) },
                valueLabel = "${(state.glassLensHeight * 100f).roundToInt()}%",
                enabled = lensControlsEnabled,
                icon = Icons.Outlined.LensBlur,
                testTag = "glass_lens_height_slider",
            )
            SettingsGroupDivider()
            SliderPreference(
                title = "Lens Refraction Amount",
                subtitle = "Optical bend strength along pill borders",
                value = state.glassLensAmount,
                valueRange = 0f..1f,
                onValueChange = { settingsRepository.setGlassLensAmount(it) },
                valueLabel = "${(state.glassLensAmount * 100f).roundToInt()}%",
                enabled = lensControlsEnabled,
                testTag = "glass_lens_amount_slider",
            )
            SettingsGroupDivider()
            SwitchPreference(
                title = "Chromatic Aberration",
                subtitle = if (deviceTier == DevicePerformanceTier.HIGH && supportsAgslLens) {
                    "Subtle RGB prism dispersion along curved glass edges"
                } else {
                    "Active on high-tier Android 13+ devices (tier: ${deviceTier.name})"
                },
                checked = state.glassChromaticAberration,
                onCheckedChange = { settingsRepository.setGlassChromaticAberration(it) },
                enabled = lensControlsEnabled,
                testTag = "glass_chromatic_toggle",
            )
            SettingsGroupDivider()
            SwitchPreference(
                title = "Depth Effect",
                subtitle = "Adds subtle optical depth perspective inside liquid refraction",
                checked = state.glassDepthEffect,
                onCheckedChange = { settingsRepository.setGlassDepthEffect(it) },
                enabled = lensControlsEnabled,
                testTag = "glass_depth_toggle",
            )
        }

        // 4. Colors, Specular Rim & Puck
        Material3SettingsGroup(title = "Colors, Rim & Selection Puck") {
            ColorSwatchPickerPreference(
                title = "Surface Tint Color",
                subtitle = "Base wash blended over blurred content",
                selectedArgb = state.glassSurfaceTintArgb,
                swatches = GlassSurfaceSwatches,
                onSelectArgb = { settingsRepository.setGlassSurfaceTintArgb(it) },
                enabled = state.glassGlobalEnabled,
            )
            SettingsGroupDivider()
            ColorSwatchPickerPreference(
                title = "Navigation Puck Color",
                subtitle = "Active tab glow inside the floating navigation bar",
                selectedArgb = state.glassPuckArgb,
                swatches = GlassAccentSwatches,
                onSelectArgb = { settingsRepository.setGlassPuckArgb(it) },
                enabled = state.glassGlobalEnabled,
            )
            SettingsGroupDivider()
            SliderPreference(
                title = "Puck Opacity",
                subtitle = "Resting wash strength of the floating tab selection puck",
                value = state.glassPuckOpacity,
                valueRange = 0.25f..1.0f,
                onValueChange = { settingsRepository.setGlassPuckOpacity(it) },
                valueLabel = "${(state.glassPuckOpacity * 100f).roundToInt()}%",
                enabled = state.glassGlobalEnabled,
                testTag = "glass_puck_opacity_slider",
            )
            SettingsGroupDivider()
            ColorSwatchPickerPreference(
                title = "Specular Rim Color",
                subtitle = "Directional edge highlight around glass pills",
                selectedArgb = state.glassHighlightArgb,
                swatches = GlassAccentSwatches,
                onSelectArgb = { settingsRepository.setGlassHighlightArgb(it) },
                enabled = state.glassGlobalEnabled,
            )
            SettingsGroupDivider()
            SliderPreference(
                title = "Specular Rim Opacity",
                subtitle = "Brightness of the outer glass rim catchlight",
                value = state.glassHighlightOpacity,
                valueRange = 0f..1f,
                onValueChange = { settingsRepository.setGlassHighlightOpacity(it) },
                valueLabel = "${(state.glassHighlightOpacity * 100f).roundToInt()}%",
                enabled = state.glassGlobalEnabled,
                testTag = "glass_highlight_opacity_slider",
            )
            SettingsGroupDivider()
            SwitchPreference(
                title = "Adaptive Text Contrast",
                subtitle = "Automatically picks crisp dark or light text over your glass tint",
                icon = Icons.Outlined.Contrast,
                checked = state.glassAdaptiveContrast,
                onCheckedChange = { settingsRepository.setGlassAdaptiveContrast(it) },
                enabled = state.glassGlobalEnabled,
                testTag = "glass_adaptive_contrast_toggle",
            )
            if (!state.glassAdaptiveContrast) {
                SettingsGroupDivider()
                ColorSwatchPickerPreference(
                    title = "Custom Glass Text Color",
                    subtitle = "Manual foreground tint on glass pills",
                    selectedArgb = state.glassTextArgb,
                    swatches = GlassTextSwatches,
                    onSelectArgb = { settingsRepository.setGlassTextArgb(it) },
                    allowAdaptiveAuto = true,
                    enabled = state.glassGlobalEnabled,
                )
            }
        }

        // 5. Per-Component Toggles
        Material3SettingsGroup(title = "Apply Glass To Components") {
            SwitchPreference(
                title = "Floating Navigation Bar",
                subtitle = "Apply liquid glass to the floating bottom navigation capsule",
                checked = state.glassNavBarEnabled,
                onCheckedChange = { settingsRepository.setGlassNavBarEnabled(it) },
                enabled = state.glassGlobalEnabled,
                testTag = "glass_component_navbar",
            )
            SettingsGroupDivider()
            SwitchPreference(
                title = "Floating Mini Player",
                subtitle = "Apply liquid glass to the docked now-playing pill",
                checked = state.glassMiniPlayerEnabled,
                onCheckedChange = { settingsRepository.setGlassMiniPlayerEnabled(it) },
                enabled = state.glassGlobalEnabled,
                testTag = "glass_component_mini_player",
            )
            SettingsGroupDivider()
            SwitchPreference(
                title = "Full Music Player Controls",
                subtitle = "Apply liquid glass to action pills, sheets, and panels inside the player",
                checked = state.glassPlayerEnabled,
                onCheckedChange = { settingsRepository.setGlassPlayerEnabled(it) },
                enabled = state.glassGlobalEnabled,
                testTag = "glass_component_player",
            )
        }
        } // end showAdvancedShaderControls

        // 6. Reset Card
        Material3SettingsGroup {
            PreferenceEntry(
                title = "Reset Liquid Glass to Defaults",
                subtitle = "Restore factory blur, refraction, opacity, and adaptive colors",
                icon = Icons.Default.RestartAlt,
                isDestructive = true,
                showChevron = false,
                testTag = "glass_reset_row",
                onClick = { showResetDialog = true },
            )
        }
    }
}

/**
 * Interactive preview card rendering a genuine `LayerBackdrop` + `Modifier.liquidGlass`
 * miniature Floating Mini Player and Floating Navigation Bar over a rich colorful canvas.
 */
@Composable
private fun LiveLiquidGlassPreviewCard(
    config: GlassEffectConfig,
    settings: GeetSettingsState,
    reduceBlur: Boolean,
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val previewBackdrop = rememberLayerBackdrop()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val primaryColor = MaterialTheme.colorScheme.primary

    val resolvedTint = if (config.surfaceTintColor.isSpecified) {
        config.surfaceTintColor
    } else if (isDark) {
        Color(0xFF1A1A22)
    } else {
        Color(0xFFF6F6FA)
    }
    val textColor = if (!settings.glassAdaptiveContrast && settings.glassTextArgb != -1L) {
        argbIntToColor(settings.glassTextArgb)
    } else {
        glassContentColorFor(
            behind = if (isDark) Color(0xFF1B1932) else Color(0xFFDFE6FF),
            tint = resolvedTint,
            opacity = config.surfaceOpacity,
        )
    }

    val previewMiniConfig = remember(config, settings.glassMiniPlayerEnabled) {
        if (settings.glassMiniPlayerEnabled && settings.glassGlobalEnabled) {
            config
        } else {
            config.copy(style = GlassStyle.TRANSPARENT, surfaceOpacity = 0.88f)
        }
    }
    val previewNavConfig = remember(config, settings.glassNavBarEnabled) {
        if (settings.glassNavBarEnabled && settings.glassGlobalEnabled) {
            config
        } else {
            config.copy(style = GlassStyle.TRANSPARENT, surfaceOpacity = 0.88f)
        }
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF12121A),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(214.dp)
            .testTag("liquid_glass_live_preview"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Vivid layered artwork backdrop recorded by the REAL LayerBackdrop pipeline
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer()
                    .layerBackdrop(backdrop = previewBackdrop)
                    .graphicsLayer(),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF1E1B4B),
                                Color(0xFF7C3AED),
                                Color(0xFFEC4899),
                                Color(0xFFF97316),
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height),
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xCC38BDF8), Color.Transparent),
                            center = Offset(size.width * 0.22f, size.height * 0.30f),
                            radius = size.width * 0.42f,
                        ),
                        center = Offset(size.width * 0.22f, size.height * 0.30f),
                        radius = size.width * 0.42f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xCCFACC15), Color.Transparent),
                            center = Offset(size.width * 0.82f, size.height * 0.72f),
                            radius = size.width * 0.38f,
                        ),
                        center = Offset(size.width * 0.82f, size.height * 0.72f),
                        radius = size.width * 0.38f,
                    )
                    // High-frequency crisp geometric lines behind the pills so blur & refraction are unmistakable
                    val stripeCount = 10
                    val step = size.width / stripeCount
                    for (i in 0..stripeCount) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.20f),
                            start = Offset(i * step, 0f),
                            end = Offset(i * step - 48f, size.height),
                            strokeWidth = 3f,
                        )
                    }
                }
            }

            // Live badge at top-left
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.42f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
            ) {
                Text(
                    text = "LIVE PREVIEW · ${if (reduceBlur) "REDUCED" else config.style.name}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            // Real Modifier.liquidGlass surfaces sampling previewBackdrop
            CompositionLocalProvider(LocalAppBackdrop provides previewBackdrop) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Miniature Floating Mini Player using real Modifier.liquidGlass
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .liquidGlass(
                                config = previewMiniConfig,
                                shape = RoundedCornerShape(24.dp),
                                applyEdgeEffects = true,
                                highlightAlpha = config.highlightOpacity.coerceIn(0.15f, 0.9f),
                            )
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFEC4899), Color(0xFF6366F1))
                                    )
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Midnight Resonance",
                                color = textColor,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "GEET Liquid Glass",
                                color = textColor.copy(alpha = 0.72f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = textColor,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = null,
                            tint = textColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    // Miniature Floating Navigation Bar with clickable interactive puck
                    val previewTabs = listOf(
                        Icons.Default.Home to "Home",
                        Icons.Default.LibraryMusic to "Library",
                        Icons.Outlined.FavoriteBorder to "Liked",
                    )
                    val puckBase = if (config.puckColor.isSpecified) config.puckColor else primaryColor
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .liquidGlass(
                                config = previewNavConfig,
                                shape = CircleShape,
                                applyEdgeEffects = true,
                                highlightAlpha = config.highlightOpacity.coerceIn(0.15f, 0.9f),
                            )
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        previewTabs.forEachIndexed { index, (tabIcon, tabLabel) ->
                            val selected = index == activeTab
                            val tabBg by animateColorAsState(
                                targetValue = if (selected) {
                                    puckBase.copy(alpha = (0.34f * config.puckOpacity).coerceIn(0.12f, 0.65f))
                                } else {
                                    Color.Transparent
                                },
                                label = "previewPuck_$index",
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(tabBg, CircleShape)
                                    .let { m ->
                                        if (selected) {
                                            m.border(
                                                0.8.dp,
                                                Color.White.copy(alpha = 0.42f * config.puckOpacity),
                                                CircleShape,
                                            )
                                        } else {
                                            m
                                        }
                                    }
                                    .clickable { activeTab = index },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = tabIcon,
                                    contentDescription = tabLabel,
                                    tint = if (selected) textColor else textColor.copy(alpha = 0.68f),
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = tabLabel,
                                    color = if (selected) textColor else textColor.copy(alpha = 0.68f),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
