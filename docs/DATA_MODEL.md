# Data model

Room version 1 is exported under app/schemas. Timestamps are epoch milliseconds, measurement offsets are seconds. Source, measurement, activity, recording and bicycle rows use string IDs. Recording links are nullable and non-unique. Live access status is rechecked on resume. Demo examples exist only in the UI.

## Core entities
- **DataSource:** internal ID, type (HEALTH_CONNECT, HUAWEI_HEALTH, SAMSUNG_HEALTH, BOSCH_EBIKE, FIT, GPX, TCX, BLUETOOTH, MANUAL), display name, status/capability flags.
- **HealthMeasurement:** ID, source ID, observed-at timestamp (with appropriate time context), metric type, value, unit, external record ID if available, import metadata.
- **Activity:** ID, classification, start/end, optional bicycle profile ID, title and aggregate metadata.
- **ActivityRecording:** ID, activity ID (optional before linking), source ID, external record ID, start/end, provenance; multiple recordings may belong to one physical activity.
- **ActivitySample:** future time-series measurement anchored to recording/source, timestamp, metric type, value/unit.
- **BicycleProfile:** ID, name, bicycle kind (conventional/electric), optional metadata.
- **SyncState / ImportBatch:** future source cursor/import tracking with idempotent imports.

## Activity categories
WALKING, RUNNING, CYCLING, MOUNTAIN_BIKING, ELECTRIC_CYCLING, ELECTRIC_MOUNTAIN_BIKING, INDOOR_CYCLING, OTHER.

## Telemetry (future)
Rider power (W), motor mechanical power (W), cadence (rpm), speed (m/s or km/h), elevation (m), battery SOC (%), battery electrical energy (Wh), assistance mode, heart rate (bpm), GPS. Keep rider mechanical work, motor mechanical work and electrical consumption distinct. Store units and provenance. Use nullable values for missing data.

## Important constraints
- Internal models must not assume all providers expose the same metrics.
- Keep source-specific original identifiers and retain source attribution.
- Duplicate detection and prioritization require explicit rules; do not silently discard records.
- Matching future sessions may use time/duration overlap, distance, GPS similarity and source reliability; not part of v0.1.
- Demo records cannot be confused with real imported records.

## Room v2

The additive migration preserves v1 tables. ImportRow holds a Health Connect projection keyed by stream, external record ID and sample index. Each replacement removes all previous samples of that record before insertion. Empty replacements handle deletion. Distinct provider IDs remain separate even for overlapping activities. No cross-provider deduplication or sums.

Steps retain interval and count. Heart rate uses individual sample timestamps and bpm without assuming a sample zone. Sleep and exercise retain session boundaries, offsets and optional titles. Exercise retains its original type. Stages, routes, notes and exercise segments are outside this projection. All rows retain the origin package and import time.

CursorRow stores one changes token and successful completion time per stream. Initial load captures a token before reading 29 days in pages of 100 records. Each page commits independently, so interrupted snapshots may show partial data. Repeat imports replace matching keys. Token expiry rebuilds the affected stream from the same window and prunes earlier generations only after all snapshot pages succeed. This can remove older cached history. Changes are replayed from the captured token. Only the last change page records a successful completion. Revocation leaves cached entries intact.

## Room v3

An additive migration creates HuaweiRow, isolated from Health Connect cursor resets and deletion events. Each row embeds a Reading. A stable Huawei recordId or fallback key based on metric or sport and interval controls upsert within each stream. Identical fallback keys coalesce. No cross-provider matching or automatic deletion. Huawei sport codes use their own labels. The overview shows the latest row per source and stream, details up to ten each.
