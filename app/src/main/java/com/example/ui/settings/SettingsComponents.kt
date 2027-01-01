/*
 * Settings UI building blocks adapted from BeatWave's Material 3 Settings Architecture
 * (GPL-3.0) for GEET's offline music player.
 */
package com.example.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.togetherWith
import com.example.ui.utils.materialPressGive
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.settings.COLOR_UNSPECIFIED_ARG
import com.example.data.settings.LocalGeetSettings
import com.example.data.settings.argbIntToColor
import com.example.data.settings.colorToArgbLong

private val MornyeGroupShape = RoundedCornerShape(16.dp)
private val BitChordRowInset = 16.dp
private val BitChordIconSize = 22.dp
private val BitChordIconGap = 14.dp
private val BitChordTextInset = BitChordRowInset + BitChordIconSize + BitChordIconGap

/**
 * Inset grouped card adapted from Mornye's `SettingsGroup` (`surfaceContainer` in Regular;
 * `surfaceContainerLow` with `20dp` radius in Material 3 Expressive mode).
 */
@Composable
fun Material3SettingsGroup(
    title: String? = null,
    modifier: Modifier = Modifier,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val groupShape = if (isMaterial) RoundedCornerShape(com.example.ui.theme.MaterialTokens.radiusCard) else MornyeGroupShape
    Column(modifier = modifier.fillMaxWidth()) {
        if (!title.isNullOrBlank()) {
            Text(
                text = if (isMaterial) title else title.uppercase(java.util.Locale.ROOT),
                style = if (isMaterial) {
                    MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                } else {
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp,
                    )
                },
                color = if (isMaterial) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 14.dp, bottom = 8.dp, top = 4.dp),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(groupShape)
                .then(
                    if (isMaterial) Modifier
                    else Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
                ),
            content = content,
        )
        if (!footer.isNullOrBlank()) {
            Text(
                text = footer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 7.dp),
            )
        }
    }
}

@Composable
fun SettingsGroupDivider() {
    if (com.example.ui.theme.isMaterialAppearance) {
        Spacer(modifier = Modifier.height(com.example.ui.theme.MaterialTokens.connectedRowGap))
    } else {
        HorizontalDivider(
            modifier = Modifier.padding(start = BitChordTextInset),
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        )
    }
}

/**
 * BitChord-style preference row: bare 22dp leading glyph, title + optional subtitle,
 * trailing value + 20dp chevron (or custom trailing switch/badge).
 */
@Composable
fun PreferenceEntry(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.onBackground,
    iconContainerColor: Color = Color.Transparent,
    trailingText: String? = null,
    showChevron: Boolean = true,
    enabled: Boolean = true,
    isDestructive: Boolean = false,
    testTag: String? = null,
    onClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val densityScale = LocalGeetSettings.current.displayDensity.verticalPaddingScale
    val titleColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
        isDestructive -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onBackground
    }
    val resolvedIconTint = when {
        isDestructive -> MaterialTheme.colorScheme.error
        iconTint == MaterialTheme.colorScheme.primary -> MaterialTheme.colorScheme.onBackground
        else -> iconTint
    }

    val isMaterial = com.example.ui.theme.isMaterialAppearance
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isMaterial) {
                    Modifier
                        .clip(RoundedCornerShape(com.example.ui.theme.MaterialTokens.connectedRowInnerRadius))
                        .background(com.example.ui.theme.materialGroupColor(MaterialTheme.colorScheme))
                } else Modifier
            )
            .defaultMinSize(minHeight = (52f * densityScale).coerceAtLeast(48f).dp)
            .let { base -> if (testTag != null) base.testTag(testTag) else base }
            .let { base ->
                if (onClick != null) base.clickable(enabled = enabled, onClick = onClick) else base
            }
            .alpha(if (enabled) 1f else 0.45f)
            .padding(horizontal = if (isMaterial) 20.dp else BitChordRowInset, vertical = (12f * densityScale).dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = resolvedIconTint,
                modifier = Modifier.size(BitChordIconSize),
            )
            Spacer(modifier = Modifier.width(BitChordIconGap))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal),
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailingContent()
        } else {
            if (!trailingText.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showChevron && onClick != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * BitChord-style toggle row with GlassSwitch / iOS toggle.
 */
@Composable
fun SwitchPreference(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    testTag: String? = null,
) {
    PreferenceEntry(
        title = title,
        subtitle = subtitle,
        icon = icon,
        enabled = enabled,
        showChevron = false,
        testTag = testTag,
        onClick = { onCheckedChange(!checked) },
        trailingContent = {
            com.example.ui.components.GlassSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        },
    )
}

/**
 * Mornye / iOS 27 horizontal slider row: bare icon, inline label + tabular value,
 * white pill thumb that swells into a clear refractive glass lens while dragged.
 */
@Composable
fun SliderPreference(
    title: String,
    subtitle: String? = null,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    valueLabel: String,
    steps: Int = 0,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTag: String? = null,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isMaterial) {
                    Modifier
                        .clip(RoundedCornerShape(com.example.ui.theme.MaterialTokens.connectedRowInnerRadius))
                        .background(com.example.ui.theme.materialGroupColor(MaterialTheme.colorScheme))
                } else Modifier
            )
            .let { if (testTag != null) it.testTag(testTag) else it }
            .alpha(if (enabled) 1f else 0.45f)
            .padding(start = if (isMaterial) 20.dp else BitChordRowInset, end = if (isMaterial) 20.dp else BitChordRowInset, top = 12.dp, bottom = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(BitChordIconSize),
                )
                Spacer(modifier = Modifier.width(BitChordIconGap))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        com.example.ui.components.MornyeSlider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            contentDescriptionLabel = "$title $valueLabel",
            modifier = Modifier
                .fillMaxWidth()
                .then(if (icon != null) Modifier.padding(start = BitChordIconSize + BitChordIconGap) else Modifier),
        )
    }
}

