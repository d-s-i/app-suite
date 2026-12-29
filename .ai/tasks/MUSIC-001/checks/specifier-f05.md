# MUSIC-001-F05 — Revue Specifier

## Scope

Additive specification only; no production implementation. New feature file: `features/audiobooks-in-flow.feature` (13 scenarios, S13–S25). Public-UI QA procedures are in `qa/f05-procedure.md`. Acceptance criteria AC-MUSIC-13–25 and traceability are appended to `specification.md`. Earlier F01–F04 history and specifications remain unchanged.

## Confirmed decisions and assumptions

- Root `Audiobooks/`; one direct subfolder with at least one direct MP3/M4A is one book; nested folders and root files are ignored. Direct audio files are alphabetic chapters. A one-track folder is a one-chapter book.
- Opening the audiobook tab discovers new books and incremental chapter additions; unchanged indexed files are not reread. Inserting a file preserves the selected existing file and its position.
- No migration from the standalone Audiobook app. The music queue remains when playback changes to a book; one audible content at a time; each book resumes its own progress.
- Preserve Audiobook transport: seek across the whole book, ±15-second skips, eight narration speeds (0.25×–2×), and saved progress/speed after app close and phone restart. The 60-second speed check keeps the previously confirmed ±2-second tolerance.
- Status views are automatic: Pas commencés, En cours, Terminés; no manual mark-finished action.
- The book details page gets its own ordered chapter list, durations and resume marker. Selecting there opens the player and starts the chosen chapter. The owner accepted this interpretation after reviewing the observed Audible behavior.
- Nine Audible titles were inspected; the owner explicitly said the remaining six need not block the specification. All nine inspected exposed chapter lists. No exact visual parity, assets or trademarks are required.
- Chapter labels use the local filename without extension; book title uses the folder name. Existing fallback metadata behavior remains in effect.
- File deletion/rename, emptying an indexed folder and revoked permissions are outside this F05 addition; preserve existing Audiobook behavior.

## Traceability

| Criterion | Scenario | Procedure |
| --- | --- | --- |
| AC-MUSIC-13 direct folder grouping | MUSIC-001-S13 | QA-MUSIC-001-S13 |
| AC-MUSIC-14 scan for newly added book | MUSIC-001-S14 | QA-MUSIC-001-S14 |
| AC-MUSIC-15 add chapter without losing resume | MUSIC-001-S15 | QA-MUSIC-001-S15 |
| AC-MUSIC-16 automatic status filters | MUSIC-001-S16 | QA-MUSIC-001-S16 |
| AC-MUSIC-17 single playback and preserved music queue/book progress | MUSIC-001-S17 | QA-MUSIC-001-S17 |
| AC-MUSIC-18 chapters and selection from book details | MUSIC-001-S18 | QA-MUSIC-001-S18 |
| AC-MUSIC-19 player chapter selection from pause/play | MUSIC-001-S19 | QA-MUSIC-001-S19 |
| AC-MUSIC-20 paused previous/next navigation | MUSIC-001-S20 | QA-MUSIC-001-S20 |
| AC-MUSIC-21 responsive information across library/details/player | MUSIC-001-S21 | QA-MUSIC-001-S21 |
| AC-MUSIC-22 skips and whole-book timeline | MUSIC-001-S22 | QA-MUSIC-001-S22 |
| AC-MUSIC-23 narration speeds | MUSIC-001-S23 | QA-MUSIC-001-S23 |
| AC-MUSIC-24 persistence after phone restart | MUSIC-001-S24 | QA-MUSIC-001-S24 |
| AC-MUSIC-25 bottom navigation between libraries | MUSIC-001-S25 | QA-MUSIC-001-S25 |

## Deterministic validation

- `parse-gherkin .ai/tasks/MUSIC-001/features/audiobooks-in-flow.feature .ai/tasks/MUSIC-001/acceptance/audiobooks-in-flow.json` — passed, exit 0.
- `check-gherkin-dry .ai/tasks/MUSIC-001/acceptance/audiobooks-in-flow.json .ai/tasks/MUSIC-001/acceptance/audiobooks-in-flow-dry-report.json` — passed, exit 0. Advisory findings were reviewed: remaining near-duplicates distinguish opposite chapter destinations or pause-vs-playing setup; possible-synonym findings describe separate assertions/inputs. No values are unused.
- `git diff --check` — passed.
- No production code, executable QA script, test runtime or external dependency added. No Android product test run because F05 is not implemented.

## QA plan

The owner approved all 13 end-to-end checks. S13–S20, S22 and S25 are public-UI checks suitable for UI automation on the dedicated offline AOSP AVD after implementation; S21 is a seven-profile public-interface review, and S23/S24 require timed playback and a device restart. No owner phone, purchase, or account is required. Estimate: high, roughly 4–5 hours for fixture preparation, ten public-UI flows, eight 60-second speed checks, reboot verification and the seven-profile responsive review. No check is waived or deferred.
