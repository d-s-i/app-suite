# AUDIOBOOK-001 — F04 coder completion, 2026-12-20

## Scope and correction

F04 code was already present from the preceding coder pass: ExoPlayer in the foreground service and the Android media session/notification, including the callback refresh fix for system Play/Pause. This pass changed **only the app's Android development-acceptance adapter** in `apps/audiobook-app/src/androidTest/java/app/local/audiobook/acceptance/AudiobookSteps.kt` and task/app documentation, not the playback behavior, Gherkin source, generated entrypoints, Calendar source or user data.

The first S14 development attempt could not show a lockscreen: the dedicated AOSP AVD's screen lock was set to `None` (verified in public Android Settings). On its own test AVD, changed **Android Settings → Security & privacy → Device unlock → Screen lock → Swipe** (no PIN), then observed the actual locked screen showing media controls after `KEYCODE_SLEEP`/`KEYCODE_WAKEUP`. The accessibility node advertised `ACTION_CLICK` for Pause but did not dispatch an action on keyguard, whereas a real screen touch through the existing `UiAutomation` instrumentation API did. The test adapter now injects a touch at the publicly visible media button's bounds and uses a touch swipe to unlock this **test AVD only** between scenarios. This is a development-test interaction, not a production or external-QA shortcut.

## Verification

- `nix develop .#android -c env ANDROID_SERIAL=emulator-5588 ./gradlew :audiobook:acceptanceTest -PaudiobookAcceptanceFeature=AUDIOBOOK-001-F04 --console=plain` — PASS **2/2** on `monorepo-001-test`, AOSP API 35, airplane mode on, Google Play services absent, temporary Swipe lock. S13 notification and S14 genuine screen-off/keyguard controls tested via the rendered public system UI; fixture audio was synthetic. Report `checks/coder-f04-tests.xml`.
- `nix develop .#android -c env ANDROID_SERIAL=emulator-5588 ./gradlew :audiobook:acceptanceTest --console=plain` — PASS **21/21** in one complete generated Android test run. Report `checks/coder-full-acceptance-tests.xml`. The approved `.feature` files were not edited.
- `nix develop .#android -c ./gradlew :audiobook:testDebugUnitTest --rerun-tasks --console=plain` — PASS **6/6** focused JVM methods (fresh execution).
- `nix develop .#android -c ./gradlew :audiobook:generateAcceptance --rerun-tasks :audiobook:lintDebug :audiobook:assembleDebug --console=plain` — PASS; canonical parser/generator reran, lint and debug APK built.

Test-device cleanup: restored the dedicated AVD's original **None** screen lock through Android Settings and verified it in the public Settings UI; stopped `monorepo-001-test` without wiping it. Later F04/full-suite runs must first re-enable Swipe on that dedicated AVD as documented in `apps/audiobook-app/README.md`. No settings or fixtures were changed on the owner's AVD.

Owner delivery: discovered `emulator-5554` with AVD name `android-dev`; `adb -s emulator-5554 install -r apps/audiobook-app/build/outputs/apk/debug/audiobook-debug.apk` returned **Success**. Audiobook and then Calendar both launched and were observed at the top; Calendar was left open. `app.local.audiobook` firstInstallTime stayed `2026-11-25 21:40:02`; no uninstall, clear, wipe or signature change.

## Verification boundary and next role

Development acceptance is complete; **independent public-GUI QA is not**. The F03 S12 development handler restarts the app/service rather than the phone; external QA must perform a genuine phone reboot. The F03 S10 development timing check is shorter than the owner-approved external 60-second/±2-second test; external QA must verify actual audible speed. F01 S04 simulates a disappeared fixture through a test-APK provider; external QA must move a file with the public file manager. AOSP development results do not prove audible audio quality, GrapheneOS behavior or publication readiness. The partially missing-folder and empty-folder cases are outside the approved scenarios. Audiobook release signing/credentials remain unapproved. Shared Proton assets remain private-local-use only pending GPL review; do not commit, push or publish affected APKs/assets before that review. Recommended next role: external QA after owner review, not another production rewrite by default.
