# EVENTS-001-F01 — Proton-inspired event editor presentation

Owner approved making the creation/editing **form only** visually close to Proton, using independently authored Compose components rather than copying Proton GPLv3 code/assets. The pinned Proton 2.34.2 event-form XML was inspected for structure: prominent title, all-day switch, start/end rows with date/time selection and separators, and description below other controls. No Proton graphics, source, assets or external dependency were imported. The scope does not redesign Month/Week/Day or claim pixel-perfect rendered parity.

Changed `apps/calendar-app/src/main/java/app/local/calendar/EventEditor.kt`: X and Save in top action row, larger title, all-day switch retained, compact inline start/end date/time rows and Android platform date/time pickers retained, recurrence label and description below, separators instead of bordered text boxes. Existing accessible tags, date/time selection, validation, cancel and storage behavior preserved. The approved Cancel action stays available below the form. No fake clickable recurrence action was added. `EventEditorLayoutTest.kt` adds an Android-rendered order/toggle/exit regression test separate from the unchanged Gherkin.

Tests were written before the layout change: the focused layout test failed on the prior section order. Final commands from repository root in the existing Android Nix shell:

```sh
./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:lintDebug :design:lintDebug :calendar:assembleDebug
ANDROID_SERIAL=emulator-5580 ./gradlew :calendar:acceptanceTest
```

Results: 26 JVM tests, 5 generator tests, 77 Android tests (49 CAL, 24 revised EVENTS-F01, 3 local storage, 1 editor layout) PASS. Lint: 0 errors, 8 existing update warnings. Existing `parse-gherkin` and generated entrypoints reused; no acceptance runtime replacement, executable external-QA scripts or broad quality/mutation checks. External QA, GrapheneOS 17 and exact rendered Proton parity remain unverified.

Dedicated offline AOSP test AVD `events-f01-test` / emulator-5580 was used for fixtures and stopped afterward. The owner AVD `android-dev` / emulator-5554 was verified and debug APK updated **in place** from `apps/calendar-app/build/outputs/apk/debug/calendar-debug.apk`; firstInstallTime unchanged, install Success, MainActivity launch Status ok / RESUMED. No uninstall, data clear, identity or signing change. Calendar was left open on the running visible owner emulator. No release APK, commit or push.

F01 remains completed against the revised contract with this added presentation check. F02–F07, PERSISTENCE-001's full transfer/failure behavior and REMINDERS-001 remain pending. Earlier F01 checks remain historical; the current 77-test result is stored separately under this task.
