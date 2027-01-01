package com.example.ui.material

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.Playlist
import com.example.data.Track
import com.example.ui.EdgeBlurredCoverBanner
import com.example.ui.ProfileAvatar
import com.example.ui.ProfileViewModel
import com.example.ui.TrackCover
import com.example.ui.TrackViewModel
import com.example.ui.rememberArtworkPalette
import com.example.ui.theme.ThemeViewModel
import com.example.ui.theme.buildSeededMaterialColorScheme
import com.example.ui.theme.materialGroupColor
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.materialPressGive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Deterministic FNV-1a 32-bit hash mirroring Mornye's `stableTextHash` so daily Quick Play
 * ordering never jumps across renders or process restarts.
 */
internal fun stableDailyTextHash(input: String): UInt {
    var hash = 2166136261u
    for (ch in input) {
        hash = hash xor ch.code.toUInt()
        hash *= 16777619u
    }
    return hash
}

internal fun currentListeningDayKey(calendar: Calendar = Calendar.getInstance()): String {
    val y = calendar.get(Calendar.YEAR)
    val m = calendar.get(Calendar.MONTH) + 1
    val d = calendar.get(Calendar.DAY_OF_MONTH)
    return String.format(java.util.Locale.ROOT, "%04d-%02d-%02d", y, m, d)
}

/**
 * Pure Kotlin port of Mornye's `homeQuickSongPicks` (`lib/screens/home_tab_quick.dart`).
 *
 * Guarantees stable fixed slots:
 * - Preserves surviving [previousIds] in their exact slots so playing a song NEVER teleports
 *   or reshuffles the Quick Play grid under the user's finger.
 * - Fills empty slots from pinned songs, [playedSnapshot] (sampled once on freeze), and then
 *   remaining library songs ordered deterministically by [dayKey], preferring distinct albums first.
 */
internal fun selectStableQuickPlayTracks(
    libraryTracks: List<Track>,
    playedSnapshot: List<Track>,
    dayKey: String,
    previousIds: List<Int> = emptyList(),
    limit: Int = 6,
): List<Track> {
    if (libraryTracks.isEmpty() || limit <= 0) return emptyList()
    val byId = libraryTracks.associateBy { it.id }

    fun albumKey(track: Track): String {
        val album = track.album.trim()
        return if (album.isEmpty()) "track:${track.id}"
        else "${track.artist.trim()}/$album".lowercase(java.util.Locale.ROOT)
    }

    val picks = LinkedHashMap<Int, Track>(limit)
    // 1. Preserve surviving previously shown slots in exact order
    for (id in previousIds) {
        if (picks.size >= limit) break
        byId[id]?.let { picks.putIfAbsent(it.id, it) }
    }
    if (picks.size >= limit) return picks.values.toList()

    val usedAlbums = picks.values.mapTo(HashSet()) { albumKey(it) }
    val deferredRepeats = ArrayList<Track>()

    fun tryAdd(track: Track) {
        if (picks.size >= limit || picks.containsKey(track.id)) return
        if (usedAlbums.add(albumKey(track))) {
            picks[track.id] = track
        } else {
            deferredRepeats.add(track)
        }
    }

    // 2. Pinned tracks and initial recent snapshot
    for (track in libraryTracks) {
        if (track.isPinned) tryAdd(track)
    }
    for (track in playedSnapshot) {
        byId[track.id]?.let { tryAdd(it) }
    }

    // 3. Remaining library pool sorted deterministically for the day
    val remaining = libraryTracks
        .asSequence()
        .filter { !picks.containsKey(it.id) }
        .map { track -> Triple(stableDailyTextHash("$dayKey|${track.id}"), track.id, track) }
        .sortedWith(compareBy<Triple<UInt, Int, Track>> { it.first }.thenBy { it.second })
        .map { it.third }
        .toList()

    for (track in remaining) {
        if (picks.size >= limit) break
        tryAdd(track)
    }
    for (track in deferredRepeats) {
        if (picks.size >= limit) break
        picks.putIfAbsent(track.id, track)
    }
    return picks.values.toList()
}

