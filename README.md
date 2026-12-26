# Geet

**Geet** is an offline-first Android music player crafted with an **iOS 26 / Apple Music-inspired design language** on top of Jetpack Compose, Material 3, Media3 (ExoPlayer), and real-time Liquid Glass surfaces.

> **Current Release:** `v1.8.0` (`versionCode = 17`)

---

## Highlights

- **Pear Music / iOS 26–27 Visual Design System**
  - Exact Pear Music semantic palette (`#000000` pure black dark / `#FFFFFF` pure white light, `#1C1C1E` / `#F2F2F7` elevated, `AppleRed #FA2D48` accent, 7-color `PearAccentPalette`, and artwork-derived animated accent extractor `rememberArtworkAccent`).
  - Bundled **Inter Variable** typeface (`app/src/main/res/font/inter.ttf`) with optical-size axes (`InterDisplay` / `InterText`) powering the complete iOS Dynamic Type scale (`AppType`).
  - Pear Music AGSL **Liquid Glass** pipeline (`PearGlass.kt`) with SDF edge refraction, chromatic dispersion, `scrollEdge` vertical blur-fades (`BlendMode.DstIn`), `blurredBackdrop`, and `glassChip` — with safe API 24+ fallbacks.
  - `PearScreenScaffold` collapsing large titles, `SoftBlurTransformation` cached `TintedBackdrop` glows, `ProgressiveArtTransformation` full-bleed Now Playing blur, `GeetLaunchOverlay` glowing traced-outline launch screen, 4-page interactive `OnboardingScreen` with gesture demos, and redesigned `HomeScreen`, `Library` (`DownloadedScreen`), `PlaylistsScreen`, `PlaylistDetailScreen`, `LikedScreen`, and `RecentScreen`.
  - Floating **Liquid Glass** bottom navigation capsule (`66dp`) with magnifying scrub lens pill, detached circular Search island (`66dp`), scroll-minimizing inline dock (`56dp`), and seamless mini-to-full player container morphing (`60dp` capsule).

