# Hardener Report — AUDIOBOOK-001

## Status

**PASS for the scoped mutation campaign.** The 18 selected mutations were all killed across the final snapshots. The earlier recovery and S19 verification is retained below. CRAP/DRY still need Cleaner refresh after the earlier production fix.

## Baseline

- Unit tests — PASS (29 JVM tests, unchanged suite); build — PASS (`:audiobook:testDebugUnitTest :audiobook:assembleDebug :audiobook:assembleDebugAndroidTest`, using `nix develop .#android`).
- Acceptance tests — FAIL / interrupted. S19 failed before any app identity assertion: the Launcher3 drawer did not open on the current 1080×1920 dedicated AVD. The memory guard then stopped the full suite during F03 at 2,941,828 KiB available RAM. S19 reproduced in isolation. [Full baseline](hardener-baseline-android.txt) · [S19 retry](hardener-baseline-s19.txt). This predates the diagnostic test and does not establish a launcher branding defect. No assertions were changed. The dedicated AVD lock was restored and verified after the focused runs; `android-dev` was not stopped or modified.

## Source mutation

- Canonical `mutate --verbose --max-workers 1`; host profile 1 worker, 100% CPU quota, 3 GiB cap, no swap in the mutation scope. Validated filters with `--scan`: `--lines 22,33,116,119,120` for `BookRules.kt` (`skippedSavedBook`, `resumePosition`, `planBookSeek`); `--lines 19,20` for `PlaybackTransitions.kt` (`trackCompleted`). No whole-module run.
- Test command: root Gradle `:audiobook:testDebugUnitTest --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m` in the locked Android shell. Worker-only preparation made the symlinked root settings and Audiobook build configuration local to the tool-created worker so the correct Kotlin source was compiled. The first BookRules setup exited 2 because the helper rejected the unmutated worker baseline; no outcomes counted. The corrected helper permits that baseline. Coverage command was `nix develop .#android -c ./gradlew :audiobook:coverage --rerun-tasks --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m`. The first valid BookRules run reused fresh JVM coverage from the transition campaign; the final differential run generated it again.
- Full selected runs used `--mutate-all`. The differential run used `--since-last-run --lines 33,120`, reran both survivors, and retained the other killed outcomes. Final: 18 unique mutants, 18 killed, 0 surviving, 0 equivalent, 0 timeouts, 0 unmeasured within the selected scope; 79 other detected sites in the two files deliberately not executed. Scoped score 100%, not a module score. [Transitions](hardener-mutation-transitions.txt) · [Initial BookRules](hardener-mutation-initial.txt) · [Final BookRules](hardener-mutation-final.txt). Snapshots: `.metrics/mutate/app.local.audiobook.*.edn`.
- Final JVM: 30/30. Android 38/38 is the earlier full normal-APK run on the same production code; not rerun for the JVM-only test addition. No configured Gherkin mutation or property run. CRAP/DRY and UML quality overlay not refreshed in this campaign; Cleaner must remeasure combined coverage and quality after the earlier production fix.

## Surviving mutants

| Location | Mutation | Classification | Action |
|---|---|---|---|
| `BookRules.kt:33` | `duration > 0` → `duration > 1` | Missing smallest-positive-duration boundary | Added a JVM assertion that an ended 1 ms book resumes at zero. Killed on retry. |
| `BookRules.kt:120` | `book.duration > 0` → `book.duration > 1` | Missing smallest-positive-duration boundary | Same regression test verifies the exact end seek for a 1 ms book. Killed on retry. |

No production code changed during the mutation campaign.

## Changes made

- The [diagnostic test draft](hardener-recovery-test.kt.txt) compiled and ran on offline `monorepo-001-test`. A controlled test-app speed setting rejected by Media3 triggered the real service-start recovery. The test confirmed playback stopped, the notification disappeared, and the saved position remained 60,000 ms. It failed because the persisted book no longer had `missing=true` after service teardown. [Targeted test output](hardener-recovery-android.txt).
- `recoverFailedStart` saves a copy marked missing, but retains the original in-memory book; `onDestroy()` then saves that original again. The diagnostic reads the final catalog state, not the intermediate write. The draft is preserved in checks and is not included in the standard suite; no existing test or production source changed.
- Authorized follow-up: `PlaybackService.kt` preserves the most recently saved position when marking the book missing, then detaches the book so teardown cannot overwrite it. `onDestroy` only saves when a book is attached. The diagnostic was promoted unchanged to `PlaybackRecoveryTest.kt` in `src/androidTest`.
- Final focused test — PASS (1/1) on verified offline `monorepo-001-test`; lock restored to None. JVM suite (29 tests), lint and both debug APK builds passed. [Focused result](hardener-recovery-fixed-android.txt). Normal debug APK installed in place on verified `android-dev` (`emulator-5554`), original first-install time unchanged, Calendar foreground confirmed.
- The full Android suite was not rerun after this focused change; the known S19 baseline failure remains to address without relaxing assertions. The prior quality reports are historical for the changed production source; Cleaner must refresh them, using the approved combined JVM and Android procedure for CRAP. No QA or mutation verdict.
- S19 follow-up: changed only the launcher swipe in `AudiobookSteps.kt` to start in the lower workspace, above system navigation, using display-relative coordinates. Existing drawer, name and icon assertions are unchanged. JVM command and test APK build succeeded; the dedicated AVD was stopped during boot by the swap guard (737,516 KiB free). No S19 result on the changed test. `android-dev` stayed running during that attempt.
- Authorized single-AVD retry: [S19 1/1](hardener-s19-fixed-android.txt) and [full Android 38/38](hardener-full-android.txt) on the normal debug APK. No guard triggered. The original None lock setting was restored and verified, the test AVD stopped, and `android-dev` restarted without data clearing or reinstallation, with Calendar focused. The scoped mutation campaign remains to run; prior combined coverage and quality checks are stale after the recovery fix.
