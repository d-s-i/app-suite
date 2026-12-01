# PERSISTENCE-001 — Hardener (targeted F02 campaign)

**PASS on selected boundaries only.** Baseline Calendar JVM task and debug build were up to date; fresh generated F02 acceptance passed 6/6 on the dedicated offline AOSP AVD. After adding tests, all 148 JVM tests passed, F02 again passed 6/6, and the debug build passed. No APK delivery or owner-device changes (tests only). Full Android regression was not rerun in this pass.

## Mutation scope

Canonical `mutate --verbose --mutate-all --use-existing-coverage --test-command '<worker preparation and Gradle command>' --max-workers 1 --lines 46,142 apps/calendar-app/src/main/java/app/local/calendar/CalendarBackup.kt`; final differential rerun omitted `--mutate-all`. The test command ran `./gradlew "-Dorg.gradle.jvmargs=-Xmx768m -Dfile.encoding=UTF-8" -Dorg.gradle.workers.max=1 :calendar:testDebugUnitTest --tests '*CalendarBackupTest' --offline` with the project Nix SDK override. In each tool-created worker only, it materialized the symlinked root settings and Calendar Gradle build file so Gradle used the mutated source in the worker. JVM coverage from `:calendar:coverage --rerun-tasks --offline` was current for unchanged production code; no Android instrumentation coverage was used. Machine profile: one worker, 100% CPU quota, 3 GiB cap, no swap in scope. No concurrent campaigns.

Initial exit 3: 1 killed, 4 survivors. Final exit 0: 5 killed, 0 survivors, 0 timeouts. Snapshot `.metrics/mutate/app.local.calendar.CalendarBackup.edn`; initial snapshot in `/tmp/ph-initial.edn`. Command logs `/tmp/ph-mut.log` and `/tmp/ph-mut-final.log`. The score is **5/5 selected**, not all 69 codec sites; the other 64 sites and the transfer UI, SQLite transactions and other features were not selected. This targets the recently corrected import validation boundary without claiming full-app mutation coverage.

| Initial survivor | Classification | Final action |
|---|---|---|
| Line 46, `>` → `>=` | Missing test: zero is an unsaved ID | Assert rejection of ID 0 |
| Line 46, `0` → `1` | Missing test: first durable identity is valid | Assert ID 1 round trips |
| Line 142, `>` → `>=` | Missing test: legacy inferred duration rounds to zero for a positive sub-minute interval | Assert 59-second legacy record is rejected |
| Line 142, `0` → `1` | Missing test: one minute is valid | Assert one-minute legacy record round trips |

Only `CalendarBackupTest.kt` changed; no acceptance criteria, Gherkin, production source, schema, or existing assertions changed. No equivalent mutants or timeout exceptions in the selected campaign. Gherkin mutation and property-test commands are not configured. Full-scope CRAP regression with the rebuilt Nix tool and fresh coverage: 395 scored, zero unknown, max 6, exit 0. DRY exit 0 (three prior separate SQL migration candidates); `uml-quality` refreshed successfully. Logs `/tmp/ph-{base,unit-final,accept-final,build-final,crap,dry}.log`. Independent QA remains pending.
