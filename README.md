# app-suite

Android application monorepo for independent Kotlin/Compose apps with shared presentation code. Calendar is the first app; an Audiobook module is also present. Revised EVENTS-001-F01 supports one-time editable timed and inclusive all-day ranges, F02 displays fixed-brand colored monthly event bars and hour-positioned Week/Day chips, date-aligned Week all-day bars and a full Day all-day list, with navigable Month overflow, revised F03 adds unbounded day/week recurrence (honoring any legacy finite rules), F04 adds unbounded free monthly day/ordinal-weekday patterns, F05 supports scoped occurrence/series editing with preserved local overrides and reset consent, and revised F06 offers deletion of one occurrence or the whole series; import/export and reminders are not delivered. F07 time-zone/DST handling is verified in development, not yet in a published release or on the owner's GrapheneOS phone. Target repository: `d-s-i/app-suite`; the original `d-s-i/calendar` is retained, not renamed or deleted. Existing Git history is preserved.

## Repository layout

```text
app-suite/
├── apps/
│   ├── calendar-app/        # :calendar — app, tests, app-specific tools and signing pin
│   └── audiobook-app/       # :audiobook — local player; external QA pending
├── shared/
│   └── design/              # :design — shared theme, colors, actions and icons; no app behavior
├── docs/                    # design reuse, adding apps, release publication
├── .ai/                     # shared task tracking; original task IDs/artifacts preserved
├── gradle/                  # one wrapper for all modules
├── flake.nix / flake.lock    # shared JDK/Android SDK development shell
├── build.gradle.kts         # shared plugin versions
└── settings.gradle.kts      # module registration and repository policy
```

| Module | Guide | Boundary |
| --- | --- | --- |
| `:calendar` | [Calendar build, tests and delivery](apps/calendar-app/README.md) | Own Android identity, data, permissions, version, signing and acceptance tools |
| `:audiobook` | [Audiobook build, tests and status](apps/audiobook-app/README.md) | Independent local player; playback controls under verification, previous 21-case development pass is historical; external QA and release signing pending |
| `:design` | [Reuse the design](docs/design.md) | Shared theme, colors, text/icon actions and icon vocabulary, private-local-use Core presentation libraries; no app navigation, data or signing |

[Add an independent app](docs/adding-apps.md) · [Publish Calendar](docs/publishing-calendar.md) · [Coverage and quality checks](docs/quality.md) · [Architecture](.ai/architecture.md).
Both actual apps use the shared visual vocabulary; this does not imply a generic app framework, CI or multi-app release scheme.

## Build environment

Run commands from this repository root. The **repository-owned**, locked development shell supplies JDK 17, Android SDK platforms 35 and 36, build-tools 35.0.0, AOSP test images and `ANDROID_HOME`:

```sh
nix develop .#android
./gradlew :calendar:assembleDebug :audiobook:assembleDebug
```

Calendar remains at `compileSdk 35`; Audiobook uses `compileSdk 36` for its owner-approved Media3 dependency while retaining `targetSdk 35`. Node and the existing `parse-gherkin` command are also required for acceptance generation. The owner's personal persistent `android-dev` emulator is still started via the canonical `android start` helper in `~/nixos-config/common/android-shell.sh`; its lifecycle is user configuration, not an app build dependency. Use the single checked-in wrapper and pinned versions. No per-app Gradle wrapper, replacement parser, Play services or shared private signing state.

## Verify

```sh
./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance
./gradlew :calendar:lintDebug :design:lintDebug :calendar:assembleDebug
./gradlew :calendar:assembleRelease :calendar:testReleaseArtifact
```

Release commands require the owner's existing external credentials. Run the existing 49 CAL UI acceptance cases, 24 revised EVENTS-F01 cases, six EVENTS-F02 cases, 13 revised EVENTS-F03 cases, seven revised EVENTS-F06 cases, seven local-storage instrumentation tests, seven editor-layout/selection tests and one recurring-month navigation test with `ANDROID_SERIAL=<dedicated-test-serial> ./gradlew :calendar:acceptanceTest` only after following the [Calendar test-device setup](apps/calendar-app/README.md#development-gherkin-acceptance). Do not use the owner emulator for fixtures. After shared changes, verify every actual consuming app (Calendar and Audiobook currently consume `:design`).

## Migration and delivery status

Calendar now lives at `apps/calendar-app/` and is addressed as `:calendar`, not legacy `:app`. Its generator/artifact tools are in `apps/calendar-app/tools/`; the root has no Calendar-specific tools. APK paths and updated delivery commands are in the Calendar guide. Historical task evidence retains the commands/paths actually used at that time; it is not rewritten to pretend those checks ran on the new layout.

Calendar 0.1.1 / code 2 is published in the **public** `d-s-i/app-suite` repository: [release calendar-v0.1.1](https://github.com/d-s-i/app-suite/releases/tag/calendar-v0.1.1). The agent uploaded the verified release APK/checksum with explicit owner authorization; code was committed/pushed by the owner. The owner made the repository public and confirmed installation through Obtainium. No agent phone/GrapheneOS QA or owner checksum comparison is claimed. Coder delivery is closed. Cleaner is complete for the MONOREPO changed-function scope: fresh regression checks pass, the Kotlin/JaCoCo name matcher is corrected and now verified in the deployed canonical commands, and changed functions meet CRAP <=6. Unchanged pre-existing functions still exceed the global threshold and remain documented, not hidden. The extra owner-emulator startup check currently has a hardware-GPU environment warning; no new app code was changed in the final review and no fresh successful owner launch is claimed. See [Cleaner report](.ai/tasks/MONOREPO-001/checks/cleaner.md). [Architecture review](.ai/tasks/MONOREPO-001/checks/architect.md) is complete: module boundaries retained and documented, with no production changes. [Targeted QA](.ai/tasks/MONOREPO-001/qa/report.md) now verifies S02 through real Android Settings/UI and the documented developer guides. Other full scenario executions were intentionally not repeated; owner release feedback is retained without an invented checksum comparison. This is not a blanket fresh S01–S07 or GrapheneOS PASS. Hardener remains not_run. See `.ai/tasks/MONOREPO-001/checks/github-release.md` for the artifact record. Project license remains undefined.
