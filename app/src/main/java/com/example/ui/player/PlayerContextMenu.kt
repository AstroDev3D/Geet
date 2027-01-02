package com.example.ui.player

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.PearArtwork
import com.example.ui.components.PearBlurredImage
import com.example.ui.glass.GlassBackdrop
import com.example.ui.glass.blurredBackdrop
import com.example.ui.glass.pearLiquidGlass
import com.example.ui.theme.AppTheme
import com.example.ui.theme.menuGlass
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.Motion
import kotlin.math.abs

/** App-wide Liquid Glass three-dot context menu controller provided at the root of MainActivity. */
val LocalPearMenuController = staticCompositionLocalOf<PlayerMenuController?> { null }

/**
 * Single action inside Pear Music's floating Liquid Glass context menu.
 */
data class PearMenuAction(
    val label: String,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val checked: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/**
 * Spec describing a floating Liquid Glass context menu or submenu.
 */
data class PearMenuSpec(
    val title: String? = null,
    val subtitle: String? = null,
    val artworkUrl: String? = null,
    val roundArtwork: Boolean = false,
    val quick: List<PearMenuAction> = emptyList(),
    val groups: List<List<PearMenuAction>>,
)

/**
 * Ported directly from Pear Music's `OverlayController` for floating Liquid Glass context menus:
 * supports tap-to-open, hold-and-slide joystick steering across rows and quick buttons,
 * smooth submenu replacement, optional dismissal callbacks, and automatic back-gesture dismissal.
 */
@Stable
class PlayerMenuController {
    internal var menu by mutableStateOf<Pair<PearMenuSpec, Offset?>?>(null)
    internal var selected by mutableStateOf<PearMenuAction?>(null)
    internal var isOverlayVisible by mutableStateOf(false)
    private var dismissCallback: (() -> Unit)? = null
    private val targets = HashMap<PearMenuAction, Rect>()
    private var lastFinger: Offset? = null
    private var accX = 0f
    private var accY = 0f
    private var rememberedCol = 0
    internal var stepX = 120f
    internal var stepY = 90f

    val isActive: Boolean get() = menu != null

    fun showMenu(spec: PearMenuSpec, at: Offset? = null, onDismiss: (() -> Unit)? = null) {
        menu = spec to at
        isOverlayVisible = true
        dismissCallback = onDismiss
        resetSteer()
    }

    fun dismissMenu(invokeCallback: Boolean = true) {
        val cb = dismissCallback
        dismissCallback = null
        menu = null
        resetSteer()
        if (invokeCallback) cb?.invoke()
    }

    internal fun register(action: PearMenuAction, bounds: Rect) {
        targets[action] = bounds
    }

    internal fun unregister(action: PearMenuAction) {
        targets.remove(action)
    }

    internal fun boundsOf(action: PearMenuAction): Rect? = targets[action]

    private fun rows(): List<List<PearMenuAction>> {
        val sorted = targets.entries.sortedWith(compareBy({ it.value.center.y }, { it.value.left }))
        val rows = mutableListOf<MutableList<Map.Entry<PearMenuAction, Rect>>>()
        for (e in sorted) {
            val row = rows.lastOrNull()
            if (row != null && abs(row.first().value.center.y - e.value.center.y) < 8f) {
                row += e
            } else {
                rows += mutableListOf(e)
            }
        }
        return rows.map { r -> r.sortedBy { it.value.left }.map { it.key } }
    }

    internal fun joystick(finger: Offset) {
        val last = lastFinger
        lastFinger = finger
        if (last == null) return
        val d = finger - last
        val rows = rows()
        if (rows.isEmpty()) return
        var r = selected?.let { s -> rows.indexOfFirst { s in it } } ?: -1
        var c = if (r >= 0) rows[r].indexOf(selected) else 0
        val inButtonRow = r >= 0 && rows[r].size > 1
        val sx = if (inButtonRow) stepX * 0.6f else stepX
        val sy = if (inButtonRow) stepY * 1.6f else stepY
        if (abs(d.y) >= abs(d.x) * (if (inButtonRow) 1.4f else 1f)) {
            accY += d.y
            accX *= 0.9f
        } else {
            accX += d.x
            accY *= 0.75f
        }
        while (accY >= sy) {
            accY -= sy
            if (r < rows.lastIndex) r++ else accY = 0f
        }
        while (accY <= -sy) {
            accY += sy
            if (r > 0) r-- else if (r < 0) r = rows.lastIndex else accY = 0f
        }
        if (r < 0) return
        val row = rows[r]
        if (row.size > 1) {
            if (selected !in row) c = rememberedCol.coerceIn(0, row.lastIndex)
            while (accX >= sx) {
                accX -= sx
                if (c < row.lastIndex) c++ else accX = 0f
            }
            while (accX <= -sx) {
                accX += sx
                if (c > 0) c-- else accX = 0f
            }
            rememberedCol = c
        } else {
            c = 0
            accX = 0f
        }
        selected = row[c.coerceIn(0, row.lastIndex)]
    }

    internal fun releaseDrag() {
        val action = selected
        resetSteer()
        if (action != null && action.enabled) {
            dismissMenu()
            action.onClick()
        }
    }

    internal fun cancelDrag() {
        resetSteer()
    }

    private fun resetSteer() {
        selected = null
        lastFinger = null
        accX = 0f
        accY = 0f
        rememberedCol = 0
    }
}

@Composable
fun rememberPlayerMenuController(): PlayerMenuController = remember { PlayerMenuController() }

private enum class PearPressOutcome { Tap, Cancel }

private suspend fun AwaitPointerEventScope.awaitPearTapOrCancel(
    down: PointerInputChange,
    slop: Float,
): PearPressOutcome {
    while (true) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull { it.id == down.id } ?: return PearPressOutcome.Cancel
        if (change.changedToUpIgnoreConsumed()) {
            return if (change.isConsumed) PearPressOutcome.Cancel else PearPressOutcome.Tap
        }
        if (change.isConsumed || (change.position - down.position).getDistance() > slop) {
            return PearPressOutcome.Cancel
        }
    }
}

