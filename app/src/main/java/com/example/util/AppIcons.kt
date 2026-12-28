package com.example.util

/**
 * Pure registry and task-safe switch planner for Geet's switchable custom app icons,
 * adapted from Mornye's `AppIcons.kt` architecture.
 *
 * Each icon maps to an `<activity-alias>` targeting `.MainActivity` in `AndroidManifest.xml`.
 * Only one alias is enabled at a time; Geet's default emblem (`brand`) stays enabled on
 * fresh installs.
 */
object AppIcons {
    const val BRAND = "brand"

    data class IconSpec(
        val id: String,
        val label: String,
        val aliasClass: String,
        val bgTopHex: Long,
        val bgMidHex: Long,
        val bgBottomHex: Long,
        val markHex: Long,
        val isLightSurface: Boolean = false,
    )

    val all: List<IconSpec> = listOf(
        IconSpec(
            id = BRAND,
            label = "Geet Classic",
            aliasClass = "com.example.AppIconBrand",
            bgTopHex = 0xFFFF7A8A,
            bgMidHex = 0xFFF0264F,
            bgBottomHex = 0xFF5A0F45,
            markHex = 0xFFFFFFFF,
        ),
        IconSpec(
            id = "red",
            label = "Coral Red",
            aliasClass = "com.example.AppIconRed",
            bgTopHex = 0xFFFF5E57,
            bgMidHex = 0xFFCC2E33,
            bgBottomHex = 0xFF5E151B,
            markHex = 0xFFFFFFFF,
        ),
        IconSpec(
            id = "orange",
            label = "Sunset",
            aliasClass = "com.example.AppIconOrange",
            bgTopHex = 0xFFFFB347,
            bgMidHex = 0xFFE36B00,
            bgBottomHex = 0xFF6B2A00,
            markHex = 0xFFFFFFFF,
        ),
        IconSpec(
            id = "green",
            label = "Emerald",
            aliasClass = "com.example.AppIconGreen",
            bgTopHex = 0xFF5AD984,
            bgMidHex = 0xFF24863D,
            bgBottomHex = 0xFF123D22,
            markHex = 0xFFFFFFFF,
        ),
        IconSpec(
            id = "teal",
            label = "Ocean Teal",
            aliasClass = "com.example.AppIconTeal",
            bgTopHex = 0xFF5AD6EA,
            bgMidHex = 0xFF007A8C,
            bgBottomHex = 0xFF093640,
            markHex = 0xFFFFFFFF,
        ),
        IconSpec(
            id = "blue",
            label = "Royal Blue",
            aliasClass = "com.example.AppIconBlue",
            bgTopHex = 0xFF4CA5FF,
            bgMidHex = 0xFF0071E3,
            bgBottomHex = 0xFF132C66,
            markHex = 0xFFFFFFFF,
        ),
        IconSpec(
            id = "purple",
            label = "Iris",
            aliasClass = "com.example.AppIconPurple",
            bgTopHex = 0xFFC58CFF,
            bgMidHex = 0xFF7B3FE4,
            bgBottomHex = 0xFF331866,
            markHex = 0xFFFFFFFF,
        ),
        IconSpec(
            id = "pink",
            label = "Rose",
            aliasClass = "com.example.AppIconPink",
            bgTopHex = 0xFFFF7AA2,
            bgMidHex = 0xFFCC2161,
            bgBottomHex = 0xFF591032,
            markHex = 0xFFFFFFFF,
        ),
        IconSpec(
            id = "ink",
            label = "Obsidian Ink",
            aliasClass = "com.example.AppIconInk",
            bgTopHex = 0xFF2C2C32,
            bgMidHex = 0xFF151518,
            bgBottomHex = 0xFF050507,
            markHex = 0xFFEBEBF5,
        ),
        IconSpec(
            id = "white",
            label = "Frost White",
            aliasClass = "com.example.AppIconWhite",
            bgTopHex = 0xFFFFFFFF,
            bgMidHex = 0xFFF2F2F7,
            bgBottomHex = 0xFFDCDCE2,
            markHex = 0xFF1C1C1E,
            isLightSurface = true,
        ),
    )

    val aliases: Map<String, String> = all.associate { it.id to it.aliasClass }

    fun specOf(id: String?): IconSpec = all.firstOrNull { it.id == id } ?: all.first()

    fun enabledByDefault(alias: String): Boolean = alias == aliases.getValue(BRAND)

    fun normalize(id: String?): String = if (id != null && id in aliases) id else BRAND

    fun aliasOf(id: String?): String = aliases.getValue(normalize(id))

    data class Plan(val enable: Set<String>, val disable: Set<String>) {
        val isEmpty: Boolean get() = enable.isEmpty() && disable.isEmpty()
    }

    /**
     * Queries running tasks only when a launcher alias might be disabled.
     * While the app is open every task base alias is protected so Android never kills the task.
     */
    fun planForTasks(
        enabled: Set<String>,
        desired: String?,
        taskBases: () -> Set<String>,
        deferRemoval: Boolean,
    ): Plan {
        val changes = plan(enabled, desired)
        if (changes.disable.isEmpty()) return changes
        val held = taskBases()
        return if (!deferRemoval) plan(enabled, desired, held) else changes
    }

    fun plan(enabled: Set<String>, desired: String?, held: Set<String> = emptySet()): Plan {
        val target = aliasOf(desired)
        if (enabled.isEmpty()) return Plan(setOf(target), emptySet())
        val disable = enabled - target
        val blocked = disable intersect held
        if (blocked.isNotEmpty()) return Plan(emptySet(), disable - blocked)
        return Plan(if (target in enabled) emptySet() else setOf(target), disable)
    }
}
