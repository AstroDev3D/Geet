package com.example.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.settings.GeetSettingsRepository
import com.example.data.settings.MornyeAccent
import com.example.ui.components.bounceClick
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.MornyeMotion
import com.example.util.AppIconSwitcher
import com.example.util.AppIcons

/**
 * Replicates Mornye's `AppIconSetting` picker using Geet's own emblem artwork:
 * - Adaptive 4-column grid (wraps to 3 columns on compact widths).
 * - Squircle tiles (`0.225` radius ratio) with diagonal gradient matching the real adaptive XMLs.
 * - Corner check badge with `MornyeMotion.fastSpring` scale + `effectsFastSpring` fade.
 * - "Match the app color" switch syncing launcher icon to the selected `MornyeAccent`.
 */
@Composable
fun AppIconSettingSection(
    selectedIconId: String,
    matchAccent: Boolean,
    currentAccent: MornyeAccent,
    settingsRepository: GeetSettingsRepository,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val switcher = remember(context) { AppIconSwitcher(context.applicationContext) }
    val supported = switcher.supported
    val animSpeed = LocalAnimationSpeed.current
    var pendingChange by remember { mutableStateOf(switcher.pending()) }
    androidx.compose.runtime.LaunchedEffect(selectedIconId, supported) {
        pendingChange = switcher.pending()
    }

    fun chooseIcon(id: String) {
        val normalized = AppIcons.normalize(id)
        settingsRepository.setAppIconVariant(normalized)
        if (supported) {
            switcher.choose(normalized)
            switcher.reconcile(leavingApp = false)
            pendingChange = switcher.pending()
        }
    }

    Material3SettingsGroup(
        title = "App Icon",
        footer = if (supported) {
            if (pendingChange) {
                "Your new icon is queued and will appear on the home screen once you leave Geet."
            } else {
                "On Android, changing the icon updates on the home screen after you leave the app."
            }
        } else {
            "Custom launcher icons require Android 8.0 or newer."
        },
        modifier = modifier,
    ) {
        SwitchPreference(
            title = "Match the app color",
            subtitle = "Keep the launcher icon tinted with your selected accent color",
            icon = Icons.Outlined.Palette,
            checked = matchAccent,
            enabled = supported,
            testTag = "app_icon_match_accent_toggle",
            onCheckedChange = { enabled ->
                settingsRepository.setMatchIconToAccent(enabled)
                if (enabled) {
                    chooseIcon(currentAccent.iconId)
                }
            },
        )
        SettingsGroupDivider()
        val isMaterial = com.example.ui.theme.isMaterialAppearance
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isMaterial) {
                        Modifier
                            .clip(RoundedCornerShape(com.example.ui.theme.MaterialTokens.connectedRowInnerRadius))
                            .background(com.example.ui.theme.materialGroupColor(MaterialTheme.colorScheme))
                    } else Modifier
                )
                .padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
            val columns = if (maxWidth < 290.dp) 3 else 4
            val rows = remember(columns) { AppIcons.all.chunked(columns) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { rowSpecs ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowSpecs.forEach { spec ->
                            val isSelected = AppIcons.normalize(selectedIconId) == spec.id
                            AppIconPreviewTile(
                                spec = spec,
                                isSelected = isSelected,
                                enabled = supported,
                                animSpeed = animSpeed,
                                onClick = {
                                    if (matchAccent && spec.id != currentAccent.iconId) {
                                        settingsRepository.setMatchIconToAccent(false)
                                    }
                                    chooseIcon(spec.id)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(columns - rowSpecs.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIconPreviewTile(
    spec: AppIcons.IconSpec,
    isSelected: Boolean,
    enabled: Boolean,
    animSpeed: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tileShape = RoundedCornerShape(15.dp)
    val foregroundRes = if (spec.isLightSurface) {
        R.drawable.ic_launcher_foreground_dark
    } else {
        R.drawable.ic_launcher_foreground
    }
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    Column(
        modifier = modifier
            .testTag("app_icon_tile_${spec.id}")
            .semantics {
                contentDescription = "${spec.label} app icon"
                selected = isSelected
            }
            .then(
                if (isMaterial) Modifier.clip(tileShape).clickable(enabled = enabled, onClick = onClick)
                else Modifier.bounceClick(pressedScale = 0.92f, enabled = enabled, onClick = onClick)
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(
                        elevation = if (isSelected) 6.dp else 2.dp,
                        shape = tileShape,
                        ambientColor = Color.Black.copy(alpha = 0.24f),
                        spotColor = Color.Black.copy(alpha = 0.24f),
                    )
                    .clip(tileShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(spec.bgTopHex),
                                Color(spec.bgMidHex),
                                Color(spec.bgBottomHex),
                            ),
                        ),
                    )
                    .border(
                        width = if (isSelected) 2.dp else 0.6.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else if (spec.isLightSurface) {
                            Color.Black.copy(alpha = 0.14f)
                        } else {
                            Color.White.copy(alpha = 0.18f)
                        },
                        shape = tileShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = foregroundRes),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(0.92f),
                )
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = isSelected,
                enter = scaleIn(MornyeMotion.fastSpring(animSpeed)) + fadeIn(MornyeMotion.effectsFastSpring(animSpeed)),
                exit = scaleOut(MornyeMotion.fastSpring(animSpeed)) + fadeOut(MornyeMotion.effectsFastSpring(animSpeed)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .border(1.5.dp, MaterialTheme.colorScheme.surfaceContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected icon",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = spec.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
