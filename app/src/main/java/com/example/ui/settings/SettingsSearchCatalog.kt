package com.example.ui.settings

/**
 * Every real, navigable destination inside GEET's Settings hierarchy.
 * All routes are backed by genuine screens — no placeholder destinations.
 */
enum class SettingsRoute {
    HOME,
    PROFILE,
    APPEARANCE,
    COLOR_PALETTE,
    COVER_PHOTO,
    LYRICS,
    LIQUID_GLASS,
    PLAYER_AUDIO,
    LOCAL_LIBRARY,
    PLAYBACK_QUEUE,
    STORAGE_CACHE,
    PRIVACY_DATA,
    HISTORY,
    BACKUP_RESTORE,
    ABOUT,
}

/**
 * Single searchable settings catalogue entry linking user queries directly to the
 * exact [SettingsRoute] hosting that preference.
 */
data class SettingsCatalogEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val route: SettingsRoute,
    val keywords: List<String> = emptyList(),
)

/**
 * Central Settings Search Catalogue (Single Source of Truth).
 * Indexes every top-level category and every nested preference in GEET Settings
 * so searching "AMOLED", "blur", "glass", "puck", "equalizer", "skip silence",
 * "excluded folders", "backup", "cache", "history", or "version" navigates
 * straight to the real control.
 */
object SettingsSearchCatalog {

