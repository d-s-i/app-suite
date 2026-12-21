# AUDIOBOOK-001 — Cleaner follow-up

## Status: REVISE — CRAP exceeds 6; Android regression interrupted

Reused the preceding baseline (11 JVM and 36 Android results on the unchanged starting source). Follow-up changes are local and behavior-preserving: `BookRules.kt` contains the pure book-to-track seek plan, chapter presentation selection and transport action decision. `PlayerScreen.kt` and `PlaybackService.kt` consume those rules. `BookRulesTest.kt` exercises chapter source precedence, both seek endpoints, track boundaries and transport actions. No Gherkin, QA procedure, dependency or shared production changes.

Fresh canonical `crap` exit 2: 77 functions measured, 29 above 6 (previously 31/76), max 110. `playerChapters` 42 → 6, `playCommand` 20 → 4, `openAt` 42 → 20; `planBookSeek` scores 2. Three pure rules have 100% measured JVM instruction coverage. `PlaybackService.command` 110 and `PlayerScreen` 56 remain the principal excesses at 0% JVM; `updateNotification` remains 42 and `navigateChapter` 30. Shared `SuiteWheelPicker` (30) and legacy catalog `refresh` (20) are unchanged. Complete inventory: `cleaner-followup-crap.txt`. No code omitted, threshold change or Android coverage added.

`dryer` exit 0 with no candidates; `mutate --scan` exit 0, max 68 sites per file (BookRules), no mutants run. UML diagram and overlay refreshed after regenerating the overlay to replace stale member references.

## Verification and delivery

`./gradlew :audiobook:testDebugUnitTest :audiobook:lintDebug :audiobook:assembleDebug :audiobook:assembleDebugAndroidTest` passed (14/14 JVM cases from fresh coverage run). The Android run was interrupted in PlayerLayoutTest by the memory guard at 2,957,332 KiB available RAM. No completed suite verdict on this source and no evidenced assertion failure; the last 36/36 pass belongs to the preceding source. Only dedicated `monorepo-001-test` was stopped; its original no-lock setting could not be restored after device disconnect and must be checked/restored on its next safe boot. `android-dev` stayed running and untouched, no installation of this unverified revision.

## Baseline retry (2026-12-21)

Retried the same APKs with only the dedicated test AVD subject to the existing guard, leaving `android-dev` running. The guard stopped the test AVD during boot at 774,948 KiB swap free, before instrumentation. No assertion ran; no new verdict, device delivery or source changes. The test AVD lock setting still needs checking/restoring on a safe boot. Previously generated CRAP/DRY/scan evidence remains applicable to the unchanged source; the quality tools were not rerun without a source change.

## Next step

Run the current Android regression with a single dedicated emulator once resources allow, then deliver in place. Owner approval is still needed for a targeted Architect pass (move transition decisions out of Android effects and separate screen state from rendering, with no new module or public contract change), then remeasure Cleaner. Independent QA and publication remain separate.
