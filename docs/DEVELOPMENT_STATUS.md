# Development status

Updated 2026-12-22 · v0.2 Health Connect import

## Implemented
German UI, per-type read permissions, foreground refresh, independent cursors and last completion times for steps, heart rate, sleep and exercise. Overview and detail screens show local records and origin packages. Room v2 adds import and cursor tables. Demo remains opt-in and separate. No scheduled sync, direct manufacturer integration, cross-provider merging or analytics.

## Verification
- Clean Gradle build of debug and Android test APKs succeeded. Debug certificate matches v0.1. API minimum 29, target 35, compile 36.
- 11 JVM tests passed, zero skipped. Tests cover record mapping for four types, incremental resume, token expiry, permission failure, provenance, source states and demo isolation.
- Generated migration SQL executed against the exported v1 schema in SQLite. An existing bicycle row survived and both new tables were accessible. Full Room migration on Android remains unverified.
- Three instrumentation tests compiled. connectedDebugAndroidTest reported no connected devices. No device tests ran. Live provider access, permission dialogs, UI, restart and update installation remain unverified.

## Limits and next task
A fresh snapshot covers up to 29 days. An expired token triggers replacement of that stream including older cached records. Interrupted imports can show partial results. Individual intervals are not daily aggregates. Health Connect must contain records from writing apps.

Test installation over v0.1 on API 29–33 and 34+. Check partial grants, repeat refresh, source corrections and deletions, revocation, offline restart, demo isolation and the three instrumentation tests. Then begin v0.3 health and sleep views with documented aggregation rules.
