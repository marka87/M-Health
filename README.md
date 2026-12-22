# M-Health

Native Android wellness, fitness and bicycle analytics, designed to be manufacturer-independent and privacy-focused.

**Status:** v0.2.1 Huawei Health file import. See [development status](docs/DEVELOPMENT_STATUS.md) for verification and limits.

## Goals
- Local-first processing without mandatory login, subscription, cloud or AI.
- Health Connect and later file-based and supported device imports.
- Preserve source attribution and original records; eventually relate recordings from different devices to the same workout.
- Transparent statistical analysis; no medical diagnostics.

## v0.2

In the German UI, open **Menü → Datenquellen**, grant individual read permissions and press **Jetzt aktualisieren**. Keep M-Health in the foreground. **Übersicht** shows the newest imported interval or sample per type. **Gesundheit**, **Schlaf** and **Aktivitäten** show up to ten entries per type. Steps are individual intervals, not daily totals. Enable **Demomodus** under **Einstellungen** for isolated fictional examples.

Health Connect must already contain records from a writing app. No account or network is required by M-Health. Previously imported data stays visible after revocation. Clearing Android app storage removes all local data and preferences.

## Development
Use JDK 17, Android SDK Platform 36 and Build Tools 35.0.0. Set ANDROID_HOME or sdk.dir in local.properties. Run `./gradlew assembleDebug testDebugUnitTest`. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Follow [AGENTS.md](AGENTS.md), then [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and [docs/ROADMAP.md](docs/ROADMAP.md).

Do not represent planned integrations as functional. Sensitive fitness/health data remain on-device by default.

## Huawei Health

Sync your watch with Huawei Health and request a copy of Health data from your HUAWEI ID privacy center. Extract any password-protected archive locally. In **Datenquellen → Huawei Health → Huawei-Dateien auswählen**, select JSON files from Health detail data, Motion path detail data or Sample sequence data. No Health Connect permission is needed for this manual import. See [format limits](docs/DATA_SOURCES.md).
