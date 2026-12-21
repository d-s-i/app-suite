# AUDIOBOOK-001 — Behavioral specification for review

## Confirmed requirements

- Independent Android audiobook application, with local MP3/M4A files: one file is one book, or one selected folder is one book. A folder includes only its direct MP3/M4A tracks, ordered by filename; other files and subfolders are ignored. Its tracks are navigable as chapters.
- Library shows available title, author, cover and duration. Without metadata: file name (single file) or folder name (folder) as title, `Auteur inconnu`, generic cover. No chapter information on a single file: continuous playback, without chapter list or chapter controls. An unavailable file remains listed with `Fichier introuvable`, cannot play, and keeps its saved position.
- Play/pause, ±15-second skip, previous/next chapter and direct chapter selection when chapters exist; elapsed time on the left and fixed total book duration on the right. The listener can tap or drag the timeline to seek through the entire book, including across folder tracks, without toggling Play/Pause. Seeking updates the stored position and is unavailable for missing files.
- Before first Play, ±15-second skips adjust the saved position without starting playback; the visible `15` labels are part of the skip controls.
- The Android launcher displays `Audiobooks` with a book icon.
- The speed control displays only the multiplier, without border or side chevrons at rest, immediately to the right of forward 15 seconds on the same row. The listener can swipe vertically directly on it or tap it to open the vertical wheel, including for a book without chapters.
- Speeds: 0.25×, 0.5×, 0.75×, 1×, 1.25×, 1.5×, 1.75×, 2×. Position per book and selected speed survive app closure and phone restart.
- Audio continues in the background and with screen off; pause/resume via playback notification and lock screen.

## Acceptance criteria and traceability

| Criterion | Observable acceptance | Feature / scenario | External QA |
| --- | --- | --- | --- |
| AC-AUDIOBOOK-01 | Add MP3 with title, author, cover and duration | F01 / S01 | QA-AUDIOBOOK-001-S01 |
| AC-AUDIOBOOK-02 | M4A without metadata uses filename, unknown author and generic cover | F01 / S02 | QA-AUDIOBOOK-001-S02 |
| AC-AUDIOBOOK-03 | Folder is one book; only direct audio tracks appear in filename order as chapters, with folder-name fallback | F01 / S03 | QA-AUDIOBOOK-001-S03 |
| AC-AUDIOBOOK-04 | Missing file shows message, is not playable and retains its position | F01 / S04 | QA-AUDIOBOOK-001-S04 |
| AC-AUDIOBOOK-05 | Play/pause/resume, elapsed time on the left and fixed total on the right | F02 / S05 | QA-AUDIOBOOK-001-S05 |
| AC-AUDIOBOOK-06 | ±15-second skips update paused position, not total duration | F02 / S06 | QA-AUDIOBOOK-001-S06 |
| AC-AUDIOBOOK-07 | Folder chapter controls follow filename order | F02 / S07 | QA-AUDIOBOOK-001-S07 |
| AC-AUDIOBOOK-08 | Chapterless file offers uninterrupted playback without chapter controls | F02 / S08 | QA-AUDIOBOOK-001-S08 |
| AC-AUDIOBOOK-09 | Single file with embedded chapters allows chapter navigation | F02 / S09 | QA-AUDIOBOOK-001-S09 |
| AC-AUDIOBOOK-10 | Every selected speed is available and affects playback | F03 / S10, eight rows | QA-AUDIOBOOK-001-S10 |
| AC-AUDIOBOOK-11 | Two books retain independent positions | F03 / S11 | QA-AUDIOBOOK-001-S11 |
| AC-AUDIOBOOK-12 | Position and speed survive phone restart | F03 / S12 | QA-AUDIOBOOK-001-S12 |
| AC-AUDIOBOOK-13 | Playback continues in another app and notification controls work | F04 / S13 | QA-AUDIOBOOK-001-S13 |
| AC-AUDIOBOOK-14 | Playback continues with screen off and lock-screen controls work | F04 / S14 | QA-AUDIOBOOK-001-S14 |
| AC-AUDIOBOOK-15 | The 15 labels are tappable; skips work before first play and clamp at zero | F02 / S15 | QA-AUDIOBOOK-001-S15 |
| AC-AUDIOBOOK-16 | Tap and drag the timeline while paused, preserve position on reopening the book, and reach both endpoints | F02 / S16; unavailable-file exception F01 / S04 | QA-AUDIOBOOK-001-S16 / S04 |
| AC-AUDIOBOOK-17 | Seeking during playback crosses folder tracks and continues playing | F02 / S17 | QA-AUDIOBOOK-001-S17 |
| AC-AUDIOBOOK-18 | Borderless multiplier beside +15 s: inline vertical swipe or tap to use the vertical wheel | F03 / S18; actual rate F03 / S10 | QA-AUDIOBOOK-001-S18 / S10 |
| AC-AUDIOBOOK-19 | Name and book icon identify Audiobooks in the launcher | F01 / S19 | QA-AUDIOBOOK-001-S19 |

All listed criteria have matching scenarios and QA procedures. F01–F04 and S01–S19 use the `AUDIOBOOK-001-` prefix. This is a revision of F01–F03, not a new task. S05/S06 supersede the previous remaining-time assertions while keeping their IDs; F04 is unchanged.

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

## Open questions and approval

- The behavior of a partly missing folder and an empty/unsupported-only folder is outside this revision; neither blocks review. The next Play after arriving at the exact end of a book is not specified by this revision.
- The midpoint observation window is a test convention for touch placement and whole-second display, not a performance threshold or UI requirement for fractional timestamps. Exact popup chrome, icon artwork/color and the number of speed increments per swipe are not prescribed.
- Owner review and approval of the revised scenarios are required before the next implementation pass. This does not authorize distribution, select a release-signing configuration or resolve third-party license obligations.
