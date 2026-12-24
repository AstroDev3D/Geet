# Geet Logo and Versioning Rules

========================================================
PART 126 — GEET APP ICON / LOGO UPDATE
========================================================

THIS IS A MANDATORY BRANDING UPDATE.

The newly provided image:

"Geet logo.jpeg"

is the NEW OFFICIAL GEET APPLICATION LOGO.

Replace the existing application icon/logo with this supplied
Geet logo.

DO NOT redesign the logo.

DO NOT alter the logo artwork.

DO NOT generate a different logo.

DO NOT substitute a generic music icon.

Use the supplied logo as the source artwork.

========================================================
PART 127 — APP ICON SOURCE
========================================================

Use the supplied Geet logo as the source for the Android launcher
icon.

The logo must be correctly prepared for Android adaptive icons.

Inspect the supplied image and create the required launcher assets
from it.

Maintain:

- the blue background
- gold border
- gold Geet musical emblem
- "GEET" typography
- overall proportions
- visual identity

Do not crop important parts of the logo.

Do not stretch the logo.

Do not distort the aspect ratio.

========================================================
PART 128 — ANDROID ICON IMPLEMENTATION
========================================================

Inspect the existing Android icon implementation.

If the project uses:

mipmap-anydpi-v26

adaptive icons,

update the adaptive icon correctly.

Use:

foreground
+
background

where appropriate.

Do not simply place a low-resolution JPEG into mipmap without
checking Android launcher rendering.

Generate appropriate density resources:

mdpi
hdpi
xhdpi
xxhdpi
xxxhdpi

where required by the existing project structure.

Use the highest-quality available source.

========================================================
PART 129 — ADAPTIVE ICON SAFETY
========================================================

Android launchers apply masking to adaptive icons.

Therefore:

DO NOT place important logo elements too close to the outer edge.

Keep the critical:

GEET text
musical emblem
gold border

inside the Android safe zone.

However:

DO NOT substantially redesign the supplied logo.

The objective is to preserve the supplied logo while making it
render correctly as an Android application icon.

========================================================
PART 130 — APPLICATION ICON REFERENCES
========================================================

Search the entire project for:

```text
android:icon
android:roundIcon
ic_launcher
ic_launcher_round
mipmap
drawable
logo
app_icon
applicationIcon
```

Update all relevant application icon references.

The launcher icon shown after installation MUST be the new Geet logo.

========================================================
PART 131 — IN-APP LOGO
======================

If the application currently displays the application logo in:

* About
* Settings
* splash screen
* app information
* onboarding
* empty states
* navigation/header
* other branding locations

replace the old application logo with the new official Geet logo
where the existing UI is intended to show the application logo.

Do NOT replace unrelated album artwork.

Do NOT replace playlist artwork.

Do NOT replace song artwork.

The new logo is the APPLICATION BRANDING, not music metadata.

========================================================
PART 132 — SPLASH SCREEN
========================

If Geet has a splash screen containing the old logo:

replace it with the new Geet logo.

Maintain the existing splash-screen design unless changing the logo
requires a minor adjustment for correct scaling.

Do not redesign the splash screen unnecessarily.

========================================================
PART 133 — FIGMA SVG SOURCE
===========================

I have also provided the following Figma embedded design source:

https://embed.figma.com/design/w928g3ohqP0vYvBmi7h31V/Untitled?node-id=0-1&embed-host=share

The Figma source is an additional vector/reference source for the
Geet logo.

Use the Figma vector/SVG source where it provides a higher-quality
vector representation of the logo.

Do NOT use the iframe itself inside the Android application.

The iframe is a design/reference source, NOT an application UI
component.

If the actual SVG/vector data is available through the provided
Figma design, use the vector artwork to create the Android logo
assets.

========================================================
PART 134 — SVG PREFERENCE
=========================

Prefer vector artwork for Android resources where technically
appropriate.

If the Figma source provides a clean SVG:

use the SVG/vector artwork as the source.

If Android's launcher requires rasterized adaptive-icon assets:

generate the required raster assets from the vector/source artwork
at appropriate resolutions.

Do not use a blurry screenshot of the logo when a clean vector
source is available.

Important note regarding formats: the JPEG supplied should not necessarily be the final launcher asset. For a polished Android icon, the Figma/vector source should be used wherever possible, then exported into the appropriate adaptive-icon resources. That avoids the launcher icon becoming blurry or badly cropped.

========================================================
PART 135 — DO NOT CHANGE BRANDING NAME
======================================

The application name MUST remain:

GEET

or:

Geet

according to the existing Android naming convention.

Search the entire project for the previous application name and
replace outdated application-brand references where necessary.

Check:

* app_name
* AndroidManifest.xml
* launcher label
* splash screen
* About
* Settings
* app information
* notifications
* service labels
* user-visible branding

Do NOT rename unrelated song/artist/album metadata.

========================================================
PART 136 — VERSION MANAGEMENT
=============================

VERSIONING IS NOW A PERMANENT APPLICATION RULE.

CURRENT VERSION:

1.0.0

This update MUST increment the version to:

1.0.1

Do NOT leave the application at:

1.0.0

after implementing this update.

**EXPLICIT VERSIONING RULE**: The agent MUST NOT leave the version at 1.0.0 after the update. Always verify and increment the version correctly as requested.

========================================================
PART 137 — VERSION NAME
=======================

Update the Android versionName:

```gradle
versionName = "1.0.1"
```

Adapt to the project's current Gradle configuration.

If the project uses:

```kotlin
defaultConfig {
    versionCode = ...
    versionName = "..."
}
```

update the appropriate fields there.

========================================================
PART 138 — VERSION CODE
=======================

The versionCode MUST also increase.

If the current version is:

versionName = 1.0.0

