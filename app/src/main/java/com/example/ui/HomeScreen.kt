package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Track
import com.example.ui.components.IosCircularIconButton
import com.example.ui.components.SolarIcons
import com.example.ui.components.SoundWaveEqualizer
import com.example.ui.openui.GeetOpenUISchema
import com.example.ui.openui.OpenUIAction
import com.example.ui.openui.OpenUIView
import com.example.ui.theme.ThemeViewModel
import com.example.ui.utils.pressScale
import com.example.ui.utils.staggeredAppear
import java.io.File

private val PLAYLIST_GRADIENTS = listOf(
    listOf(Color(0xFFFA2D48), Color(0xFFFF6482)),
    listOf(Color(0xFF5E5CE6), Color(0xFFBF5AF2)),
    listOf(Color(0xFF0A84FF), Color(0xFF64D2FF)),
    listOf(Color(0xFFFF9F0A), Color(0xFFFF375F)),
    listOf(Color(0xFF30D158), Color(0xFF0A84FF)),
)

@Composable
fun HomeScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToDownloaded: () -> Unit,
    onNavigateToPlaylists: () -> Unit,
    onNavigateToLiked: () -> Unit,
    onNavigateToRecent: () -> Unit,
    trackViewModel: TrackViewModel,
    themeViewModel: ThemeViewModel? = null,
    bottomInset: PaddingValues = PaddingValues(0.dp)
) {
    val tracks by trackViewModel.tracks.collectAsStateWithLifecycle(initialValue = emptyList())
    val favoriteTracks by trackViewModel.favoriteTracks.collectAsStateWithLifecycle(initialValue = emptyList())
    val playlists by trackViewModel.playlists.collectAsStateWithLifecycle(initialValue = emptyList())
    val queue by trackViewModel.queue.collectAsStateWithLifecycle(initialValue = emptyList())
    val pinnedTracks by trackViewModel.pinnedTracks.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle()

    val greeting = rememberCurrentGreeting()
    val coverPhotoPath by (themeViewModel?.coverPhotoPath?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) })
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val losslessCount = remember(tracks) {
        tracks.count { t ->
            val codec = t.codec ?: t.mimeType?.substringAfter("audio/")
            codec?.contains("FLAC", ignoreCase = true) == true ||
                codec?.contains("ALAC", ignoreCase = true) == true ||
                codec?.contains("WAV", ignoreCase = true) == true
        }
    }
    val totalDurationLabel = remember(tracks) {
        val totalMinutes = tracks.sumOf { it.durationMs.coerceAtLeast(0L) } / 60_000L
        when {
            totalMinutes >= 60 -> "${totalMinutes / 60}h ${totalMinutes % 60}m"
            totalMinutes > 0 -> "$totalMinutes min"
            else -> "Ready offline"
        }
    }

    val openUiScript = remember(tracks.size, favoriteTracks.size, playlists.size, losslessCount, totalDurationLabel) {
        GeetOpenUISchema.librarySnapshotScript(
            trackCount = tracks.size,
            likedCount = favoriteTracks.size,
            playlistCount = playlists.size,
            losslessCount = losslessCount,
            totalDurationLabel = totalDurationLabel,
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = bottomInset,
    ) {
        item {
            // iOS Large-Title Header with official Geet branding & circular Solar Settings button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = 18.dp, end = 12.dp, top = 16.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_app_logo),
                        contentDescription = "Geet App Icon",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = 0.75.dp,
                                color = Color.White.copy(alpha = if (isDark) 0.20f else 0.70f),
                                shape = RoundedCornerShape(12.dp),
                            ),
                    )
                    Column {
                        Text(
                            text = greeting.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Geet",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 31.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.8).sp,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }

                IosCircularIconButton(
                    iconRes = SolarIcons.SettingsLinear,
                    contentDescription = "Settings",
                    onClick = onNavigateToSettings,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // iOS Editorial Hero Card (preserves custom 16:9 Cover Photo when configured)
            val hasCoverPhoto = !coverPhotoPath.isNullOrEmpty() &&
                runCatching { File(coverPhotoPath!!).exists() }.getOrDefault(false)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .staggeredAppear(index = 0, offsetYDp = 16f)
                    .clip(RoundedCornerShape(26.dp))
                    .aspectRatio(16f / 9.2f)
                    .background(
                        Brush.linearGradient(
                            colors = if (isDark) {
                                listOf(Color(0xFF1F1D2C), Color(0xFF2D1724), Color(0xFF12121A))
                            } else {
                                listOf(Color(0xFF261C2C), Color(0xFF561D35), Color(0xFF1D1D26))
                            }
                        )
                    )
                    .border(
                        width = 0.75.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.28f),
                                Color.White.copy(alpha = 0.06f),
                            )
                        ),
                        shape = RoundedCornerShape(26.dp),
                    ),
            ) {
                if (hasCoverPhoto) {
                    AsyncImage(
                        model = File(coverPhotoPath!!),
                        contentDescription = "Home Cover Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.16f),
                                        Color.Black.copy(alpha = 0.68f),
                                    )
                                )
                            )
                    )
                } else {
                    // Subtle atmospheric corner glow
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.34f),
                                        Color.Transparent,
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_app_logo),
                            contentDescription = "Geet Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(0.75.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(14.dp)),
                        )
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = currentTrack?.title ?: "Geet Studio Audio",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (currentTrack != null) {
                                    SoundWaveEqualizer(
                                        isPlaying = isPlaying,
                                        color = Color(0xFFFF6482),
                                        height = 11.dp,
                                        barWidth = 2.5.dp,
                                    )
                                }
                                Text(
                                    text = currentTrack?.artist ?: "Offline Lossless & Synced Lyrics",
                                    fontSize = 13.sp,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Bottom frosted action pills inside the Hero card
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HeroActionPill(
                        label = "Playlists",
                        iconRes = SolarIcons.PlaylistBold,
                        containerColor = Color.White,
                        contentColor = Color(0xFF111113),
                        onClick = onNavigateToPlaylists,
                        modifier = Modifier.weight(1f),
                    )
                    HeroActionPill(
                        label = "Offline",
                        iconRes = SolarIcons.DownloadBold,
                        containerColor = Color.White.copy(alpha = 0.22f),
                        contentColor = Color.White,
                        borderColor = Color.White.copy(alpha = 0.30f),
                        onClick = onNavigateToDownloaded,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
        }

        // OpenUI Lang Generative Bento Snapshot (live local library metrics)
        item {
            IosSectionTitle(title = "At a Glance")
            OpenUIView(
                source = openUiScript,
                modifier = Modifier.padding(horizontal = 16.dp),
                onAction = { action ->
                    if (action is OpenUIAction.Navigate) {
                        when (action.route) {
                            "downloaded" -> onNavigateToDownloaded()
                            "liked" -> onNavigateToLiked()
                            "playlists" -> onNavigateToPlaylists()
                            "recent" -> onNavigateToRecent()
                        }
                    }
                },
            )
            Spacer(modifier = Modifier.height(24.dp))
        }

        if (pinnedTracks.isNotEmpty()) {
            item {
                IosSectionTitle(title = "Speed Dial")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    itemsIndexed(pinnedTracks) { idx, track ->
                        TrackCard(
                            track = track,
                            isCurrent = currentTrack?.id == track.id,
                            isPlaying = isPlaying && currentTrack?.id == track.id,
                            index = idx,
                            onClick = { trackViewModel.playTrack(track) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        if (queue.isNotEmpty()) {
            item {
                IosSectionTitle(title = "Jump Back In")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    itemsIndexed(queue.take(10)) { idx, track ->
                        TrackCard(
                            track = track,
                            isCurrent = currentTrack?.id == track.id,
                            isPlaying = isPlaying && currentTrack?.id == track.id,
                            index = idx,
                            onClick = { trackViewModel.playTrack(track) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        item {
            IosSectionTitle(title = "Quick Access")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                LibraryActionItem(SolarIcons.HeartBold, "Liked", Color(0xFFFF375F), onClick = onNavigateToLiked)
                LibraryActionItem(SolarIcons.HistoryBold, "Recent", Color(0xFF0A84FF), onClick = onNavigateToRecent)
                LibraryActionItem(SolarIcons.DownloadBold, "Offline", Color(0xFF30D158), onClick = onNavigateToDownloaded)
                LibraryActionItem(SolarIcons.PlaylistBold, "Lists", Color(0xFF5E5CE6), onClick = onNavigateToPlaylists)
            }
            Spacer(modifier = Modifier.height(26.dp))
        }

        if (playlists.isNotEmpty()) {
            item {
                IosSectionTitle(title = "Your Playlists")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    itemsIndexed(playlists) { idx, playlist ->
                        val gradient = PLAYLIST_GRADIENTS[idx % PLAYLIST_GRADIENTS.size]
                        val interactionSource = remember { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .width(142.dp)
                                .staggeredAppear(index = idx, offsetYDp = 14f)
                                .pressScale(interactionSource = interactionSource, pressedScale = 0.96f)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = { trackViewModel.playPlaylist(playlist.id.toLong()) },
                                ),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(142.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Brush.linearGradient(gradient))
                                    .border(
                                        width = 0.75.dp,
                                        color = Color.White.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(20.dp),
                                    )
                                    .padding(14.dp),
                            ) {
                                Icon(
                                    painter = painterResource(SolarIcons.PlaylistBold),
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.90f),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .align(Alignment.TopStart),
                                )
                                Text(
                                    text = playlist.name,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.align(Alignment.BottomStart),
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun IosSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
        ),
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 10.dp),
    )
}

@Composable
private fun HeroActionPill(
    label: String,
    iconRes: Int,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .height(44.dp)
            .pressScale(interactionSource = interactionSource, pressedScale = 0.95f)
            .clip(CircleShape)
            .background(containerColor, CircleShape)
            .let { base ->
                if (borderColor != null) base.border(0.75.dp, borderColor, CircleShape) else base
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(17.dp),
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.15).sp,
        )
    }
}

@Composable
fun TrackCard(
    track: Track,
    onClick: () -> Unit,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    index: Int = 0,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .width(142.dp)
            .staggeredAppear(index = index, offsetYDp = 14f)
            .pressScale(interactionSource = interactionSource, pressedScale = 0.96f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Box {
            TrackCover(
                coverUrl = track.coverUrl,
                contentDescription = track.title,
                modifier = Modifier
                    .size(142.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(
                        width = 0.6.dp,
                        color = Color.White.copy(alpha = if (isDark) 0.16f else 0.65f),
                        shape = RoundedCornerShape(18.dp),
                    ),
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.62f)),
                    contentAlignment = Alignment.Center,
                ) {
                    SoundWaveEqualizer(
                        isPlaying = isPlaying,
                        color = Color.White,
                        height = 12.dp,
                        barWidth = 2.5.dp,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = track.title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.15).sp,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = track.artist,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun LibraryActionItem(
    iconRes: Int,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .pressScale(interactionSource = interactionSource, pressedScale = 0.92f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(if (isDark) Color(0xFF1C1C1E) else Color.White)
                .border(
                    width = 0.75.dp,
                    color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f),
                    shape = RoundedCornerShape(19.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(25.dp),
            )
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
