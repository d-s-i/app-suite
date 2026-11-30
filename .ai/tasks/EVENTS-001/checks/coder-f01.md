# EVENTS-001-F01 — Creation slice (partial task)

## Implemented

In the `:calendar` app module at `apps/calendar-app/`: + entry, contextual default date, one-time/all-day form, title/description/date and explicit timed hour, title validation, Cancel/system Back, read-only details, automatic one-hour interval and presentation of saved one-time events in the originating Month/Week/Day view. No creation by tapping empty time slots. Calendar's existing views and `:design` API retained.

Android's built-in SQLiteOpenHelper stores one-time events in the app's private database; no new external dependency, system Calendar Provider, network permission or fallback to a temporary product-only store. Inserts use a transaction; failed saves keep the editor and show an error. Loading failure shows a warning and disables creation, not a silently writable empty calendar. A loading guard prevents saving before the initial read finishes. This is a foundation for, **not completion of**, PERSISTENCE-001: no import/export, recovery copy, storage-failure QA, recurrence/exception serialization, or compatible update verification is claimed.

The existing Calendar `parse-gherkin` → generator → generated Kotlin → AndroidX/Compose runner is extended to F01 under the original root `.ai/tasks/EVENTS-001/acceptance/generated/` without replacing the parser or creating a new runner. Existing CAL generated outputs stay task-scoped. New regex event handlers operate on rendered UI; Android storage re-open is verified in a separate focused instrumentation test. No executable external QA scripts created.

## Results

Tests written before implementation: four JVM draft/date/hour tests originally failed at compilation because functions did not exist. Final `:calendar:testDebugUnitTest` PASS (22 tests), `:calendar:testAcceptanceGenerator` PASS (5 tests), `:calendar:lintDebug :design:lintDebug :calendar:assembleDebug` PASS (Calendar lint 0 errors, existing advisories remain). Final `ANDROID_SERIAL=emulator-5580 ./gradlew :calendar:acceptanceTest` PASS (66 tests: 49 existing CAL, 16 EVENTS-F01 and one private-store close/reopen test). A focused F01-only acceptance run also passed 16/16. Real UI input/selector checks, not final external QA.

The test AVD was a separate offline API-35 AOSP instance named `events-f01-test` (emulator-5580), with Play services absent and a 1080×2400/440dpi viewport. It was stopped after verification. The owner's `android-dev` AVD was started with the canonical helper, identified as `emulator-5554`, updated **in place** using `apps/calendar-app/build/outputs/apk/debug/calendar-debug.apk`, and Calendar launched successfully (MainActivity RESUMED). No uninstall, data clear, wipe, signing/identity/version change. A public-GUI smoke opened the new + form and cancelled without creating an event. Owner emulator left running with Calendar open.

## Limits and next slice

EVENTS-001-F02 through F07 remain not_started: full display (simultaneous/overflow), day/week/month recurrence, editing, deletion, zones/DST/overnight rendering. The current list placement in timed views is intentionally limited to F01's single-event visibility, not a claim of Proton-quality event layout. F01 does not supply a usable finished event-bearing release; PERSISTENCE-001's full contract must be implemented/verified before depending on personal events. Existing release 0.1.1/code 2 remains unchanged and no release build/publication, owner phone/GrapheneOS QA, exact Proton visual parity, commits or pushes were performed. Storage choice is built-in Android API (no new dependency); later persistence behavior needs coordination with PERSISTENCE-001.
