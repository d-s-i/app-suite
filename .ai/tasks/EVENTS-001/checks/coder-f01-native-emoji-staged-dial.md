# EVENTS-001-F01 — native emoji and staged hour→minute selection

Owner rejected the hand-drawn icons and requested real emoji, a Proton-like hour-first/minute-second dial and date text that does not spill at larger font scales. Original line icons in `EventEditor.kt` were removed and replaced with native Android emoji characters: 🗓️ (All day), 🌐 (origin time zone), 🔁 (static recurrence), 📝 (description). Each remains vertically aligned in a 40dp gutter; the emoji pictograms are physically constrained to ~22dp even at enlarged system font scales. Emoji designs themselves depend on the OS font. No imported icon assets, copied Proton GPL source or new dependencies.

`EventTimeDial.kt` now opens on the single two-ring 1–24-hour face, advances to a 00–55 minute dial after an hour tap, and still supports exact 00–59 minute entry and shortcuts. Tapping the header returns to either face; 24 maps to midnight, no AM/PM. The form uses the inspected Proton text size (16sp for normal fields); date values may wrap into a second line instead of clipping when space is limited, with the adjacent hour aligned to the top. The event data, validated end-range semantics and owner-approved initial 08:00–09:00 timed draft remain unchanged.

Commands from app-suite root in the existing Android SDK environment:

```sh
./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance :calendar:assembleDebug :calendar:assembleDebugAndroidTest
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=app.local.calendar.acceptance.EventEditorLayoutTest  # also passed at device font scale 1.6
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:acceptanceTest :calendar:lintDebug :design:lintDebug  # at restored font scale 1.0
```

Results: 28 JVM, 5 generator and 81 Android tests passed (49 CAL, 24 revised F01, 3 storage, 5 editor); lint 0 errors/8 existing update warnings. Inspected the dedicated offline AOSP `events-f01-test` screenshots `/tmp/events-emoji-final-form.png`, `/tmp/events-emoji-final-minute.png`, `/tmp/events-emoji-final-large-font.png`: large-font dates wrap without losing the day/month; native emoji remain within their gutters. The fixture AVD was stopped. Verified persistent owner AVD `android-dev` at emulator-5554; installed debug APK in place (Success, `firstInstallTime` unchanged), launched Calendar (Status ok/RESUMED) and left it running. No uninstall/data clear/wipe/signing change, commit or push. Pixel parity with a running Proton APK, Android-17 GrapheneOS and external QA remain unverified.
