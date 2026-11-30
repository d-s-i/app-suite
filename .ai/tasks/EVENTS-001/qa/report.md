# QA Report — EVENTS-001

## Status

**PASS — contrat approuvé, interface publique sur l'AVD AOSP dédié.** Les **51 scénarios / 106 rangées** de F01–F07 ont chacun un résultat PASS final, après préflight, actions visibles, assertions et nettoyage GUI. Aucune panne produit ni contradiction Gherkin/procédure ne subsiste. Ce verdict ne couvre ni le téléphone GrapheneOS, ni le contrôle d'APK release réservé au propriétaire, ni l'autorisation de publication des ressources Proton.

Le protocole, les **commandes exactes par rangée**, toutes leurs **sorties intégrales**, les corrections de locators et les captures publiques XML/PNG sont dans [`progress.md`](progress.md) et [`evidence/`](evidence/). Chaque ligne ci-dessous renvoie aux journaux `QA-EVENTS-001-S<id>*run.log` du même dossier ; les traces des premières tentatives sont conservées et distinguées des dernières exécutions PASS. La sérialisation des 51 résultats est dans [`result.json`](result.json).

## QA scenarios

| ID | Scenario | Result | Evidence |
|---|---|---|---|
| S01 | Contextual form defaults (F01) | PASS 5/5 | `evidence/QA-EVENTS-001-S01*run.log` |
| S02 | All-day save and return (F01) | PASS 3/3 | `evidence/QA-EVENTS-001-S02*run.log` |
| S03 | Offline timed creation (F01) | PASS 1/1 | `evidence/QA-EVENTS-001-S03*run.log` |
| S04 | Missing title rejected (F01) | PASS 2/2 | `evidence/QA-EVENTS-001-S04*run.log` |
| S05 | Draft abandonment (F01) | PASS 3/3 | `evidence/QA-EVENTS-001-S05*run.log` |
| S06 | Empty time slot does not create (F01) | PASS 2/2 | `evidence/QA-EVENTS-001-S06*run.log` |
| S07 | Event access in Month/Week/Day (F02) | PASS 3/3 | `evidence/QA-EVENTS-001-S07*run.log` |
| S08 | Independent overlapping events (F02) | PASS 2/2 | `evidence/QA-EVENTS-001-S08*run.log` |
| S09 | Month overflow, 18 accessible events (F02) | PASS 1/1 | `evidence/QA-EVENTS-001-S09*run.log` |
| S10 | Recurring days/weeks continue (F03) | PASS 3/3 | `evidence/QA-EVENTS-001-S10*run.log` |
| S11 | Continuation past former endpoint (F03) | PASS 2/2 | `evidence/QA-EVENTS-001-S11*run.log` |
| S12 | Unbounded series in 2030 (F03) | PASS 1/1 | `evidence/QA-EVENTS-001-S12*run.log` |
| S13 | Inline controls/popup boundaries (F03) | PASS 4/4 | `evidence/QA-EVENTS-001-S13*run.log` |
| S14 | No new ending control (F03) | PASS 1/1 | `evidence/QA-EVENTS-001-S14*run.log` |
| S15 | Save unbounded recurrence (F03) | PASS 1/1 | `evidence/QA-EVENTS-001-S15*run.log` |
| S16 | Free numbered monthly day (F04) | PASS 5/5 | `evidence/QA-EVENTS-001-S16*run.log` |
| S17 | Ordinal/last monthly weekday (F04) | PASS 7/7 | `evidence/QA-EVENTS-001-S17*run.log` |
| S18 | First eligible month anchor (F04) | PASS 1/1 | `evidence/QA-EVENTS-001-S18*run.log` |
| S19 | Day 31 clamps then continues (F04) | PASS 1/1 | `evidence/QA-EVENTS-001-S19*run.log` |
| S20 | One-time edit without duplicate (F05) | PASS 1/1 | `evidence/QA-EVENTS-001-S20*run.log` |
| S21 | All-day/timed mode conversion (F05) | PASS 2/2 | `evidence/QA-EVENTS-001-S21*run.log` |
| S22 | Move one recurring occurrence (F05) | PASS 1/1 | `evidence/QA-EVENTS-001-S22*run.log` |
| S23 | Scoped text preserves exceptions (F05) | PASS 2/2 | `evidence/QA-EVENTS-001-S23*run.log` |
| S24 | Confirm structural reset (F05) | PASS 2/2 | `evidence/QA-EVENTS-001-S24*run.log` |
| S25 | Reject reset without changing data (F05) | PASS 2/2 | `evidence/QA-EVENTS-001-S25*run.log` |
| S26 | Scoped interval with unbounded tail (F05) | PASS 2/2 | `evidence/QA-EVENTS-001-S26*run.log` |
| S27 | Future-scoped weekly rule (F05) | PASS 1/1 | `evidence/QA-EVENTS-001-S27*run.log` |
| S28 | Delete one event, preserve neighbour (F06) | PASS 2/2 | `evidence/QA-EVENTS-001-S28*run.log` |
| S29 | Delete occurrence or entire series (F06) | PASS 2/2 | `evidence/QA-EVENTS-001-S29*run.log` |
| S30 | Cancel deletion in both scopes (F06) | PASS 2/2 | `evidence/QA-EVENTS-001-S30*run.log` |
| S31 | Cancellation survives navigation (F06) | PASS 1/1 | `evidence/QA-EVENTS-001-S31*run.log` |
| S32 | Display zone vs origin zone (F07) | PASS 3/3 | `evidence/QA-EVENTS-001-S32*run.log` |
| S33 | Paris weekly clock across DST (F07) | PASS 1/1 | `evidence/QA-EVENTS-001-S33*run.log` |
| S34 | All-day dates in extreme zones (F07) | PASS 2/2 | `evidence/QA-EVENTS-001-S34*run.log` |
| S35 | All-day→timed captures Tokyo (F07) | PASS 1/1 | `evidence/QA-EVENTS-001-S35*run.log` |
| S36 | Spring gap adjusts one start only (F07) | PASS 1/1 | `evidence/QA-EVENTS-001-S36*run.log` |
| S37 | Earlier autumn fold start (F07) | PASS 1/1 | `evidence/QA-EVENTS-001-S37*run.log` |
| S38 | Exclusive midnight end in three views (F07) | PASS 9/9 | `evidence/QA-EVENTS-001-S38*run.log` |
| S39 | Default timed start/end (F01) | PASS 1/1 | `evidence/QA-EVENTS-001-S39*run.log` |
| S40 | Other structural reset warnings (F05) | PASS 5/5 | `evidence/QA-EVENTS-001-S40*run.log` |
| S41 | + position and X close (F01) | PASS 1/1 | `evidence/QA-EVENTS-001-S41*run.log` |
| S42 | Explicit cross-date timed end (F01) | PASS 1/1 | `evidence/QA-EVENTS-001-S42*run.log` |
| S43 | Inclusive all-day range (F01) | PASS 1/1 | `evidence/QA-EVENTS-001-S43*run.log` |
| S44 | Invalid timed ends rejected (F01) | PASS 3/3 | `evidence/QA-EVENTS-001-S44*run.log` |
| S45 | Reversed all-day end rejected (F01) | PASS 1/1 | `evidence/QA-EVENTS-001-S45*run.log` |
| S46 | Edit only timed end (F05) | PASS 1/1 | `evidence/QA-EVENTS-001-S46*run.log` |
| S47 | Chosen DST gap/fold end (F07) | PASS 2/2 | `evidence/QA-EVENTS-001-S47*run.log` |
| S48 | Autumn end before start rejected (F07) | PASS 1/1 | `evidence/QA-EVENTS-001-S48*run.log` |
| S49 | Recurring chosen two-hour duration (F03) | PASS 1/1 | `evidence/QA-EVENTS-001-S49*run.log` |
| S50 | Monthly three-date inclusive ranges (F04) | PASS 1/1 | `evidence/QA-EVENTS-001-S50*run.log` |
| S51 | Recurring 120 elapsed minutes across DST (F07) | PASS 1/1 | `evidence/QA-EVENTS-001-S51*run.log` |

