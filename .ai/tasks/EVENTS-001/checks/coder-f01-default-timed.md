# EVENTS-001-F01 — timed default and discoverable hour controls

Owner explicitly changed the new-event default to timed and requested visibly actionable, Proton-positioned hour controls. An existing F01 decision still requires the start hour to be explicitly selected; the new form respects both decisions. New events open with All day off and empty start/end hours. Both right-aligned hour targets show “Set time” in a contrasting purple-tinted touch area; once selected they render in the device's 12/24-hour format. Direct touch opens the existing native time picker. The timed end is proposed +1h only after a start hour is selected. Edits retain the saved event mode. Switching to All day still creates an inclusive date range and hides time fields. Title and storage validation were not changed.

The earlier S01/S39 acceptance expectations and their existing step handlers were revised to the owner's new default, preserving scenario IDs and 24 expanded F01 cases. All-day scenarios now explicitly select All day. Relevant specification wording was updated without rewriting past test reports. The preexisting editor layout tests now check default off, visible empty-hour prompts, same-row alignment and native picker access.

Final commands from the app-suite root in the existing Android SDK environment:

```sh
./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance :calendar:assembleDebug :calendar:lintDebug :design:lintDebug
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:acceptanceTest
```

Result: 27 JVM, 5 generator and 79 Android tests passed (49 CAL, 24 revised EVENTS-F01, 3 storage, 3 editor); lint 0 errors/8 advisory warnings. Inspected a screenshot of the actual timed-default form on the dedicated offline AOSP AVD at `/tmp/events-default-timed-editor.png`; it shows two right-aligned, labeled time actions with the switch off. The separate `events-f01-test` AVD (emulator-5582) was stopped after tests. Owner `android-dev` AVD verified on emulator-5554; the debug APK was installed in place (`install -r`: Success), `firstInstallTime` unchanged, and Calendar launched successfully/RESUMED. No uninstall/data clear/signing change. Exact visual Proton parity, GrapheneOS and external QA remain unverified. No commits or pushes. Prior checks remain historical.
