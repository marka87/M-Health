# Data sources and verified status

Health Connect read-only import is implemented. Device behavior remains unverified. The information below is intent, not a compatibility guarantee.

| Source | Intended path | v0.2.1 | Notes |
| --- | --- | --- | --- |
| Health Connect | Official Android APIs | Manual reads of steps, heart rate samples, sleep and exercise sessions | Independent permissions. Data availability varies by provider and OS |
| Huawei Health | Local export | Manual JSON or unencrypted ZIP | Requires a compatible export. No HMS sign-in or automatic sync. |
| Samsung Health | Health Connect where available | Planned | Verify data types and permissions |
| Bosch eBike systems / Flow | Only officially accessible APIs or files | Research only | Do not invent Bosch API endpoints or imply live telemetry |
| FIT | Local file import | Planned | Source metric availability varies by file |
| GPX | Local file import | Planned | Often GPS/altitude but not power or energy |
| TCX | Local file import | Planned | Optional heart rate/cadence/etc. |
| Bluetooth sensors | BLE services where compatible | Future | No full BLE in v0.1 |
| Manual | In-app entry | Future | Keep origin MANUAL |

## Integration principles
Store source ID, original ID where available, timestamp, units and provenance. Handle permission withdrawal and provider absence. Compare time overlap and GPS only during a later explicit session-matching feature. Preserve originals. Distinguish derived from directly measured values.

## Huawei Health file formats

This is an experimental reader for observed export layouts, not an official schema guarantee. Health detail samplePoints with DATA_POINT_DYNAMIC_HEARTRATE or DYNAMIC_HEART_RATE and PROFESSIONAL_SLEEP_* stages, motionPathData or flat workouts with sportType and optional totalSteps, and sample sequence type 700013 with fallAsleepTime/wakeupTime are supported. Timestamps can be integer seconds or milliseconds. No daily Excel totals, GPS tracks, nested or encrypted archives. Unpacked limit per input is 256 MiB and archives may contain up to 2,000 entries. Unsupported records are skipped. A parsing failure rolls back the selected file. Reimport counts processed rows, including updates.

Format references: [sample keys and activities](https://github.com/TomSkywalker/Huawei-Health-Raw-Export-Tools-and-Strava-export), [summary records](https://github.com/ryzwan29/huawei-health-exporter), [nested motion paths](https://github.com/aricooperdavis/Huawei-TCX-Converter). Future direct access requires separate [Huawei Health Kit configuration](https://github.com/HMS-Core/hms-health-demo-kotlin) and user authorization.
