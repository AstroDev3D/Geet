package com.example.ui.openui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.SolarIcons
import com.example.ui.utils.pressScale
import com.example.ui.utils.staggeredAppear

/**
 * Native Jetpack Compose renderer for [OpenUILangParser] documents.
 *
 * Mirrors the `OpenUIView(source, library, onAction)` contract of `thesysdev/openui`,
 * rendering structured bento tiles with iOS 26 hairline glass cards, Solar icons
 * (`icons.d2studio.dev`), and 60fps staggered GPU reveals (`60fps.design/apps`).
 */
@Composable
fun OpenUIView(
    source: String,
    modifier: Modifier = Modifier,
    onAction: (OpenUIAction) -> Unit = {},
) {
    val document = remember(source) { OpenUILangParser.parse(source) }
    val root = document.root ?: return
    Box(modifier = modifier.fillMaxWidth()) {
        RenderOpenUINode(node = root, index = 0, onAction = onAction)
    }
}

@Composable
private fun RenderOpenUINode(
    node: OpenUINode,
    index: Int,
    onAction: (OpenUIAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (node !is OpenUINode.Component) return
    when (node.name) {
        "Stack" -> {
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                node.args.forEachIndexed { idx, child ->
                    RenderOpenUINode(node = child, index = idx, onAction = onAction)
                }
            }
        }

        "BentoRow" -> {
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                node.args.forEachIndexed { idx, child ->
                    RenderOpenUINode(
                        node = child,
                        index = index * 2 + idx,
                        onAction = onAction,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        "StatTile" -> {
            val label = node.args.getOrNull(0).asText()
            val value = node.args.getOrNull(1).asText()
            val subtitle = node.args.getOrNull(2).asText()
            val iconKey = node.args.getOrNull(3).asText()
            val route = node.args.getOrNull(4).asText().ifBlank { null }
            IosBentoStatTile(
                label = label,
                value = value,
                subtitle = subtitle,
                iconKey = iconKey,
                index = index,
                modifier = modifier,
                onClick = route?.let { r -> { onAction(OpenUIAction.Navigate(r)) } },
            )
        }
    }
}

@Composable
private fun IosBentoStatTile(
    label: String,
    value: String,
    subtitle: String,
    iconKey: String,
    index: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }

    val (iconRes, badgeTint) = when (iconKey) {
        "heart" -> SolarIcons.HeartBold to Color(0xFFFF375F)       // Apple Music rose
        "playlist" -> SolarIcons.PlaylistBold to Color(0xFF5E5CE6) // iOS Indigo
        "sparkles" -> SolarIcons.Sparkles to Color(0xFFFF9F0A)     // iOS Amber / Hi-Res
        else -> SolarIcons.LibraryBold to MaterialTheme.colorScheme.primary
    }

    val cardColor = if (isDark) {
        Color(0xFF1C1C1E)
    } else {
        Color.White
    }
    val borderTop = Color.White.copy(alpha = if (isDark) 0.14f else 0.90f)
    val borderBottom = if (isDark) {
        Color.White.copy(alpha = 0.04f)
    } else {
        Color.Black.copy(alpha = 0.06f)
    }

    Column(
        modifier = modifier
            .staggeredAppear(index = index, offsetYDp = 14f)
            .pressScale(interactionSource = interactionSource, pressedScale = 0.96f, enabled = onClick != null)
            .clip(RoundedCornerShape(22.dp))
            .background(cardColor, RoundedCornerShape(22.dp))
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(listOf(borderTop, borderBottom)),
                shape = RoundedCornerShape(22.dp),
            )
            .let { base ->
                if (onClick != null) {
                    base.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else {
                    base
                }
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeTint.copy(alpha = if (isDark) 0.22f else 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = label,
                    tint = badgeTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Icon(
                painter = painterResource(SolarIcons.ChevronRight),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(16.dp),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun OpenUINode?.asText(): String = when (this) {
    is OpenUINode.TextValue -> value
    is OpenUINode.NumberValue -> if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
    is OpenUINode.BoolValue -> value.toString()
    else -> ""
}
