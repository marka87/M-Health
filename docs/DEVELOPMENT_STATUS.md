# Development status

Updated 2026-12-22 · v0.1 application foundation

## Implemented
- Single Android app module, Kotlin, Compose Material 3, Hilt, Flow, Room v1 and DataStore. Minimum API 29, target 35, compile 36. Provisional ID `com.marka87.mhealth`, English UI.
- Nine destinations via a modal menu on compact screens and persistent navigation on wide screens. System, light and dark appearance settings.
- Local source and recording models preserve original values and provenance. Optional labeled examples replace the local data stream and never enter Room.
- Health Connect availability, step read permission request, privacy rationale, settings and recheck on resume. Other sources are explicitly unavailable. No sync, data reads from providers, analytics or direct device integrations.

## Verification
- JDK 17 and Gradle 8.11.1. `./gradlew clean assembleDebug testDebugUnitTest assembleDebugAndroidTest` succeeded. Debug APK signature verified with apksigner.
- Five JVM tests passed, zero skipped. Coverage includes measurement mapping, multiple recordings, unknown energy, source status changes and demo isolation.
- Two instrumentation tests compiled. `./gradlew connectedDebugAndroidTest` stopped with no connected devices. Neither test ran. Robolectric was considered but its native runtime download was blocked by the Maven mirror. The committed tests use AndroidJUnitRunner.

## Next task
Run instrumentation on compact and wide Android devices. Verify cold restart, Room reopen, theme and demo persistence, all nine routes and Android back navigation. Check Health Connect absent, unsupported, outdated, denied, granted and revoked states on API 29–33 and 34+. These runtime behaviors remain unverified. Then begin v0.2 with a small read-only Health Connect import preserving provenance and preventing duplicates.
