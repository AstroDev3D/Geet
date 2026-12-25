# Geet — Design & Motion Audit (v1.6.0 Status)

Every item from `DESIGN_AUDIT.md` and `geet-redesign.zip` has been applied and double-checked against the live repository:

| # | Flaw | Fix Applied | File(s) | Status |
|---|---|---|---|---|
| 1 | List entrance animation replayed on scroll-back | Plays once via `rememberSaveable` | `MotionModifiers.kt` | Done |
| 2 | Liked hearts popped simply by scrolling into view | Tracks `previous`; pops only on `false → true` | `MotionModifiers.kt` | Done |
| 3 | Press scaling ignored Reduce Motion / could stick | Gated by `LocalReduceMotion` & resets on disable | `MotionModifiers.kt` | Done |
| 4 | Fixed-duration push loses velocity when interrupted | Critically damped spring (`dampingRatio = 1f, stiffness = 380f`); `SettingsScreen` also respects `LocalReduceMotion` | `Motion.kt`, `SettingsScreen.kt` | Done |
| 5 | Equalizer recomposed & relaid out every frame | Pure draw-phase `Canvas` (zero recomposition/relayout) | `IosComponents.kt` | Done |
| 6 | Switch off-track (18% white) invisible in Light theme | Neutral grey track (`Color(0x52787880)`) | `GlassSwitch.kt` | Done |
| 7 | Switch exposed no TalkBack state / no haptic | `Modifier.toggleable(role = Role.Switch)` + `TextHandleMove` haptic | `GlassSwitch.kt` | Done |
| 8 | Old switch shape; thumb relaid out while sliding | 64×28 iOS 27 pill thumb that stretches on press (`39→44dp`), draw-phase `offset`, wired into `SwitchPreference` & `SettingsToggleRow` | `GlassSwitch.kt`, `SettingsComponents.kt`, `SettingsScreen.kt` | Done |
| 9 | Track rows shrank on press, unlike iOS lists | Press highlight instead of `pressScale` | `TrackItem.kt` | Done |
| 10 | `8.5sp` LOSSLESS badge unreadable | Bumped to `11sp` (plus `48dp` touch targets on action icons) | `TrackItem.kt` | Done |
| 11 | Generic bar-wave app icon | Layered-glass **G + note** symbol (`#FF7A8A → #F0264F → #5A0F45`), explicit `android:type="linear"` gradient, `<monochrome>` layer, vector `ic_app_logo.xml`, and all 10 legacy PNGs (`mdpi`–`xxxhdpi`, standard + round) | `res/drawable/ic_*`, `res/mipmap-*` | Done |
| 12 | Inconsistent icon geometry | Applied all 20 redrawn 24pt icons (`strokeWidth="1.8"`, rounded caps/joins) and harmonized all remaining 28 linear Solar icons to `1.8` stroke | `res/drawable/solar_*.xml` | Done |

## Additional Double-Check Improvements
- Added `LocalReduceMotion` snap support to `IosSegmentedControl` and `GlassSwitch` track/thumb animations.
- Verified zero remaining unused imports in `GlassSwitch.kt` and `TrackItem.kt`.
- Note on `openui`: `thesysdev/openui` targets React/Kotlin 2.4+, so Geet keeps its lightweight Kotlin 2.2-compatible `OpenUIEngine` / `OpenUIView` renderer inside `LocalLibrarySettingsScreen`.
- Note on `contentDescription = null`: Decorative icon badges adjacent to visible text labels intentionally stay `null` for TalkBack cleanliness; interactive icons already carry explicit labels.
