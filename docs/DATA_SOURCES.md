# Data sources and verified status

Health Connect availability and step read permission handling are implemented. Device behavior remains unverified. No provider data is imported. The information below is intent, not a compatibility guarantee.

| Source | Intended path | v0.1 | Notes |
| --- | --- | --- | --- |
| Health Connect | Official Android APIs | Availability + permission adapter only | Actual data reads planned for v0.2; access/data types vary by provider and OS |
| Huawei Health | Health Connect where exported/available, or supported export | Planned | Verify actual device/app data sharing |
| Samsung Health | Health Connect where available | Planned | Verify data types and permissions |
| Bosch eBike systems / Flow | Only officially accessible APIs or files | Research only | Do not invent Bosch API endpoints or imply live telemetry |
| FIT | Local file import | Planned | Source metric availability varies by file |
| GPX | Local file import | Planned | Often GPS/altitude but not power or energy |
| TCX | Local file import | Planned | Optional heart rate/cadence/etc. |
| Bluetooth sensors | BLE services where compatible | Future | No full BLE in v0.1 |
| Manual | In-app entry | Future | Keep origin MANUAL |

## Integration principles
Store source ID, original ID where available, timestamp, units and provenance. Handle permission withdrawal and provider absence. Compare time overlap and GPS only during a later explicit session-matching feature. Preserve originals. Distinguish derived from directly measured values.
