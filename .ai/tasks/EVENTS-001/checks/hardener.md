# Hardener Report — EVENTS-001 (targeted)

## Status

**PASS for the explicitly targeted, JVM-testable mutation scope, not full-app mutation or independent QA.** A complete canonical run on all **28 sites** in `TimedEventLayout.kt` reports **27 killed, 1 survived**. The one survivor is equivalent under the positive-length segment invariant (classified below). Five other app-local source files were mutated on **specific high-risk lines only**: **31/31 selected sites killed**. Across selected sites this is **58 killed / 59 selected / 1 equivalent survivor**; it is **not** a score for all functions/files or SQLite Android operations. Coverage is JVM-only as directed by the owner. No source, acceptance or Gherkin expectation was changed. No external GrapheneOS QA/publication.

## Baseline

- **Unit — PASS:** configured Calendar JVM suite (132 before hardening), 11 generator cases. New focused unit tests and final full suite now **139 Calendar JVM / 11 generator** PASS.
- **Acceptance — environment-interrupted initial attempt, then PASS:** the first dedicated offline AOSP test-AVD boot was stopped by a safety guard at 847,276 KiB free swap before tests; this was **not** a test pass or product failure. The same-source Architect run `checks/architect-post-cleaner-tests.xml` had 196/196. After the final test-only changes, a safe single dedicated-AVD run passed **196/196**, 0 failures/errors (`checks/hardener-final-tests.xml`). No owner device was used for fixtures.
- **Build/typecheck — PASS:** root wrapper `:calendar:assembleDebug :calendar:lintDebug :design:lintDebug` and the fresh unit/generator tasks passed (768 MiB Gradle heap, one worker). No product APK changed. Owner `android-dev` was stopped before fixture work, then restored using canonical `android start`, Calendar launched (`Status: ok`, RESUMED) and left open; schema/four private table counts matched the earlier post-install snapshot. No APK reinstall/uninstall/wipe.

## Source mutation

- **Command/scope:** canonical Nix-managed `mutate` with `--test-command` invoking `nix develop ... ./gradlew -Dorg.gradle.jvmargs=-Xmx768m -Dorg.gradle.workers.max=1 :calendar:testDebugUnitTest --rerun-tasks`, `--use-existing-coverage` only after fresh `:calendar:coverage --rerun-tasks`, explicit `--max-workers 1`, and either the complete `TimedEventLayout.kt` source file or recorded selected `--lines` below. The command first copies the symlinked `settings.gradle.kts` and Calendar `build.gradle.kts` **inside each mutator-created worker overlay only** before Gradle runs. No project/Nix tool source or baseline tests are altered by this preparation.
- **Safety:** the canonical wrapper's deployed machine profile capped each mutator run at **1 worker, 100% CPU, 3G MemoryMax and 0 MemorySwapMax** via user systemd scope; owner/test AVDs were off during campaigns. No concurrent mutation campaigns. Never assume full SQLite Android coverage from JVM JaCoCo.
- **Snapshot:** `.metrics/mutate/` (retained for differential reruns). Completed selected scopes, with raw site inventory separate from executed outcomes:

| Source / selected lines | Whole-file sites | Selected / killed / survived | Uncovered or omitted scope |
|---|---:|---:|---|
| `TimedEventLayout.kt` entire file | 28 | **28 / 27 / 1 equivalent** | 0 uncovered |
| `Recurrence.kt:163,210` (count budget, exact monthly lower bound) | 80 | **5 / 5 / 0** | 75 other sites not run |
| `SeriesEditing.kt:24,26` (reset consent) | 66 | **3 / 3 / 0** | 63 other sites not run |
| `EventDraft.kt:189,190,196,197` (DST preview/selected end) | 49 | **8 / 8 / 0** | 41 other sites not run |
| `CalendarEventActions.kt:36,59,63` (edit scope, deletion/visible exceptions) | 15 | **6 / 6 / 0** | 9 other sites not run |
| `LocalEvents.kt:25,30,31,34,35,41` (pure policy only) | 77 | **9 / 9 / 0** | **64 sites marked uncovered** by JVM JaCoCo, mostly SQLite/migrations; 4 further covered sites not selected |