and the current versionCode is:

1

then update to:

versionCode = 2
versionName = "1.0.1"

DO NOT decrease versionCode.

DO NOT reuse an already-used versionCode.

First inspect the current project configuration.

========================================================
PART 139 — PERMANENT VERSIONING POLICY
======================================

FROM THIS UPDATE ONWARD:

EVERY RELEASED APPLICATION UPDATE MUST INCREMENT THE VERSION.

Use semantic versioning where appropriate:

1.0.0
→ 1.0.1
→ 1.0.2
→ 1.0.3
→ ...

For a minor feature release:

1.0.x
→ 1.1.0

For a major release:

1.x.x
→ 2.0.0

Do not randomly change version numbers.

========================================================
PART 140 — VERSION DISPLAY
==========================

If the application has:

Settings → About
or
Settings → App Information

the displayed version MUST be obtained from the actual Android
application/package metadata.

Do NOT hardcode:

"Version 1.0.0"

inside the UI.

Use the application's actual BuildConfig/package information.

Example:

```kotlin
val versionName =
    context.packageManager
        .getPackageInfo(
            context.packageName,
            0
        )
        .versionName
```

Adapt to the project's Android/Gradle configuration.

Therefore, after this update:

About should display:

Version 1.0.1

automatically.

========================================================
PART 141 — DO NOT HARDcode VERSION IN MULTIPLE PLACES
=====================================================

DO NOT write:

```kotlin
Text("Version 1.0.1")
```

in the About screen.

DO NOT maintain multiple independent version strings.

The source of truth must be the Gradle/Android application version.

========================================================
PART 142 — VERSION VERIFICATION
===============================

After implementation inspect:

```text
build.gradle
build.gradle.kts
gradle.properties
BuildConfig
AndroidManifest.xml
AboutScreen
SettingsScreen
```

Confirm:

versionCode increased.

versionName is:

1.0.1

Confirm About/App Info reads the same version.

========================================================
PART 143 — LOGO BUILD VERIFICATION
==================================

After replacing the icon:

BUILD THE APPLICATION.

Install the generated APK.

Verify the Android launcher displays:

THE NEW GEET LOGO.

Verify:

* launcher icon
* recent-apps icon where applicable
* app info icon
* Settings app listing icon
* splash icon if applicable

all use the correct branding.

========================================================
PART 144 — LOGO QUALITY VERIFICATION
====================================

Verify the logo at:

small launcher size
medium launcher size
large launcher size

Check:

* no stretching
* no clipping
* no pixelation
* no incorrect colors
* no missing gold border
* no missing GEET text
* no distorted musical emblem

If adaptive-icon masking causes clipping:

correct the safe-zone positioning without redesigning the logo.

========================================================
PART 145 — FINAL BRANDING ACCEPTANCE TEST
=========================================

The task passes ONLY if:

[ ] Existing logo is completely replaced.

[ ] New supplied Geet logo is used.

[ ] Android launcher icon uses the new logo.

[ ] Round launcher icon uses the new logo where applicable.

[ ] Adaptive icon is correctly configured.

[ ] Splash branding uses the new logo where applicable.

[ ] About/Settings branding uses the new logo where applicable.

[ ] No old application logo remains in user-visible branding.

[ ] Song artwork remains unchanged.

[ ] Playlist artwork remains unchanged.

[ ] User-selected custom playlist artwork remains unchanged.

[ ] Figma vector/SVG source is used where available and technically
appropriate.

[ ] Current version 1.0.0 has been incremented.

[ ] New versionName = 1.0.1.

[ ] versionCode has increased.

[ ] About/App Info displays the actual application version.

[ ] Version is NOT hardcoded in the UI.

[ ] Future updates follow the permanent version-increment rule.

[ ] Application builds successfully.

[ ] Existing user data is preserved.

[ ] Existing application features are preserved.

========================================================
FINAL ORDER
===========

UPDATE THE GEET BRANDING USING THE SUPPLIED LOGO.

USE THE PROVIDED FIGMA VECTOR SOURCE WHERE AVAILABLE.

DO NOT REDESIGN THE LOGO.

UPDATE THE ANDROID APPLICATION ICON CORRECTLY.

UPDATE USER-VISIBLE APPLICATION BRANDING.

CHANGE VERSION:

1.0.0
→
1.0.1

INCREASE versionCode accordingly.

MAKE VERSION INFORMATION DYNAMIC.

FROM NOW ON, EVERY RELEASED UPDATE MUST INCREMENT THE APPLICATION
VERSION.

DO NOT RESET OR MODIFY EXISTING USER DATA.

BUILD AND VERIFY THE ACTUAL APPLICATION BEFORE REPORTING
COMPLETION.

========================================================
PART 146 — PERMANENT REPOSITORY ORGANIZATION RULE
========================================================

FROM THIS UPDATE ONWARD, keep the repository root clean and
structured for all future work:

- Keep the root directory strictly limited to standard Gradle/project
  configuration files (`build.gradle.kts`, `settings.gradle.kts`,
  `gradle.properties`, `gradlew`, `gradlew.bat`, `.gitignore`,
  `.env.example`, `metadata.json`) and top-level docs (`README.md`,
  `GEMINI.md`).
- Place all active Android source code, tests, and resources strictly
  under `app/src/`. Never nest duplicate projects (e.g., `app/applet/`)
  inside `app/`.
- Place any new utility/automation scripts under `scripts/` (never in
  the root). Historical one-off scripts belong in `scripts/legacy/`.
- Place additional documentation under `docs/` (see
  `docs/REPOSITORY_STRUCTURE.md`).
- Place historical non-production references under `archive/`.
- Never commit compiled artifacts (`*.class`, `*.apk`, `*.aab`),
  temporary logs, or scratch dumps.
