# Calendar

Personal, offline Android calendar for GrapheneOS. Current implementation: month/week/day views (CAL-001) plus the revised EVENTS-001-F01 slice: create one-time timed events (default mode, initialized to 08:00–09:00 as approved by the owner) or all-day ranges with an inclusive end; timed ranges have an editable end (initially +1 hour after the chosen start) via +, preserve them in app-private local storage, and inspect details. EVENTS-001-F02 now renders saved timed events as fixed-brand colored, hour-positioned Week/Day chips (overlaps in separate lanes), keeps a scrollable all-day list in Day and a scrollable date-aligned all-day header with spanning multiday bars in Week, and uses continuous rounded Month bars with one visible title per weekly multiday span plus a per-date `+N` overflow route to the full Day list. EVENTS-001-F03 adds persistent unbounded recurrence every positive X days/weeks (legacy saved date/count limits remain honored); occurrence ends retain the selected elapsed duration. EVENTS-001-F04 adds unbounded free monthly recurrence on a numbered day or ordinal/last weekday, clamps missing targets without drifting and anchors the interval on the first eligible occurrence; all-day ranges retain their inclusive date span. EVENTS-001-F05 supports one-time, one-occurrence, whole-series and this-and-future editing: local field overrides inherit other fields; structural series edits require confirmation before resetting affected overrides and cancellations, while unbounded new rules continue and legacy finite bounds remain saved. Revised EVENTS-001-F06 confirms deletion of an event/whole series or only one recurring occurrence, with no future deletion scope. EVENTS-001-F07 retains each timed event's creation/origin zone and elapsed duration while Month/Week/Day/details project its instant into the current phone zone; all-day dates stay literal, a spring gap shifts its occurrence without changing the requested recurrence clock, and autumn-fold ends keep the chosen later instant. The editor uses an original Compose arrangement inspired by Proton's form structure: top X/Save, wrap-content "Add a title" field and Proton Core icon/text rows (locally integrated GPLv3+ resources), all-day switch, inline start/end date-time values without separate field labels or chevrons, with populated right-aligned 24-hour values; touching a date opens Android's platform date picker and touching an hour opens an original two-ring 1–24-hour dial (24 selects midnight) followed by a minute dial (exact 00–59 entry also available), a compact `Every [number] Day/Week` recurrence row (default: no repeat) with two reusable Proton-themed inline controls: glide vertically on the number for 1–31 days or 1–5 weeks, or directly on Day/Week to switch units; tapping either selector (and the monthly pattern/day/ordinal/weekday selectors) opens the same Proton-colored choice popup with a centered, snap-scrolling selected value: touching a popup row applies and closes immediately, whereas scrolling alone waits for Select (or Cancel), while swipes stay inline and never open a popup or keyboard, with accessible adjustable semantics, the same Core body typography for `Every` and both values, matched baselines, 8dp gaps and aligned 12dp inner insets; the compact 64dp number and readable 96dp unit stay transparent at rest and gain a subtle secondary background/accent outline only while dragging, and description below. Selecting Month exposes an unrestricted positive numeric month interval and freely chosen numbered day or ordinal/last weekday controls (stacked at larger font scales); no new-series ending control is shown. Date/time rows now use 14sp by owner preference and dates wrap rather than clipping at larger font scales. Current-year dates omit the year; other-year dates retain it. Five original Proton Core 36.2.0 icons (including the 24dp toolbar + in a 48dp touch target) are bundled from `:design` for owner-authorized local use only; their attribution/license and pre-publication warning are in [`shared/design/THIRD_PARTY_ICONS.md`](../../shared/design/THIRD_PARTY_ICONS.md). The read-only event sheet now shows the full localized written date on its own line, the saved time range (or All day) on the next, then the optional recurrence on a third line, all alongside one continuous brand-colored bar; an optional description gets its own icon-led section. It hides blank descriptions, draws no rule between the event title and date, and places accessible 48dp Back/Edit/Delete icon actions above the scrollable information without a dividing line below them (reusing Proton Core icon resources already in the existing dependency). The details sheet does not print a time-zone label (the saved origin zone remains in event data and the editor); it does not invent reminder information. Reminder configuration and delivery remain separate REMINDERS-001 work. The colored event renderers are selectively adapted from Proton Calendar's GPL-3.0-or-later MonthView and Apache-2.0 WeekView design for private local use only; provenance is in [`THIRD_PARTY_PROTON_RENDERING.md`](THIRD_PARTY_PROTON_RENDERING.md). The complete upstream screen code was not imported, and exact rendered parity is not established. One-time edit now follows a saved default one-hour end when the start moves and proposes a one-hour end on all-day→timed conversion, preserving the event ID. Reminder controls are not implemented. System Back from Day opens its containing Month; the expansion arrow/dropdown is removed. Hour labels remain complete at enlarged fonts/fractional densities; localized month headings have a capital initial. Reminder delivery and synchronization are not implemented.

