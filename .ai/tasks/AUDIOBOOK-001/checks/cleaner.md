# Cleaner Report — AUDIOBOOK-001

## Status: REVISE — full-scope CRAP exceeds 6

Canonical `crap` produced a fresh report (exit 2, 76 measured functions, 31 above threshold). Scope is `apps/audiobook-app/src/main` plus the directly affected shared `SuiteWheelPicker.kt`. The new `:audiobook:coverage` Gradle task uses JaCoCo 0.8.13 and all compiled Audiobook/design classes; XML at `apps/audiobook-app/build/reports/jacoco/debug/jacoco.xml`. This is JVM instruction coverage, not Android UI coverage. The complete function inventory with scores is in `cleaner-crap.txt`; no exclusions or threshold changes.

## Next step

Request owner approval for a focused Architect pass: separate playback transition/command decisions from the Android `PlaybackService` effects and Compose screen state from rendering, keeping module graph, public UI, and player behavior unchanged. Decide whether JVM-only coverage must remain the sole CRAP input for Android-specific functions. No Android coverage or architecture change was approved or attempted here. Rerun Cleaner afterward; QA remains separate.

## Changes made

- `apps/audiobook-app/build.gradle.kts` — added the JaCoCo report using the existing Gradle runner.
- `PlayerScreen.kt`, `PlayerTimeline.kt` — separated chapter, transport, artwork and timeline presentation/gesture code. `PlayerScreen` CRAP 930 → 56.
- `MainActivity.kt`, `LibraryContents.kt` — separated library presentation and consolidated picker import handling. Removed an unread polling counter while retaining catalog refresh. `AudiobookApp` CRAP 420 → 30.
- `PlaybackService.kt`, `BookRules.kt`, `BookRulesTest.kt` — extracted opening, track completion, seek and chapter command responsibilities; tested pure routing, resume and chapter boundary rules. `command` CRAP 506 → 110; `onStartCommand` 132 → 20. The three added rules have 100% measured JVM instruction coverage (CRAP 5, 3 and 4).
- `dryer` exit 0, no duplicate candidates. `mutate --scan` exit 0, maximum 66 sites in a file (PlaybackService, down from 91). No mutants ran. UML diagram refreshed; `uml-quality` updated the overlay, not a mutation verdict.

## Verification

Baseline JVM/build PASS (8 unit cases), Android baseline 36/36. Final `./gradlew :audiobook:testDebugUnitTest :audiobook:lintDebug :audiobook:assembleDebug :audiobook:assembleDebugAndroidTest` PASS with 11 JVM cases. Final direct AndroidJUnitRunner execution on dedicated offline `monorepo-001-test`, `emulator-5588`: 36/36 (`cleaner-android.txt`); lock setting restored, test AVD stopped. No feature, scenario, QA, permission or shared production changes. APK debug installed in place on verified owner `android-dev` (`emulator-5554`); Audiobooks and Calendar launched successfully, Calendar left foreground. No owner fixtures or data clear.

## Remaining issues

- Highest residuals: `PlaybackService.command` 110, `PlayerScreen` 56, `PlaybackService.openAt` / `updateNotification` / `playerChapters` 42, `navigateChapter` / `AudiobookApp` 30. All have 0% JVM instruction coverage; the green Android suite does not enter these counters. Legacy catalog `refresh` (20) and `displayName` (12) remain unchanged; full report distinguishes function and namespace. Shared picker remains unchanged at 30.
- No test failures or missing tooling. Useful hardening targets are the extracted routing and chapter bounds; the scan is not a mutation score. Independent QA, physical reboot/audible playback and release review remain outstanding.
