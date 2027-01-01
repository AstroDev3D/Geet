package com.example.ui.components

import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.data.Track
import com.example.ui.TrackCover
import com.example.ui.utils.Motion
import com.example.ui.utils.springPop

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackItem(
    track: Track,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onLikeToggle: () -> Unit,
    onShowOptions: () -> Unit,
    isCurrentTrack: Boolean = isPlaying,
    showLikeButton: Boolean = true,
    showDivider: Boolean = true,
    onShowOptionsAt: ((Offset) -> Unit)? = null,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = MaterialTheme.colorScheme
    val isDark = matScheme.surface.luminance() < 0.5f
    val activeHighlight = if (isMaterial) matScheme.primaryContainer.copy(alpha = 0.55f)
    else matScheme.primary.copy(alpha = if (isDark) 0.14f else 0.09f)
    val primaryTextColor = matScheme.onSurface
    val secondaryTextColor = matScheme.onSurfaceVariant
    val accentColor = matScheme.primary

    val codecText = track.codec ?: track.mimeType?.substringAfter("audio/")?.uppercase(java.util.Locale.ROOT)
    val isLossless = codecText?.contains("FLAC", ignoreCase = true) == true ||
        codecText?.contains("ALAC", ignoreCase = true) == true ||
        codecText?.contains("WAV", ignoreCase = true) == true
    val durSecs = (track.durationMs / 1000L).coerceAtLeast(0L)
    val durStr = if (durSecs >= 3600L) {
        String.format(java.util.Locale.ROOT, "%d:%02d:%02d", durSecs / 3600L, (durSecs % 3600L) / 60L, durSecs % 60L)
    } else {
        String.format(java.util.Locale.ROOT, "%d:%02d", durSecs / 60L, durSecs % 60L)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var moreCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val triggerOptions: () -> Unit = {
        val c = moreCoords
        if (onShowOptionsAt != null && c != null && c.isAttached) {
            onShowOptionsAt(c.localToRoot(Offset(c.size.width * 0.5f, c.size.height * 0.5f)))
        } else {
            onShowOptions()
        }
    }
    val heartTint by animateColorAsState(
        targetValue = if (track.isFavorite) {
            if (isMaterial) matScheme.primary else Color(0xFFFF375F)
        } else {
            secondaryTextColor.copy(alpha = 0.72f)
        },
        animationSpec = Motion.appear(),
        label = "trackHeartTint",
    )

    val artCorner = if (isMaterial) com.example.ui.theme.MaterialTokens.radiusCover else 10.dp
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(if (isMaterial) com.example.ui.theme.MaterialTokens.radiusControl else 14.dp))
                .background(
                    when {
                        isPressed -> primaryTextColor.copy(alpha = 0.10f)
                        isCurrentTrack -> activeHighlight
                        else -> Color.Transparent
                    }
                )
                .testTag("track_item_${track.id}")
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = triggerOptions,
                )
                .padding(
                    horizontal = 10.dp,
                    vertical = (8f * com.example.data.settings.LocalGeetSettings.current.displayDensity.verticalPaddingScale).dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                TrackCover(
                    coverUrl = track.coverUrl,
                    contentDescription = "${track.title} cover",
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(artCorner))
                        .then(
                            if (isMaterial) Modifier else Modifier.border(
                                width = 0.5.dp,
                                color = Color.White.copy(alpha = if (isDark) 0.14f else 0.5f),
                                shape = RoundedCornerShape(artCorner),
                            )
                        ),
                )
                if (isCurrentTrack) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(artCorner))
                            .background(Color.Black.copy(alpha = 0.52f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        SoundWaveEqualizer(
                            isPlaying = isPlaying,
                            color = Color.White,
                            barCount = 3,
                            height = 16.dp,
                            barWidth = 3.dp,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(13.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = if (isCurrentTrack) accentColor else primaryTextColor,
                    fontSize = 15.5.sp,
                    fontWeight = if (isCurrentTrack) FontWeight.SemiBold else FontWeight.Medium,
                    letterSpacing = (-0.15).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isLossless) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(accentColor.copy(alpha = if (isDark) 0.18f else 0.10f))
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "LOSSLESS",
                                fontSize = 9.5.sp,
                                color = accentColor,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.25.sp,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = track.artist.ifBlank { "Local Audio" },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (track.durationMs > 0L) {
                        Text(
                            text = " · $durStr",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = secondaryTextColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            if (showLikeButton) {
                IconButton(
                    onClick = onLikeToggle,
                    modifier = Modifier.size(40.dp),
                ) {
                    if (isMaterial) {
                        Icon(
                            imageVector = if (track.isFavorite) {
                                androidx.compose.material.icons.Icons.Rounded.Favorite
                            } else {
                                androidx.compose.material.icons.Icons.Rounded.FavoriteBorder
                            },
                            contentDescription = if (track.isFavorite) "Remove from liked" else "Like track",
                            tint = heartTint,
                            modifier = Modifier
                                .size(20.dp)
                                .springPop(active = track.isFavorite),
                        )
                    } else {
                        Icon(
                            painter = painterResource(
                                if (track.isFavorite) SolarIcons.HeartBold else SolarIcons.HeartLinear
                            ),
                            contentDescription = if (track.isFavorite) "Remove from liked" else "Like track",
                            tint = heartTint,
                            modifier = Modifier
                                .size(20.dp)
                                .springPop(active = track.isFavorite),
                        )
                    }
                }
            }

            IconButton(
                onClick = triggerOptions,
                modifier = Modifier
                    .size(40.dp)
                    .onGloballyPositioned { moreCoords = it },
            ) {
                if (isMaterial) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.MoreVert,
                        contentDescription = "Track options",
                        tint = secondaryTextColor.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Icon(
                        painter = painterResource(SolarIcons.MoreDots),
                        contentDescription = "Track options",
                        tint = secondaryTextColor.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        if (showDivider && !isMaterial) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 85.dp, end = 20.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.75f),
            )
        }
    }
}
