# MUSIC-001-F05 — Coder verification

## Implementation

Implemented the F05 local-audiobook workflow in `:music` using the existing Music ExoPlayer/service/session and the existing Music Gherkin parser, generator and UI test-step runtime. No new module or runtime dependency was added. F05 assets are in the Android-test source set only.

## Files changed for F05

- `apps/music-app/src/main/java/app/local/music/AudiobookRules.kt` — folder grouping, incremental track reconciliation, status, chapter/timeline and speed rules.
- `apps/music-app/src/main/java/app/local/music/AudiobookCatalog.kt` — persisted `Audiobooks/` tree, metadata index, per-book resume anchor and speed.
- `apps/music-app/src/main/java/app/local/music/AudiobookScreens.kt` — bottom navigation, audiobook library/status filters, details, mini-player and reader.
- `apps/music-app/src/main/java/app/local/music/MusicPlaybackService.kt` — single ExoPlayer/media session dispatching music or audiobook transport.
- `apps/music-app/src/main/java/app/local/music/MusicSessionControls.kt` — dynamic music/book notification metadata and previous/next actions.
- `apps/music-app/src/main/java/app/local/music/MainActivity.kt` and `MusicLibraryScreen.kt` — Flow library routing and footer state.
- `apps/music-app/src/test/java/app/local/music/AudiobookRulesTest.kt` — focused pure-rule tests.
- `apps/music-app/src/androidTest/java/app/local/music/acceptance/MusicSteps.kt` — F05 public-UI development handlers and isolated AVD fixtures.
- `apps/music-app/src/androidTest/assets/F05/` — synthetic test-only MP3/M4A and cover fixture.
- `apps/music-app/tools/generate-acceptance.mjs`, `apps/music-app/build.gradle.kts` — reuse existing pipeline and add F05 selection.
- `apps/music-app/README.md` — F05 build/acceptance commands and fixture scope.
- Generated acceptance: `.ai/tasks/MUSIC-001/acceptance/generated/MUSIC001F05AcceptanceTest.kt`.

## Verification

- `:music:testDebugUnitTest` — PASS, 40 tests, 0 failures.
- `:music:lintDebug` — PASS.
- `:music:assembleDebug` — PASS.
- `:music:generateAcceptance` — PASS; F01–F05 generated with the existing parser/generator.
- `:music:assembleDebugAndroidTest` — PASS; generated F05 class and step handlers compile.
- `git diff --check` — PASS.
- `:music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05` — NOT RUN: no safe dedicated test-device headroom. The owner emulator was not used. Booting `monorepo-001-test` drove host swap to approximately 120 KiB free; the emulator was stopped before any fixture/test command. After stopping it, host swap remained near exhaustion. This is an environment block, not a product test result.
- After the owner explicitly requested it, the debug APK was installed in place on the persistent `android-dev` AVD (`emulator-5554`) with the canonical `android install …music-debug.apk` helper and Flow was launched as `app.local.music/.MainActivity`. Install succeeded and `dumpsys window` confirmed Flow had focus. No uninstall, data clear, wipe or release signing occurred. This is delivery/manual launch only; it does not replace acceptance, external QA, audible output or the real reboot check.

## Ajustement de la navigation inférieure

Sur demande du propriétaire : deux onglets avec icônes propres à Flow et libellés en dessous (« Musique », « Livres »). S25 vérifie la disposition et la sélection. Génération, tests JVM, lint, APK debug et compilation des tests Android réussis ; S25 non exécuté sur l’AVD de test. APK debug installé en place sur `android-dev` (`emulator-5554`), lancement de Flow vérifié, puis Calendar remis au premier plan. La lecture et le rendu des onglets n’ont pas fait l’objet d’une nouvelle QA.

## Next step

Retry only on `monorepo-001-test` when the host has safe memory/swap headroom, using `ANDROID_SERIAL=<live dedicated serial> ./gradlew --offline :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05`. External QA S24 still requires an actual dedicated-AVD reboot; the development S24 step recreates the Activity/service as a deterministic process-persistence surrogate.