private suspend fun AwaitPointerEventScope.followIntoPearMenu(
    down: PointerInputChange,
    controller: PlayerMenuController,
    slop: Float,
    toRoot: (Offset) -> Offset,
) {
    var moved = false
    try {
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!moved && (change.position - down.position).getDistance() > slop) moved = true
            if (moved) controller.joystick(toRoot(change.position))
            change.consume()
            if (!change.pressed) {
                if (moved) controller.releaseDrag()
                break
            }
        }
    } finally {
        controller.cancelDrag()
    }
}

/**
 * Tap opens the Liquid Glass menu anchored to the `•••` button; holding opens it immediately
 * and lets the finger slide straight onto any row or quick-action button like iOS.
 */
fun Modifier.pearMenuButton(
    controller: PlayerMenuController,
    spec: (Offset) -> PearMenuSpec?,
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    val currentSpec by rememberUpdatedState(spec)
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.85f else 1f,
        animationSpec = Motion.pressSpring(),
        label = "pearMenuBtnScale",
    )
    this
        .onGloballyPositioned { coords = it }
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .pointerInput(controller) {
            val slop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                pressed = true
                try {
                    val early = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        awaitPearTapOrCancel(down, slop)
                    }
                    if (early == PearPressOutcome.Cancel) return@awaitEachGesture
                    val c = coords
                    val anchorLocal = Offset(size.width * 0.5f, size.height * 0.5f)
                    val anchorRoot = if (c != null && c.isAttached) c.localToRoot(anchorLocal) else anchorLocal
                    val built = currentSpec(anchorRoot) ?: return@awaitEachGesture
                    if (early == null) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    pressed = false
                    controller.showMenu(built, anchorRoot)
                    if (early == null) {
                        val toRoot: (Offset) -> Offset = { p ->
                            if (c != null && c.isAttached) c.localToRoot(p) else p
                        }
                        followIntoPearMenu(down, controller, slop, toRoot)
                    }
                } finally {
                    pressed = false
                }
            }
        }
}

private fun Modifier.pearMenuItemPress(
    onClick: () -> Unit,
): Modifier = composed {
    val currentClick by rememberUpdatedState(onClick)
    var pressed by remember { mutableStateOf(false) }
    val highlightAlpha by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(if (pressed) 60 else 180),
        label = "pearMenuRowHl",
    )
    this
        .background(Color.White.copy(alpha = 0.14f * highlightAlpha))
        .pointerInput(Unit) {
            val slop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                pressed = true
                try {
                    if (awaitPearTapOrCancel(down, slop) == PearPressOutcome.Tap) {
                        currentClick()
                    }
                } finally {
                    pressed = false
                }
            }
        }
}

