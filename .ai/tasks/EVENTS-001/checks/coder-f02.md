# EVENTS-001-F02 — event display in Month, Week and Day

Implemented only approved EVENTS-001-F02 (S07–S09, six expanded cases). Month cells now show a measured number of individual short event titles; when hidden titles remain, a visible `+N` equals the exact hidden count and opens the full Day. Date numbers retain the direct Day navigation even when nearby clickable event titles are present. The Day/Week event list is independently scrollable to keep all events accessible (including 18 synthetic events) without sacrificing the time grid. Simultaneous appointments remain separate, clickable events with independent details; all-day ranges remain literal/inclusive, timed midnight ends retain their existing exclusive behavior. No new storage/parser/runner, recurrence, reminders, external dependency or Proton asset change.

Focused JVM tests in `apps/calendar-app/src/test/java/app/local/calendar/MonthEventsTest.kt` were written first and failed because the month-cell summary did not exist; they exercise 18-event accounting, small capacity, no overflow, unrelated dates, distinct simultaneous instances and inclusive all-day dates. Existing `CalendarApp.kt`/`TimedCalendar.kt` were then extended minimally. The existing `parse-gherkin` → JSON IR → Calendar generator → `EventSteps` integration now includes F02's existing feature file. One new generator test verifies six F02 entrypoints. Android step handlers create all fixtures through the UI and assert public Month/Week/Day representations, independent details and the 18-item overflow/Day navigation. The initial S07 Month acceptance failed on hidden Dentist; it passed after the layout change. Existing CAL/F01 regressions remained intact. No generated Kotlin was edited by hand.

Final commands from repository root in the existing Android SDK environment:

```sh
./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance :calendar:lintDebug :design:lintDebug :calendar:assembleDebug
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:acceptanceTest -PacceptanceFeature=EVENTS-001-F02
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:acceptanceTest
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=app.local.calendar.acceptance.EVENTS001F02AcceptanceTest#EVENTS001S09_row1
```

Results: **32 JVM**, **6 generator**, **six F02**, and **88 total Android** tests PASS (49 CAL, 24 F01, 6 F02, 3 storage, 6 editor). Lint 0 errors, 8 existing advisory warnings; debug build PASS. The dedicated offline AOSP `events-f01-test` API-35 AVD at emulator-5582 ran the full suite at 1080×2400/440dpi, and F02 S09 separately at the owner's smaller 320×640/160dpi viewport (PASS); restored fixture size and reran the full suite after that check. Test AVD stopped afterward. XML evidence: `checks/coder-f02-android-tests.xml` (88 cases; 6 named F02 cases). The owner AVD `android-dev` was verified on emulator-5554: exact debug APK installed in place (Success; firstInstallTime unchanged), Calendar launched Status ok/RESUMED and left open. No uninstall/data clear/wipe, signing change, commit, push or release.

F01 remains complete; F03–F07 and full PERSISTENCE-001/REMINDERS-001 remain pending. External QA, GrapheneOS 17, published release and GPLv3+ publication compliance for the five shared Proton Core icons are **not** verified/authorized; private local use only. Existing historical evidence remains historical.