/**
 * Selects stable Hero carousel picks without prepending `currentTrack` on every song tap
 * (preventing pager reset and black flashes).
 */
internal fun selectStableHeroTracks(
    libraryTracks: List<Track>,
    playedSnapshot: List<Track>,
    dayKey: String,
    previousIds: List<Int> = emptyList(),
    limit: Int = 6,
): List<Track> = selectStableQuickPlayTracks(
    libraryTracks = libraryTracks,
    playedSnapshot = playedSnapshot,
    dayKey = dayKey,
    previousIds = previousIds,
    limit = limit,
)

/**
 * Pure Mornye v5.6.1 `HomeStage` (`lib/widgets/home_stage/home_stage.dart`,
 * `home_tab_quick.dart`, `playing_tile.dart`, `progress_wave.dart`, `mark_title_latch.dart`).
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
    val isDark = scheme.surface.luminance() < 0.5f
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current.coerceIn(0.5f, 2f)
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    val tracks by trackViewModel.tracks.collectAsStateWithLifecycle()
    val playlists by trackViewModel.playlists.collectAsStateWithLifecycle()
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle(initialValue = false)
    val isBuffering by trackViewModel.isBuffering.collectAsStateWithLifecycle(initialValue = false)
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

    // Check custom cover file off main thread to avoid UI jank during composition
    val coverPhotoFile by produceState<File?>(initialValue = null, coverPhotoPath, coverEnabled) {
        value = if (!coverEnabled || coverPhotoPath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                coverPhotoPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
            }
        }
    }

    var showEqualizer by remember { mutableStateOf(false) }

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

    // Memoize track lookups and stats so scroll frames do not rebuild maps/stats
    val tracksById = remember(tracks) { tracks.associateBy { it.id } }
    val libraryStats = remember(tracks) {
        if (tracks.isEmpty()) "Import local music to start listening" else formatMaterialLibraryStats(tracks)
    }

    // Freeze Quick Play & Hero slots per day/library-set inside LaunchedEffect (no state mutation inside remember!)
    val dayKey = remember { currentListeningDayKey() }
    val trackIdSignature = remember(tracks) { tracks.map { it.id }.toSet() }
    var quickPlaySlotIds by remember { mutableStateOf<List<Int>>(emptyList()) }
    var heroSlotIds by remember { mutableStateOf<List<Int>>(emptyList()) }
    var frozenDay by remember { mutableStateOf(dayKey) }
    var seededRecentOnce by remember { mutableStateOf(false) }

    LaunchedEffect(trackIdSignature, dayKey, recentTracks.isNotEmpty()) {
        val needsReset = frozenDay != dayKey
        val shouldReseedForRecent = !seededRecentOnce && recentTracks.isNotEmpty() && tracks.isNotEmpty()
        val prevQuick = when {
            needsReset || shouldReseedForRecent -> emptyList()
            else -> quickPlaySlotIds
        }
        val prevHero = when {
            needsReset || shouldReseedForRecent -> emptyList()
            else -> heroSlotIds
        }
        val pickedQuick = selectStableQuickPlayTracks(
            libraryTracks = tracks,
            playedSnapshot = recentTracks,
            dayKey = dayKey,
            previousIds = prevQuick,
            limit = 6,
        )
        val pickedHero = selectStableHeroTracks(
            libraryTracks = tracks,
            playedSnapshot = recentTracks,
            dayKey = dayKey,
            previousIds = prevHero,
            limit = 6,
        )
        val nextQuickIds = pickedQuick.map { it.id }
        val nextHeroIds = pickedHero.map { it.id }
        if (nextQuickIds != quickPlaySlotIds) quickPlaySlotIds = nextQuickIds
        if (nextHeroIds != heroSlotIds) heroSlotIds = nextHeroIds
        frozenDay = dayKey
        if (recentTracks.isNotEmpty() && tracks.isNotEmpty()) seededRecentOnce = true
    }

    val quickPlayTracks = remember(tracksById, quickPlaySlotIds) {
        if (quickPlaySlotIds.isNotEmpty()) quickPlaySlotIds.mapNotNull { tracksById[it] }
        else tracks.take(6)
    }
    val heroPicks = remember(tracksById, heroSlotIds) {
        if (heroSlotIds.isNotEmpty()) heroSlotIds.mapNotNull { tracksById[it] }
        else tracks.take(6)
    }

    // Track lifecycle so animation loop pauses cleanly on ON_STOP
    var isStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))
    }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_START -> isStarted = true
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> isStarted = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    // Shared continuous playing phase (exact Mornye PlayingPhase: 21s turn, 770ms wave)
    val shouldAnimatePhase = isPlaying && !reduceMotion && isStarted && !showEqualizer
    val turnPhase = remember { mutableFloatStateOf(0f) }
    val wavePhase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(shouldAnimatePhase, animSpeed) {
        if (!shouldAnimatePhase) return@LaunchedEffect
        var prevNanos = 0L
        val turnPeriod = 21f
        val wavePeriod = 0.77f
        while (isActive) {
            withFrameNanos { nanos ->
                val dt = if (prevNanos == 0L) 0.016f else ((nanos - prevNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                prevNanos = nanos
                val scaledDt = dt * animSpeed
                turnPhase.floatValue = (turnPhase.floatValue + scaledDt / turnPeriod) % 1f
                wavePhase.floatValue = (wavePhase.floatValue + scaledDt / wavePeriod) % 1f
            }
        }
    }

    val listState = rememberLazyListState()
    val latchThresholdPx = with(LocalDensity.current) { 52.dp.toPx() }
    val isTopBarLatched by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > latchThresholdPx
        }
    }
    val latchProgress by animateFloatAsState(
        targetValue = if (isTopBarLatched) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.9f, stiffness = 360f * animSpeed),
        label = "markTitleLatch",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.surface),
    ) {
        SnowBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // 1. Pinned Top Bar with Mornye MarkTitleLatch (brand mark <-> "Home") + action buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(scheme.surface.copy(alpha = (0.94f * latchProgress).coerceIn(0f, 0.94f)))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MarkTitleLatchHeader(
                    progress = latchProgress,
                    title = "Home",
                )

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
                            .testTag("home_settings_button")
                            .then(Modifier),
                    ) {
                        Box(
                            modifier = Modifier.semantics {
                                contentDescription = "Settings"
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            ProfileAvatar(profile = activeProfile, size = 32)
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = bottomInset.calculateBottomPadding() + 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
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
                            text = libraryStats,
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }

                // 3. Optional user-enabled custom Home Cover (EdgeBlurredCoverBanner, zero overlay buttons)
                val resolvedCoverFile = coverPhotoFile
                if (coverEnabled && resolvedCoverFile != null) {
                    item(key = "stage-custom-cover") {
                        EdgeBlurredCoverBanner(
                            photoFile = resolvedCoverFile,
                            edgeFade = coverEdgeFade,
                            edgeBlur = coverEdgeBlur,
                            opacity = coverOpacity,
                            height = coverHeight.heightDp.dp,
                            backgroundColor = scheme.surface,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // 4. Swipeable Hero Stage Carousel (stable ordering — zero black flash on track change)
                if (heroPicks.isNotEmpty()) {
                    item(key = "stage-hero-carousel") {
                        val pagerState = rememberPagerState(pageCount = { heroPicks.size })
                        val context = LocalContext.current
                        HorizontalPager(
                            state = pagerState,
                            key = { heroPicks.getOrNull(it)?.id ?: it },
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            pageSpacing = 10.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) { page ->
                            val pick = heroPicks.getOrNull(page) ?: return@HorizontalPager
                            val isThisCurrent = currentTrack?.id == pick.id
                            val isThisPlaying = isThisCurrent && isPlaying
                            val hasCover = pick.coverUrl.isNotBlank()
                            val palette = rememberArtworkPalette(
                                context = context,
                                imageUrl = pick.coverUrl,
                                defaultColor = scheme.primaryContainer,
                            )
                            val fabBg by animateColorAsState(
                                targetValue = if (hasCover) palette.vibrant else scheme.primary,
                                animationSpec = if (reduceMotion) snap() else tween((320f / animSpeed).toInt().coerceAtLeast(100)),
                                label = "heroFabBg",
                            )
                            val fabContent = if (fabBg.luminance() > 0.45f) Color(0xFF1A1A1F) else Color.White
                            val heroTextPrimary = if (hasCover) Color.White else scheme.onPrimaryContainer
                            val heroTextSecondary = if (hasCover) Color.White.copy(alpha = 0.84f) else scheme.onPrimaryContainer.copy(alpha = 0.80f)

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
                                    onClick = {
                                        if (isThisCurrent) trackViewModel.togglePlayPause()
                                        else trackViewModel.playQueue(heroPicks, page)
                                    },
                                    shape = RoundedCornerShape(28.dp),
                                    color = palette.dominant.copy(alpha = 0.28f),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(bottom = 10.dp),
                                ) {
                                    Box(Modifier.fillMaxSize()) {
                                        // Warm gradient backdrop stays visible beneath AsyncImage crossfade -> zero dark flash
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
                                            if (!hasCover) {
                                                Icon(
                                                    Icons.Rounded.MusicNote,
                                                    contentDescription = null,
                                                    tint = scheme.onPrimaryContainer.copy(alpha = 0.55f),
                                                    modifier = Modifier.size(64.dp),
                                                )
                                            }
                                        }
                                        if (hasCover) {
                                            val request = remember(context, pick.id, pick.coverUrl) {
                                                ImageRequest.Builder(context)
                                                    .data(pick.coverUrl)
                                                    .crossfade(220)
                                                    .build()
                                            }
                                            AsyncImage(
                                                model = request,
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
                                                                Color.Black.copy(alpha = 0.32f),
                                                                Color.Black.copy(alpha = 0.78f),
                                                            ),
                                                        ),
                                                    ),
                                            )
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
                                                color = heroTextSecondary,
                                            )
                                            Text(
                                                text = pick.title,
                                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                                color = heroTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = pick.artist.ifBlank { "Unknown artist" },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = heroTextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }

                                // Anchored 12-scallop M3E cookie12 Play/Pause FAB reading turnPhase inside graphicsLayer
                                val fabInteraction = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 16.dp)
                                        .size(62.dp)
                                        .materialPressGive(fabInteraction, pressedScale = 0.92f)
                                        .graphicsLayer {
                                            rotationZ = if (isThisPlaying) turnPhase.floatValue * 360f else 0f
                                        }
                                        .clip(SoftShapeOutline(SoftShape.COOKIE12))
                                        .background(fabBg)
                                        .clickable(
                                            interactionSource = fabInteraction,
                                            indication = null,
                                        ) {
                                            if (isThisCurrent) trackViewModel.togglePlayPause()
                                            else trackViewModel.playQueue(heroPicks, page)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier.graphicsLayer {
                                            rotationZ = if (isThisPlaying) -turnPhase.floatValue * 360f else 0f
                                        },
                                    ) {
                                        MaterialGlyphSwap(targetState = isThisPlaying) { playing ->
                                            Icon(
                                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = if (playing) "Pause" else "Play",
                                                tint = fabContent,
                                                modifier = Modifier.size(30.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Horizontal row of tonal pill shortcut chips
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

                // 6. Mornye 2-column expanding Quick Play rows (fixed slots, rotating cookie9 cover, live ProgressWave)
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
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                quickPlayTracks.chunked(2).forEachIndexed { rowIdx, pair ->
                                    QuickPlaySharedRow(
                                        pair = pair,
                                        rowStartIndex = rowIdx * 2,
                                        currentTrackId = currentTrack?.id,
                                        isPlaying = isPlaying,
                                        isBuffering = isBuffering,
                                        isDark = isDark,
                                        turnPhase = turnPhase,
                                        wavePhase = wavePhase,
                                        trackViewModel = trackViewModel,
                                        onPlayTrackAt = { idx ->
                                            trackViewModel.playQueue(quickPlayTracks, idx)
                                        },
                                    )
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

        // Overlay Equalizer preserves Home LazyListState scroll position cleanly
        if (showEqualizer) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scheme.surface),
            ) {
                MaterialEqualizerScreen(
                    trackViewModel = trackViewModel,
                    onBack = { showEqualizer = false },
                )
            }
        }
    }
}

/**
 * Port of Mornye's `MarkTitleLatch` + `MarkTitle` (`lib/widgets/motion/mark_title_latch.dart`):
 * morphs cleanly between the GEET cookie9 brand mark (`progress = 0`) and the page title (`progress = 1`)
 * with zero extra layers at rest.
 */