    val entries: List<SettingsCatalogEntry> = listOf(
        // Profile
        SettingsCatalogEntry(
            id = "profile_home",
            title = "Profile",
            subtitle = "Display name, handle, and avatar photo",
            category = "Profile",
            route = SettingsRoute.PROFILE,
            keywords = listOf("account", "avatar", "username", "name", "photo"),
        ),

        // Appearance & Personalisation
        SettingsCatalogEntry(
            id = "appearance_home",
            title = "Appearance & Personalisation",
            subtitle = "Cupertino style, accent, glass clarity, app icon, and motion",
            category = "Appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("theme", "dark", "light", "system", "personalize", "ui", "cupertino", "mornye", "beta"),
        ),
        SettingsCatalogEntry(
            id = "appearance_style_mode",
            title = "Appearance Mode (Cupertino / Material)",
            subtitle = "Switch between Cupertino (Apple-inspired Liquid Glass) and Material 3 Expressive",
            category = "Appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("cupertino", "liquid glass", "regular", "material", "expressive", "m3", "mornye", "appearance", "style", "redesign"),
        ),
        SettingsCatalogEntry(
            id = "appearance_mornye_style",
            title = "Cupertino Style (Beta)",
            subtitle = "Grouped surfaces, dual-stroke glass rims, and refractive slider lenses",
            category = "Appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("cupertino", "mornye", "beta", "style", "glass", "outlines", "clarity", "accent"),
        ),
        SettingsCatalogEntry(
            id = "appearance_app_icon",
            title = "App Icon",
            subtitle = "Choose from 10 Geet launcher icon color variants",
            category = "Appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("icon", "launcher", "custom", "badge", "logo", "color"),
        ),
        SettingsCatalogEntry(
            id = "appearance_animation_speed",
            title = "Animation Speed",
            subtitle = "Scale global spring speed from 50% slower to 200% faster",
            category = "Appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("animation", "speed", "motion", "pace", "spring", "fast", "slow"),
        ),
        SettingsCatalogEntry(
            id = "appearance_amoled",
            title = "AMOLED Pure Black",
            subtitle = "Use true #000000 black surfaces in dark theme",
            category = "Appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("amoled", "oled", "pure black", "battery", "dark mode"),
        ),
        SettingsCatalogEntry(
            id = "appearance_presets",
            title = "Theme Presets",
            subtitle = "Switch between curated GEET visual & glass styles",
            category = "Appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("preset", "obsidian", "daylight", "emerald", "sunset"),
        ),
        SettingsCatalogEntry(
            id = "appearance_palette",
            title = "Color Palette",
            subtitle = "Dynamic wallpaper colors and expressive accent themes",
            category = "Appearance",
            route = SettingsRoute.COLOR_PALETTE,
            keywords = listOf("color", "palette", "material you", "dynamic", "accent", "wallpaper"),
        ),
        SettingsCatalogEntry(
            id = "appearance_font",
            title = "Font Style",
            subtitle = "Choose system, sans-serif, editorial serif, or studio mono",
            category = "Appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("font", "typography", "serif", "mono", "text"),
        ),
        SettingsCatalogEntry(
            id = "appearance_cover_photo",
            title = "Custom Cover Photo",
            subtitle = "Set a personal 16:9 home header banner image",
            category = "Appearance",
            route = SettingsRoute.COVER_PHOTO,
            keywords = listOf("banner", "cover", "header", "wallpaper", "image"),
        ),
        SettingsCatalogEntry(
            id = "appearance_reduce_animations",
            title = "Reduce Animations",
            subtitle = "Minimize motion transitions across the interface",
            category = "Appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("motion", "accessibility", "animations", "reduce"),
        ),
        SettingsCatalogEntry(
            id = "appearance_reduce_blur",
            title = "Reduce Dynamic Blur",
            subtitle = "Switch liquid glass surfaces to crisp translucent mode",
            category = "Appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("blur", "transparency", "performance", "gpu", "battery"),
        ),
        SettingsCatalogEntry(
            id = "appearance_density",
            title = "Display Density & Default Tab",
            subtitle = "Adjust spacing density, start tab, and lyrics alignment",
            category = "Appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("density", "compact", "spacious", "default tab", "lyrics alignment"),
        ),
        SettingsCatalogEntry(
            id = "appearance_holiday_snow",
            title = "Holiday Snow",
            subtitle = "Gentle snowfall behind Material pages and snow ledge on the mini-player",
            category = "Appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("snow", "winter", "holiday", "ledge", "mini player", "flakes", "december"),
        ),
        SettingsCatalogEntry(
            id = "player_auto_fullscreen_lyrics",
            title = "Auto-Fullscreen Lyrics",
            subtitle = "Fade bottom controls after 5 seconds idle while playing synced lyrics",
            category = "Lyrics",
            route = SettingsRoute.LYRICS,
            keywords = listOf("lyrics", "fullscreen", "auto", "controls", "hide", "idle"),
        ),

        // Lyrics (Reading, Language & Sources)
        SettingsCatalogEntry(
            id = "lyrics_home",
            title = "Lyrics",
            subtitle = "Text size, alignment, timing offset, romanization & online sources",
            category = "Lyrics",
            route = SettingsRoute.LYRICS,
            keywords = listOf("lyrics", "lrc", "synced", "zarz", "lrclib", "lyricsplus", "online", "words"),
        ),
        SettingsCatalogEntry(
            id = "lyrics_text_size",
            title = "Lyrics Text Size",
            subtitle = "Scale lyric font size from 75% to 150%",
            category = "Lyrics",
            route = SettingsRoute.LYRICS,
            keywords = listOf("lyrics", "size", "font", "scale", "bigger", "smaller"),
        ),
        SettingsCatalogEntry(
            id = "lyrics_blur",
            title = "Lyrics Blur",
            subtitle = "Adjust blur intensity of inactive lyric lines (0%–150%)",
            category = "Lyrics",
            route = SettingsRoute.LYRICS,
            keywords = listOf("lyrics", "blur", "focus", "depth", "inactive"),
        ),
        SettingsCatalogEntry(
            id = "lyrics_timing_offset",
            title = "Lyrics Timing",
            subtitle = "Shift synced lyric timing between -5.0s and +5.0s",
            category = "Lyrics",
            route = SettingsRoute.LYRICS,
            keywords = listOf("lyrics", "timing", "offset", "sync", "delay", "ahead"),
        ),
        SettingsCatalogEntry(
            id = "lyrics_keep_screen_on",
            title = "Keep Screen On for Lyrics",
            subtitle = "Keep display awake while viewing lyrics",
            category = "Lyrics",
            route = SettingsRoute.LYRICS,
            keywords = listOf("lyrics", "screen", "awake", "wake"),
        ),
        SettingsCatalogEntry(
            id = "lyrics_inline_line",
            title = "Lyric Line in Player",
            subtitle = "Show the live synced lyric preview beneath the artist",
            category = "Lyrics",
            route = SettingsRoute.LYRICS,
            keywords = listOf("lyrics", "preview", "inline", "player", "line"),
        ),
        SettingsCatalogEntry(
            id = "lyrics_romanization",
            title = "Show Romanization & Secondary Line",
            subtitle = "Display secondary or romanized lines when available",
            category = "Lyrics",
            route = SettingsRoute.LYRICS,
            keywords = listOf("lyrics", "romanization", "romanize", "language", "secondary"),
        ),
        SettingsCatalogEntry(
            id = "lyrics_online_sources",
            title = "Online Lyrics Sources",
            subtitle = "Fetch from Zarz-LRC, LRCLIB, and LyricsPlus when missing locally",
            category = "Lyrics",
            route = SettingsRoute.LYRICS,
            keywords = listOf("lyrics", "online", "fetch", "zarz", "lrclib", "lyricsplus", "cache", "sources"),
        ),

        // Liquid Glass (under Appearance)
        SettingsCatalogEntry(
            id = "liquid_glass_home",
            title = "Liquid Glass",
            subtitle = "Glass style, blur, lens refraction, tint, and puck",
            category = "Appearance",
            route = SettingsRoute.LIQUID_GLASS,
            keywords = listOf("glass", "liquid", "backdrop", "frost", "beatwave", "apple", "effects"),
        ),
        SettingsCatalogEntry(
            id = "liquid_glass_style",
            title = "Glass Rendering Style",
            subtitle = "Choose Liquid refraction, Frosted Blur, or Transparent fill",
            category = "Appearance",
            route = SettingsRoute.LIQUID_GLASS,
            keywords = listOf("liquid", "blur", "transparent", "style", "shader"),
        ),
        SettingsCatalogEntry(
            id = "liquid_glass_blur_vibrancy",
            title = "Blur Radius & Vibrancy",
            subtitle = "Tune backdrop blur radius (dp) and color saturation boost",
            category = "Appearance",
            route = SettingsRoute.LIQUID_GLASS,
            keywords = listOf("vibrancy", "saturation", "blur radius", "opacity"),
        ),
        SettingsCatalogEntry(
            id = "liquid_glass_lens",
            title = "Lens Refraction & Specular Rim",
            subtitle = "Adjust lens height, lens amount, chromatic aberration, and depth",
            category = "Appearance",
            route = SettingsRoute.LIQUID_GLASS,
            keywords = listOf("lens", "refraction", "chromatic", "aberration", "depth", "highlight", "rim"),
        ),
        SettingsCatalogEntry(
            id = "liquid_glass_puck",
            title = "Navigation Puck & Surface Colors",
            subtitle = "Customize tint color, puck glow, highlight rim, and text contrast",
            category = "Appearance",
            route = SettingsRoute.LIQUID_GLASS,
            keywords = listOf("puck", "tint", "color", "contrast", "navbar", "mini player"),
        ),

        // Player & Audio
        SettingsCatalogEntry(
            id = "player_audio_home",
            title = "Player & Audio",
            subtitle = "Volume bar, mini player, equalizer, crossfade, silence skip, speed",
            category = "Player & Audio",
            route = SettingsRoute.PLAYER_AUDIO,
            keywords = listOf("audio", "player", "sound", "music"),
        ),
        SettingsCatalogEntry(
            id = "player_equalizer",
            title = "Equalizer (64-bit DSP)",
            subtitle = "5/10/15/31-band graphic EQ, parametric filters, preamp & limiter",
            category = "Player & Audio",
            route = SettingsRoute.PLAYER_AUDIO,
            keywords = listOf("eq", "equalizer", "parametric", "dsp", "bass", "treble", "presets"),
        ),
        SettingsCatalogEntry(
            id = "player_confirm_loud_volume",
            title = "Confirm Loud Volume",
            subtitle = "Show a safety alert before exceeding your hearing threshold",
            category = "Player & Audio",
            route = SettingsRoute.PLAYER_AUDIO,
            keywords = listOf("volume", "loud", "safety", "hearing", "warning", "threshold"),
        ),
        SettingsCatalogEntry(
            id = "player_fine_volume",
            title = "Fine Player Volume",
            subtitle = "Use finer steps on the in-player volume slider",
            category = "Player & Audio",
            route = SettingsRoute.PLAYER_AUDIO,
            keywords = listOf("volume", "fine", "precision", "slider"),
        ),
        SettingsCatalogEntry(
            id = "player_volume_bar",
            title = "Hide Player Volume Bar",
            subtitle = "Show or hide the liquid-glass volume slider in the full player",
            category = "Player & Audio",
            route = SettingsRoute.PLAYER_AUDIO,
            keywords = listOf("volume", "slider", "bar", "hide"),
        ),
        SettingsCatalogEntry(
            id = "player_compact_mini",
            title = "Compact Mini Player",
            subtitle = "Use a slimmer floating mini player capsule",
            category = "Player & Audio",
            route = SettingsRoute.PLAYER_AUDIO,
            keywords = listOf("mini player", "compact", "pill", "size"),
        ),
        SettingsCatalogEntry(
            id = "player_keep_screen_on",
            title = "Keep Screen On",
            subtitle = "Prevent display sleep while the full music player is expanded",
            category = "Player & Audio",
            route = SettingsRoute.PLAYER_AUDIO,
            keywords = listOf("wake", "screen", "sleep", "awake", "lyrics"),
        ),
        SettingsCatalogEntry(
            id = "player_crossfade",
            title = "Crossfade Transitions",
            subtitle = "Smoothly blend between tracks with configurable duration",
            category = "Player & Audio",
            route = SettingsRoute.PLAYER_AUDIO,
            keywords = listOf("crossfade", "fade", "gapless", "transition"),
        ),
        SettingsCatalogEntry(
            id = "player_skip_silence",
            title = "Skip Silence",
            subtitle = "Automatically skip silent passages via Media3 ExoPlayer",
            category = "Player & Audio",
            route = SettingsRoute.PLAYER_AUDIO,
            keywords = listOf("silence", "skip", "trim", "podcast", "exoplayer"),
        ),
        SettingsCatalogEntry(
            id = "player_speed",
            title = "Default Playback Speed & Seek Interval",
            subtitle = "Set default speed (0.5x–2.0x) and jump step duration",
            category = "Player & Audio",
            route = SettingsRoute.PLAYER_AUDIO,
            keywords = listOf("speed", "tempo", "seek", "fast forward", "rewind"),
        ),

        // Local Music Library
        SettingsCatalogEntry(
            id = "local_library_home",
            title = "Local Music Library",
            subtitle = "Import audio, rescan metadata, and manage excluded folders",
            category = "Local Library",
            route = SettingsRoute.LOCAL_LIBRARY,
            keywords = listOf("library", "scan", "import", "local", "files", "songs"),
        ),
        SettingsCatalogEntry(
            id = "local_library_excluded",
            title = "Excluded Folders",
            subtitle = "Pick folders to skip when importing local audio via SAF",
            category = "Local Library",
            route = SettingsRoute.LOCAL_LIBRARY,
            keywords = listOf("exclude", "folder", "blacklist", "ignore", "saf", "directory"),
        ),

        // Playback & Queue
        SettingsCatalogEntry(
            id = "playback_queue_home",
            title = "Playback & Queue",
            subtitle = "Persistent queue, shuffle/repeat memory, duplicates, task clear",
            category = "Playback & Queue",
            route = SettingsRoute.PLAYBACK_QUEUE,
            keywords = listOf("queue", "shuffle", "repeat", "background", "service"),
        ),
        SettingsCatalogEntry(
            id = "queue_persistent",
            title = "Auto-Load Saved Queue",
            subtitle = "Restore your previous listening queue when reopening GEET",
            category = "Playback & Queue",
            route = SettingsRoute.PLAYBACK_QUEUE,
            keywords = listOf("persistent", "restore", "queue", "auto load"),
        ),
        SettingsCatalogEntry(
            id = "queue_duplicates",
            title = "Prevent Duplicate Tracks",
            subtitle = "Avoid adding the same track twice to your active queue",
            category = "Playback & Queue",
            route = SettingsRoute.PLAYBACK_QUEUE,
            keywords = listOf("duplicate", "dedupe", "queue"),
        ),
        SettingsCatalogEntry(
            id = "queue_stop_on_clear",
            title = "Stop Music on Task Clear",
            subtitle = "Stop playback when GEET is swiped away from recent apps",
            category = "Playback & Queue",
            route = SettingsRoute.PLAYBACK_QUEUE,
            keywords = listOf("task", "clear", "swipe", "stop", "service", "notification"),
        ),

        // Storage & Cache
        SettingsCatalogEntry(
            id = "storage_cache_home",
            title = "Storage & Cache",
            subtitle = "Artwork/lyrics cache size, breakdown, and safe cache cleanup",
            category = "Storage & Cache",
            route = SettingsRoute.STORAGE_CACHE,
            keywords = listOf("storage", "cache", "space", "clear", "mb", "gb", "artwork"),
        ),

        // Privacy & Data
        SettingsCatalogEntry(
            id = "privacy_data_home",
            title = "Privacy & Data",
            subtitle = "Listening history toggle, retention window, and local-only policy",
            category = "Privacy & Data",
            route = SettingsRoute.PRIVACY_DATA,
            keywords = listOf("privacy", "data", "offline", "tracking", "telemetry"),
        ),
        SettingsCatalogEntry(
            id = "privacy_history",
            title = "Listening History & Retention",
            subtitle = "View, prune, or clear your local play history",
            category = "Privacy & Data",
            route = SettingsRoute.HISTORY,
            keywords = listOf("history", "recent", "clear history", "retention"),
        ),

        // Backup & Restore
        SettingsCatalogEntry(
            id = "backup_restore_home",
            title = "Backup & Restore",
            subtitle = "Export or restore settings, glass config, playlists, and favorites",
            category = "Backup & Restore",
            route = SettingsRoute.BACKUP_RESTORE,
            keywords = listOf("backup", "restore", "export", "import", "json", "playlists"),
        ),

        // About
        SettingsCatalogEntry(
            id = "about_home",
            title = "About GEET",
            subtitle = "App version, build info, developer credits, and open-source licenses",
            category = "About",
            route = SettingsRoute.ABOUT,
            keywords = listOf("about", "version", "build", "license", "gpl", "developer", "sayan"),
        ),
    )

