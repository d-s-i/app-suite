# EVENTS-001-F01 — title spacing and hint

The owner asked to remove the excess vertical space around the event title and replace the hint with **“Add a title”**. The inspected Proton 2.34.2 form has a wrap-content `EditText` title with a 24dp top margin, then a 28dp margin before All day. Our title had a forced 54dp minimum height with 12dp vertical text padding, after a separate 16dp spacer. In `EventEditor.kt`, the top form spacer is now 24dp, title no longer has a forced minimum and uses 4dp internal vertical padding; it wraps when actual entered text grows. The 28dp All day spacing remains. Other event data, pickers, icons and storage unchanged. The existing `EventEditorLayoutTest` was changed first and failed on the old "Title" hint; it now verifies the new hint and smaller title content bounds.

Final commands from app-suite root (existing Android SDK environment):

```sh
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=app.local.calendar.acceptance.EventEditorLayoutTest#editorHasProtonStyleSectionOrderAndTopActions
./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance :calendar:assembleDebug :calendar:lintDebug :design:lintDebug
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:acceptanceTest
```

Results: 28 JVM, 5 generator and 81 Android tests passed (49 CAL, 24 revised F01, 3 storage, 5 editor); lint 0 errors/8 existing advisory warnings. Visual inspection on dedicated offline AOSP `events-f01-test`: `/tmp/events-title-fit.png`; AVD stopped. Owner `android-dev` verified on emulator-5554, debug APK installed in place using the existing helper (Success, unchanged `firstInstallTime`), Calendar launched successfully/RESUMED and left open. No data clear/uninstall/wipe, signing change, commit, push or release. The shared Proton Core icons remain strictly private local-use resources pending GPL/publication review. Exact Proton runtime pixel parity and external GrapheneOS QA remain unverified.
