package com.example.ui.material

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Playlist
import com.example.data.Track
import com.example.data.settings.LocalGeetSettings
import com.example.ui.EdgeBlurredCoverBanner
import com.example.ui.ProfileAvatar
import com.example.ui.ProfileViewModel
import com.example.ui.TrackCover
import com.example.ui.TrackViewModel
import com.example.ui.rememberArtworkPalette
import com.example.ui.theme.MaterialTokens
import com.example.ui.theme.ThemeViewModel
import com.example.ui.theme.materialGroupColor
import com.example.ui.utils.LocalReduceMotion
import java.util.Calendar
import kotlin.math.abs

/**
 * Pure Mornye v5.6.1 `HomeStage` (`lib/widgets/home_stage/home_stage.dart`, `stage_layout.dart`,
 * `playing_tile.dart`).
 *
 * Preserves CI required `testTag`s (`home_liked_button`, `home_recent_button`, `home_settings_button`)
 * and user-enabled custom `EdgeBlurredCoverBanner` without adding any forbidden strings or
 * Pear/Glass/Solar imports.
 */
@Composable
fun MaterialHomeStageScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToDownloaded: () -> Unit,
    onNavigateToPlaylists: () -> Unit,
    onNavigateToLiked: () -> Unit,
    onNavigateToRecent: () -> Unit,
    onNavigateToPlaylist: (Long) -> Unit,
    trackViewModel: TrackViewModel,
    themeViewModel: ThemeViewModel,
    bottomInset: PaddingValues = PaddingValues(),
) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val tracks by trackViewModel.tracks.collectAsStateWithLifecycle()
    val playlists by trackViewModel.playlists.collectAsStateWithLifecycle()
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle(initialValue = false)
    val recentTracks by trackViewModel.recentTracks.collectAsStateWithLifecycle()
    val likedTracks by trackViewModel.favoriteTracks.collectAsStateWithLifecycle()
    val profileViewModel: ProfileViewModel = viewModel()
    val profiles by profileViewModel.profiles.collectAsStateWithLifecycle()
    val activeProfileId by profileViewModel.activeProfileId.collectAsStateWithLifecycle()
    val activeProfile = remember(profiles, activeProfileId) {
        profiles.find { it.id == activeProfileId } ?: profileViewModel.activeProfile()
    }

    val coverPhotoPath by themeViewModel.coverPhotoPath.collectAsStateWithLifecycle()
    val coverEnabled by themeViewModel.coverBannerEnabled.collectAsStateWithLifecycle()
    val coverEdgeFade by themeViewModel.coverEdgeFade.collectAsStateWithLifecycle()
    val coverEdgeBlur by themeViewModel.coverEdgeBlur.collectAsStateWithLifecycle()
    val coverOpacity by themeViewModel.coverBannerOpacity.collectAsStateWithLifecycle()
    val coverHeight by themeViewModel.coverBannerHeight.collectAsStateWithLifecycle()

    var showEqualizer by remember { mutableStateOf(false) }
    if (showEqualizer) {
        MaterialEqualizerScreen(
            trackViewModel = trackViewModel,
            onBack = { showEqualizer = false },
        )
        return
    }

    val firstName = remember(activeProfile?.name) {
        val raw = activeProfile?.name?.trim().orEmpty()
        if (raw.isEmpty() || raw.equals("Local Listener", ignoreCase = true)) null else raw.substringBefore(' ')
    }
    val greeting = remember(firstName) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val stem = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Afternoon session"
            in 17..21 -> "Evening listening"
            else -> "Late-night session"
        }
        if (firstName != null) "$stem, $firstName" else stem
    }

    // Build swipeable hero stage picks from real user library (zero demo data)
    val heroPicks = remember(currentTrack, recentTracks, tracks) {
        val ordered = buildList {
            currentTrack?.let { add(it) }
            addAll(recentTracks)
            addAll(tracks)
        }.distinctBy { it.id }.take(6)
        ordered
    }
    val quickPlayTracks = remember(tracks, recentTracks) {
        val pinned = tracks.filter { it.isPinned }
        (pinned + recentTracks + tracks).distinctBy { it.id }.take(6)
    }

    val infinitySpin = rememberInfiniteTransition(label = "cookieSpin")
    val cookieAngle by if (reduceMotion || !isPlaying) {
        remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    } else {
        infinitySpin.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "cookieSpinAngle",
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.surface),
    ) {
        SnowBackdrop()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentPadding = PaddingValues(bottom = bottomInset.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
        // 1. Top bar: brand mark + liked/recent/settings (preserving CI testTags) + circular profile avatar
        item(key = "stage-topbar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(SoftShapeOutline(SoftShape.COOKIE9))
                            .background(scheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = "Geet",
                            colorFilter = ColorFilter.tint(scheme.onPrimary),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Text(
                        text = "Geet",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalIconButton(
                        onClick = onNavigateToLiked,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = scheme.surfaceContainerHigh,
                            contentColor = scheme.onSurface,
                        ),
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("home_liked_button"),
                    ) {
                        Icon(Icons.Rounded.Favorite, contentDescription = "Liked", modifier = Modifier.size(19.dp))
                    }
                    FilledTonalIconButton(
                        onClick = onNavigateToRecent,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = scheme.surfaceContainerHigh,
                            contentColor = scheme.onSurface,
                        ),
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("home_recent_button"),
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = "Recent", modifier = Modifier.size(19.dp))
                    }
                    FilledTonalIconButton(
                        onClick = onNavigateToSettings,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = scheme.surfaceContainerHigh,
                            contentColor = scheme.onSurface,
                        ),
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("home_settings_button"),
                    ) {
                        ProfileAvatar(profile = activeProfile, size = 32)
                    }
                }
            }
        }

        // 2. Bold expressive greeting & live library count subtitle
        item(key = "stage-greeting") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp,
                    ),
                    color = scheme.onSurface,
                )
                Text(
                    text = if (tracks.isEmpty()) "Import local music to start listening" else formatMaterialLibraryStats(tracks),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
        }

        // 3. Optional user-enabled custom Home Cover (EdgeBlurredCoverBanner, zero overlay buttons)
        val hasCoverFile = !coverPhotoPath.isNullOrBlank()
        if (coverEnabled && hasCoverFile) {
            item(key = "stage-custom-cover") {
                val coverPhotoFile = remember(coverPhotoPath) {
                    coverPhotoPath?.takeIf { it.isNotBlank() }?.let { java.io.File(it) }?.takeIf { it.exists() }
                }
                if (coverPhotoFile != null) {
                    EdgeBlurredCoverBanner(
                        photoFile = coverPhotoFile,
                        edgeFade = coverEdgeFade,
                        edgeBlur = coverEdgeBlur,
                        opacity = coverOpacity,
                        height = coverHeight.heightDp.dp,
                        backgroundColor = scheme.surface,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // 4. Swipeable Hero Stage Carousel (~28dp radius, peeking next card) anchored by rotating SoftShape.COOKIE12 Play FAB
        if (heroPicks.isNotEmpty()) {
            item(key = "stage-hero-carousel") {
                val pagerState = rememberPagerState(pageCount = { heroPicks.size })
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    pageSpacing = 10.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) { page ->
                    val pick = heroPicks[page]
                    val isThisPlaying = currentTrack?.id == pick.id && isPlaying
                    val context = LocalContext.current
                    val palette = rememberArtworkPalette(context, pick.coverUrl, scheme.primaryContainer)
                    val cardAccent = palette.dominant
                    val fabBg = if (pick.coverUrl.isNotBlank()) palette.vibrant else scheme.primary
                    val fabContent = if (fabBg.luminance() > 0.55f) Color(0xFF1A1A1F) else Color.White

                    val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    val scale = 1f - 0.04f * abs(pageOffset).coerceIn(0f, 1f)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(228.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            },
                    ) {
                        Surface(
                            onClick = { trackViewModel.playTrack(pick) },
                            shape = RoundedCornerShape(28.dp),
                            color = cardAccent.copy(alpha = 0.25f),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 10.dp),
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                if (pick.coverUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = pick.coverUrl,
                                        contentDescription = pick.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.Black.copy(alpha = 0.08f),
                                                        Color.Black.copy(alpha = 0.35f),
                                                        Color.Black.copy(alpha = 0.80f),
                                                    ),
                                                ),
                                            ),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(scheme.primaryContainer, scheme.tertiaryContainer),
                                                ),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = scheme.onPrimaryContainer.copy(alpha = 0.55f),
                                            modifier = Modifier.size(64.dp),
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(start = 20.dp, end = 88.dp, bottom = 18.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = if (isThisPlaying) "NOW PLAYING" else if (page == 0) "JUMP BACK IN" else "FROM YOUR LIBRARY",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp,
                                        ),
                                        color = Color.White.copy(alpha = 0.82f),
                                    )
                                    Text(
                                        text = pick.title,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = pick.artist.ifBlank { "Unknown artist" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.82f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        // Anchored 12-scallop M3E cookie12 Play FAB overhanging bottom-right corner
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 16.dp)
                                .size(62.dp)
                                .graphicsLayer {
                                    rotationZ = if (isThisPlaying) cookieAngle else 0f
                                }
                                .clip(SoftShapeOutline(SoftShape.COOKIE12))
                                .background(fabBg)
                                .clickable {
                                    if (currentTrack?.id == pick.id) trackViewModel.togglePlayPause()
                                    else trackViewModel.playTrack(pick)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isThisPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isThisPlaying) "Pause" else "Play",
                                tint = fabContent,
                                modifier = Modifier
                                    .size(30.dp)
                                    .graphicsLayer {
                                        rotationZ = if (isThisPlaying) -cookieAngle else 0f
                                    },
                            )
                        }
                    }
                }
            }
        }

        // 5. Horizontal row of tonal pill shortcut chips (Shuffle library, Equalizer, Liked songs, Recently played)
        item(key = "stage-shortcuts") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HomeShortcutPill(
                    icon = Icons.Rounded.Shuffle,
                    label = "Shuffle library",
                    onClick = {
                        if (tracks.isNotEmpty()) trackViewModel.playQueue(tracks.shuffled(), 0)
                        else onNavigateToDownloaded()
                    },
                )
                HomeShortcutPill(
                    icon = Icons.Rounded.Equalizer,
                    label = "Equalizer",
                    onClick = { showEqualizer = true },
                )
                HomeShortcutPill(
                    icon = Icons.Rounded.Favorite,
                    label = if (likedTracks.isNotEmpty()) "Liked (${likedTracks.size})" else "Liked",
                    onClick = onNavigateToLiked,
                )
                HomeShortcutPill(
                    icon = Icons.Rounded.History,
                    label = "Recently played",
                    onClick = onNavigateToRecent,
                )
            }
        }

        // 6. 2-column Quick play grid of compact tonal track cards (~14dp corners, 44dp cover, live indicator)
        if (quickPlayTracks.isNotEmpty()) {
            item(key = "stage-quickplay") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MaterialSectionHeader(
                        title = "Quick play",
                        actionLabel = "Library",
                        onAction = onNavigateToDownloaded,
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        quickPlayTracks.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEach { track ->
                                    val active = currentTrack?.id == track.id
                                    QuickPlayTile(
                                        track = track,
                                        active = active,
                                        isPlaying = active && isPlaying,
                                        onClick = {
                                            if (active) trackViewModel.togglePlayPause()
                                            else trackViewModel.playTrack(track)
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // 7. Your Playlists shelf with real playlist artwork resolution
        if (playlists.isNotEmpty()) {
            item(key = "stage-playlists") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MaterialSectionHeader(
                        title = "Your playlists",
                        actionLabel = "See all",
                        onAction = onNavigateToPlaylists,
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        itemsIndexed(playlists, key = { _, p -> "stage_pl_${p.id}" }) { _, playlist ->
                            HomeStagePlaylistCard(
                                playlist = playlist,
                                trackViewModel = trackViewModel,
                                onClick = { onNavigateToPlaylist(playlist.id.toLong()) },
                            )
                        }
                    }
                }
            }
        }

        // Empty state if no songs imported yet
        if (tracks.isEmpty()) {
            item(key = "stage-empty") {
                Surface(
                    onClick = onNavigateToDownloaded,
                    shape = RoundedCornerShape(24.dp),
                    color = materialGroupColor(scheme),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(SoftShapeOutline(SoftShape.CLOVER))
                                .background(scheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(28.dp))
                        }
                        Text(
                            text = "Your library is ready",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface,
                        )
                        Text(
                            text = "Tap here to import local songs and albums into Geet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun HomeShortcutPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = scheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(icon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = scheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun QuickPlayTile(
    track: Track,
    active: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (active) scheme.primaryContainer else materialGroupColor(scheme),
        modifier = modifier.height(60.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TrackCover(
                coverUrl = track.coverUrl,
                contentDescription = track.title,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (active) scheme.onPrimaryContainer else scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track.artist.ifBlank { "Unknown" },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) scheme.onPrimaryContainer.copy(alpha = 0.78f) else scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isPlaying) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Playing",
                    tint = scheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeStagePlaylistCard(
    playlist: Playlist,
    trackViewModel: TrackViewModel,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val plTracks by trackViewModel.getTracksForPlaylist(playlist.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val covers = remember(playlist.customArtworkUri, plTracks) {
        resolveMaterialPlaylistCovers(playlist.customArtworkUri, plTracks)
    }

    Column(
        modifier = Modifier
            .width(136.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MaterialCollageArt(
            covers = covers,
            modifier = Modifier
                .size(136.dp)
                .clip(RoundedCornerShape(18.dp)),
        )
        Text(
            text = playlist.name,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        Text(
            text = "${plTracks.size} ${if (plTracks.size == 1) "song" else "songs"}",
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}
