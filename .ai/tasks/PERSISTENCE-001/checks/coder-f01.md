# PERSISTENCE-001-F01 — Development acceptance

The existing parser → Calendar generator → AndroidJUnitRunner/Compose pipeline now generates all five cases. No production code, approved Gherkin, SQLite schema, signing or backup settings changed in this pass. The app already uses transactional private SQLite. S01 and S04 exercise the rendered UI across separate ActivityScenario launches with fresh SQLite helpers opening the same isolated database. This verifies app relaunch behavior at the activity/file boundary, not a reboot or process death.

| Scenario | Result |
| --- | --- |
| S01 | PASS — saved timed event, description and one-hour interval observed after relaunch offline |
| S02 | NOT_RUN — reboot terminates the in-device runner; requires a dedicated reboot fixture |
| S03 | NOT_RUN in instrumentation — separate approved manual debug upgrade passed; see `s03-debug-upgrade.md` |
| S04 | PASS — edited description remains and deleted event is absent after relaunch |
| S13 | NOT_RUN — reminder controls are not implemented |

- `./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance :calendar:assembleDebugAndroidTest :calendar:assembleDebug :calendar:lintDebug --offline` passed (with the project Nix AAPT2 override). Kotlin compilation passed; unit task up to date; 12 generator unit tests passed. The added generator test first failed on unsupported PERSISTENCE IDs, then passed after integration.
- `ANDROID_SERIAL=emulator-5586 ./gradlew :calendar:acceptanceTest -PacceptanceFeature=PERSISTENCE-001-F01 --offline` final XML: five cases, two passed, three skipped, zero failures or errors. An earlier run intermittently failed to open the date via its nested day-number target in S04; switching to the existing date-cell semantics action (as in EventSteps) passed the final run. Assertions were not weakened.
- Used a read-only dedicated offline AOSP test AVD, then stopped it. No delivery to `android-dev` because no production app behavior changed. No broad Android acceptance, public QA, release or phone test was run in this pass.

Follow-up: the approved S02 debug fixture passed a real offline system restart; see `s02-debug-reboot.md`. The instrumentation result above is unchanged. F01's applicable cases are verified across the generated run and the two separate device fixtures. S13 remains deferred; F02/F03 were not started.