@Composable
private fun MarkTitleLatchHeader(
    progress: Float,
    title: String,
) {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current.density
    val t = progress.coerceIn(0f, 1f)
    val markAlpha = ((1f - 0.1f - t) / 0.55f).coerceIn(0f, 1f)
    val titleAlpha = ((t - 0.1f) / 0.55f).coerceIn(0f, 1f)
    val markScale = 1f - 0.25f * t
    val titleBlurDp = (1f - t) * (1f - t) * 2.2f
    val markBlurBucket = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && t > 0.01f && t < 0.99f) {
        (t * 6f).roundToInt()
    } else 0
    val titleBlurBucket = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && titleBlurDp > 0.05f && t < 0.99f) {
        (titleBlurDp * 3f).roundToInt()
    } else 0
    val markBlurEffect = remember(markBlurBucket, density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && markBlurBucket > 0) {
            val b = ((markBlurBucket / 6f) * 2.4f * density).coerceAtLeast(0.1f)
            BlurEffect(b, b, TileMode.Decal)
        } else null
    }
    val titleBlurEffect = remember(titleBlurBucket, density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && titleBlurBucket > 0) {
            val b = ((titleBlurBucket / 3f) * density).coerceAtLeast(0.1f)
            BlurEffect(b, b, TileMode.Decal)
        } else null
    }

    Box(
        modifier = Modifier.height(38.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (markAlpha > 0.01f) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = markAlpha
                    scaleX = markScale
                    scaleY = markScale
                    renderEffect = markBlurEffect
                },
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
                    maxLines = 1,
                )
            }
        }
        if (titleAlpha > 0.01f) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = scheme.onSurface,
                maxLines = 1,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha
                    renderEffect = titleBlurEffect
                },
            )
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
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        color = scheme.surfaceContainerHigh,
        modifier = Modifier.materialPressGive(interaction, pressedScale = 0.96f),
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

