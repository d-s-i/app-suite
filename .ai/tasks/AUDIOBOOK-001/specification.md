# AUDIOBOOK-001 — Behavioral specification for review

## Confirmed requirements

- Independent Android audiobook application, with local MP3/M4A files: one file is one book, or one selected folder is one book. A folder includes only its direct MP3/M4A tracks, ordered by filename; other files and subfolders are ignored. Its tracks are navigable as chapters.
- Library shows available title, author, cover and duration. Without metadata: file name (single file) or folder name (folder) as title, `Auteur inconnu`, generic cover. No chapter information on a single file: continuous playback, without chapter list or chapter controls. An unavailable file remains listed with `Fichier introuvable`, cannot play, and keeps its saved position.
- Play/pause, ±15-second skip, previous/next chapter and direct chapter selection when chapters exist; elapsed and remaining time.
- Speeds: 0.25×, 0.5×, 0.75×, 1×, 1.25×, 1.5×, 1.75×, 2×. Position per book and selected speed survive app closure and phone restart.
- Audio continues in the background and with screen off; pause/resume via playback notification and lock screen.

## Acceptance criteria and traceability

| Criterion | Observable acceptance | Feature / scenario | External QA |
| --- | --- | --- | --- |
| AC-AUDIOBOOK-01 | Add MP3 with title, author, cover and duration | F01 / S01 | QA-AUDIOBOOK-001-S01 |
| AC-AUDIOBOOK-02 | M4A without metadata uses filename, unknown author and generic cover | F01 / S02 | QA-AUDIOBOOK-001-S02 |
| AC-AUDIOBOOK-03 | Folder is one book; only direct audio tracks appear in filename order as chapters, with folder-name fallback | F01 / S03 | QA-AUDIOBOOK-001-S03 |
| AC-AUDIOBOOK-04 | Missing file shows message, is not playable and retains its position | F01 / S04 | QA-AUDIOBOOK-001-S04 |
| AC-AUDIOBOOK-05 | Play/pause/resume and elapsed/remaining time | F02 / S05 | QA-AUDIOBOOK-001-S05 |
| AC-AUDIOBOOK-06 | ±15-second skip updates position and remaining time | F02 / S06 | QA-AUDIOBOOK-001-S06 |
| AC-AUDIOBOOK-07 | Folder chapter controls follow filename order | F02 / S07 | QA-AUDIOBOOK-001-S07 |
| AC-AUDIOBOOK-08 | Chapterless file offers uninterrupted playback without chapter controls | F02 / S08 | QA-AUDIOBOOK-001-S08 |
| AC-AUDIOBOOK-09 | Single file with embedded chapters allows chapter navigation | F02 / S09 | QA-AUDIOBOOK-001-S09 |
| AC-AUDIOBOOK-10 | Every selected speed is available and affects playback | F03 / S10, eight rows | QA-AUDIOBOOK-001-S10 |
| AC-AUDIOBOOK-11 | Two books retain independent positions | F03 / S11 | QA-AUDIOBOOK-001-S11 |
| AC-AUDIOBOOK-12 | Position and speed survive phone restart | F03 / S12 | QA-AUDIOBOOK-001-S12 |
| AC-AUDIOBOOK-13 | Playback continues in another app and notification controls work | F04 / S13 | QA-AUDIOBOOK-001-S13 |
| AC-AUDIOBOOK-14 | Playback continues with screen off and lock-screen controls work | F04 / S14 | QA-AUDIOBOOK-001-S14 |

All listed criteria have a matching scenario and QA procedure. F01–F04 mean `AUDIOBOOK-001-F01` through `AUDIOBOOK-001-F04`; S01–S14 mean `AUDIOBOOK-001-S01` through `AUDIOBOOK-001-S14`.

## Independent, sequential behavior slices

1. F01: local library and missing-file state.
2. F02: playback and chapter navigation.
3. F03: speed and durable progress.
4. F04: background/system controls.

## Explicit assumptions and limits for review

- Exact control labels and file/directory picker appearance are not prescribed; QA uses whatever public selection UI the app exposes.
- QA audio fixtures have known duration and metadata verified before import; screenshots alone cannot prove actual playback speed. Owner-approved QA measurement: use an external stopwatch and compare displayed audio progression over 60 real seconds against 60 × selected speed, with a tolerance of ±2 seconds. This is an acceptance measurement of rate, not an app responsiveness benchmark.
- `Fichier introuvable` applies to a single-file book made inaccessible after adding it. Behavior when only one track of a folder disappears is not specified.
- Persistence is local on the same device; export, cross-device backup, streaming, cloud sync and downloads are outside this task.
- A generic cover's artwork and UI layout are not prescribed. The owner did not decide whether a book with no audio tracks can be added; no acceptance case requires it.

## Questions requiring review before coding

- Confirm expectations for a partly missing folder (block the entire book or only the missing track) and an empty/unsupported-only folder. These are excluded from the acceptance examples until decided.
- Approve the complete specification as a whole before coding. The owner's « ok » confirms the QA speed measurement rule only; it is not approval of all feature scenarios or of implementation. No implementation, signing configuration or dependency is approved by this document alone.