Kotlin + Compose UI/Foundation; the platform theme and light/dark semantic resources now come from owner-approved **private-local-only** Proton Core `presentation:36.2.0` and `presentation-compose:36.2.0` via `:design` (and their MaterialComponents/Compose dependencies). Calendar's independent screens use Core's actual Compose theme and real `ProtonTextButton` through a shared action adapter; the shared `SuiteWheelPicker` provides draggable choices for recurrence without importing Proton Calendar's separate recurrence screen. Proton Calendar's complete screens are not imported. No Google Play services, calendar access or network permission. Proton Calendar Android 2.34.2 is the inspected UI reference; the five existing locally authorized Proton Core icons remain bundled. Do not commit, push or distribute APKs containing the GPLv3-or-later Core library/icons until publication obligations for both apps are reviewed. Exact rendered parity is not established.

## Module boundaries

- `src/main/`: Calendar activity, environment adapter, date logic and Compose views.
- `src/test/`: deterministic JVM unit tests.
- `src/androidTest/`: regex-driven Compose acceptance step handlers.
- `tools/`: the existing Node-built-in acceptance generator, its tests and release-artifact tests. These are Calendar-specific, not shared tooling.
- `release-certificate.sha256`: public certificate pin only.
- `build.gradle.kts`: Calendar identity, versions, dependencies, signing and verification tasks.

Calendar consumes `implementation(project(":design"))` and imports the public `SuiteColors` palette and four original Proton Core vector resources from [`shared/design`](../../shared/design/). Calendar's date/navigation/measurement logic is not shared. See [design reuse](../../docs/design.md).
Task sources and evidence stay at repository-root `.ai/tasks/`, without copies inside the app. CAL-001 acceptance is `.feature` → existing `parse-gherkin` IR → this app's `tools/generate-acceptance.mjs` → `.ai/tasks/CAL-001/acceptance/generated/` → real Compose UI and explicit regex handlers. Generated files must not be hand-edited.

## Build

