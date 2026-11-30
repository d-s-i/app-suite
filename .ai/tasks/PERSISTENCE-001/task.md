# PERSISTENCE-001 — Preserve events and reminder settings in app-private local storage

## Original request and purpose

Owner initially requested `CAL-001 EVENTS-001 REMINDERS-001 PERSISTENCE-001`, then asked to specify PERSISTENCE-001 before implementing EVENTS. Ensure personal calendar data is saved locally and remains available after normal app/device restarts and compatible APK updates, without account, shared Android calendar or synchronization.

## Owner decisions

- Manual local export/import, not Syncthing integration or automatic sync. The user chooses a file/location and when to export or import.
- Android platform cloud backup and direct device-to-device transfer both remain disabled, matching the currently observed Calendar configuration.
- Complete import validation, explicit replacement warning and confirmation, and an accessible pre-import recovery copy. Import replaces rather than merges existing data; invalid imports never partially change it.
- Failed save/delete: keep existing saved data unchanged, show an error, retain attempted edit for retry. System Back from an unsaved failed edit warns before abandoning it.
- Unreadable local data: notify an error, without automatic reset or special recovery UI; do not silently overwrite data. Prior valid exports may be imported through the ordinary user-facing flow if available, but cannot recover newer changes.
- Fully local app-private storage; no Google Calendar, Calendar Provider, Play services or network dependency. Private signing identity/keys and existing app data must not be reset to bypass a failure.

## Structure and scope

The actual monorepo root is `app-suite`; Calendar is `:calendar` at `apps/calendar-app/`. `shared/design/` is presentation-only: no app data belongs there. Task artifacts stay under this root `.ai/tasks/PERSISTENCE-001/` (no app-local copy). `specification.md` defines the exact contract, explicit assumptions and traceability; three feature files and `qa/procedure.md` contain the 13 scenarios / 14 expanded cases and public-interface procedures; `checks/specifier.md` records actual parsing and consistency checks.

F01 covers durable data, F02 manual export/import, F03 failure safety. EVENTS-001 owns event semantics and UI, REMINDERS-001 owns reminder controls and delivery; S13 cannot pass until those controls exist. PERSISTENCE-001 owns durable storage/compatible upgrades, import/export, storage errors and recovery policy. No storage technology, file extension, library, CI or sync scheme is chosen here. No data recovery after uninstall/device loss without an earlier export is promised.

## Review gate

No acceptance-critical product question remains. Owner approved the complete written specification with « je valide » after reviewing the 13-scenario summary. Implementation is the next role; any new external dependency still requires separate approval. Existing Gradle wrapper, parser, test infrastructure and task/scenario IDs must be reused. No production behavior or executable QA scripts were changed during this specifier phase. Never commit/push.
