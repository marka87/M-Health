# Architecture

Status: v0.1 foundation in one :app module. AppViewModel owns the shared settings, local measurement and permission state. Screen-specific ViewModels can follow when screens have independent data flows.

## Layers
- **UI:** Compose screens and reusable components, Navigation, Material 3 themes.
- **Presentation:** feature ViewModels expose immutable UI state via StateFlow.
- **Domain:** source-agnostic activity, recording, measurement and bicycle models.
- **Data:** Room entities/DAOs, repository implementations, DataStore settings, source adapter interfaces.
- **Integrations:** first Health Connect availability and permissions; future adapters only after their capabilities are verified.

Use Kotlin coroutines and Flow for asynchronous reads. Hilt provides dependency injection. Avoid a multi-module design until justified.

## Data flow
Source adapter → source-specific mapping → canonical records with provenance → Room → repositories → ViewModels → UI.

Future unified activity references one or more original recordings. Never destroy raw source data during merging. Prefer stable identifiers and documented duplicate rules. Future sync stores source-specific cursors and supports re-import.

## Privacy and reliability
Local-first. No mandatory external login or backend. Minimum necessary permissions. Handle missing/revoked access, partial measurements, stale data and errors explicitly. Demo data is isolated and visibly identified.

## v0.1 boundaries
No production data synchronization, session matching, elaborate analytics, BLE stack or undocumented Bosch access.

## v0.2 foreground import

AppViewModel starts one manual run for the granted streams and reports failures independently. Repository checks demo mode before starting each stream. ConnectStream maps Android records into replacements. The domain synchronization loop coordinates pagination and cursor recovery. RoomStream applies ordered changes and commits each page with its next cursor in one Room transaction. The UI observes bounded queries and completion timestamps via Flow. Demo mode switches off those subscriptions. No scheduled jobs or writes to Health Connect.
