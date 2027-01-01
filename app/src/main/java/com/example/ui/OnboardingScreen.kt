package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.bounceClick
import com.example.ui.theme.AppColors
import com.example.ui.theme.AppTheme
import kotlinx.coroutines.launch

/**
 * Pear Music's 4-page interactive onboarding walkthrough adapted for Geet:
 * floating app icon hero, animated Mini Player swipe demo, animated Queue drag demo,
 * and feature highlight grid.
 */
@Composable
fun OnboardingScreen(onNavigateNext: () -> Unit) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialOnboardingScreen(onNavigateNext = onNavigateNext)
        return
    }
    val pages = 4
    val pager = rememberPagerState { pages }
    val scope = rememberCoroutineScope()
    val c = AppTheme.colors
    val last = pager.currentPage == pages - 1

    Box(Modifier.fillMaxSize().background(c.background)) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(64.dp))
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    when (page) {
                        0 -> WelcomeArt()
                        1 -> MiniPlayerSwipeDemo()
                        2 -> QueueDragDemo()
                        else -> HighlightsArt()
                    }
                }
                val (title, body) = when (page) {
                    0 -> "Welcome to Geet" to
                        "Your offline studio-grade music player, with Liquid Glass optics and native iOS fluid motion."
                    1 -> "Slide the bottom pill" to
                        "Slide the mini-player left or right to skip songs. Tap or swipe up to open the full player."
                    2 -> "Reorder your queue" to
                        "In playlists and Up Next, grab a song handle and drag it smoothly up or down to reorder."
                    else -> "Everything you get" to
                        "Lossless local playback, synced lyrics, Liquid Glass refraction, smart sleep timer, and custom playlists."
                }
                Text(
                    title,
                    color = c.label,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    body,
                    color = c.secondaryLabel,
                    style = AppTheme.type.subhead,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().height(84.dp),
                )
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(pages) { i ->
                        Box(
                            Modifier
                                .size(if (i == pager.currentPage) 9.dp else 7.dp)
                                .clip(CircleShape)
                                .background(if (i == pager.currentPage) c.accent else c.fill),
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
                val isMaterial = com.example.ui.theme.isMaterialAppearance
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(if (isMaterial) CircleShape else RoundedCornerShape(16.dp))
                        .background(c.accent)
                        .bounceClick {
                            if (last) onNavigateNext()
                            else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (last) "Get Started" else "Next",
                        color = if (isMaterial) androidx.compose.material3.MaterialTheme.colorScheme.onPrimary else Color.White,
                        style = AppTheme.type.body,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }
        if (!last) {
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Text(
                    "Skip",
                    color = c.secondaryLabel,
                    style = AppTheme.type.body,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .bounceClick(onClick = onNavigateNext)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun WelcomeArt() {
    val reduceMotion = com.example.ui.utils.LocalReduceMotion.current
    val float = if (reduceMotion) {
        0.5f
    } else {
        val t = rememberInfiniteTransition(label = "pearWelcome")
        t.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "float",
        ).value
    }
    Box(
        Modifier
            .size(150.dp)
            .graphicsLayer { translationY = (float - 0.5f) * 10.dp.toPx() }
            .shadow(28.dp, RoundedCornerShape(34.dp))
            .clip(RoundedCornerShape(34.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_app_logo),
            contentDescription = "Geet",
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun HighlightsArt() {
    val c = AppTheme.colors
    val items = listOf(
        Icons.Rounded.Headphones to "Lossless audio",
        Icons.Rounded.FormatQuote to "Synced lyrics",
        Icons.Rounded.AutoAwesome to "Liquid Glass",
        Icons.Rounded.FolderCopy to "Local library",
        Icons.Rounded.Timer to "Sleep timer",
        Icons.Rounded.GraphicEq to "Equalizer",
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { (icon, label) ->
                    Column(
                        Modifier
                            .width(140.dp)
                            .height(90.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(c.elevated)
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(icon, null, tint = c.accent, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.height(7.dp))
                        Text(
                            label,
                            color = c.label,
                            style = AppTheme.type.footnote,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Fingertip(modifier: Modifier = Modifier, visible: Float = 1f) {
    Box(
        modifier
            .size(46.dp)
            .alpha(visible)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.90f)))
    }
}

@Composable
private fun MiniPlayerSwipeDemo() {
    val c = AppTheme.colors
    val reduceMotion = com.example.ui.utils.LocalReduceMotion.current
    val p = if (reduceMotion) {
        0f
    } else {
        val t = rememberInfiniteTransition(label = "pearSwipe")
        t.animateFloat(0f, 1f, infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Restart), label = "p").value
    }

    val finger = if (!reduceMotion && p in 0.06f..0.62f) 1f else 0f
    val press = when {
        p < 0.10f -> 0f
        p < 0.26f -> (p - 0.10f) / 0.16f
        p < 0.56f -> 1f
        p < 0.62f -> 1f - (p - 0.56f) / 0.06f
        else -> 0f
    }.coerceIn(0f, 1f)
    val slide = FastOutSlowInEasing.transform(((p - 0.26f) / 0.30f).coerceIn(0f, 1f))
    val secondTrack = p >= 0.56f

    Box(Modifier.width(260.dp).height(96.dp), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .graphicsLayer {
                    val shiftPx = -slide * 116.dp.toPx()
                    translationX = if (secondTrack) 0f else shiftPx
                    val s = 1f + 0.04f * press
                    scaleX = s
                    scaleY = s
                }
                .shadow((12 * press).dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(c.elevated)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(c.accent.copy(alpha = 0.85f)))
            Spacer(Modifier.width(12.dp))
            Column {
                val title = if (secondTrack) "Next song" else "Now playing"
                AnimatedContent(title, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "demoTitle") {
                    Text(it, color = c.label, style = AppTheme.type.subhead, fontWeight = FontWeight.SemiBold)
                }
                Box(Modifier.padding(top = 6.dp).width(90.dp).height(6.dp).clip(CircleShape).background(c.fill))
            }
        }
        Fingertip(
            Modifier.align(Alignment.Center).graphicsLayer {
                val shiftPx = -slide * 116.dp.toPx()
                translationX = 36.dp.toPx() + shiftPx * 0.9f
                val s = 1f - 0.14f * press
                scaleX = s
                scaleY = s
            },
            visible = finger,
        )
    }
}

@Composable
private fun QueueDragDemo() {
    val c = AppTheme.colors
    val reduceMotion = com.example.ui.utils.LocalReduceMotion.current
    val p = if (reduceMotion) {
        0f
    } else {
        val t = rememberInfiniteTransition(label = "pearDrag")
        t.animateFloat(0f, 1f, infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Restart), label = "p").value
    }

    val rowH = 56f
    val held = !reduceMotion && p in 0.18f..0.78f
    val drag = ((p - 0.28f) / 0.42f).coerceIn(0f, 1f)
    val eased = FastOutSlowInEasing.transform(drag)
    val draggedY = eased * rowH
    val otherY = -eased * rowH
    val fingerVisible = if (!reduceMotion && p in 0.12f..0.84f) 1f else 0f
    val lift = if (held) 1f else 0f

    Box(Modifier.width(260.dp).height((rowH * 3 + 16).dp)) {
        DemoQueueRow("Song B", c, Modifier.graphicsLayer { translationY = (rowH + otherY).dp.toPx() })
        DemoQueueRow("Song C", c, Modifier.graphicsLayer { translationY = (rowH * 2).dp.toPx() })
        DemoQueueRow(
            "Song A", c,
            Modifier
                .graphicsLayer {
                    translationY = draggedY.dp.toPx()
                    val s = 1f + 0.04f * lift
                    scaleX = s
                    scaleY = s
                }
                .shadow((10 * lift).dp, RoundedCornerShape(12.dp)),
            raised = lift > 0f,
        )
        Fingertip(
            Modifier.align(Alignment.TopEnd).graphicsLayer {
                translationX = (-34).dp.toPx()
                translationY = (14 + draggedY).dp.toPx()
            },
            visible = fingerVisible,
        )
    }
}

@Composable
private fun DemoQueueRow(
    label: String,
    c: AppColors,
    modifier: Modifier = Modifier,
    raised: Boolean = false,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (raised) c.elevated else c.fill)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(7.dp)).background(c.accent.copy(alpha = 0.7f)))
        Spacer(Modifier.width(12.dp))
        Text(label, color = c.label, style = AppTheme.type.subhead, fontWeight = FontWeight.Medium)
        Spacer(Modifier.weight(1f))
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(3) { Box(Modifier.width(16.dp).height(2.dp).clip(CircleShape).background(c.secondaryLabel)) }
        }
    }
}
