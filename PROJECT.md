# M-Health — Project specification

Status: v0.2.1 adds manual Huawei Health export import. Device verification pending.
Target: Native Android, local-first, manufacturer-independent wellness and sports analytics.

## Vision
Collect and analyze health, fitness and bicycle data from multiple existing applications and devices. Complement manufacturer apps, do not replace them. Provide transparent, reproducible statistics and eventually unified e-MTB activity insights.

## Confirmed technical requirements
- Kotlin; Android 10 (API 29) minimum.
- Jetpack Compose, Material 3, MVVM, Repository pattern.
- Room; Coroutines and Flow; Hilt; DataStore.
- Health Connect adapter; WorkManager reserved for future sync.
- No required accounts, cloud, subscription, AI or online connection.
- Light/dark and responsive UI, meaningful category accents; no generic blue/turquoise gradients.
- Wellness/sport scope only; no medical diagnoses.

## Version 0.2 scope

Manual Health Connect import for steps, heart rate, sleep and exercise with per-type access, incremental updates, source attribution and last successful sync. German UI, local history and isolated demo. No background sync or cross-source matching. See docs/DATA_MODEL.md for retention and identity.

## Version 0.1 scope
1. Compilable Android project, simple single-app-module structure and navigation.
2. All planned screens: Overview, Health, Sleep, Activities, Cycling, Trends, Insights, Data Sources, Settings. A compact bottom navigation may group secondary screens.
3. Light/dark themes and appropriate empty/loading/error/permission states.
4. Room foundation; initial data-source, measurement, activity, source-recording, and bicycle profile models.
5. Health Connect availability and permission flow with honest states; actual historical data sync belongs to a later version.
6. Data Source Status screen; opt-in demonstration mode clearly separated from actual data.
7. Initial unit tests and updated documentation.

Explicitly out of scope: speculative Bosch APIs, functional Huawei/Samsung direct integrations, advanced analytics, AI, complete BLE, automated session matching, production-ready synchronization.

## Architectural decisions
- Begin with one Gradle app module and packages for data, domain, di, ui and optional sync scaffolding; split modules only when justified.
- Independent domain models, not tied to Health Connect record types.
- Source records retain source ID, timestamp(s), unit, original external identifier when available, and import provenance.
- Activities may reference multiple original recordings without overwriting them. Matching is future work.
- Raw unknowns remain unknown; never infer or fabricate missing telemetry.
- Model rider mechanical work, motor mechanical work and battery electrical energy separately.
- Source-specific capability gaps and permissions must be explicit; no fake active integrations.
- Sync design shall accommodate idempotence, cursors, duplicates, provenance and source precedence without implementing a premature framework.

## Proposed identifiers (verify before implementation)
- Repository: marka87/M-Health
- Android application ID: com.marka87.mhealth (provisional)
- Primary languages: German/English (provisional)
- Distribution: private testing APK initially (provisional; repository is currently public).

## Acceptance criteria for v0.1
- Android build succeeds and debug APK can be assembled.
- Navigation reaches all nine screens.
- Room initializes without error and app can restart.
- Theme switching works.
- Health Connect availability/permissions present truthful states and do not crash when unavailable or denied.
- Demo mode is visibly marked; demo data cannot silently mix with real data.
- Core domain/source model tests pass.
- Docs state build/test results, known limits and next task.

## Development workflow
GitHub is the source of truth. Plan here, implement through Codex Cloud using the repository, inspect results and merge reviewed changes. Codex shall update docs/DEVELOPMENT_STATUS.md and report actual build/tests, limitations and next development step. Do not claim tests pass unless executed.

## Open points
- Confirm package identifier, languages and eventual distribution.
- Verify Health Connect behavior across API 29–current devices.
- Research Huawei/Samsung/Bosch accessibility before claiming compatibility.
- Select precise versions from compatible current Android ecosystem when implementing.
