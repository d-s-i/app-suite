# AUDIOBOOK-001 — Coder checkpoint (incomplete)

Owner approved implementing the whole task together. No feature is complete. The new independent `:audiobook` app is a partial prototype, not an accepted release.

Implemented so far: local MP3/M4A import using Android's document/file and folder pickers, direct-child filtering/order, metadata and cover fallback, persisted library and speed/position, player controls for folder tracks, foreground media service and notification controls. The single-file embedded chapter contract (S09) is NOT implemented. Other user-visible flows, including real-rate verification, missing-file behavior on all document providers, lock-screen controls and reboot persistence, have NOT been validated with fixtures. UI/media behaviors may have defects. No private release signing identity/key has been approved or configured; debug-only artifact.

Reused Calendar's existing APS generator functions additively; new task-local adapter generates 21 Android test entrypoints, but the project-specific `AudiobookSteps` implementation and test fixtures are missing. Do not report acceptance as PASS. No QA scripts were created. Do not mark F01–F04 completed.

Commands from root in `nix develop ~/nixos-config#android`:
- `./gradlew :audiobook:testDebugUnitTest :audiobook:lintDebug :audiobook:assembleDebug` PASS (three focused JVM test methods, debug APK built). Repeated unit/build after playback service changes PASS.
- `./gradlew :calendar:testAcceptanceGenerator` PASS, five existing generator tests after shared generator adaptation.
- `./gradlew :audiobook:generateAcceptance :audiobook:lintDebug` PASS after correcting the no-Background IR case; initial generation attempt FAILED and was corrected.
- `./gradlew :audiobook:compileDebugAndroidTestKotlin` FAIL: missing `AudiobookSteps` and `runScenario` project-specific step handlers for generated acceptance. `:audiobook:acceptanceTest` not run; external QA NOT_RUN.

Owner emulator: `adb devices -l` discovered emulator-5554; `adb -s emulator-5554 emu avd name` returned android-dev. `adb -s emulator-5554 install -r apps/audiobook-app/build/outputs/apk/debug/audiobook-debug.apk` returned Success; `am start -n app.local.audiobook/.MainActivity` returned Starting and log shows displayed after 506ms. A follow-up shell check exited 1 because the requested dumpsys grep key was absent; later dumpsys showed Calendar resumed (the owner emulator currently leaves Calendar open). No audio fixture was played. No destructive owner-device change, uninstall, clearing or release signing.

Next work: complete Android-facing unit/instrumentation fixtures and step handlers (including S01–S14), implement embedded single-file chapters and verify real device behavior and reboot; rerun all acceptance cases on a dedicated offline test emulator. Keep release signing separate and request owner approval before adding external dependencies or release credentials. Do not claim this prototype meets the specification.