**Regression commands and actual outputs** (run from repository root; full output in the cited logs):

- Seven `parse-gherkin <feature> <IR>` + `check-gherkin-dry <IR> <report>` pairs: **7/7 exit 0** for each command; [`gherkin-structure-final.log`](evidence/gherkin-structure-final.log). Advisory repetition is not product acceptance.
- `node --check` on **50** QA `.mjs` files and `node --test .ai/tasks/EVENTS-001/qa/scripts/*.test.mjs`: **5/5**, exit 0; [`final-qa-script-checks.log`](evidence/final-qa-script-checks.log).
- Bounded `./gradlew --no-daemon -Dorg.gradle.jvmargs=-Xmx768m -Dorg.gradle.workers.max=1 :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance :calendar:lintDebug :design:lintDebug :calendar:assembleDebug :calendar:assembleRelease :calendar:testReleaseArtifact --rerun-tasks`: **exit 0**, 139 Calendar JVM, 11 generator, both lints/debug+release builds and **3/3 local release-artifact tests**; [`final-regression-build.log`](evidence/final-regression-build.log). Signed release was built locally, not installed or distributed.
- `ANDROID_SERIAL=emulator-5586 ./gradlew --no-daemon -Dorg.gradle.jvmargs=-Xmx768m -Dorg.gradle.workers.max=1 :calendar:acceptanceTest --rerun-tasks` under the dedicated offline AOSP AVD and a 3G/no-swap Gradle scope: **196/196**, zero failures/errors/skips, exit 0; [`final-android-acceptance.log`](evidence/final-android-acceptance.log) and generated device XML. Acceptance may inject test inputs and is **distinct** from the 106 public QA cases above.
- Canonical `crap "nix develop ~/nixos-config#android --command bash -c './gradlew :calendar:coverage --rerun-tasks'" apps/calendar-app/src/main shared/design/src/main apps/calendar-app/tools/generate-acceptance.mjs --threshold 6`: **exit 0**, 341 measured functions, max 6, JVM-only coverage (not Android UI coverage); [`final-crap.log`](evidence/final-crap.log).
- Canonical `dryer apps/calendar-app/src/main shared/design/src/main apps/calendar-app/tools/generate-acceptance.mjs`: **exit 0**, three intentional similarities among versioned SQLite migrations; [`final-dry.log`](evidence/final-dry.log). No mutation testing was run in QA.

