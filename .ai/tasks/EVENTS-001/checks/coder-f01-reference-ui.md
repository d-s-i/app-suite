# EVENTS-001-F01 — reference-aligned event editor

Owner asked to reproduce Proton's event-form UI adapted to available Calendar features. Compared our rendered AOSP form with Proton Calendar 2.34.2 `fragment_event_form.xml`, `styles.xml` and `dimens.xml`; independently authored a Compose adaptation without importing GPLv3 source/assets or adding dependencies. All-day still defaults off for new events. Existing events retain saved mode. Untouched start/end hour remains unset; underlined accent `Set time` in the same right-hand text position is a visible touch target without the former purple pill. Once chosen, time is displayed at the device's 12/24-hour format and can still be tapped to re-open the real Android picker.

The form now has a ~60dp text gutter aligned across title, All day, dates, repetition and description, original text icons at left, unboxed date/time text on two rows, end separator, and description hint within its row. Current-year dates show full weekday, day and month (e.g. `Wednesday, 25 November`), while a date in another year retains its year for clarity (compact on timed rows when needed). The new-event time zone label is hidden like the reference default; saved timed event editing still labels its retained origin zone. The recurrence row remains inert, and no unsupported Proton calendar/color/guest/location/reminder controls were added. The existing Cancel action remains available for F01 flows; top X/Save still works. Exact rendered parity with a running Proton APK is not claimed.

From app-suite root in the existing Android SDK environment:

```sh
./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance :calendar:assembleDebug :calendar:assembleDebugAndroidTest
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:acceptanceTest :calendar:lintDebug :design:lintDebug
```

28 JVM tests (new date-label cases included), 5 generator tests, 79 Android tests (49 CAL, 24 EVENTS-F01, 3 local-store, 3 editor UI) passed. Lint 0 errors/8 update warnings; screenshot inspection on dedicated offline AOSP `events-f01-test` / emulator-5582: `/tmp/events-reference-ui-timed.png` and `/tmp/events-reference-ui-all-day-after.png`. That AVD was stopped. Verified owner AVD `android-dev` / emulator-5554, installed debug APK in place with `install -r` (Success), `firstInstallTime` unchanged and Calendar launched/RESUMED. No uninstall, data clear, signing change, commit or push. External QA/GrapheneOS, release APK and pixel parity remain unverified. Earlier reports/tests remain historical.