- **Differential mode — YES** for subsequent runs after the first selected source snapshot; full `TimedEventLayout.kt` completed with `--since-last-run` and a final equivalent-survivor recheck. Exit **3** on that complete file is a reported survivor, not broken tooling. Completed selected slices with no survivors exited **0**. **No total project mutation score** is claimed; the combined 58/59 figure describes only selected sites.
- **Timeouts:** the canonical outcome format has killed/survived/uncovered, not a separate per-mutant timeout classification. An initial whole-file attempt timed out at the calling tool's 1520-second limit; another Recurrence bounds run was interrupted before writing a report. Both were **incomplete and excluded**. A final single-line zero-selected-site run was also excluded from scores.

## Surviving mutants

| Location | Mutation | Classification | Action |
|---|---|---|---|
| `TimedEventLayout.kt:56` | Initial `groupEnd = 0` → `1` | **Equivalent within valid timed segments.** `segmentFor` only emits a segment when `end > start`, with `start >= 0`, so its `end >= 1`. The first group is empty (the `group.isNotEmpty()` condition prevents a boundary check). After that segment `maxOf(0, end) == maxOf(1, end)` and all following state is identical. | Document equivalent; do not add an artificial assertion or change production code. |

**Invalid early outcomes are not survivors:** the first complete-looking line-15 snapshot reported nine survivors while Gradle actually resolved `:calendar.projectDir` to the **real** module because the canonical mutator worker symlinked `settings.gradle.kts`. The worker's mutated Kotlin file was therefore not compiled. Independently verified the projectDir paths before/after copying worker-local settings and that an existing fold test fails when the tool-generated worker's mutated source is actually compiled. Preserved the invalid snapshot as `checks/hardener-invalid-overlay-snapshot.edn`, not as a quality score. Re-ran with the corrected worker-only test-command preparation: all nine line-15 sites then produced real outcomes; the final 28-site result above supersedes the invalid data. The canonical mutator itself was not edited, installed, upgraded, forked or replaced. Interrupted tool-only overlays were removed safely after all scopes stopped; actual `.metrics/mutate` snapshots were preserved.

## Changes made

- **Tests:** `apps/calendar-app/src/test/java/app/local/calendar/TimedCalendarTest.kt` adds one-minute autumn-fold visibility, spring-gap wall-clock span vs elapsed duration, zero-length fragment rejection, exactly freed overlap lanes and adjacent-event lane width. `RecurrenceTest.kt` checks a monthly target exactly on its lower bound rather than jumping to the next month. `LocalEventPolicyTest.kt` independently checks preservation/loss of occurrence overrides and cancellations across text vs structural series edits. These assertions represent approved behavior, not mutation-score-only no-ops.
- **Production code:** none. No schema, identity, API, dependency, Gherkin, QA or signing changes.
- **Equivalent/irrelevant:** the single invariant-equivalent groupEnd mutant above. No meaningful surviving mutant was accepted as equivalent without reasoning.
- **Accepted gaps:** the selected-line policy leaves other domain sites unmutated. Android-only SQLite sites marked JVM-uncovered were **not** executed or counted as killed; real Android mutation would need a separately approved safe instrumentation strategy. Audiobook's separate missing `AudiobookSteps` remains outside EVENTS-001.

## Final checks and next step

- Calendar JVM **139**, generator **11**, dedicated offline Android **196/196**, Calendar/design debug build+lint **PASS**. No owner APK delivery was needed for test-only changes; the owner AVD was safely restored with Calendar open and table counts unchanged.
- Fresh `crap` **exit 0**, complete full-scope JVM-only coverage with no above-6 functions; `dryer` **exit 0**, same three intentional versioned SQLite migration similarities. This is a regression check, **not** a Hardener change to the Cleaner quality policy. No Android tests were counted as CRAP coverage.
- Gherkin mutation **NOT CONFIGURED**. Property-test command **NOT CONFIGURED**; the strengthened example assertions directly express the observed DST/edit invariants. `uml-quality` mutation overlay **UNVERIFIED**: most snapshots are intentionally line-limited, so a displayed function percentage must not be mistaken for complete-file mutation coverage. No mutation score was invented in UML.
- The owner can now decide whether the explicit targeted Hardener scope suffices before independent QA. The QA prose conflicts S07/S49, GrapheneOS external check and GPL/Apache publication obligations remain separate. Never mark MONOREPO S07/owner release check PASS without their feedback. No commit, push or publication.