/**
 * Multi-choice segmented selector powered by Mornye's velocity-carrying [com.example.ui.components.MornyeSegmentedControl].
 */
@Composable
fun <T> SegmentedPreference(
    title: String,
    subtitle: String? = null,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    enabled: Boolean = true,
    testTagPrefix: String? = null,
) {
    val selectedIdx = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isMaterial) {
                    Modifier
                        .clip(RoundedCornerShape(com.example.ui.theme.MaterialTokens.connectedRowInnerRadius))
                        .background(com.example.ui.theme.materialGroupColor(MaterialTheme.colorScheme))
                } else Modifier
            )
            .alpha(if (enabled) 1f else 0.45f)
            .padding(horizontal = if (isMaterial) 20.dp else BitChordRowInset, vertical = 12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (isMaterial) {
            com.example.ui.material.MaterialSegmentedBar(
                labels = options.map { it.second },
                selectedIndex = selectedIdx,
                enabled = enabled,
                onSelected = { idx ->
                    options.getOrNull(idx)?.let { onSelect(it.first) }
                },
            )
        } else {
            com.example.ui.components.MornyeSegmentedControl(
                labels = options.map { it.second },
                selectedIndex = selectedIdx,
                enabled = enabled,
                onSelected = { idx ->
                    options.getOrNull(idx)?.let { onSelect(it.first) }
                },
            )
        }
    }
}

/**
 * Curated color swatch picker with an "Adaptive / Auto" reset chip for Liquid Glass tints,
 * puck colors, highlight rims, and custom text contrast.
 */
@Composable
fun ColorSwatchPickerPreference(
    title: String,
    subtitle: String? = null,
    selectedArgb: Long,
    swatches: List<Color>,
    onSelectArgb: (Long) -> Unit,
    allowAdaptiveAuto: Boolean = true,
    enabled: Boolean = true,
) {
    val densityScale = LocalGeetSettings.current.displayDensity.verticalPaddingScale
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isMaterial) {
                    Modifier
                        .clip(RoundedCornerShape(com.example.ui.theme.MaterialTokens.connectedRowInnerRadius))
                        .background(com.example.ui.theme.materialGroupColor(MaterialTheme.colorScheme))
                } else Modifier
            )
            .alpha(if (enabled) 1f else 0.5f)
            .padding(horizontal = if (isMaterial) 20.dp else 16.dp, vertical = (13f * densityScale).dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (selectedArgb != COLOR_UNSPECIFIED_ARG) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(argbIntToColor(selectedArgb))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                )
            } else {
                Text(
                    text = "Adaptive",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (allowAdaptiveAuto) {
                val isAuto = selectedArgb == COLOR_UNSPECIFIED_ARG
                Surface(
                    shape = CircleShape,
                    color = if (isAuto) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = if (isAuto) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .height(38.dp)
                        .clip(CircleShape)
                        .clickable(enabled = enabled) { onSelectArgb(COLOR_UNSPECIFIED_ARG) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Adaptive color",
                            tint = if (isAuto) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Auto",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isAuto) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            swatches.forEach { swatch ->
                val swatchArgb = colorToArgbLong(swatch)
                val isSelected = selectedArgb == swatchArgb
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            },
                            shape = CircleShape,
                        )
                        .clickable(enabled = enabled) { onSelectArgb(swatchArgb) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected color",
                            tint = if (swatch.red * 0.299f + swatch.green * 0.587f + swatch.blue * 0.114f > 0.55f) {
                                Color(0xFF161616)
                            } else {
                                Color.White
                            },
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean tonal information callout for settings explanations (e.g., offline privacy, hardware tiers).
 */
@Composable
fun SettingsInfoBanner(
    title: String,
    body: String,
    icon: ImageVector = Icons.Outlined.Info,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                )
            }
        }
    }
}