- **Solar Iconography (Linear / Bold Pairs)**
  - Upgraded **50 genuine Solar vector drawables** (by 480 Design, CC BY 4.0) sourced via [`icons.d2studio.dev`](https://icons.d2studio.dev/icons) / [`godwin159/icons-d2`](https://github.com/godwin159/icons-d2).
  - Mirrors iOS SF Symbols behavior: inactive tabs and controls use crisp **Linear** outlines (`1.5dp` rounded strokes), while active/selected states switch to **Bold** filled silhouettes.
  - Central icon registries in [`SolarIcons` / `Hicon`](app/src/main/java/com/example/ui/components/Hicon.kt).

- **60fps iOS Motion & Micro-Interactions**
  - Inspired by real shipping iOS apps curated on [`60fps.design/apps`](https://60fps.design/apps) (including Apple Music and Spotify motion patterns).
  - Unified GPU-composited spring physics in [`Motion.kt`](app/src/main/java/com/example/ui/utils/Motion.kt) & [`MotionModifiers.kt`](app/src/main/java/com/example/ui/utils/MotionModifiers.kt):
    - Tactile press-scale feedback (`pressScale`) on cards, buttons, and rows
    - Bounded staggered fade + settle entrances (`staggeredAppear`)
    - Bouncy icon/heart pop feedback (`springPop`) on tab selection & likes
    - Live animated **`SoundWaveEqualizer`** audio bars on currently playing tracks (pauses cleanly with zero idle animation overhead)
    - Critically damped mini-to-full player morphing and interactive swipe-to-skip / swipe-to-expand gestures

- **OpenUI Generative Bento Snapshot**
  - Inspired by [`thesysdev/openui`](https://github.com/thesysdev/openui) (`OpenUI Lang` & `com.openui:openui-compose`).
  - Ships a lightweight, zero-conflict Kotlin 2.2-compatible [`OpenUILangParser` & `OpenUIView`](app/src/main/java/com/example/ui/openui/OpenUIEngine.kt) renderer that turns compact OpenUI Lang declarations into live iOS Bento stat tiles on the Home screen (`Library`, `Liked`, `Playlists`, `Audio / Hi-Res` — 100% backed by real local database metrics).
  - Designed with a clean node/action contract ready to adopt `com.openui:openui-compose` directly once the project toolchain upgrades to Kotlin `2.4+`.

- **Offline-First Studio Playback**
  - AndroidX **Media3 / ExoPlayer** `MediaSessionService` background playback with gapless queue, repeat/shuffle modes, lossless FLAC/ALAC/WAV badge detection, synced lyrics viewer, equalizer, sleep timer, custom home cover photo, Room local persistence, and full backup/restore settings.
  - Official **Geet** branding & adaptive launcher icon preserved intact, with version metadata dynamically read from `PackageInfo` / `BuildConfig` on the About screen.

---

## Design & Engineering References

| Reference | How It Is Used in Geet |
| --- | --- |
| [icons.d2studio.dev/icons](https://icons.d2studio.dev/icons) | Source of **50 Solar vector drawables** (Linear + Bold pairs) bundled under `app/src/main/res/drawable/solar_*.xml` and exposed via `SolarIcons` / `Hicon`. |
| [thesysdev/openui](https://github.com/thesysdev/openui?tab=readme-ov-file) | Architectural blueprint for Geet's compact OpenUI Lang schema parser and native Compose `OpenUIView` renderer powering the Home screen's live Bento snapshot cards. |
| [60fps.design/apps](https://60fps.design/apps) | Motion reference informing spring curves, `staggeredAppear` reveals, `springPop` micro-bounces, `IosSegmentedControl` sliding thumb physics, and live `SoundWaveEqualizer` bars. |

---

## Tech Stack

- **Language:** Kotlin `2.2.10`
- **UI:** Jetpack Compose, Material 3, Custom AGSL Liquid Glass Backdrop Pipeline
- **Audio:** AndroidX Media3 (`ExoPlayer` + `MediaSession`)
- **Persistence:** Room `2.7.0`, DataStore Preferences `1.1.7`
- **Images:** Coil `2.7.0`, AndroidX Palette
- **Metadata:** JAudioTagger `3.0.1`
- **Build:** AGP `9.1.1`, Gradle `9.3.1`, KSP `2.3.5`, `compileSdk = 36.1`, `minSdk = 24`, `targetSdk = 36`
- **Testing:** JUnit 4, Robolectric, Roborazzi screenshot tests

---

## Key Project Structure

See [`docs/REPOSITORY_STRUCTURE.md`](docs/REPOSITORY_STRUCTURE.md) for full organization rules governing all future work.

```text
Geet/
├── .github/workflows/                       # CI workflows (pylint excludes scripts/legacy/)
├── app/                                     # Primary Android application module
│   └── src/main/
│       ├── java/com/example/
│       │   ├── MainActivity.kt              # Root edge-to-edge shell, Liquid Glass bar, NavHost
│       │   ├── data/                        # Room DB, DAOs, repositories, settings DataStore
│       │   ├── service/PlaybackService.kt   # Media3 background playback service
│       │   └── ui/
│       │       ├── HomeScreen.kt            # iOS large-title home, hero card, OpenUI Bento, carousels
│       │       ├── DownloadedScreen.kt      # Library with BitChordSegmentedControl & Solar actions
│       │       ├── PlaylistsScreen.kt       # Playlists & playlist detail flows
│       │       ├── LikedScreen.kt / RecentScreen.kt # Capsule action rows & Solar empty states
│       │       ├── OnboardingScreen.kt      # iOS sheet-style welcome screen
│       │       ├── SettingsScreen.kt & settings/ # Material 3 / iOS inset grouped settings + dynamic About
│       │       ├── player/                  # FloatingMiniPlayer, PlayerV2, container morph layers
│       │       ├── openui/                  # OpenUIEngine.kt & OpenUIComponents.kt
│       │       ├── theme/                   # Color.kt, Theme.kt, Type.kt, ColorPalettes.kt
│       │       ├── utils/                   # Motion.kt & MotionModifiers.kt (60fps springs)
│       │       └── components/              # FloatingNavBar, Hicon/SolarIcons, IosComponents, TrackItem
│       └── res/drawable/solar_*.xml         # 50 Solar vector icons (Linear & Bold)
├── archive/                                 # Non-production historical assets & scratch files
├── docs/                                    # Repository documentation & structure guidelines
├── gradle/                                  # Gradle wrapper & libs.versions.toml
└── scripts/legacy/                          # Archived one-off patch/fix/update scripts
```

---

## Building & Testing

```bash
# Build debug APK
./gradlew :app:assembleDebug

# Run unit tests
./gradlew :app:testDebugUnitTest
```

### Versioning Policy

Every release increments both `versionCode` and `versionName` inside `app/build.gradle.kts` following semantic versioning (`1.6.0` → `1.7.0`, `versionCode 15` → `16`). The About screen reads version metadata dynamically from Android `PackageInfo` / `BuildConfig` and never hardcodes version strings in UI code.

---

## Licenses & Attribution

- **Pear Music UI / Liquid Glass Design System** — design tokens, Inter Variable typography scale, AGSL lens shader, progressive art blur, and iOS 26/27 layout patterns adapted for offline playback
- **Solar Icons** by [480 Design](https://www.figma.com/community/file/1166831539721848736) via [icons-d2](https://github.com/godwin159/icons-d2) — [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)
- **OpenUI** by [thesysdev/openui](https://github.com/thesysdev/openui) — MIT License (architecture inspiration)
- **Inter Variable Font** — SIL Open Font License 1.1
- **BeatWave / Koda UI & Liquid Glass Patterns** — GPL-3.0
- **AndroidX, Jetpack Compose, Material 3, Media3, Coil, Room** — Apache License 2.0