## Failures

| ID | Expected | Observed | Classification | Reproduced |
|---|---|---|---|---|
| Product | Approved behavior | All final public observations and configured checks passed | No product failure | N/A |
| S01/S07/S09/S13/S16/S17/S20/S25/S38/S43 | Correct user-visible behavior | Earlier QA locator/gesture assertions sometimes addressed a wrong visible node; S25 also had an interrupted fixture setup before a verdict | QA script/setup only; preserved raw logs and public GUI cleanup in [`progress.md`](progress.md) | Yes: corrected scripts and every affected row re-executed PASS from its prepared initial state |

The owner-approved prose corrections to S07/S43/S49 and the recurring-edit description removed earlier specification contradictions **without changing Gherkin, criteria or product behavior**; no new contradiction was found in the full review.

## Changes made

- QA scripts created or updated: `.ai/tasks/EVENTS-001/qa/scripts/` (public adb/Settings helpers and one check per applicable scenario/Examples row); full inventory and execution commands in `progress.md`.
- Product files changed: **none during QA**.
- Test files changed: QA adapter tests `month-public.test.mjs` and `public-gui.test.mjs`; no product/unit/acceptance test was weakened.
- Configuration changed: task tracking only (`.ai/tasks/EVENTS-001/state.json`, `.ai/current-task.md`); no Android signing identity, stored owner event, dependency or device install changed.

## Remaining issues

- Test AVD `events-001-f07-test` was the only device during synthetic events. Each saved fixture was deleted through Calendar GUI; its temporary date/zone/hour settings were restored **through visible Settings** to automatic time/zone, Europe/Paris, locale-default hour format and then it was stopped, without app data clear/uninstall/wipe.
- With safe host RAM/swap, canonical `android start` restarted only the owner's persistent `android-dev` (`emulator-5554`); Calendar was launched without an APK reinstall and verified as `topResumedActivity`. It remains open; data/signature were not modified for QA. [`final-owner-restore.log`](evidence/final-owner-restore.log).
- GrapheneOS Android-17 phone behavior, other Android versions, real-world persistence/export/reminders and published-release validation are **not established by AOSP development QA**. Audiobook's separate Android acceptance issue is outside EVENTS-001.

## Human decisions required

- Owner-only release-APK check (MONOREPO S07) needs owner feedback; this report does **not** mark it PASS.
- Review Proton GPL/Apache obligations before commit, push or distribution of affected assets/APKs. No commit, push or publication was performed.
