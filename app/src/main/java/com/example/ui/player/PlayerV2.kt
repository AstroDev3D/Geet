package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.AddToPlaylistDialog
import com.example.ui.LyricsView
import com.example.ui.MoreOptionsBottomSheet
import com.example.ui.NowPlayingView
import com.example.ui.PlayerNestedScrollCoordinator
import com.example.ui.PlayerTab
import com.example.ui.QueueView
import com.example.ui.TrackViewModel
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.GlassStyle
import com.example.ui.components.Hicon
import com.example.ui.components.LocalGlassEffectConfig
import com.example.ui.components.PLAYER_BLUR_MULTIPLIER
import com.example.ui.components.glassDepthSurface
import com.example.ui.rememberArtworkPalette
import com.example.ui.theme.ThemePreferences
import com.example.ui.utils.Motion
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * BeatWave's `Player_v2` full music player redesigned for GEET.
 *
 * Visual & architectural highlights:
 * - Deep-blurred album artwork canvas (`blurRadius * PLAYER_BLUR_MULTIPLIER` on Android 12+)
 *   layered with an animated artwork-derived HSL atmospheric mesh wash and contrast scrim.
 * - Continuous coordination with [PlayerSheetState]: vertical drag gestures anywhere on the
 *   player (or overscrolling the top of Queue/Lyrics) interactively drive `sheetState.progress`
 *   so the entire screen morphs seamlessly back into the docked Mini Player pill.
 * - Elevated artwork stage with BeatWave motion, `GlassCircleButton` header & transport chrome,
 *   liquid glass `PlayerSlider`, `LiquidGlassVolumeSlider`, and BeatWave-styled Queue, Lyrics,
 *   and More Options sheets — all 100% wired to GEET's real [TrackViewModel].
 */
