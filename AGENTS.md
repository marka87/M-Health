# Codex development instructions

Read PROJECT.md and relevant docs before changes. GitHub repository files are the authoritative specification.

## Working rules
- Implement ONLY the current requested milestone; v0.1 is scaffolding, not full analytics.
- Kotlin, Compose/Material 3, API 29+, MVVM, Repository, Room, Coroutines/Flow, Hilt, DataStore.
- Prefer one Gradle :app module and cohesive packages; no unnecessary abstraction or premature modularization.
- Define source-independent domain models; preserve source identifiers, original measurements, timestamps and units.
- Missing values must be null/unknown, never invented or computed without a documented valid formula.
- Demo mode must be opt-in, conspicuously labeled, and kept separate from production data.
- Support revoked/missing Health Connect permissions and unsupported/absent providers without crashes. No untested claims of integration.
- Never add required account, telemetry, cloud backend, AI, subscription, or speculative Bosch API.
- No medical claims or diagnosis features.
- Keep screens usable in light/dark, compact/large layouts, with actionable empty/loading/error states.
- Add meaningful tests and run build/test commands where the environment permits.
- Update docs/DEVELOPMENT_STATUS.md and any changed architecture/data documentation in the same commit/PR.
- Summarize changed files, executed checks with real results, known limits, and next suggested milestone.
- Commit changes to a branch and open a PR when possible; avoid force pushes and unrequested major rewrites.

## First implementation task (v0.1)
Bootstrap the Android app and all nine navigable sections. Build Room foundation plus initial source/health/activity/activity-recording/bicycle-profile models, Data Sources status UI, Health Connect availability/permission adapter and separate demonstration mode. Do not build sync, file parsers, BLE or analytics yet.
