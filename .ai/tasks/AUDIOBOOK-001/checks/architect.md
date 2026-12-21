# Architect — AUDIOBOOK-001

**BLOCKED on current-source Android development acceptance.** Approved architecture changes are implemented; JVM, lint and APK builds pass. This is not a Cleaner verdict or external QA.

## Inputs and findings

Reviewed the approved task, AC-AUDIOBOOK-01–19, F01–F04 Gherkin/QA, current Kotlin/Gradle and test sources, architecture notes, `coder-f01-f04.md`, the revised development evidence, and `cleaner-app.md` with its JVM-only CRAP/DRY reports. Both apps consume presentation-only `:design`; no reverse app edge or reason for a new module. The issues were app-local: selection and import outcome were coupled to Compose/picker callbacks, and book/track transitions to the service effects.

| Location | Boundary added | Preserved contract |
|---|---|---|
| `LibraryState.kt` / `MainActivity.kt` | Framework-free selection by ID, refreshed snapshot and explicit cancel/success/failure results. Compose supplies the actual URI callback. | Cancel leaves state unchanged; permissions → import → refresh stay at the Android boundary; original exception message or fallback; refresh retains selection and import error. No new import side effects or rollback. |
| `PlaybackTransitions.kt` / `PlaybackService.kt` / `BookRules.kt` | Framework-free opening, track-completion and seek-resume decisions. A shared track offset rule backs timeline and folder navigation. | `save → detach old book → clear Media3 → attach new book → seek → play` kept in service to tolerate Media3 callbacks. Pause/continue decision still follows seek; finish and notification ordering unchanged. Android session, notification, persistence and existing companion state remain at the edge. |

No dependency, public signature, persistence format, shared picker or approved behavior changes. Seven new focused JVM tests in `LibraryStateTest.kt` and `PlaybackTransitionsTest.kt`. No property or architecture-check task configured; reviewed Gradle edges and framework-free policy imports directly. Cases explicitly cover the finite transition alternatives; no new property-test framework.

## Verification

- PASS: `nix develop .#android -c ./gradlew :audiobook:testDebugUnitTest :audiobook:lintDebug :audiobook:assembleDebug :audiobook:assembleDebugAndroidTest :audiobook:generateAcceptance --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m` — 28/28 JVM tests, lint, both debug APKs and generation. No acceptance assertions changed.
- BLOCKED: existing dedicated offline `monorepo-001-test` preflight exited 1 before AVD boot. Available memory 8,080,300 KiB; swap free 944,780 KiB vs 1,500,000 KiB required. No instrumentation ran, no assertion failure observed. Previous full pass is historical; check and restore the pending original `None` lock setting at the next safe test AVD boot. Do not use owner AVD as substitute.
- Delivery: in-place `adb install -r` succeeded on verified `android-dev` (`emulator-5554`), original first-install time unchanged, Calendar launch succeeded and its window was focused. No data wipe or owner instrumentation. No signing/publication or independent QA.

## Cleaner and coverage

Prior CRAP/DRY/scan/overlay evidence is stale (historical: 95 functions, 20 over 6, max 30). Architect did not rerun these. Run `/cleaner AUDIOBOOK-001` on the new source with the same full scope and JVM-only policy, including the shared `SuiteWheelPicker` (unchanged, last measured 30; verify both apps if later touched). Platform functions to examine in the new report include `AudiobookApp`/import callback, `BookCatalog.refresh`/`displayName`, timeline gestures, `PlaybackService.onStartCommand`, `openBook`, `finishTrack`, `loadTrack`, seek restoration and notification/session updates. The previous report measured their predecessors at 0% JVM; these are not fresh scores. 

If real device coverage is needed, request separate approval: collect JVM and dedicated instrumentation execution data from one compatible debug build, verify JaCoCo class IDs and that both runs contribute real counters, generate **one** JaCoCo XML (including shared classes), and confirm the canonical reader resolves each Kotlin function unambiguously. Do not add a competing XML, exclude source, change the threshold or count Android execution before this works. Not implemented.
