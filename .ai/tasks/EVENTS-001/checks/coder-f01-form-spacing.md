# EVENTS-001-F01 — compact form rows and centered recurrence label

The owner approved a targeted layout revision after comparing the inspected Proton event-form XML and our rendered form. In `EventEditor.kt`, removed 8dp padding above/below the All day row (which previously enlarged its 48dp icon row to 64dp); removed 4dp above/below each date/time row, keeping the editable 48dp touch targets; removed the unbalanced 12dp spacer before the static recurrence row. The unchanged 28dp title-to-All day and 8dp All day-to-start reference gaps remain. The `Does not repeat` row now has a stable test tag and its label/icon are centered within the row. The focused layout test was revised first and failed on the former 64dp All day height; it now checks 48dp row geometry, date-row spacing and repeat centering. No event input, stored data, clock behavior, assets or licenses changed.

Final commands from app-suite root in the existing Android SDK environment:

```sh
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=app.local.calendar.acceptance.EventEditorLayoutTest#editorHasProtonStyleSectionOrderAndTopActions
./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance :calendar:assembleDebug :calendar:lintDebug :design:lintDebug
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:acceptanceTest
```

28 JVM, 5 generator, 82 Android tests passed (49 CAL, 24 revised F01, 3 storage, 6 editor); lint 0 errors/8 existing update warnings. Visual screenshot `/tmp/events-proton-spacing.png` inspected on dedicated offline AOSP `events-f01-test` / emulator-5582; stopped after tests. Owner persistent `android-dev` verified at emulator-5554, Calendar debug installed in place with `android install` (Success, unchanged `firstInstallTime`), launched Calendar Status ok/RESUMED and left running. No uninstall, data clear, wipe, signing changes, commit, push or release. GPLv3+ Proton Core icons remain owner-approved for strictly private local use; do not publish APKs/repo changes before licensing review. External QA/GrapheneOS and pixel-exact Proton parity remain unverified.
