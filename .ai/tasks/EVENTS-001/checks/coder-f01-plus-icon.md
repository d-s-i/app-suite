# EVENTS-001-F01 — create-action icon proportion

The owner approved changing the oversized toolbar `+` to the official 24dp Proton Core vector, while retaining Calendar's 48dp accessible touch target and current purple accent. Proton Calendar 2.34.2 uses `ic_proton_plus` in its 48dp `toolbar_action_button` with a 40dp background; our former plus was a 30sp text glyph that also scaled with system font size. The **fifth** unmodified vector (`ic_proton_plus.xml`) was copied from the same published Proton Core `presentation` 36.2.0 AAR as the previous four, byte-compared and its SHA-256 recorded in `shared/design/THIRD_PARTY_ICONS.md`. Its upstream GPLv3-or-later header is preserved. `CalendarApp.kt` uses Compose `Image(painterResource(...))` in the existing click target; no new runtime dependency, app identity or behavior change. The new Android test failed first on the absent icon tag and now asserts the shared vector loads, 24dp icon geometry, 48dp click area and center alignment. Historical tests remain historical.

Final commands from app-suite root in the existing Android SDK environment:

```sh
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=app.local.calendar.acceptance.EventEditorLayoutTest#createActionUsesA24dpProtonIconInA48dpTouchTarget
./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance :calendar:assembleDebug :calendar:lintDebug :design:lintDebug :audiobook:testDebugUnitTest :audiobook:lintDebug :audiobook:assembleDebug
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:acceptanceTest
```

28 Calendar JVM, 5 generator and **82 Android tests** passed (49 CAL, 24 EVENTS-F01, 3 storage, 6 editor); Calendar/design/Audiobook lint/build and Audiobook JVM task succeeded. Calendar lint 0 errors/8 update warnings. Screenshot inspected on the dedicated offline AOSP `events-f01-test` AVD at `/tmp/events-plus-24dp.png`; test AVD stopped. Owner `android-dev` verified on emulator-5554; installed Calendar debug APK in place with `android install` (Success), `firstInstallTime` unchanged, Calendar launched Status ok/RESUMED and left running. No uninstall, data clear, wipe, signing change, commit or push. The five upstream icons remain GPLv3-or-later local-use-only resources; the public repo and APKs containing them must not be distributed until licensing is reviewed. No release/GrapheneOS QA or exact Proton runtime screenshot parity claimed.
