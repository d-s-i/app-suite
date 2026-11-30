# EVENTS-001-F01 — Readable start/end date and time rows

Owner requested that the editor's start date/time look closer to Proton. Verified pinned Proton 2.34.2 `fragment_event_form.xml` and `EventFormFragment.kt`: a formatted date at left and time at right; the date/time regions themselves open Android date/time pickers. This change remains limited to Calendar's existing event editor; no Proton code/assets or new dependencies are imported and no pixel-perfect comparison is claimed.

Changed `apps/calendar-app/src/main/java/app/local/calendar/EventEditor.kt` presentation only: dates are rendered as localized weekday/day/month/year text (compact when an hour shares the row), hours use the device's 12/24h format, and touching the displayed date/hour opens the existing platform picker. The stored value and existing event date validation remain unchanged. `EventDraft.kt` adds small pure formatting helpers with a focused JVM test. `CalendarApp.kt` forwards its production device locale/hour-format environment to the editor; the development fixture uses the same UI. The existing EventSteps handler now asserts displayed localized dates; generated Gherkin remains unchanged. `EventEditorLayoutTest.kt` adds rendered text/date-picker and time-picker focus tests. No task feature beyond F01 is marked done.

Tests were written first: the new date interaction test initially failed on the raw ISO presentation. The first implementation displayed a localized date but its editable field consumed taps; a public GUI screenshot and `uiautomator` dump confirmed the platform picker opens after the touch-handler correction. Native Android platform dialogs do not appear in Compose's semantics tree; the instrumentation tests check the foreground dialog takes focus, and the external date-picker accessibility dump identified `android.widget.DatePicker`. This is not a GrapheneOS QA claim.

Final commands from the app-suite root in the existing Android SDK environment:

```sh
./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:lintDebug :design:lintDebug :calendar:assembleDebug
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:acceptanceTest
```

Results: **27 JVM**, **5 generator**, **79 Android** tests passed (49 CAL, 24 revised EVENTS-F01, 3 local-store, 3 editor-layout/date/time interaction). Lint: 0 errors, 8 existing SDK/library-update warnings. Only the existing parse-gherkin/generated acceptance chain was used; no QA scripts, property/mutation/CRAP/source-DRY work. Dedicated offline API-35 AOSP AVD `events-f01-test` / emulator-5582 stopped after the run. A concurrent unrelated emulator used port 5580; this run did not select or stop it.

Owner delivery: persistent AVD `android-dev` verified at emulator-5554, debug APK `apps/calendar-app/build/outputs/apk/debug/calendar-debug.apk` installed **in place** (Success) and Calendar launched (Status ok/RESUMED). `firstInstallTime` unchanged; no uninstall, data clear, signing/identity change, or owner clock/network fixture changes. Owner emulator left running with Calendar open. Reported results are development verification, not rendered Proton parity, Android-17 GrapheneOS QA, completed PERSISTENCE-001, or an event-bearing release. No commits or pushes.
