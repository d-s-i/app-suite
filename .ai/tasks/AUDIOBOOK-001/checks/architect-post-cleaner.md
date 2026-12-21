# AUDIOBOOK-001 — Architecture review after Cleaner

**PASS — 37/37 development tests on the normal debug APK.** No architecture correction is justified by this review; no code, tests, build configuration or approved contract changed.

## Inputs and findings

Reviewed root/app instructions, task, specification and AC01–19, F01–F04 Gherkin and matching QA, app and shared-control sources, JVM and Android tests, resolved Gradle dependencies, existing architecture, Coder evidence, and Cleaner final CRAP/DRY/coverage evidence. No configured dedicated architecture/property checks were found.

| Severity | Location | Finding | Action |
|---|---|---|---|
| Info | Gradle and manifest | `:calendar → :design ← :audiobook`, no app-to-app or policy-to-platform edge. Audiobook owns Media3 and private storage; playback service is not exported. | Keep module graph and entrypoints unchanged. |
| Info | Library and playback | `LibraryState` picks the current book from a refreshed snapshot; `PlaybackTransitions` and `BookRules` hold framework-free policy. URI permissions, JSON persistence, session/notification and Media3 callback ordering stay at the app edge. Cleaner split the service startup effect paths without changing this dependency direction. | Keep the local boundaries. JVM examples cover cancellation, refresh, terminal seek and track transitions; no separate property framework justified. |
| Follow-up | `PlaybackService` | Compose/test callers share app-local playback state through the existing companion; failed-start recovery remains unexercised in Cleaner evidence. | Do not widen or replace the interface for this task; targeted future verification can exercise recovery without moving Android ownership. |

## Verification

- PASS — 29 JVM cases, lint, normal debug APK and instrumentation APK build, acceptance generation, and Audiobook debug runtime dependency resolution (`nix develop .#android -c ./gradlew :audiobook:testDebugUnitTest :audiobook:lintDebug :audiobook:assembleDebug :audiobook:assembleDebugAndroidTest :audiobook:generateAcceptance :audiobook:dependencies --configuration debugRuntimeClasspath --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m`).
- BLOCKED — fresh full Android run of the normal APK via AndroidJUnitRunner on verified offline `monorepo-001-test` stopped during F02 when available RAM fell to 2,923,440 KiB (3,000,000 KiB guard). No assertion failure observed before interruption; this is not a full-suite result. The disconnect prevented immediate lock restoration; a separate guarded boot restored and verified `None` and stopped the test AVD. [Run log](architect-post-cleaner-android.txt). Owner AVD was not used for tests or modified.
- NOT RUN / not configured — separate property tests, automatic architecture checks. Module graph, manifest and policy imports reviewed directly.

## Cleaner evidence and release gates

Historical-to-this-review Cleaner test evidence is **37/37 Android** on the unchanged source with an instrumented build. Cleaner measured **106 functions, max CRAP 6, zero above threshold** from the approved single combined Audiobook JaCoCo report; no DRY candidates. This documentation-only review invalidates neither report and did not rerun them. The default build/report and Calendar coverage policy are unchanged.

**Retry (2026-12-21 13:17 UTC): BLOCKED before AVD boot.** The `nix develop .#android` retry timed out without a runner log; an independent check of the unchanged preflight returned exit 1 with 8,347,636 KiB available RAM and 52,320 KiB free swap (requires 5,500,000 and 1,500,000 KiB respectively). No new tests ran, no test AVD or lock setting was changed, and `android-dev` remained running. Request owner approval before any temporary stop; rerun only if both preflight thresholds are then met. 
**Final retry (2026-12-21): PASS.** With owner approval, temporarily stopped `android-dev` without clearing data. The unchanged preflight passed. Ran the full AndroidJUnitRunner suite on the verified offline `monorepo-001-test` with the normal debug APK and no JaCoCo coverage flag: **37/37 passed** in 227.998 s. The guard did not trigger. Restored and verified the test AVD’s initial `None` lock setting, stopped it, restarted `android-dev` (`emulator-5554`), and confirmed Calendar was focused. No APK was installed on the owner AVD during this retry. [Final run log](architect-normal-android-pass.txt).

No independent QA, full mutation run, signing, licensing review or publication was performed. No product/architecture decision is needed for the boundaries reviewed.
