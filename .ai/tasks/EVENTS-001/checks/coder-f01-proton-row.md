# EVENTS-001-F01 — editor row follow-up

Owner requested removal of “All day selected” and a closer visual reproduction of the Proton 2.34.2 editor layout. Compared the pinned `fragment_event_form.xml` with the rendered Calendar editor. Rebuilt the presentation with original Compose only; no copied Proton GPLv3 source/assets and no new dependencies. Removed the redundant mode-caption, changed title and description to inline hints, added a small clock marker beside All day and a repeat marker beside the static recurrence label, and presented start/end date/time as aligned inline touch targets without extra labels or chevrons. A single separator follows the end row. The explicit Cancel action and F01 date/time/storage behavior remain available.

The previous F01 development tests now assert that the actual date/time fields are selectable; the editor layout test asserts the removed caption/labels are absent, the title hint is present, and timed date/hour fields align. Existing acceptance scenarios and IDs are unchanged. `EventDraft.kt` and persistent storage were not changed.

Verified from repository root in the existing Android SDK shell:

```sh
./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance :calendar:assembleDebug :calendar:assembleDebugAndroidTest
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:acceptanceTest :calendar:lintDebug :design:lintDebug
```

Results: 27 JVM tests, 5 generator tests, 79 Android tests passed (49 CAL, 24 EVENTS-F01, 3 storage, 3 editor). Lint 0 errors/8 advisory warnings. Screenshots of the dedicated AOSP `events-f01-test` all-day and timed form inspected locally (`/tmp/events-proton-layout-{all-day,timed}.png`). That emulator was stopped; owner AVD `android-dev` verified on emulator-5554, debug APK installed with `install -r` (Success), `firstInstallTime` unchanged, Calendar launched successfully and left running. No uninstall/clear/wipe/signing changes. Exact rendered Proton parity, GrapheneOS and external QA remain unverified. No commit/push. Historical checks remain historical.