/**
 * Standard confirmation dialog for destructive or restorative settings actions.
 */
@Composable
fun SettingsConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(if (isMaterial) com.example.ui.theme.MaterialTokens.radiusSheet else 24.dp),
        containerColor = if (isMaterial) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(text = title, fontWeight = FontWeight.Bold) },
        text = { Text(text = message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

/**
 * Shared scaffold for every Settings sub-screen with adaptive max-width container
 * for phones, foldables, and tablets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSubScreenScaffold(
    title: String,
    onNavigateBack: () -> Unit,
    actions: @Composable () -> Unit = {},
    scrollable: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val scheme = MaterialTheme.colorScheme
    if (!isMaterial) {
        Scaffold(
            containerColor = scheme.background,
            topBar = {
                TopAppBar(
                    title = {},
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("settings_subscreen_back"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                            )
                        }
                    },
                    actions = { actions() },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = scheme.background,
                        titleContentColor = scheme.onBackground,
                    ),
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .let { if (scrollable) it.verticalScroll(rememberScrollState()) else it }
                        .padding(contentPadding),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Text(
                        text = title,
                        style = com.example.ui.theme.AppTheme.type.largeTitle,
                        color = scheme.onBackground,
                        modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
                    )
                    content()
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }
        }
        return
    }

    // Material mode: Mornye collapsible pinned visual header (226dp -> 128dp) + connected directional PlaceTabs
    val context = androidx.compose.ui.platform.LocalContext.current
    val settingsRepo = androidx.compose.runtime.remember(context) { com.example.data.settings.GeetSettingsRepository.getInstance(context) }
    val settingsState = settingsRepo.settings.collectAsState().value
    val themePrefs = androidx.compose.runtime.remember(context) { com.example.ui.theme.ThemePreferences(context) }
    val themeMode = themePrefs.themeMode.collectAsState().value
    val facts = com.example.ui.material.LocalSettingsPlaceFacts.current
    val placeMotion = com.example.ui.material.LocalPlaceMotion.current
    val hideHeroCard = LocalHideSubscreenHeroCard.current
    val reduceMotion = com.example.ui.utils.LocalReduceMotion.current
    val animSpeed = com.example.ui.utils.LocalAnimationSpeed.current
    val route = androidx.compose.runtime.remember(title) { com.example.ui.material.mapSettingsTitleToRoute(title) }
    val tabs = androidx.compose.runtime.remember(route) { com.example.ui.material.placeTabsForRoute(route) }
    val tabState = androidx.compose.runtime.remember(route) { androidx.compose.runtime.mutableIntStateOf(0) }
    val scrollState = rememberScrollState()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val maxTravelPx = with(density) { 98.dp.toPx() }
    val shiftPx = with(density) { 40.dp.roundToPx() }
    val collapseT = if (scrollable) (scrollState.value / maxTravelPx).coerceIn(0f, 1f) else 0f
    val headerH = (226f - 98f * collapseT).dp

    Scaffold(
        containerColor = if (hideHeroCard) Color.Transparent else scheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    androidx.compose.material3.FilledTonalIconButton(
                        onClick = onNavigateBack,
                        colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = scheme.surfaceContainerHigh,
                            contentColor = scheme.onSurface,
                        ),
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .testTag("settings_subscreen_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = { actions() },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (hideHeroCard) Color.Transparent else scheme.background,
                    titleContentColor = scheme.onBackground,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
            ) {
                // Pinned collapsible visual hero header (30dp primaryContainer matching Mornye SettingsPlacePage)
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = scheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 2.dp)
                        .height(headerH)
                        .alpha(if (hideHeroCard) 0f else 1f),
                ) {
                    androidx.compose.animation.AnimatedContent(
                        targetState = tabState.intValue,
                        transitionSpec = {
                            if (reduceMotion) {
                                androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                            } else {
                                val dir = if (targetState >= initialState) 1 else -1
                                val spec = androidx.compose.animation.core.spring<androidx.compose.ui.unit.IntOffset>(
                                    dampingRatio = 0.85f,
                                    stiffness = 360f * animSpeed.coerceIn(0.6f, 1.8f),
                                )
                                val fadeSpec = androidx.compose.animation.core.tween<Float>(
                                    durationMillis = (220f / animSpeed.coerceIn(0.6f, 1.8f)).toInt().coerceAtLeast(100),
                                )
                                (androidx.compose.animation.slideInHorizontally(spec) { dir * shiftPx } +
                                    androidx.compose.animation.fadeIn(fadeSpec)) togetherWith
                                    (androidx.compose.animation.slideOutHorizontally(spec) { -dir * shiftPx } +
                                        androidx.compose.animation.fadeOut(fadeSpec))
                            }
                        },
                        label = "settingsPlaceHeaderPartChange",
                    ) { activeTab ->
                        Box(modifier = Modifier.fillMaxSize()) {
                            com.example.ui.material.MaterialSettingsPlacePicture(
                                route = route,
                                settings = settingsState,
                                themeMode = themeMode,
                                eqEnabled = facts.eqEnabled,
                                eqGains = facts.eqGains,
                                coverEnabled = facts.coverEnabled,
                                trackCount = facts.trackCount,
                                activeTabIndex = activeTab,
                                sampleRateHz = facts.sampleRateHz,
                                versionName = facts.versionName,
                                openProgress = 1f,
                            )
                        }
                    }
                }

                // Connected PlaceTabs (44dp height; active = filled primary pill, inactive = tonal pill)
                if (tabs.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        tabs.forEachIndexed { idx, label ->
                            val selected = tabState.intValue == idx
                            val tabInteraction = androidx.compose.runtime.remember {
                                androidx.compose.foundation.interaction.MutableInteractionSource()
                            }
                            val shape = when {
                                selected -> CircleShape
                                idx == 0 -> RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                                idx == tabs.lastIndex -> RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 22.dp, bottomEnd = 22.dp)
                                else -> RoundedCornerShape(6.dp)
                            }
                            Surface(
                                onClick = {
                                    tabState.intValue = idx
                                    placeMotion?.wake()
                                },
                                interactionSource = tabInteraction,
                                shape = shape,
                                color = if (selected) scheme.primary else com.example.ui.theme.materialGroupColor(scheme),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .materialPressGive(tabInteraction, pressedScale = 0.96f),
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
                } else {
                    Spacer(Modifier.height(6.dp))
                }

                androidx.compose.animation.AnimatedContent(
                    targetState = tabState.intValue,
                    transitionSpec = {
                        if (reduceMotion) {
                            androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                        } else {
                            val dir = if (targetState >= initialState) 1 else -1
                            val spec = androidx.compose.animation.core.spring<androidx.compose.ui.unit.IntOffset>(
                                dampingRatio = 0.85f,
                                stiffness = 360f * animSpeed.coerceIn(0.6f, 1.8f),
                            )
                            val fadeSpec = androidx.compose.animation.core.tween<Float>(
                                durationMillis = (200f / animSpeed.coerceIn(0.6f, 1.8f)).toInt().coerceAtLeast(100),
                            )
                            (androidx.compose.animation.slideInHorizontally(spec) { dir * shiftPx } +
                                androidx.compose.animation.fadeIn(fadeSpec)) togetherWith
                                (androidx.compose.animation.slideOutHorizontally(spec) { -dir * shiftPx } +
                                    androidx.compose.animation.fadeOut(fadeSpec))
                        }
                    },
                    label = "settingsPlaceTabContent",
                    modifier = Modifier.fillMaxSize(),
                ) { activeTab ->
                    androidx.compose.runtime.CompositionLocalProvider(
                        LocalSettingsActiveTab provides activeTab,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .let { if (scrollable) it.verticalScroll(scrollState) else it }
                                .padding(contentPadding),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            content()
                            Spacer(modifier = Modifier.height(28.dp))
                        }
                    }
                }
            }
        }
    }
}

val LocalSettingsActiveTab = androidx.compose.runtime.compositionLocalOf { 0 }

/**
 * Set to true by `SettingsScreen`'s unified `SettingsPlaceStage` while the shared flying hero card
 * is in transit, hiding the sub-screen's own header card slot so there is zero doubled illustration.
 */
val LocalHideSubscreenHeroCard = androidx.compose.runtime.compositionLocalOf { false }