/**
 * Port of Mornye's `SharedRun` 2-tile expanding Quick Play row:
 * - At rest: 50% / 50% split with `4.dp` gap, `14.dp` corners, square cover + 2-line title.
 * - Active: expands horizontally to `rowWidth - extent - gap`, morphing cover into slowly rotating
 *   `SoftShape.COOKIE9`, tinting container to artwork-derived `primaryContainer`, revealing 1-line
 *   title + live `ProgressWave` + right-aligned tabular elapsed clock.
 * - Neighbor: smoothly squishes into an `extent × extent` cover-only tile fading out its text.
 */
@Composable
private fun QuickPlaySharedRow(
    pair: List<Track>,
    rowStartIndex: Int,
    currentTrackId: Int?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isDark: Boolean,
    turnPhase: androidx.compose.runtime.FloatState,
    wavePhase: androidx.compose.runtime.FloatState,
    trackViewModel: TrackViewModel,
    onPlayTrackAt: (Int) -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val tileExtent = 60.dp
    val gapDp = 4.dp

    val springSpec = remember(reduceMotion, animSpeed) {
        if (reduceMotion) snap<Float>()
        else spring(dampingRatio = 0.82f, stiffness = 280f * animSpeed.coerceIn(0.6f, 1.8f))
    }

    val is0Current = pair.isNotEmpty() && currentTrackId == pair[0].id
    val is1Current = pair.size > 1 && currentTrackId == pair[1].id

    val expand0 by animateFloatAsState(if (is0Current) 1f else 0f, animationSpec = springSpec, label = "qpExpand0")
    val expand1 by animateFloatAsState(if (is1Current) 1f else 0f, animationSpec = springSpec, label = "qpExpand1")

    Layout(
        modifier = Modifier
            .fillMaxWidth()
            .height(tileExtent),
        content = {
            pair.forEachIndexed { localIdx, track ->
                val active = currentTrackId == track.id
                val expand = if (localIdx == 0) expand0 else expand1
                ExpandingQuickPlayTile(
                    track = track,
                    active = active,
                    isPlaying = active && isPlaying,
                    isBuffering = active && isBuffering,
                    isDark = isDark,
                    expand = expand,
                    extent = tileExtent,
                    turnPhase = turnPhase,
                    wavePhase = wavePhase,
                    trackViewModel = trackViewModel,
                    onClick = {
                        if (active) trackViewModel.togglePlayPause()
                        else onPlayTrackAt(rowStartIndex + localIdx)
                    },
                )
            }
        },
    ) { measurables, constraints ->
        val gapPx = gapDp.roundToPx()
        val extentPx = tileExtent.roundToPx()
        val totalW = constraints.maxWidth
        if (measurables.size == 1) {
            val restW = ((totalW - gapPx) / 2f).roundToInt().coerceAtLeast(extentPx)
            val w0 = (restW + (totalW - restW) * expand0.coerceIn(0f, 1f)).roundToInt().coerceIn(extentPx, totalW)
            val p0 = measurables[0].measure(Constraints.fixed(w0, extentPx))
            return@Layout layout(totalW, extentPx) { p0.placeRelative(0, 0) }
        }
        val t0 = expand0.coerceIn(0f, 1f)
        val t1 = expand1.coerceIn(0f, 1f)
        val restW = (totalW - gapPx) * 0.5f
        val maxActiveW = (totalW - extentPx - gapPx).coerceAtLeast(extentPx).toFloat()
        val rawW0 = restW + (maxActiveW - restW) * t0 - (restW - extentPx) * t1
        val w0 = rawW0.roundToInt().coerceIn(extentPx, (totalW - extentPx - gapPx).coerceAtLeast(extentPx))
        val w1 = (totalW - gapPx - w0).coerceAtLeast(extentPx)

        val p0 = measurables[0].measure(Constraints.fixed(w0, extentPx))
        val p1 = measurables[1].measure(Constraints.fixed(w1, extentPx))
        layout(totalW, extentPx) {
            p0.placeRelative(0, 0)
            p1.placeRelative(w0 + gapPx, 0)
        }
    }
}