/**
 * Full-screen blurred Liquid Glass context menu overlay matching Pear Music's Now Playing
 * `•••` menu and its Sleep Timer / Equalizer / Playback Speed submenus.
 */
@Composable
fun PlayerContextMenuLayer(
    controller: PlayerMenuController,
    backdrop: GlassBackdrop,
    fallbackArtworkUrl: String? = null,
    dark: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val state = controller.menu
    val reduceMotion = LocalReduceMotion.current
    var shown by remember { mutableStateOf<Pair<PearMenuSpec, Offset?>?>(null) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(state, reduceMotion) {
        if (state != null) {
            shown = state
            controller.isOverlayVisible = true
            if (reduceMotion) {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(Motion.ReducedMotionFadeMs))
            } else {
                progress.snapTo(progress.value.coerceAtMost(0.3f))
                progress.animateTo(1f, spring(dampingRatio = 0.74f, stiffness = 520f))
            }
        } else if (shown != null) {
            progress.animateTo(0f, tween(if (reduceMotion) Motion.ReducedMotionFadeMs else 170))
            shown = null
            controller.isOverlayVisible = false
        }
    }

    val current = shown ?: return
    BackHandler(enabled = state != null) { controller.dismissMenu() }

    val density = LocalDensity.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
    Box(modifier.fillMaxSize()) {
        // Dreamy blurred scrim in Regular mode; clean Material scrim in Material mode
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                .then(
                    if (!isMaterial && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.blurredBackdrop(backdrop, 26.dp)
                    } else {
                        Modifier
                    },
                )
                .pointerInput(Unit) { detectTapGestures { controller.dismissMenu() } },
        ) {
            if (!isMaterial && Build.VERSION.SDK_INT < Build.VERSION_CODES.S && !fallbackArtworkUrl.isNullOrBlank()) {
                PearBlurredImage(
                    coverData = fallbackArtworkUrl,
                    blurWidth = 48,
                    blurRadius = 9,
                    saturation = 1.25f,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    scaleX = 1.35f
                    scaleY = 1.35f
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        when {
                            isMaterial -> matScheme.scrim.copy(alpha = if (dark) 0.48f else 0.28f)
                            dark && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> Color.Black.copy(alpha = 0.22f)
                            dark -> Color.Black.copy(alpha = 0.48f)
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> Color.Black.copy(alpha = 0.14f)
                            else -> Color.White.copy(alpha = 0.55f)
                        },
                    ),
            )
        }

        val (spec, anchor) = current
        Layout(
            modifier = Modifier.fillMaxSize(),
            content = {
                PearMenuPanel(
                    spec = spec,
                    controller = controller,
                    backdrop = backdrop,
                    dark = dark,
                    onAction = { action ->
                        if (action.enabled) {
                            controller.dismissMenu()
                            action.onClick()
                        }
                    },
                )
            },
        ) { measurables, constraints ->
            val margin = with(density) { 14.dp.roundToPx() }
            val topSafe = with(density) { (statusTop + 14.dp).roundToPx() }
            val bottomSafe = with(density) { (navBottom + 16.dp).roundToPx() }
            val maxW = (constraints.maxWidth - margin * 2).coerceAtLeast(180)
            val maxH = (constraints.maxHeight - topSafe - bottomSafe).coerceAtLeast(160)
            val panel = measurables.first().measure(
                constraints.copy(minWidth = 0, maxWidth = maxW, minHeight = 0, maxHeight = maxH),
            )
            val x: Int
            val y: Int
            val pivotX: Float
            val pivotY: Float
            if (anchor == null) {
                x = (constraints.maxWidth - panel.width - margin).coerceAtLeast(margin)
                y = ((constraints.maxHeight - panel.height) / 2)
                    .coerceIn(topSafe, (constraints.maxHeight - panel.height - bottomSafe).coerceAtLeast(topSafe))
                pivotX = 0.85f
                pivotY = 0.5f
            } else {
                // Anchor cleanly toward the right edge beneath/above the ••• button like the screenshots
                x = (anchor.x.toInt() + with(density) { 20.dp.roundToPx() } - panel.width)
                    .coerceIn(margin, (constraints.maxWidth - panel.width - margin).coerceAtLeast(margin))
                val gap = with(density) { 14.dp.roundToPx() }
                val below = anchor.y.toInt() + gap
                val fitsBelow = below + panel.height <= constraints.maxHeight - bottomSafe
                y = if (fitsBelow) {
                    below
                } else {
                    (anchor.y.toInt() - panel.height - gap)
                        .coerceIn(topSafe, (constraints.maxHeight - panel.height - bottomSafe).coerceAtLeast(topSafe))
                }
                pivotX = ((anchor.x - x) / panel.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                pivotY = if (fitsBelow) 0f else 1f
            }
            layout(constraints.maxWidth, constraints.maxHeight) {
                panel.placeWithLayer(x, y) {
                    val p = progress.value
                    val s = if (reduceMotion) 1f else 0.35f + 0.65f * p
                    scaleX = s
                    scaleY = s
                    alpha = (p * 1.8f).coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(pivotX, pivotY)
                }
            }
        }
    }
}

