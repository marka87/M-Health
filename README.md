# M-Health

Native Android wellness, fitness and bicycle analytics, designed to be manufacturer-independent and privacy-focused.

**Status:** v0.1 application foundation. See [development status](docs/DEVELOPMENT_STATUS.md) for verification and limits.

## Goals
- Local-first processing without mandatory login, subscription, cloud or AI.
- Health Connect and later file-based and supported device imports.
- Preserve source attribution and original records; eventually relate recordings from different devices to the same workout.
- Transparent statistical analysis; no medical diagnostics.

## v0.1
Android 10+ (API 29), Kotlin, Compose/Material 3, MVVM, Room, Hilt, Flow, DataStore, Health Connect permission/status foundation. Navigation to Overview, Health, Sleep, Activities, Cycling, Trends, Insights, Data Sources, Settings; optional visibly labeled demonstration mode. See [PROJECT.md](PROJECT.md).

## Development
Use JDK 17, Android SDK Platform 36 and Build Tools 35.0.0. Set ANDROID_HOME or sdk.dir in local.properties. Run `./gradlew assembleDebug testDebugUnitTest`. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Follow [AGENTS.md](AGENTS.md), then [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and [docs/ROADMAP.md](docs/ROADMAP.md).

Do not represent planned integrations as functional. Sensitive fitness/health data remain on-device by default.
