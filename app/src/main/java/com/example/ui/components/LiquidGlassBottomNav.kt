package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Navigation destination metadata supporting distinct selected (filled) and unselected (outlined) icons.
 */
data class NavItemData(
    val selectedIcon: ImageVector,
    val label: String,
    val route: String,
    val unselectedIcon: ImageVector = selectedIcon,
)

/**
 * Delegates directly to BeatWave's [FloatingTabBar] so all call sites and tests share the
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
    FloatingTabBar(
        items = items,
        currentRoute = currentRoute,
        onNavigate = onNavigate,
        modifier = modifier,
        isReducedTransparency = isReducedTransparency,
        backdropFrozen = backdropFrozen,
    )
}
