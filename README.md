# Geet

**Geet** is an offline-first Android music player built with **Kotlin**, **Jetpack Compose**, and **AndroidX Media3**, designed around native iOS / Mornye (Beta) motion physics, optical Liquid Glass chrome, and zero-distraction local listening.

[![Latest Release](https://img.shields.io/github/v/release/AstroDev3D/Geet?style=flat-square&color=FA2D48)](https://github.com/AstroDev3D/Geet/releases/latest)
[![Build APK](https://github.com/AstroDev3D/Geet/actions/workflows/build-apk.yml/badge.svg)](https://github.com/AstroDev3D/Geet/actions/workflows/build-apk.yml)
![Platform](https://img.shields.io/badge/Android-API%2024%2B-30D158?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square)

---

## Highlights

### Dual Appearance Mode: Regular & Material 3 Expressive
Switch anytime under **Settings → Appearance** (persisted via DataStore and included in Backup & Restore):
- **Regular (default)** — Geet's smoked liquid-glass design, dual-stroke specular rims, velocity-carrying tab pill, and Pear-inspired Now Playing sheet.
- **Material** — Full-app **Material 3 Expressive** redesign inspired by [Mornye](https://github.com/mornyeapp/Mornye)'s visual language, featuring calibrated HSL & Android 12+ wallpaper dynamic tonal schemes, `surfaceContainerLowest..Highest` hierarchy, pure AMOLED black compatibility, floating expanding-pill `ExpressiveNavigationBar`, tonal `FloatingMiniPlayer`, `MaterialPlayerLayout` with artwork scale/radius morph and press-widening transport controls, Material context menus, switches (with check thumb icon), sliders, chips, dialogs, and page transitions.

### Mornye (Beta) UI & Motion Language
- **Floating Liquid Glass Navigation Bar** — Dual-stroke specular edge rims (`mornyeGlassRim`), velocity-carrying spring pill (`carrySpring`: 480 ms, 15% bounce) with release velocity handoff, and a lifted refractive lens that swells (`+28% W / +34% H`) during press, drag, and travel.
- **Scroll-Minimizing Inline Mini-Player** — One surviving `FloatingMiniPlayer` instance morphs smoothly from full-width stacked (`56dp`) to an inline row (`52dp`) framed by the leading active-tab circle and trailing Search circle, with elastic capsule squash/stretch and early tab-label fade so text never clips mid-collapse.
- **Refractive Horizontal Sliders** — `MornyeSlider` powers playback seeking, volume, glass clarity, animation speed, and Settings controls: a `6dp` track with a `37×24dp` pill thumb that lifts and swells (`+55%`) into a clear refractive glass lens with exterior-only shadow while held.
- **Unified Page & Tab Transitions** — Primary tabs (`Home`, `Library`, `Playlists`), `NavHost` routes, `SettingsScreen` stacks, Library group views, and Now Playing panels share spring-coupled transitions scaled globally by **Animation Speed** (`50%`–`200%`) and guarded by **Reduce Motion**.

### Customisation & App Icons
- **Mornye (Beta) Style Controls** — Toggle Mornye Style, pick from 7 calibrated Light/Dark accent swatches (`Coral Red`, `Sunset Orange`, `Emerald Green`, `Ocean Teal`, `Royal Blue`, `Iris Purple`, `Rose Pink`), dial **Glass Clarity** (`Tinted` ↔ `Clear`) with a live gradient preview card, toggle **Full Liquid Glass** and **Glass Outlines**, and adjust **Animation Speed**.
- **10 Switchable Geet App Icons** — Adaptive launcher icons built with Geet's own emblem artwork (`Geet Classic`, `Coral Red`, `Sunset`, `Emerald`, `Ocean Teal`, `Royal Blue`, `Iris`, `Rose`, `Obsidian Ink`, `Frost White`) plus a **Match the app color** toggle. Uses Android `<activity-alias>` entries with API 33+ atomic switching and task-safe reconciliation on exit so the app never closes abruptly.

### Playback, Library & Context Menus
- **Offline-First Media3 Engine** — Local audio import, Room persistence, gapless playback, skip silence, crossfade, playback speed, sleep timer, and 5-band hardware equalizer.
- **Pear Music Liquid Glass Context Menus** — Every three-dot (`•••`) button across Now Playing, Home, Library, Liked, Recent, Playlists, and Playlist Detail opens a frosted Liquid Glass floating menu with live submenus (Sleep Timer, Sound Check / EQ, Playback Speed, playlist actions, and direct album/artist jumps).
- **Clean Home & Dynamic Library** — Top-right Home header `[Liked] [Recent] [Settings]`, edge-blurred custom Home cover banner (`EdgeBlurredCoverBanner`), live playlist collage artwork, and segmented `Tracks / Albums / Artists / Genres` library browsing with dynamic song count and total duration.
- **Synced Lyrics & Queue** — Time-synced lyrics scrolling with tap-to-seek, drag-to-reorder queue, custom playlists, likes, listening history, and JSON backup/restore.

---

## Installation

Download the latest APK directly from [GitHub Releases](https://github.com/AstroDev3D/Geet/releases/latest) — asset filename format is **`Geet-v<version>.apk`** (for example, `Geet-v2.0.0.apk`, with no build number suffix).

> **Note:** If installing over a build signed with a different keystore (such as an earlier local or AI Studio export), back up your playlists/settings from **Settings → Backup & Restore** and uninstall the previous copy first.

---

## Repository Structure

Geet follows a strict clean-root layout (see [`docs/REPOSITORY_STRUCTURE.md`](docs/REPOSITORY_STRUCTURE.md)):

```text
Geet/
├── .github/workflows/          # CI APK build, UI verification gate & GitHub Release publishing
├── app/
│   ├── build.gradle.kts        # App module config, dependencies & semantic versioning
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml          # MainActivity + 10 switchable launcher aliases
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt          # Root navigation, pager, Mornye chrome & icon lifecycle
│       │   │   ├── data/                    # Room DB, TrackRepository, DataStore settings
│       │   │   ├── service/                 # Media3 PlaybackService
│       │   │   ├── ui/
│       │   │   │   ├── HomeScreen.kt        # Clean Home with header shortcuts & cover banner
│       │   │   │   ├── DownloadedScreen.kt  # Library (Tracks / Albums / Artists / Genres)
│       │   │   │   ├── PlaylistsScreen.kt   # Playlists grid & management
│       │   │   │   ├── SettingsScreen.kt    # Mornye-styled Settings hub & navigation
│       │   │   │   ├── components/          # FloatingNavBar, MornyeSlider, MornyeGlassChrome, PearComponents
│       │   │   │   ├── glass/               # AGSL Liquid Glass shader pipeline
│       │   │   │   ├── player/              # FloatingMiniPlayer, PlayerV2, PlayerContextMenu
│       │   │   │   ├── settings/            # Appearance, AppIconSetting, Glass, Audio, About, etc.
│       │   │   │   ├── theme/               # OfflineMusicTheme, Mornye/Pear color & type tokens
│       │   │   │   └── utils/               # Motion & MornyeMotion spring systems
│       │   │   └── util/                    # AppIcons & task-safe AppIconSwitcher
│       │   └── res/
│       │       ├── drawable/                # Geet emblem vectors, icon color gradients, UI icons
│       │       ├── mipmap-anydpi-v26/       # Adaptive & monochrome launcher icon definitions
│       │       └── values/                  # Strings, themes, API <26 icon fallbacks
│       └── test/                            # Unit tests
├── docs/                       # Documentation & repository guidelines
├── scripts/                    # Utility scripts (legacy patches isolated under scripts/legacy/)
├── GEMINI.md                   # Permanent branding, versioning & repo organization rules
└── README.md
```

---

## Building Locally

### Prerequisites
- **JDK 21**
- **Android SDK** (`compileSdk 36`, `minSdk 24`)

### Commands
```bash
# Build debug APK
./gradlew :app:assembleDebug --no-daemon --no-configuration-cache

# Compile unit tests
./gradlew :app:compileDebugUnitTestKotlin --no-daemon --no-configuration-cache
```

The compiled APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. On every push to `main`, GitHub Actions automatically verifies the APK contents, renames it to `Geet-v<versionName>.apk`, uploads it as an artifact, and publishes it as the latest GitHub Release.

---

## Versioning Policy

Geet follows semantic versioning (`MAJOR.MINOR.PATCH`) configured in [`app/build.gradle.kts`](app/build.gradle.kts):
- Every released update increments both `versionCode` and `versionName`.
- All in-app version labels read dynamically from Android `PackageManager` / `BuildConfig` — never hardcoded in UI.
- Published release APK filenames contain **only** the version number (`Geet-v2.0.0.apk`).

---

## Open-Source Acknowledgements

- **[Mornye](https://github.com/mornyeapp/Mornye)** — UI & motion design inspiration for Mornye (Beta) grouped Settings, dual-stroke glass rims, velocity-carrying selection pills, morphing bottom bar, refractive pill-thumb sliders, animation pace scaling, and task-safe app icon alias switching.
- **Pear Music** — Floating Liquid Glass context menu and Now Playing morph inspiration.
- **BeatWave / Koda UI (GPL-3.0)** — Liquid Glass backdrop pipeline & Settings structure foundations.
- **[Solar Icons](https://icons.d2studio.dev/icons) (CC BY 4.0)** — Linear and Bold vector icon artwork by 480 Design.
- **AndroidX, Jetpack Compose, Material 3, Media3, Coil, Room & DataStore** — Core Android libraries.

---

## License

Built by **Sayan Mondal** (`AstroDev3D`). Third-party open-source attributions are listed inside **Settings → About Geet → Open-Source Licenses**.
