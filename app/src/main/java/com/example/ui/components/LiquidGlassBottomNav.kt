package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Navigation destination metadata supporting distinct selected (bold/filled) and unselected
 * (linear/outlined) icons — either via Solar `@DrawableRes` icons (`icons.d2studio.dev`) or
 * legacy Compose [ImageVector] icons.
 */
data class NavItemData(
    val selectedIcon: ImageVector? = null,
    val label: String,
    val route: String,
    val unselectedIcon: ImageVector? = selectedIcon,
    @param:DrawableRes val selectedIconRes: Int? = null,
    @param:DrawableRes val unselectedIconRes: Int? = selectedIconRes,
)

/**
 * Delegates directly to [FloatingTabBar] so all call sites and tests share the
 * exact same liquid-glass capsule and interactive selection puck implementation.
 */
@Composable
fun LiquidGlassBottomNav(
    items: List<NavItemData>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    isReducedTransparency: Boolean = false,
    backdropFrozen: () -> Boolean = { false },
) {
    val selectedIdx = items.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(initialPage = selectedIdx) { items.size.coerceAtLeast(1) }
    androidx.compose.runtime.LaunchedEffect(selectedIdx) {
        if (selectedIdx in items.indices && pagerState.currentPage != selectedIdx) {
            pagerState.animateScrollToPage(selectedIdx)
        }
    }
    PearGlassTabBar(
        items = items,
        pagerState = pagerState,
        compact = false,
        isReducedTransparency = isReducedTransparency,
        backdropFrozen = backdropFrozen,
        onSelect = { idx -> items.getOrNull(idx)?.let { onNavigate(it.route) } },
        onPreview = {},
        onExpand = {},
        modifier = modifier.let { it },
    )
}