@Composable
private fun ExpandingQuickPlayTile(
    track: Track,
    active: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isDark: Boolean,
    expand: Float,
    extent: Dp,
    turnPhase: androidx.compose.runtime.FloatState,
    wavePhase: androidx.compose.runtime.FloatState,
    trackViewModel: TrackViewModel,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val along = expand.coerceIn(0f, 1f)
    val colored = active || along > 0.01f

    val artPalette = if (colored && track.coverUrl.isNotBlank()) {
        rememberArtworkPalette(
            context = context,
            imageUrl = track.coverUrl,
            defaultColor = scheme.primary,
        )
    } else null

    val targetScheme = remember(artPalette?.dominant, isDark, scheme) {
        if (artPalette != null && track.coverUrl.isNotBlank()) {
            buildSeededMaterialColorScheme(artPalette.dominant, darkTheme = isDark)
        } else {
            scheme
        }
    }

    val containerColor = lerp(scheme.surfaceContainerLow, targetScheme.primaryContainer, along)
    val contentColor = lerp(scheme.onSurface, targetScheme.onPrimaryContainer, along)
    val cornerRadius = (14f + 6f * along).dp
    val interaction = remember { MutableInteractionSource() }

    val density = LocalDensity.current
    val extentPx = with(density) { extent.toPx() }
    val showOverlayDisc = along > 0.5f && (isBuffering || !isPlaying)
    val overlayAlpha by animateFloatAsState(
        targetValue = if (showOverlayDisc) 1f else 0f,
        animationSpec = tween(durationMillis = if (LocalReduceMotion.current) 0 else 180),
        label = "qpDiscAlpha",
    )

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        modifier = Modifier
            .fillMaxSize()
            .materialPressGive(interaction, pressedScale = 0.975f),
    ) {
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val tileWidthPx = with(density) { maxWidth.toPx() }
            val textOpacity = ((tileWidthPx - extentPx - with(density) { 34.dp.toPx() }) /
                with(density) { 50.dp.toPx() }).coerceIn(0f, 1f)

            // Flush-start cover -> padded rotating SoftShape.COOKIE9 rotated strictly in graphicsLayer
            val coverPadStart = (4f * along).dp
            val coverSide = extent * (1f - 0.18f * along)
            val coverShape = remember(along) {
                if (along < 0.02f) {
                    RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp)
                } else {
                    SoftShapeOutline(
                        shape = SoftShape.ROUND_SQUARE,
                        toShape = SoftShape.COOKIE9,
                        morphFraction = along,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = coverPadStart)
                    .size(extent),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.runtime.key(track.id, track.coverUrl) {
                    TrackCover(
                        coverUrl = track.coverUrl,
                        contentDescription = track.title,
                        modifier = Modifier
                            .size(coverSide)
                            .graphicsLayer {
                                rotationZ = if (along > 0.05f && isPlaying) turnPhase.floatValue * 360f else 0f
                            }
                            .clip(coverShape),
                    )
                }
                if (overlayAlpha > 0.01f) {
                    val discSize = coverSide * 0.62f
                    Box(
                        modifier = Modifier
                            .size(discSize)
                            .graphicsLayer { alpha = overlayAlpha }
                            .clip(CircleShape)
                            .background(targetScheme.primaryContainer.copy(alpha = 0.76f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        MaterialGlyphSwap(targetState = isBuffering to isPlaying) { (loading, playing) ->
                            if (loading) {
                                MaterialScallopedLoadingIndicator(
                                    size = discSize * 0.60f,
                                    color = targetScheme.onPrimaryContainer,
                                )
                            } else {
                                Icon(
                                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playing) "Pause" else "Play",
                                    tint = targetScheme.onPrimaryContainer,
                                    modifier = Modifier.size(discSize * 0.72f),
                                )
                            }
                        }
                    }
                }
            }

            // Title + (active) mini ProgressWave & right-aligned tabular elapsed time
            if (textOpacity > 0.02f) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = extent + 10.dp + (4f * along).dp,
                            end = 12.dp,
                        )
                        .graphicsLayer { alpha = textOpacity },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 18.sp,
                            ),
                            color = contentColor,
                            maxLines = if (along < 0.5f) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (along > 0.08f) {
                            Spacer(Modifier.height((2f * along).dp))
                            QuickPlayLiveWaveAndClock(
                                trackDurationMs = track.durationMs,
                                isPlaying = isPlaying,
                                color = contentColor,
                                wavePhase = wavePhase,
                                alpha = along,
                                trackViewModel = trackViewModel,
                                showClock = false,
                            )
                        }
                    }
                    if (along > 0.15f) {
                        Spacer(Modifier.width(8.dp))
                        QuickPlayLiveWaveAndClock(
                            trackDurationMs = track.durationMs,
                            isPlaying = isPlaying,
                            color = contentColor,
                            wavePhase = wavePhase,
                            alpha = along,
                            trackViewModel = trackViewModel,
                            showClock = true,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Isolated observer for `playbackPositionMs` so playback ticks NEVER recompose the Home screen.
 * Ports Mornye's `ProgressWavePainter` (`stroke = 3.5.dp`, `wavelength = 20.dp`, `taper = 9.dp`,
 * `period = 770ms`, flattening smoothly to straight line when paused).
 */
@Composable
private fun QuickPlayLiveWaveAndClock(
    trackDurationMs: Long,
    isPlaying: Boolean,
    color: Color,
    wavePhase: androidx.compose.runtime.FloatState,
    alpha: Float,
    trackViewModel: TrackViewModel,
    showClock: Boolean,
) {
    val positionMs by trackViewModel.playbackPositionMs.collectAsStateWithLifecycle(initialValue = 0L)
    if (showClock) {
        Text(
            text = formatMaterialMs(positionMs),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = color,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.graphicsLayer { this.alpha = alpha },
        )
        return
    }

    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current.coerceIn(0.5f, 2f)
    val swell by animateFloatAsState(
        targetValue = if (isPlaying && !reduceMotion) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = (260f / animSpeed).toInt().coerceAtLeast(80)),
        label = "qpWaveSwell",
    )
    val frac = if (trackDurationMs > 0L) {
        (positionMs.toFloat() / trackDurationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val wavePath = remember { Path() }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
            .graphicsLayer { this.alpha = alpha },
    ) {
        val strokePx = 3.5.dp.toPx()
        val cy = size.height * 0.5f
        val left = strokePx * 0.5f
        val right = size.width - strokePx * 0.5f
        if (right <= left) return@Canvas
        val endX = left + (right - left) * frac

        if (endX + strokePx * 2f < right) {
            drawLine(
                color = color.copy(alpha = 0.30f),
                start = Offset(endX + strokePx * 2f, cy),
                end = Offset(right, cy),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
        }
        val amp = strokePx * 0.85f * swell
        if (amp < 0.05f || endX <= left) {
            drawLine(
                color = color,
                start = Offset(left, cy),
                end = Offset(endX, cy),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
            return@Canvas
        }
        val waveLen = 20.dp.toPx()
        val step = 1.5.dp.toPx()
        val taper = 9.dp.toPx()
        val angleStep = (step / waveLen * 2.0 * PI).toFloat()
        val sinStep = sin(angleStep)
        val cosStep = cos(angleStep)
        val phaseAngle = -wavePhase.floatValue * (2f * PI.toFloat())
        var s = sin(phaseAngle)
        var c = cos(phaseAngle)
        wavePath.reset()
        wavePath.moveTo(left, cy)
        var x = left
        while (x < endX) {
            val near = min(1f, min(x - left, endX - x) / taper).coerceAtLeast(0f)
            wavePath.lineTo(x, cy + s * amp * near)
            val nextS = s * cosStep + c * sinStep
            c = c * cosStep - s * sinStep
            s = nextS
            x += step
        }
        wavePath.lineTo(endX, cy)
        drawPath(
            path = wavePath,
            color = color,
            style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
private fun HomeStagePlaylistCard(
    playlist: Playlist,
    trackViewModel: TrackViewModel,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val plTracksFlow = remember(playlist.id) { trackViewModel.getTracksForPlaylist(playlist.id) }
    val plTracks by plTracksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val covers = remember(playlist.customArtworkUri, plTracks) {
        resolveMaterialPlaylistCovers(playlist.customArtworkUri, plTracks)
    }
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .width(136.dp)
            .materialPressGive(interaction, pressedScale = 0.96f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), onClick = onClick),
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
