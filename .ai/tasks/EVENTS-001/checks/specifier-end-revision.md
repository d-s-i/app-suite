# EVENTS-001 — Editable end-range specification revision

## Status and scope

The owner replaced the old fixed/non-editable one-hour end and no-manual-multiday rules. Timed events now propose +1 hour but allow editing the end date/time; all-day events allow an inclusive multi-date range. The owner confirmed invalid-range and DST-end resolution, then confirmed recurrence propagation: same elapsed duration for timed occurrences (across DST), same inclusive date count for all-day occurrences.

This is **specification only**. Existing F01 code/test result (16 cases) and the original 40-scenario/95-case specifier report remain historical; they are not current acceptance success. No production code, generator, dependencies, signed APK, emulator data, release key, QA scripts or commits/pushes changed here.

## Artifacts and traceability

Existing feature IDs F01–F07 and scenario/QA IDs S01–S40 are preserved; only affected scenarios were revised. Added S41–S48 (toolbar order, default/custom end, all-day inclusive range, invalid ends, end edit and DST-end resolution) and S49–S51 (chosen duration/date-span propagation through recurrence and DST). Existing S21/S40, S02/S03/S05 and S07 expectations now follow the new end behavior. No scenarios were copied to another task.

Current: **7 feature files, 51 scenario definitions, 112 expanded cases and 51 matching public-GUI QA procedures**. Criteria and requirement-to-scenario-to-QA mappings are in `../specification.md`; all procedures are in `../qa/procedure.md`. Existing PERSISTENCE-001's compatible-update S03 and lossless round-trip S05 must preserve old one-hour/single-day records and new chosen end data. No PERSISTENCE task contents were edited or marked PASS.

## Deterministic commands actually executed

For all seven feature stems (`creation`, `calendar-display`, `deletion`, `editing`, `recurrence-days-weeks`, `recurrence-months`, `time-zones-and-boundaries`), final files were run with:

```sh
parse-gherkin .ai/tasks/EVENTS-001/features/<stem>.feature .ai/tasks/EVENTS-001/acceptance/<stem>.json
check-gherkin-dry .ai/tasks/EVENTS-001/acceptance/<stem>.json .ai/tasks/EVENTS-001/acceptance/<stem>-dry-report.json
```

All invocations exited 0. After adjusting S21 to inspect end controls **before** Save, both checks were rerun on `editing.feature`. After S41 was changed to actually tap X after checking its presence, both checks were rerun on `creation.feature`. The static scenario/QA/Examples check was rerun after each final adjustment. `<stem>` denotes each actual named invocation, not a literal shell argument.

An inline Node static consistency check read parser IR and spec/QA: 51 unique stable scenario IDs, one QA heading per scenario, one criterion per scenario, no missing or unused Examples placeholders, no constant Examples columns. Host `Intl` time-zone fixtures verified the March 2027 Paris 01:30→03:30 and DST-day 01:30→04:30 intervals both represent 120 elapsed minutes, and monthly first-Monday dates February 1 / April 5 / June 7 were checked. Result in `specification-consistency.json`. Host fixtures do not prove the owner's installed phone time-zone rules.

## Advisory Gherkin DRY review

`check-gherkin-dry` found **140 advisory findings** across seven files: 4 duplicate-in-scenario, 25 near-duplicate, 111 possible-synonym. These are **not** claimed as zero or ignored: the four literal repeated steps check state before/after creation/cancel or a display-zone edit (S03, S42, S05, S32); removing either assertion would weaken coverage. The near-duplicate start/end date, pre/post Save, all-day/timed and spring-gap/autumn-fold wording describes distinct actions, phases or values. The owner-confirmed 60-minute default is separately asserted from custom 105-/120-minute ends. No Examples column is constant after the S47 normalized UTC rows; important values occur in actions or assertions. Reports are under `../acceptance/`; this is advisory Gherkin vocabulary review, not source-code DRY analysis.

## Unverified and gate

No EVENTS app implementation, UI test, external QA, GrapheneOS test or release publication was performed by this specifier revision. Feature F01 remains `needs_revision` because its prior implementation is against the old contract; F02–F07 remain `not_started`. The written revised contract is `ready_for_review` only, **not ready_for_coding**: explicit owner approval is required before editing stored event data or migrating existing installs. Existing data/signing identity must be preserved; no new dependency is approved by this specification.