**All commands below run from the app-suite repository root**, not this directory. Use its single wrapper. Requires JDK 17, SDK platform 35/build-tools 35.0.0 and `ANDROID_HOME` or a local `sdk.dir`; see the [root environment guide](../../README.md#build-environment).

```sh
./gradlew :calendar:assembleDebug
```

Debug APK: `apps/calendar-app/build/outputs/apk/debug/calendar-debug.apk`. Keep this development signature on the owner emulator; it is distinct from the release signature. Gradle project name `calendar` determines the APK basename, not the physical `calendar-app` folder.

### Signed release for GitHub / Obtainium

```sh
./gradlew :calendar:assembleRelease
./gradlew :calendar:testReleaseArtifact
```

Signed APK: `apps/calendar-app/build/outputs/apk/release/calendar-release.apk`. Publish this APK in `d-s-i/app-suite`, never a private signing file. Follow the [publication checklist](../../docs/publishing-calendar.md). The owner confirmed installation through Obtainium from the published app-suite release; this is owner feedback, not agent phone QA.

Keep application ID `app.local.calendar` and the existing release key. The published release is 0.1.1 / code 2 (`calendar-v0.1.1`). For the next update, choose an approved higher `versionCode` than every release being replaced, with the matching `versionName`.

The owner-approved key is PKCS12, alias `calendar-release`, RSA-4096, 10,000-day certificate validity. Private state remains outside Git and the Nix store:

- `~/.local/share/calendar-signing/calendar-release.p12`
- `~/.local/share/calendar-signing/calendar-release.password`

Directory mode 0700; key/password 0600. Back up the **whole directory** securely, preferably encrypted on a separate offline device. No external backup is verified. Never upload credentials to GitHub, release assets, logs or chat. `CALENDAR_SIGNING_DIR` selects a restored directory with these filenames. Missing credentials explicitly fail release packaging; no replacement key or debug-signing fallback.

`apps/calendar-app/release-certificate.sha256` is only the public certificate fingerprint and is safe to commit. The existing artifact tests use SDK tools to verify that pin, non-debuggability, application ID and debug/release signature separation.

A release cannot replace a debug-signed installation with the same app ID. Never uninstall, clear data, change identity or regenerate keys as an automatic workaround. First phone installation should use release; owner emulator development continues with debug.

Compile/target SDK 35, minSdk 26 (`java.time`). Development tests use API 35, **not** the owner's Android-17 GrapheneOS phone. Older Android and Android 17 remain unverified. The platform Android theme is not a Material dependency.

## Verify

```sh
./gradlew :calendar:testDebugUnitTest
./gradlew :calendar:testAcceptanceGenerator
./gradlew :calendar:lintDebug :design:lintDebug
```

Unit tests cover dates, readable event details, localization, hour formats and navigation. Lint correctness errors remain fatal; dependency/SDK-update advisories remain warnings. See [coverage and quality checks](../../docs/quality.md) for `:calendar:coverage --rerun-tasks`, measured scope, the tested canonical Kotlin reader fix and remaining global threshold findings.

### Development Gherkin acceptance

Requires Node (built-ins only), existing `parse-gherkin` and a connected **dedicated offline AOSP test device** without Play services, airplane mode enabled and Wi-Fi disabled. Do not apply fixtures to the owner's phone or persistent emulator.

```sh
./gradlew :calendar:generateAcceptance
ANDROID_SERIAL=<test-serial> ./gradlew :calendar:acceptanceTest
ANDROID_SERIAL=<test-serial> ./gradlew :calendar:acceptanceTest -PacceptanceFeature=CAL-001-F01
```

Feature selectors: `CAL-001-F01`, `CAL-001-F02`, `CAL-001-F03`, `EVENTS-001-F01`, `EVENTS-001-F02`, `EVENTS-001-F03`, `EVENTS-001-F04`, `EVENTS-001-F05`, `EVENTS-001-F06` and `EVENTS-001-F07`; without a selector, 49 CAL cases, 24 revised EVENTS-F01 cases, six EVENTS-F02 cases, 13 revised EVENTS-F03 cases, 15 EVENTS-F04 cases, 19 EVENTS-F05 cases, seven revised EVENTS-F06 cases, 22 EVENTS-F07 cases, 15 local-storage instrumentation tests, 11 editor-layout/selection tests, 14 visual month/week/timed/details/edit navigation tests and one Core-theme color test run (196 tests total). The previous 16 F01 cases are historical, not validation of the revised contract. F01–F07 of EVENTS are implemented in development (including the owner-revised unbounded F05/F07 scenarios); external phone QA and a new public release remain separate. The hour-label matrix uses density 2.75 and font scales 1.0/1.6. Give the dedicated test device a phone-sized physical viewport (verified: 1080×2400 at 440 dpi):

```sh
adb -s <test-serial> shell wm size 1080x2400
adb -s <test-serial> shell wm density 440
```

Clock/locale/hour format and density/font-scale inputs are injected at the real UI environment boundary. Actions/assertions operate on rendered Compose content, geometry and pixels. This is **not** external Settings/GrapheneOS QA or rendered Proton parity. The public-GUI QA procedure remains at `.ai/tasks/CAL-001/qa/procedure.md`; its execution is not implied by these tests.

For PERSISTENCE-001 F01, run `ANDROID_SERIAL=<test-serial> ./gradlew :calendar:acceptanceTest -PacceptanceFeature=PERSISTENCE-001-F01`. The existing generator reads `local-data.feature` and emits entrypoints under `.ai/tasks/PERSISTENCE-001/acceptance/generated/`; `PersistenceSteps.kt` drives S01/S04 through Compose using an isolated SQLite file across activity launches. S13 drives the reminder editor, activity relaunch, and export/import into a separate empty test database through the existing file-picker boundary. S02/S03 remain skipped because reboot and APK replacement terminate instrumentation. An exit code of zero is not full F01 verification. See the task's `checks/` for the separate S03 debug upgrade result.

For PERSISTENCE-001 F02, run `ANDROID_SERIAL=<test-serial> ./gradlew :calendar:acceptanceTest -PacceptanceFeature=PERSISTENCE-001-F02`. The same generator consumes `manual-transfer.feature`; `TransferSteps.kt` uses Compose and isolated SQLite databases with the file picker boundary backed by local files. This is not a two-device public QA run.

For PERSISTENCE-001 F03, run `ANDROID_SERIAL=<test-serial> ./gradlew :calendar:acceptanceTest -PacceptanceFeature=PERSISTENCE-001-F03`. `FailureSteps.kt` uses a private, isolated SQLite fixture and injects write failures at the Calendar storage boundary; it also checks that unreadable fixture bytes stay intact. These development tests do not establish or verify a real device-wide storage failure.

Reports: `apps/calendar-app/build/test-results/`, `apps/calendar-app/build/reports/androidTests/`, `apps/calendar-app/build/reports/lint-results-debug.html`. Historical evidence remains under `.ai/tasks/CAL-001/checks/`; current migration evidence under `.ai/tasks/MONOREPO-001/checks/`.

For REMINDERS-001 F01, run `ANDROID_SERIAL=<test-serial> ./gradlew :calendar:acceptanceTest -PacceptanceFeature=REMINDERS-001-F01`. Calendar's event editor now saves multiple distinct reminder choices; a reminder change made from an occurrence applies to the whole series. SQLite schema v8 adds choices without assigning them to existing events. `.calbackup` v2 carries configured reminders; backups with no reminders still use v1, and both versions can be imported. F01 configures choices only; it does not schedule or deliver notifications.

For REMINDERS-001 F02, use the existing selector `-PacceptanceFeature=REMINDERS-001-F02`. S03 and S05 run in the normal suite on the dedicated offline `events-001-f07-test` AOSP AVD. S05 observes Android's lock-screen accessibility tree through the full delivery window and checks the Android alert event log; it does not measure physical sound or vibration. S04 is deliberately skipped unless staged: revoking either permission during instrumentation can terminate Calendar and the test process with it.

To run the two generated S04 cases, install both debug APKs on the **disposable offline AVD only** and run one case per instrumentation invocation. These commands reuse the same generated Kotlin and AndroidJUnitRunner. Only the initial denial is staged by the host; the test uses Calendar and Android Settings for the grant.

```sh
export ANDROID_SERIAL=<dedicated-test-serial>
test "$(adb emu avd name | tr -d '\r' | head -n 1)" = events-001-f07-test || exit 1
./gradlew :calendar:assembleDebug :calendar:assembleDebugAndroidTest --offline
adb install -r apps/calendar-app/build/outputs/apk/debug/calendar-debug.apk
adb install -r apps/calendar-app/build/outputs/apk/androidTest/debug/calendar-debug-androidTest.apk
runner=app.local.calendar.test/androidx.test.runner.AndroidJUnitRunner
suite=app.local.calendar.acceptance.REMINDERS001F02AcceptanceTest
app=app.local.calendar
adb shell cmd appops set --uid "$app" SCHEDULE_EXACT_ALARM allow
adb shell pm revoke "$app" android.permission.POST_NOTIFICATIONS
adb shell am instrument -w -e class "${suite}#REMINDERS001S04_row1" -e reminderAccessFixture notifications "$runner"
adb shell pm grant "$app" android.permission.POST_NOTIFICATIONS
adb shell cmd appops set --uid "$app" SCHEDULE_EXACT_ALARM deny
adb shell am instrument -w -e class "${suite}#REMINDERS001S04_row2" -e reminderAccessFixture exact-alarms "$runner"
```

Require `OK (1 test)` in **each** instrumentation result; `adb` exit zero alone does not establish a pass. Discard the fixture after the run. Do not apply these commands to `android-dev` or to the owner's phone.

For REMINDERS-001 F03, run `ANDROID_SERIAL=<test-serial> ./gradlew :calendar:acceptanceTest -PacceptanceFeature=REMINDERS-001-F03 --offline` on the disposable offline `events-001-f07-test` AVD. The generator emits eight cases from `lifecycle.feature`. Add `-Pandroid.testInstrumentationRunnerArguments.reminderDeviceClock=true` to exercise S06, S07, S09 and the S08 move row. This changes the device clock and time zone and skips only the gaps between observation windows; start from a clean disposable fixture and discard it after the run. Never use this option on the owner emulator or phone. To run S08 move without changing the clock, use `-Pandroid.testInstrumentationRunnerArguments.reminderLongWindow=true` instead. S11 remains skipped by instrumentation because reboot stops its process; see the F03 report for the separate restart experiment. These development tests are not public QA.

## Owner emulator delivery

Discover live serials using `adb devices -l` and confirm `adb -s <serial> emu avd name` returns `android-dev`. If stopped, use the canonical `android start` helper. Never assume a fixed port or use a temporary/read-only test instance as owner delivery. If multiple matching instances exist, ask which to use.

```sh
adb -s <owner-serial> install -r apps/calendar-app/build/outputs/apk/debug/calendar-debug.apk
adb -s <owner-serial> shell am start -n app.local.calendar/.MainActivity
```

Both commands must succeed; leave Calendar open on the running visible emulator. Preserve data/signature, do not clear/uninstall/wipe, and keep clock/network/density fixture changes on a separate test emulator. From the `app-suite` root, the shared Android helper now selects Calendar's existing debug APK with `android install` (or supply the explicit path above); start the verified `android-dev` AVD with `android start` if it is stopped.

## Limits

One-time and day/week/month recurring event data is saved in Calendar's app-private local SQLite storage. Transactional v1/v2/v3/v4/v5/v6→v7 upgrades preserve earlier event IDs/content, existing ends, cancellations and legacy date/count-limited rules without clearing data; event ends, recurrence patterns, nominal cancellations, individual field overrides, future series-rule segments and timed elapsed durations are stored durably. Historical records without a stored elapsed duration keep their saved local end; older ambiguous fold-end instants cannot be recovered retroactively. The Calendar drawer offers manual export/import using the Android local document picker and `.calbackup` files. Import validates the file before offering replacement. Save a separate recovery copy through the picker, then explicitly confirm replacement; the app never merges. Android cloud backup and automatic device transfer remain disabled. If a save fails, Calendar keeps the edit for retry and warns before discarding it. A failed deletion remains retryable. If saved data cannot be read, Calendar reports the failure and does not offer a blank calendar for new saves or reset the database. Genuine device storage failures and public QA remain outstanding; do not rely on this development build for irreplaceable data. External signing-key backup and GrapheneOS verification remain unverified. With explicit owner authorization, the agent published [Calendar 0.1.1](https://github.com/d-s-i/app-suite/releases/tag/calendar-v0.1.1). The owner subsequently made app-suite public and confirmed installation through Obtainium. This is owner feedback, not agent phone/GrapheneOS QA. Coder delivery is closed; no private-repository authentication is needed for this public release.
