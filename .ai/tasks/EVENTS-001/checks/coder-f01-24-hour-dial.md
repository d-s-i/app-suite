# EVENTS-001-F01 — aligned form icons and 1–24-hour dial

Owner asked that the four form symbols have consistent visible size/alignment, and that time selection use a single 1–24-hour clock face without AM/PM. Verified the native Android 24-hour picker on the dedicated AOSP test AVD: it shows two rings together but labels midnight `00`, not `24` (`/tmp/events-24h-dial.png`). An original Compose dial (`apps/calendar-app/src/main/java/app/local/calendar/EventTimeDial.kt`) therefore renders 1–12 outer and 13–24 inner on the **same face**, with 24 mapped to stored `00:xx`. Minutes can be entered as any 00–59 value or selected with 00/15/30/45 shortcuts; Cancel leaves the event unchanged and OK applies the chosen local time through the existing event validation/proposed-end functions. New events still start 08:00–09:00, and the editor's displayed hours now use 24-hour notation even on a device set to 12-hour time. No AM/PM selector. No external dependency, copied Proton code or asset.

Calendar's formerly font-dependent Unicode symbols were replaced with four independent 24dp original Compose line icons (clock, zone, repeat, description) in shared-width 40dp form gutters and vertically aligned with their row text. This remains presentation-only, not a speculative new feature. Android layout tests check alignment and all 24 hour actions, exact minutes, 24→midnight, +1h proposed end, and a 23:30→00:30 overnight end. Existing F01 scenarios and IDs remain unchanged.

Final commands from app-suite root in the existing Android SDK shell:

```sh
./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance :calendar:assembleDebug :calendar:assembleDebugAndroidTest
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:acceptanceTest :calendar:lintDebug :design:lintDebug
```

Results: **28 JVM**, **5 generator**, **81 Android** tests passed (49 CAL, 24 F01, 3 storage, 5 editor); lint 0 errors/8 existing update warnings. Focused 5 editor tests also passed with test device time format set to both 12h and 24h. Inspected `/tmp/events-dial-visible.png` and `/tmp/events-icons-aligned.png` on the isolated offline `events-f01-test` AVD. The test AVD was stopped. Owner AVD `android-dev` verified at emulator-5554; debug APK installed **in place** (Success), `firstInstallTime` unchanged, Calendar launched and RESUMED. No uninstall/data clear/wipe/signing/permissions change, release, commit or push. External QA, GrapheneOS and exact rendered Proton parity remain unverified.