@Composable
private fun PearMenuPanel(
    spec: PearMenuSpec,
    controller: PlayerMenuController,
    backdrop: GlassBackdrop,
    dark: Boolean,
    onAction: (PearMenuAction) -> Unit,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val corner = if (isMaterial) 24.dp else com.example.ui.theme.CupertinoTokens.radiusSheet
    val shape = if (isMaterial) RoundedCornerShape(corner) else com.example.ui.components.CupertinoSquircleShape(corner)
    val scroll = rememberScrollState()
    var panelBounds by remember { mutableStateOf(Rect.Zero) }
    val hovered = controller.selected
    val density = LocalDensity.current
    val primaryInk = if (isMaterial) matScheme.onSurface else if (dark) Color.White else Color(0xFF1C1C1E)
    val secondaryInk = if (isMaterial) matScheme.onSurfaceVariant else primaryInk.copy(alpha = if (dark) 0.68f else 0.60f)
    val dividerColor = if (isMaterial) matScheme.outlineVariant.copy(alpha = 0.6f)
    else com.example.ui.theme.cupertinoMetadataDividerColor(primaryInk, dark)

    LaunchedEffect(density) {
        controller.stepY = with(density) { 30.dp.toPx() }
        controller.stepX = with(density) { 44.dp.toPx() }
    }

    LaunchedEffect(hovered) {
        val action = hovered ?: return@LaunchedEffect
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val r = controller.boundsOf(action) ?: return@LaunchedEffect
        val b = panelBounds
        val margin = with(density) { 12.dp.toPx() }
        when {
            r.bottom > b.bottom - margin -> scroll.animateScrollBy(r.bottom - b.bottom + margin * 2)
            r.top < b.top + margin -> scroll.animateScrollBy(r.top - b.top - margin * 2)
        }
    }

    Column(
        Modifier
            .width(268.dp)
            .shadow(
                elevation = if (isMaterial) 12.dp else 36.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (dark) 0.38f else 0.16f),
                spotColor = Color.Black.copy(alpha = if (dark) 0.50f else 0.22f),
            )
            .then(
                if (isMaterial) {
                    Modifier.background(matScheme.surfaceContainerHigh, shape)
                } else {
                    Modifier.pearLiquidGlass(backdrop, menuGlass(dark = dark), corner = corner)
                }
            )
            .clip(shape)
            .onGloballyPositioned { panelBounds = it.boundsInRoot() }
            .verticalScroll(scroll),
    ) {
        if (spec.title != null) {
            Row(
                Modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (spec.artworkUrl != null) {
                    PearArtwork(
                        coverUrl = spec.artworkUrl,
                        corner = if (spec.roundArtwork) 22.dp else if (isMaterial) 10.dp else 8.dp,
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = spec.title,
                        style = AppTheme.type.subhead.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                        color = primaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    spec.subtitle?.let {
                        Text(
                            text = it,
                            style = AppTheme.type.footnote.copy(fontSize = 13.sp),
                            color = secondaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            PearMenuHairline(dark = dark)
        }

        if (spec.quick.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .then(if (isMaterial) Modifier.background(matScheme.secondaryContainer.copy(alpha = 0.45f)) else Modifier),
            ) {
                spec.quick.forEachIndexed { i, action ->
                    PearQuickButton(
                        action = action,
                        hovered = hovered === action,
                        controller = controller,
                        dark = dark,
                        modifier = Modifier.weight(1f),
                    ) { onAction(action) }
                    if (i != spec.quick.lastIndex) {
                        Box(
                            Modifier
                                .width(0.5.dp)
                                .fillMaxHeight()
                                .background(dividerColor),
                        )
                    }
                }
            }
            if (spec.groups.isNotEmpty()) PearGroupGap(dark = dark)
        }

        spec.groups.forEachIndexed { gi, group ->
            group.forEachIndexed { i, action ->
                PearMenuRow(
                    action = action,
                    hovered = hovered === action,
                    controller = controller,
                    dark = dark,
                ) { onAction(action) }
                if (i != group.lastIndex) PearMenuHairline(inset = 18.dp, dark = dark)
            }
            if (gi != spec.groups.lastIndex) PearGroupGap(dark = dark)
        }
    }
}

private fun Modifier.pearMenuTarget(
    controller: PlayerMenuController,
    action: PearMenuAction,
): Modifier = composed {
    DisposableEffect(action) { onDispose { controller.unregister(action) } }
    onGloballyPositioned { if (action.enabled) controller.register(action, it.boundsInRoot()) }
}

@Composable
private fun PearMenuHairline(inset: androidx.compose.ui.unit.Dp = 0.dp, dark: Boolean = true) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
    Box(
        Modifier
            .padding(start = inset)
            .fillMaxWidth()
            .height(0.5.dp)
            .background(
                when {
                    isMaterial -> matScheme.outlineVariant.copy(alpha = 0.65f)
                    dark -> Color.White.copy(alpha = 0.12f)
                    else -> Color.Black.copy(alpha = 0.10f)
                }
            ),
    )
}

@Composable
private fun PearGroupGap(dark: Boolean = true) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .background(
                when {
                    isMaterial -> matScheme.surfaceContainerLow
                    dark -> Color.Black.copy(alpha = 0.24f)
                    else -> Color.Black.copy(alpha = 0.06f)
                }
            ),
    )
}

