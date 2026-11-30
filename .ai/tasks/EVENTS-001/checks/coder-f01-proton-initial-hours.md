# EVENTS-001-F01 — Proton initial timed hours

The owner approved a concrete revision after reviewing the pinned Proton 2.34.2 `EventViewModel.kt`, `EventFormFragment.kt` and form XML: keep Calendar's new-event **timed** default, but initialize its start at **08:00** as Proton does when calculating a missing start time, and its end at Calendar's existing **start +1 elapsed hour** (normally 09:00). The initial interval can be saved unchanged and each hour remains directly tappable for the native Android time picker; no 'Set time' text or simulated time is shown. Proton itself creates an all-day event when no start time is supplied; retaining Calendar's timed default is an explicit owner adaptation. Existing saved timed/all-day events retain their mode and stored times. The existing editor palette, no copied GPL assets/source, and no new dependencies remain unchanged.

F01 S39 and S01 acceptance wording, matching step handlers, specification/QA and README were updated to the owner-approved initial interval; scenario IDs and 24 F01 cases retained. S39 now verifies the 08:00–09:00 draft and saved event. The focused layout test checks displayed 12/24-hour values and no 'Set time', and still touches the selected time to open the real picker. Historical reports retain their prior contracts.

From repository root with the existing Android SDK shell:

```sh
./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance :calendar:assembleDebug :calendar:assembleDebugAndroidTest
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:acceptanceTest :calendar:lintDebug :design:lintDebug
```

28 JVM, 5 generator and 79 Android tests passed (49 CAL, 24 revised EVENTS-F01, 3 storage, 3 editor UI); lint 0 errors, 8 update advisories. Inspected the real timed editor screenshot on dedicated offline AOSP `events-f01-test` at `/tmp/events-proton-initial-ui.png` (08:00/09:00 displayed; no Set time). Stopped that AVD. Verified the owner `android-dev` AVD on emulator-5554; installed the debug APK with `install -r` (Success), same `firstInstallTime`, launched Calendar (Status ok/RESUMED) and left it running. No uninstall/clear/wipe/signing change, commit or push. Exact Proton runtime visual parity, external QA, GrapheneOS 17 and release APK not claimed.