@Composable
fun PlayerV2(
    trackViewModel: TrackViewModel,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
    morphProgress: Float = 1f,
    sheetState: PlayerSheetState? = null,
    onDismissed: () -> Unit = onCollapse,
) {
    var currentTab by remember { mutableStateOf(PlayerTab.NOW_PLAYING) }
    BackHandler(enabled = currentTab != PlayerTab.NOW_PLAYING) {
        currentTab = PlayerTab.NOW_PLAYING
    }

    val addToPlaylistTrack by trackViewModel.showAddToPlaylistTrack.collectAsStateWithLifecycle(initialValue = null)
    if (addToPlaylistTrack != null) {
        AddToPlaylistDialog(
            track = addToPlaylistTrack!!,
            trackViewModel = trackViewModel,
            onDismissRequest = { trackViewModel.triggerAddToPlaylist(null) },
        )
    }

    val coroutineScope = rememberCoroutineScope()
    val standaloneOffsetY = remember { Animatable(0f) }

    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle(initialValue = false)

    val context = LocalContext.current
    val density = LocalDensity.current
    val view = LocalView.current
    val themePrefs = remember { ThemePreferences(context) }
    val useDynamicColors by themePrefs.playerArtworkColors.collectAsStateWithLifecycle()
    val glassConfig = LocalGlassEffectConfig.current
    val reduceBlur = glassConfig.style == GlassStyle.TRANSPARENT

    fun triggerHaptic() {
        runCatching {
            view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }

    val fallbackBgColor = Color(0xFF14141C)
    val primaryTextColor = Color.White
    val secondaryTextColor = Color.White.copy(alpha = 0.72f)

    val artworkPalette = rememberArtworkPalette(
        context = context,
        imageUrl = currentTrack?.coverUrl,
        defaultColor = fallbackBgColor,
    )

    val baseDominant = if (useDynamicColors) artworkPalette.dominant else fallbackBgColor
    val baseVibrant = if (useDynamicColors) artworkPalette.vibrant else Color(0xFF8E7CC3)
    val baseMuted = if (useDynamicColors) artworkPalette.muted else fallbackBgColor

    val targetTopBg = remember(baseDominant) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(baseDominant.toArgb(), hsl)
        hsl[1] = hsl[1].coerceIn(0.20f, 0.56f)
        hsl[2] = 0.16f
        Color(ColorUtils.HSLToColor(hsl))
    }
    val targetMidBg = remember(baseMuted) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(baseMuted.toArgb(), hsl)
        hsl[1] = hsl[1].coerceIn(0.16f, 0.44f)
        hsl[2] = 0.09f
        Color(ColorUtils.HSLToColor(hsl))
    }
    val targetBottomBg = remember(baseDominant) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(baseDominant.toArgb(), hsl)
        hsl[1] = hsl[1].coerceAtMost(0.32f)
        hsl[2] = 0.045f
        Color(ColorUtils.HSLToColor(hsl))
    }
    val targetAccent = remember(baseVibrant) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(baseVibrant.toArgb(), hsl)
        hsl[1] = hsl[1].coerceIn(0.48f, 0.88f)
        hsl[2] = hsl[2].coerceIn(0.64f, 0.80f)
        Color(ColorUtils.HSLToColor(hsl))
    }

    val topBgColor by animateColorAsState(targetTopBg, tween(Motion.ArtworkTransitionMs), label = "playerV2TopBg")
    val midBgColor by animateColorAsState(targetMidBg, tween(Motion.ArtworkTransitionMs), label = "playerV2MidBg")
    val bottomBgColor by animateColorAsState(targetBottomBg, tween(Motion.ArtworkTransitionMs), label = "playerV2BottomBg")
    val accentColor by animateColorAsState(targetAccent, tween(Motion.ArtworkTransitionMs), label = "playerV2Accent")

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var currentVolume by remember {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol)
    }

    DisposableEffect(context, audioManager) {
        val observer = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                android.provider.Settings.System.CONTENT_URI,
                true,
                observer,
            )
        }
        onDispose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }

    val keepScreenOn = com.example.data.settings.LocalGeetSettings.current.keepScreenOnPlayer
    val isSheetExpanded = sheetState?.isExpanded ?: true
    DisposableEffect(context, keepScreenOn, isSheetExpanded) {
        val activity = generateSequence(context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>()
            .firstOrNull()
        val shouldKeepOn = keepScreenOn && isSheetExpanded
        if (shouldKeepOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (shouldKeepOn) {
                activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    var showMoreOptions by remember { mutableStateOf(false) }
    val queueListState = rememberLazyListState()
    val lyricsListState = rememberLazyListState()

    val canChildScrollBackward = {
        when (currentTab) {
            PlayerTab.QUEUE -> queueListState.canScrollBackward
            PlayerTab.LYRICS -> lyricsListState.canScrollBackward
            else -> false
        }
    }

    val nestedScrollConnection = remember(currentTab, sheetState) {
        PlayerNestedScrollCoordinator(
            canChildScrollBackward = canChildScrollBackward,
            onCollapseDrag = { dragAmount ->
                if (sheetState != null) {
                    sheetState.onDragDelta(dragAmount, totalTravelPx = 1500f)
                } else {
                    coroutineScope.launch {
                        standaloneOffsetY.snapTo((standaloneOffsetY.value + dragAmount).coerceAtLeast(0f))
                    }
                }
            },
            onDragEnd = { velocity ->
                if (sheetState != null) {
                    sheetState.onDragEnd(
                        velocityY = velocity,
                        startedExpanded = true,
                        onSettledExpanded = {},
                        onSettledCollapsed = onDismissed,
                    )
                } else {
                    coroutineScope.launch {
                        if (standaloneOffsetY.value > 240f || velocity > 1000f) {
                            if (currentTab != PlayerTab.NOW_PLAYING) {
                                currentTab = PlayerTab.NOW_PLAYING
                                standaloneOffsetY.animateTo(0f, Motion.playerMorphSpring())
                            } else {
                                onCollapse()
                            }
                        } else {
                            standaloneOffsetY.animateTo(0f, Motion.playerMorphSpring())
                        }
                    }
                }
            },
        )
    }

    val backdropAlpha = PlayerMorphMath.fullBackdropAlpha(morphProgress)
    val chromeAlpha = PlayerMorphMath.fullChromeAlpha(morphProgress)
    val chromeTranslateY = PlayerMorphMath.fullChromeTranslationY(
        progress = morphProgress,
        maxTravelPx = with(density) { 28.dp.toPx() },
    )

    val deepBlurDp = (glassConfig.blurRadius * PLAYER_BLUR_MULTIPLIER * 4.5f).coerceIn(28f, 64f).dp
    val standaloneCornerRadius = ((standaloneOffsetY.value / 12f).coerceIn(0f, 28f)).dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (sheetState == null && standaloneOffsetY.value > 0f) {
                    Modifier
                        .offset { IntOffset(0, standaloneOffsetY.value.roundToInt()) }
                        .clip(RoundedCornerShape(topStart = standaloneCornerRadius, topEnd = standaloneCornerRadius))
                } else {
                    Modifier
                }
            )
            .background(Color(0xFF0A0A0F))
            .nestedScroll(nestedScrollConnection)
            .pointerInput(currentTab, sheetState) {
                if (currentTab == PlayerTab.NOW_PLAYING) {
                    var lastDragVelocity = 0f
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (sheetState != null) {
                                sheetState.onDragEnd(
                                    velocityY = lastDragVelocity,
                                    startedExpanded = true,
                                    onSettledExpanded = {},
                                    onSettledCollapsed = onDismissed,
                                )
                            } else {
                                coroutineScope.launch {
                                    if (standaloneOffsetY.value > 240f || lastDragVelocity > 900f) {
                                        onCollapse()
                                    } else {
                                        standaloneOffsetY.animateTo(0f, Motion.playerMorphSpring())
                                    }
                                }
                            }
                            lastDragVelocity = 0f
                        },
                        onDragCancel = {
                            if (sheetState != null) {
                                sheetState.expandSoft()
                            } else {
                                coroutineScope.launch {
                                    standaloneOffsetY.animateTo(0f, Motion.playerMorphSpring())
                                }
                            }
                            lastDragVelocity = 0f
                        },
                        onVerticalDrag = { _, dragAmount ->
                            lastDragVelocity = dragAmount * 45f
                            if (sheetState != null) {
                                if (dragAmount > 0f || sheetState.progress < 1f) {
                                    sheetState.onDragDelta(dragAmount, totalTravelPx = 1500f)
                                }
                            } else if (dragAmount > 0f || standaloneOffsetY.value > 0f) {
                                coroutineScope.launch {
                                    standaloneOffsetY.snapTo((standaloneOffsetY.value + dragAmount).coerceAtLeast(0f))
                                }
                            }
                        },
                    )
                }
            },
    ) {
        // 1. BeatWave deep-blurred artwork backdrop + animated HSL mesh wash
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = backdropAlpha }
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(topBgColor, midBgColor, bottomBgColor),
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.28f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.18f, size.height * 0.20f),
                            radius = size.width * 0.92f,
                        ),
                        center = Offset(size.width * 0.18f, size.height * 0.20f),
                        radius = size.width * 0.92f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                topBgColor.copy(alpha = 0.42f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.70f),
                            radius = size.width * 0.82f,
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.70f),
                        radius = size.width * 0.82f,
                    )
                },
        ) {
            // Deep-blurred hardware artwork wash (Android 12+ RenderEffect blur) matching BeatWave's 4x player blur
            if (!reduceBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !currentTrack?.coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = currentTrack?.coverUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.24f
                            scaleY = 1.24f
                            alpha = 0.34f
                        }
                        .blur(deepBlurDp),
                )
            }

            // Protective legibility scrim over deep-blurred artwork
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.24f),
                            0.45f to Color.Black.copy(alpha = 0.34f),
                            1.0f to Color.Black.copy(alpha = 0.64f),
                        )
                    )
            )
        }

        // 2. Main Player Chrome
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
        ) {
            // Top grabber capsule
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = chromeAlpha }
                    .padding(top = 10.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.34f))
                )
            }

            // BeatWave Header Row with GlassCircleButton controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 16.dp)
                    .graphicsLayer {
                        alpha = chromeAlpha
                        translationY = chromeTranslateY * 0.35f
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassCircleButton(
                    onClick = {
                        triggerHaptic()
                        if (currentTab != PlayerTab.NOW_PLAYING) {
                            currentTab = PlayerTab.NOW_PLAYING
                        } else {
                            onCollapse()
                        }
                    },
                    size = 40.dp,
                    modifier = Modifier.testTag("player_collapse_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Collapse player",
                        tint = primaryTextColor,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = when (currentTab) {
                            PlayerTab.NOW_PLAYING -> "Now Playing"
                            PlayerTab.QUEUE -> "Playing Next"
                            PlayerTab.LYRICS -> "Lyrics"
                        },
                        color = primaryTextColor.copy(alpha = 0.94f),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            letterSpacing = 0.25.sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!currentTrack?.album.isNullOrBlank() &&
                        currentTrack?.album != "Unknown Album" &&
                        currentTab == PlayerTab.NOW_PLAYING
                    ) {
                        Text(
                            text = currentTrack?.album.orEmpty(),
                            color = secondaryTextColor,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                GlassCircleButton(
                    onClick = {
                        triggerHaptic()
                        showMoreOptions = true
                    },
                    size = 40.dp,
                    accentColor = accentColor,
                    modifier = Modifier.testTag("player_more_options_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = "More options",
                        tint = primaryTextColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Main Stage Area (Now Playing / Queue / Lyrics)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        fadeIn(Motion.appear()) togetherWith fadeOut(Motion.appear())
                    },
                    label = "playerV2TabTransition",
                ) { tab ->
                    when (tab) {
                        PlayerTab.NOW_PLAYING -> {
                            NowPlayingView(
                                currentTrack = currentTrack,
                                isPlaying = isPlaying,
                                trackViewModel = trackViewModel,
                                triggerHaptic = ::triggerHaptic,
                                primaryTextColor = primaryTextColor,
                                secondaryTextColor = secondaryTextColor,
                                accentColor = accentColor,
                                controlBgColor = Color.White.copy(alpha = 0.12f),
                                currentVolume = currentVolume,
                                onVolumeChange = {
                                    currentVolume = it
                                    val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                    audioManager.setStreamVolume(
                                        AudioManager.STREAM_MUSIC,
                                        (it * maxVolume).toInt(),
                                        0,
                                    )
                                },
                                onQueueClick = {
                                    triggerHaptic()
                                    currentTab = PlayerTab.QUEUE
                                },
                                onLyricsClick = {
                                    triggerHaptic()
                                    currentTab = PlayerTab.LYRICS
                                },
                                morphProgress = morphProgress,
                            )
                        }
                        PlayerTab.QUEUE -> {
                            QueueView(
                                queueListState = queueListState,
                                trackViewModel = trackViewModel,
                                currentTrack = currentTrack,
                            )
                        }
                        PlayerTab.LYRICS -> {
                            LyricsView(
                                lyricsListState = lyricsListState,
                                trackViewModel = trackViewModel,
                                currentTrack = currentTrack,
                            )
                        }
                    }
                }
            }

            // Persistent BeatWave Glass Mode Pills when viewing Queue or Lyrics
            if (currentTab != PlayerTab.NOW_PLAYING) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BeatWavePlayerModePill(
                        iconRes = Hicon.Lyrics,
                        label = "Lyrics",
                        selected = currentTab == PlayerTab.LYRICS,
                        accentColor = accentColor,
                        onClick = {
                            triggerHaptic()
                            currentTab = if (currentTab == PlayerTab.LYRICS) PlayerTab.NOW_PLAYING else PlayerTab.LYRICS
                        },
                    )
                    BeatWavePlayerModePill(
                        iconRes = Hicon.Queue,
                        label = "Up Next",
                        selected = currentTab == PlayerTab.QUEUE,
                        accentColor = accentColor,
                        onClick = {
                            triggerHaptic()
                            currentTab = if (currentTab == PlayerTab.QUEUE) PlayerTab.NOW_PLAYING else PlayerTab.QUEUE
                        },
                    )
                }
            }
        }
    }

    if (showMoreOptions) {
        MoreOptionsBottomSheet(
            onDismiss = { showMoreOptions = false },
            currentTrack = currentTrack,
            trackViewModel = trackViewModel,
        )
    }
}

@Composable
private fun BeatWavePlayerModePill(
    iconRes: Int,
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val contentColor = if (selected) Color.White else Color.White.copy(alpha = 0.78f)

    Row(
        modifier = Modifier
            .height(48.dp)
            .glassDepthSurface(
                shape = CircleShape,
                selected = selected,
                accentColor = if (selected) accentColor else null,
            )
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            tint = if (selected) accentColor else contentColor,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 13.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}
