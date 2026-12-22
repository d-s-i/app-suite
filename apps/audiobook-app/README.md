# Audiobook (`:audiobook`) — in progress

Independent local MP3/M4A player. The app owns `app.local.audiobook`, private library/progress, media service and file/folder permissions; `:design` supplies shared presentation only. The product is **not released or accepted**. No release-signing credentials have been approved or configured; do not treat a debug APK as a release.

## Library folder (development update)

From the library, open the settings gear at the top right and choose **Dossier de bibliothèque**. For a layout such as `Audiobooks/Livre/piste.mp3`, select `Audiobooks` once. Each direct subfolder with MP3/M4A tracks becomes a separate book; tracks are ordered by filename. The app remembers the folder, checks it at launch, and offers **Actualiser** in Settings. Rescans add newly discovered books without discarding existing entries or their saved positions. Manual file and book-folder imports remain available. This change is not in published 0.1.0.

## Build and tests

JVM coverage: `./gradlew :audiobook:coverage --rerun-tasks` in the Android shell writes JaCoCo XML to `build/reports/jacoco/debug/jacoco.xml` under this app. It does not include Android instrumentation coverage. See the [Cleaner report](../../.ai/tasks/AUDIOBOOK-001/checks/cleaner.md) for the latest CRAP, DRY and Android regression results.

From the repository root in the locked project Android shell:

```sh
nix develop .#android
./gradlew :audiobook:testDebugUnitTest :audiobook:lintDebug :audiobook:assembleDebug
```

Debug APK: `apps/audiobook-app/build/outputs/apk/debug/audiobook-debug.apk`. `:audiobook` compiles against API 36 for owner-approved Media3 1.11.0, targets 35, and retains minSdk 26. The app requests foreground media playback, not network/Play services. Shared visual roles use `:design`. User files are selected with Android's document pickers; no test audio is bundled in the main APK.

Generated development acceptance uses the same canonical APS `parse-gherkin` and Calendar generator utilities, with this app's task-scoped entrypoints and explicit step handlers:

```sh
./gradlew :audiobook:generateAcceptance
ANDROID_SERIAL=<dedicated-offline-AOSP-test-serial> ./gradlew :audiobook:acceptanceTest -PaudiobookAcceptanceFeature=AUDIOBOOK-001-F01
```

The selector also accepts `F02`, `F03`, and `F04`; without a selector all approved cases run. Use only a **dedicated offline AOSP emulator** named `monorepo-001-test`, without Play services, for development fixture tests. Before running `F04` or the whole suite, configure the dedicated AVD through **Android Settings → Security & privacy → Device unlock → Screen lock → Swipe** (no PIN); its default `None` offers no lock screen. Verify lock-screen media controls are allowed. Restore the original `None` setting after the session. The test adapter refuses other AVD names before clearing its dedicated test library. Synthetic, original tone fixtures under `src/androidTest/assets/` are packaged **only in the test APK**; see that folder's README. Real spoken-audio quality and public-GUI QA are separate. No Gherkin source/generated test file should be hand-edited.

Historical pre-seek results: the full **21/21 generated acceptance cases** plus two layout checks passed on the dedicated API-35 AVD with temporary Swipe lock. The owner subsequently requested a **seekable timeline** (tap/drag and accessible progress adjustment, while retaining ±15-second controls). The timeline's mapping unit test and targeted Android checks for pre-play, paused and playing seeks, including navigation across folder tracks, passed **before** the last end-of-book correction. A failing endpoint check exposed ExoPlayer's 1-ms clamp (04:59 displayed at the 05:00 end); the follow-up code change now builds/tests/lints but its on-device endpoint regression and the full 21-case suite have **not** been rerun because host swap fell below the safe test-AVD threshold. Do not count the historical pass as acceptance of the changed source. A subsequent owner request changed the **right-hand time to total book duration** and made the full ±15-second icon/caption target and pre-play skips operable. The current source passes **8 JVM tests**, lint, debug build and Android-test compilation; **no fresh Android instrumentation** was run after this change because the host lacked safe swap headroom for a second emulator. The subsequent speed-control refinement shows only the current multiplier. On the owner's 320dp `android-dev` the previous adaptive row placed it below +15 s; the owner explicitly requested it **beside +15 s even there**, without a border. Previous/next chapter actions are now grouped around the chapter title above the timeline, leaving the transport row for back 15 s, centered Play/Pause, forward 15 s and the small multiplier at its right. This app-specific compact media control uses Proton Core typography and shared theme colors with a 48dp minimum touch target; the eight choices still use shared `SuiteTextAction`. No new icon or dependency was added. This latest source builds/lints and its Android tests compile, but device UI regression has not been rerun with the limited swap headroom. The existing F02-S05/S06 Gherkin and QA still assert *remaining time* and conflict with the new explicit owner decision: a Specifier revision is required before claiming acceptance. The Gherkin/public-QA procedure also needs a scenario for timeline seeking. The latest debug APK was installed in place on `android-dev` for manual owner inspection, without data removal; that installation does not verify the end-of-book fix, the new skips or the compact speed control. Real audible output, a genuine phone reboot and public-GUI QA remain separate; the app is not published, signed for release or GrapheneOS-verified.

Owner emulator `android-dev` is for non-destructive in-place delivery only, not for test fixtures. Start it with the canonical `android start` helper when stopped, confirm its AVD name and live serial, install with `adb -s <owner-serial> install -r apps/audiobook-app/build/outputs/apk/debug/audiobook-debug.apk`, and leave Calendar open as required by repository instructions. Never clear or uninstall owner data to work around an update failure.

Media3 ExoPlayer/metadata is part of Audiobook only. See the [app-suite application license](../../LICENSE.md) and [Proton Core provenance](../../shared/design/THIRD_PARTY_ICONS.md). Preserve upstream notices and verify the corresponding source before distributing affected APKs.
