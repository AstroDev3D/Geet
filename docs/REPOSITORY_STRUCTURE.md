# Repository Structure & Organization Policy

This document defines the canonical layout for the **Geet** repository. All future contributions (human or AI agent) **must** follow these conventions to keep the repository root clean and maintainable.

## Directory Layout

```text
Geet/
├── .github/workflows/           # CI/CD workflows (e.g., pylint.yml)
├── app/                         # Primary Android application module
│   ├── build.gradle.kts         # Module Gradle config & versionCode/versionName
│   ├── proguard-rules.pro       # R8 / ProGuard rules
│   └── src/
│       ├── androidTest/         # Instrumented Android tests
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/
│       │   │   ├── data/        # Room DB, DAOs, repositories, DataStore settings
│       │   │   ├── service/     # Media3 PlaybackService
│       │   │   ├── ui/          # Compose screens, components, theme, player, openui, utils
│       │   │   ├── util/        # App helpers (metadata, storage, diagnostics)
│       │   │   └── worker/      # WorkManager workers
│       │   └── res/             # Android resources (drawables, mipmaps, values, xml)
│       └── test/                # JVM unit tests & Roborazzi screenshot tests
├── archive/                     # Historical non-production artifacts (do not import in app)
│   ├── aistudio-assets/         # Original AI Studio reference exports
│   ├── legacy-duplicates/       # Superseded duplicate source files kept for reference
│   └── scratch/                 # Historical scratch .kt/.glsl/.html/.txt files
├── docs/                        # Project documentation & architecture guides
│   └── REPOSITORY_STRUCTURE.md  # This document
├── gradle/                      # Gradle wrapper & libs.versions.toml
├── scripts/                     # Maintenance & build helper scripts
│   └── legacy/                  # Archived one-off patch/fix/update scripts
├── .env.example                 # Environment variable template
├── .gitignore                   # Ignored build, cache, bytecode, and temp files
├── build.gradle.kts             # Root Gradle build file
├── GEMINI.md                    # Permanent branding, versioning & repo-structure rules
├── gradlew / gradlew.bat        # Gradle wrapper executables
├── gradle.properties            # Gradle daemon & build properties
├── metadata.json                # AI Studio project metadata
├── README.md                    # Project overview, design refs, build & test guide
└── settings.gradle.kts          # Gradle settings
```

## Rules for Future Work

1. **Keep the root directory spotless.** Only top-level Gradle/project config files and documentation (`README.md`, `GEMINI.md`, `metadata.json`, `.env.example`, `.gitignore`) belong in the root.
2. **Android code & resources** go strictly under `app/src/main/`, `app/src/test/`, or `app/src/androidTest/`. Never place duplicate modules like `app/applet/` inside `app/`.
3. **Reusable scripts** (`.py`, `.sh`, etc.) go under `scripts/` — never in the repository root. One-off historical scripts live in `scripts/legacy/` (excluded from Pylint CI).
4. **Documentation** beyond `README.md` and `GEMINI.md` goes under `docs/`.
5. **No compiled artifacts or scratch dumps** (`.class`, `.apk`, `.log`, temp `.kt`/`.txt`/`.html`) may be committed to git.
6. **Delete or archive superseded files** rather than leaving old copies beside active source files.