@Composable
private fun PearMenuRow(
    action: PearMenuAction,
    hovered: Boolean,
    controller: PlayerMenuController,
    dark: Boolean,
    onClick: () -> Unit,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
    val primaryInk = if (isMaterial) matScheme.onSurface else if (dark) Color.White else Color(0xFF1C1C1E)
    val tint = when {
        !action.enabled -> primaryInk.copy(alpha = 0.35f)
        action.destructive -> if (isMaterial) matScheme.error else if (dark) Color(0xFFFF453A) else Color(0xFFFF3B30)
        else -> primaryInk
    }
    val hlColor = if (isMaterial) matScheme.primary else if (dark) Color.White else Color.Black
    val hover by animateFloatAsState(
        targetValue = if (hovered && action.enabled) 1f else 0f,
        animationSpec = tween(if (hovered) 50 else 160),
        label = "pearMenuHover",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .pearMenuTarget(controller, action)
            .background(hlColor.copy(alpha = (if (dark) 0.13f else 0.07f) * hover))
            .then(if (action.enabled) Modifier.pearMenuItemPress(onClick = onClick) else Modifier)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = action.label,
                style = AppTheme.type.body.copy(fontSize = 16.sp, fontWeight = FontWeight.Normal),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (action.checked) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = if (isMaterial) matScheme.primary else tint,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Icon(
            imageVector = action.icon,
            contentDescription = null,
            tint = if (action.checked && isMaterial) matScheme.primary else tint,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun PearQuickButton(
    action: PearMenuAction,
    hovered: Boolean,
    controller: PlayerMenuController,
    dark: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
    val primaryInk = if (isMaterial) matScheme.onSecondaryContainer else if (dark) Color.White else Color(0xFF1C1C1E)
    val tint = when {
        !action.enabled -> primaryInk.copy(alpha = 0.35f)
        action.destructive -> if (isMaterial) matScheme.error else if (dark) Color(0xFFFF453A) else Color(0xFFFF3B30)
        else -> primaryInk
    }
    val hlColor = if (isMaterial) matScheme.primary else if (dark) Color.White else Color.Black
    val hover by animateFloatAsState(
        targetValue = if (hovered && action.enabled) 1f else 0f,
        animationSpec = tween(if (hovered) 50 else 160),
        label = "pearQuickHover",
    )
    Column(
        modifier
            .fillMaxHeight()
            .pearMenuTarget(controller, action)
            .background(hlColor.copy(alpha = (if (dark) 0.13f else 0.07f) * hover))
            .then(if (action.enabled) Modifier.pearMenuItemPress(onClick = onClick) else Modifier)
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = action.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(23.dp)
                .graphicsLayer {
                    val s = 1f + 0.1f * hover
                    scaleX = s
                    scaleY = s
                },
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = action.label,
            style = AppTheme.type.caption2.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
