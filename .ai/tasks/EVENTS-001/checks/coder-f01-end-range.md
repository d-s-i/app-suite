# EVENTS-001-F01 — Revised editable end ranges

## Implementation

The owner invoked `/coder EVENTS-001` after the revised contract was prepared. This run revised only the one-time creation slice F01 in `apps/calendar-app/`, retaining `:calendar → :design` and the shared root `.ai/tasks/` artifact paths. The + control is right of Today; the editor has an X, a labelled all-day switch, native Android date/time picker buttons, start/end inputs and no separate duration control. Timed starts require an explicit hour; end initially follows start by 60 elapsed minutes and is editable. Timed end must be after start; all-day inclusive end may equal but not precede the start. Details display the saved range. One-time edit is available to inspect/change the saved end (used by F01-S43); this does not complete F05's full edit/scope contract. Month/Week/Day render a single event's fragments across the chosen dates; F02's full simultaneous/overflow presentation remains pending.

Existing Calendar-owned private SQLite data migrates from schema v1 to v2 inside SQLiteOpenHelper's upgrade transaction. Old event IDs/title/description/origin zone remain; end dates/times are derived from the old one-hour/single-day contract, including midnight crossing, without an uninstall or table reset. New chosen ends are stored. No external dependency, new permission, source/asset import, app identity/version/signing change, release build or publication.

## Verification

- F01 tests first: new JVM examples for custom end, inclusive all-day range, invalid ends and exact-midnight exclusion failed to compile before implementation.
- `./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance :calendar:lintDebug :design:lintDebug :calendar:assembleDebug` — PASS in the canonical Android Nix environment; 26 JVM tests, 5 existing-generator tests, lint 0 errors with 8 existing update warnings, debug APK built.
- `ANDROID_SERIAL=emulator-5580 ./gradlew :calendar:acceptanceTest -PacceptanceFeature=EVENTS-001-F01` — PASS, 24 revised cases.
- `ANDROID_SERIAL=emulator-5580 ./gradlew :calendar:acceptanceTest` — PASS, 76 tests: 49 CAL-001, 24 revised EVENTS-F01 and 3 focused LocalEvents instrumented tests. Tests verify v1→v2 old-record migration, custom-end close/reopen, and existing-store reopen. A preliminary v1 test failed because it assumed row order instead of keying by preserved ID; the corrected assertions cover both records without relaxing expected identity/content/end.
- Existing `parse-gherkin` → Calendar generator → task-scoped generated Kotlin → AndroidX/Compose runner reused. No second parser/runner, hand-edited generated tests, executable external-QA scripts, source mutation, CRAP/DRY or property tests.
- Test fixture: isolated offline non-Play API-35 `events-f01-test` / emulator-5580 at 1080×2400/440dpi. Stopped after final tests. Owner emulator was not used for clock/network or destructive fixtures.
- Debug manifest contains no INTERNET or shared-calendar permissions; only the existing app-scoped AndroidX signature permission. PERSISTENCE-001 manual import/export, storage-failure recovery, recurring data serialization and compatible APK release update have not been completed or externally QA-verified.

## Owner delivery

The persistent visible owner AVD was discovered as `android-dev` / emulator-5554. It was already running; `adb install -r apps/calendar-app/build/outputs/apk/debug/calendar-debug.apk` returned Success, and `am start -W -n app.local.calendar/.MainActivity` returned Status ok / RESUMED. The existing firstInstallTime remained unchanged. Manual smoke showed Today then + on the toolbar, the X/all-day switch/date controls in the editor, and left Calendar open after system Back without creating data. No uninstall, clear, wipe or signature change. Android-17 GrapheneOS and rendered Proton parity remain unverified.

## Task boundary

F01 passes the revised development contract. F02–F07 and PERSISTENCE-001's remaining features are not implemented/accepted; the whole EVENTS-001 task is **not complete** and no event-bearing release is ready. Old 16-case fixed-end evidence remains historical. No commit/push or release publication was performed; the owner's existing unrelated/staged work is preserved.