    fun search(query: String): List<SettingsCatalogEntry> {
        val trimmed = query.trim().lowercase(java.util.Locale.ROOT)
        if (trimmed.isBlank()) return emptyList()
        val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }

        return entries
            .mapNotNull { entry ->
                val titleLower = entry.title.lowercase(java.util.Locale.ROOT)
                val subtitleLower = entry.subtitle.lowercase(java.util.Locale.ROOT)
                val categoryLower = entry.category.lowercase(java.util.Locale.ROOT)
                val keywordsLower = entry.keywords.map { it.lowercase(java.util.Locale.ROOT) }

                val matchesAllTokens = tokens.all { token ->
                    titleLower.contains(token) ||
                        subtitleLower.contains(token) ||
                        categoryLower.contains(token) ||
                        keywordsLower.any { it.contains(token) }
                }
                if (!matchesAllTokens) return@mapNotNull null

                var score = 0
                if (titleLower.startsWith(trimmed)) score += 100
                if (titleLower.contains(trimmed)) score += 60
                if (keywordsLower.any { it == trimmed }) score += 50
                if (categoryLower.contains(trimmed)) score += 30
                if (subtitleLower.contains(trimmed)) score += 15
                entry to score
            }
            .sortedByDescending { it.second }
            .map { it.first }
    }
}
