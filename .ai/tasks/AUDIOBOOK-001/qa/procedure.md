# AUDIOBOOK-001 — External QA procedure (draft)

## Shared environment, fixtures and classification

Use an approved dedicated Android test phone/emulator, not the owner's personal phone or persistent development emulator. Install the future audiobook APK normally; use its visible UI, Android's public file manager, notification shade, lock screen, device restart and settings only. Never write app-private files or invoke internal APIs. Keep test audio offline and outside any private personal library. Install the Audiobooks build under review; historical development runs are not results for this revision. Public QA for this revision has not been run.

Prepare reusable, rights-cleared local fixtures and verify their metadata and playable content independently before testing: `Atlas.mp3` (exact 02:00:00 duration, title Atlas, author Alice Martin, embedded cover and three chapters Start, Middle, End with distinct audible sections); `Voyage.m4a` (at least 05:00 playable, no title/author/cover/chapters); folder `Récit` with `01.mp3`, `02.m4a`, `03.mp3` (distinct audible tracks without bibliographic metadata, each longer than 30 seconds), `cover.txt`, and subfolder with `04.mp3`. Arrange the chapter boundaries and fixture positions so 00:01:00 falls well inside a playable chapter. If the exact fixtures or required public storage/notification/lock-screen controls are unavailable, mark affected cases ENVIRONMENT_ERROR, never PASS. Verify fixture duration and metadata through public media/file UI before running; do not assume file names establish metadata. Record APK identity, Android version, file fixtures, public steps, screen captures and audio observations for each case.

Prepare each scenario in a separate test-library state, or reset only the dedicated test app through its public UI with explicit operator approval. Never uninstall/wipe the owner's app, phone or data. To reach an exact playback position, use the public player position control if available; otherwise play/pause and verify the displayed target time before each step. If a controlled position cannot be established via public UI, classify ENVIRONMENT_ERROR. Hold the player paused for exact skip/position assertions. For timed playback, record device clock and display before/after observation, accounting for elapsed real time; do not mistake a moving position for a fixed timestamp.

For every scenario and each Examples row separately record PASS (all product observations verified), FAIL (valid setup and product contradicts any observation), ENVIRONMENT_ERROR (fixture, permission, public setup or observation unavailable), or NOT_RUN (unattempted). A missing notification despite required permissions and valid system settings is a product FAIL; denial/unavailability of test-device control is ENVIRONMENT_ERROR. Restore device permissions/settings and fixtures after QA. All actions below use public user-facing surfaces; file imports and cleanup are performed by the app or Android file manager.

# QA-AUDIOBOOK-001-S01 — Add a local MP3 with metadata

## Purpose
Verify AC-AUDIOBOOK-01. Gherkin feature AUDIOBOOK-001-F01; scenario AUDIOBOOK-001-S01.
## Preconditions
Shared dedicated environment; verified Atlas fixture and storage access.
## Initial state
Empty audiobook library; Atlas.mp3 present in user-accessible storage.
## Actions
1. Open the app's add-book UI and select Atlas.mp3.
2. Inspect the resulting library entry.
## Expected observations
Exactly one book Atlas, author Alice Martin, fixture cover and duration 02:00:00.
## Failure conditions
Missing/duplicate entry, wrong title/author/cover/duration or crash with valid fixture is FAIL; missing fixture/import access is ENVIRONMENT_ERROR.
## Cleanup
Remove this test book via public UI if available; otherwise prepare a separate approved clean test-library state.

# QA-AUDIOBOOK-001-S02 — M4A fallback metadata

## Purpose
Verify AC-AUDIOBOOK-02. Gherkin feature AUDIOBOOK-001-F01; scenario AUDIOBOOK-001-S02.
## Preconditions
Shared environment; verified metadata-free Voyage.m4a.
## Initial state
Empty library; Voyage.m4a accessible in user storage.
## Actions
1. Add Voyage.m4a using the app's public UI.
2. Inspect its library entry.
## Expected observations
One entry titled Voyage.m4a, with Auteur inconnu and a generic cover.
## Failure conditions
Wrong/missing fallback, extra books or playback rejection of valid M4A is FAIL; inaccessible fixture is ENVIRONMENT_ERROR.
## Cleanup
Remove test entry through public UI or prepare an approved clean test state.

# QA-AUDIOBOOK-001-S03 — Folder as one ordered book

## Purpose
Verify AC-AUDIOBOOK-03. Gherkin feature AUDIOBOOK-001-F01; scenario AUDIOBOOK-001-S03.
## Preconditions
Shared environment; verified Récit folder and all specified direct files/subfolder.
## Initial state
Empty library; Récit contains the five fixture items stated above.
## Actions
1. Add Récit as a folder through the app's public selection UI.
2. Open its library entry and chapter list.
## Expected observations
One book Récit with Auteur inconnu and generic cover; exactly three chapters in order 01.mp3, 02.m4a, 03.mp3. No cover.txt or subfolder 04.mp3 track appears.
## Failure conditions
Wrong count/order, ignored playable track, included extra item or wrong fallback is FAIL; folder inaccessible through public selection UI due to test-environment constraints is ENVIRONMENT_ERROR.
## Cleanup
Remove the test book through public UI or prepare an approved clean state; retain original fixture files.

# QA-AUDIOBOOK-001-S04 — Missing file retains book and progress

## Purpose
Verify AC-AUDIOBOOK-04. Gherkin feature AUDIOBOOK-001-F01; scenario AUDIOBOOK-001-S04.
## Preconditions
Shared environment; Android file manager can move Voyage.m4a out of the selected location without erasing app data.
## Initial state
Only Voyage.m4a is added; use visible player controls to pause at 00:01:00 and verify its position.
## Actions
1. Leave the app; move Voyage.m4a to another user-accessible location through the public file manager.
2. Reopen the library and try to start the book.
3. Inspect the library and saved position. If the unavailable book's timeline is visible, tap a different point and drag toward an endpoint, then read the position again.
## Expected observations
Voyage.m4a remains listed with Fichier introuvable; no audio starts; saved position remains 00:01:00. If the timeline is visible, tap and drag it and confirm neither action changes that position; a hidden timeline also meets the no-seek requirement.
## Failure conditions
Disappearing entry, audio playing from the missing location, lost position or missing message is FAIL; file move impossible on the test device is ENVIRONMENT_ERROR.
## Cleanup
Restore the fixture to its original location using the file manager; prepare a new clean test-library state if needed.

# QA-AUDIOBOOK-001-S05 — Play, pause and resume

## Purpose
Verify AC-AUDIOBOOK-05. Gherkin feature AUDIOBOOK-001-F02; scenario AUDIOBOOK-001-S05.
## Preconditions
Shared environment; verified 02:00:00 Atlas fixture and controllable audible output.
## Initial state
Atlas.mp3 added and paused exactly at 00:01:00 on the left; total duration 02:00:00 on the right.
## Actions
1. Play and observe audible playback and advancement of the left time; read the right time again.
2. Pause and compare two readings of the left time separated by at least two seconds.
3. Resume and observe audible continuation from the paused position.
## Expected observations
The left time rises from 00:01:00 while playing, holds while paused, and advances from the paused position after resume. The right time stays at 02:00:00.
## Failure conditions
No audible playback with valid output, changing or incorrect total at right, moving elapsed time while paused, or incorrect resume position is FAIL; unavailable audio output or fixture is ENVIRONMENT_ERROR.
## Cleanup
Pause, restore volume/settings and return to the library.

# QA-AUDIOBOOK-001-S06 — Fifteen-second skips

## Purpose
Verify AC-AUDIOBOOK-06. Gherkin feature AUDIOBOOK-001-F02; scenario AUDIOBOOK-001-S06.
## Preconditions
Shared environment; verified Atlas duration.
## Initial state
Atlas.mp3 is paused at 00:01:00, with total duration 02:00:00 on the right.
## Actions
1. Tap the forward skip icon exactly once; record both times.
2. Tap the rewind icon exactly once; record both times and the playback state.
## Expected observations
Elapsed on the left goes to 00:01:15, then 00:01:00. Total on the right stays at 02:00:00 after each skip. Playback remains paused.
## Failure conditions
Any other displayed time or an ineffective skip is FAIL; inability to set initial time publicly is ENVIRONMENT_ERROR.
## Cleanup
Pause and return to library.

# QA-AUDIOBOOK-001-S07 — Navigate folder tracks

## Purpose
Verify AC-AUDIOBOOK-07. Gherkin feature AUDIOBOOK-001-F02; scenario AUDIOBOOK-001-S07.
## Preconditions
Shared environment; Récit fixture present with distinct audible tracks.
## Initial state
Récit added; 01.mp3 playing.
## Actions
1. Tap next chapter; inspect current chapter and audible track.
2. Choose 03.mp3 from chapter list; inspect current chapter and audible track.
3. Tap previous chapter; inspect current chapter and audible track.
## Expected observations
In order the active/audible chapters are 02.m4a, 03.mp3, 02.m4a.
## Failure conditions
Wrong chapter/audio or missing controls is FAIL; unavailable fixture/audio output is ENVIRONMENT_ERROR.
## Cleanup
Pause; return to library.

# QA-AUDIOBOOK-001-S08 — Chapterless file

## Purpose
Verify AC-AUDIOBOOK-08. Gherkin feature AUDIOBOOK-001-F02; scenario AUDIOBOOK-001-S08.
## Preconditions
Shared environment; verified chapterless Voyage.m4a.
## Initial state
Voyage.m4a added and available.
## Actions
1. Open Voyage.m4a in player and begin playback.
2. Inspect chapter controls and chapter list access.
## Expected observations
Audio plays continuously; no chapter list or previous/next chapter controls are visible.
## Failure conditions
Missing playback or visible chapter controls/list is FAIL; fixture unavailable is ENVIRONMENT_ERROR.
## Cleanup
Pause; return to library.

# QA-AUDIOBOOK-001-S09 — Chapters inside one file

## Purpose
Verify AC-AUDIOBOOK-09. Gherkin feature AUDIOBOOK-001-F02; scenario AUDIOBOOK-001-S09.
## Preconditions
Shared environment; verify Atlas contains Start, Middle and End chapters through an independent public media UI.
## Initial state
Atlas added; Start playing.
## Actions
1. Tap next chapter and verify Middle by label and audio.
2. Choose End in the list and verify its label and audio.
3. Tap previous chapter and verify Middle by label and audio.
## Expected observations
Middle, End, Middle become active in that order.
## Failure conditions
Missing/wrong controls or wrong audio/label is FAIL; unavailable valid chapter fixture is ENVIRONMENT_ERROR.
## Cleanup
Pause; return to library.

# QA-AUDIOBOOK-001-S10 — All eight playback speeds

## Purpose
Verify AC-AUDIOBOOK-10. Gherkin feature AUDIOBOOK-001-F03; scenario outline AUDIOBOOK-001-S10.
## Preconditions
Shared environment; Atlas fixture, controlled audible output and independent external stopwatch with seconds display. Owner-approved measurement: observe 60 real seconds, expected displayed audio progression is 60 × selected speed seconds, tolerance ±2 seconds.
## Initial state
For each independent row start Atlas.mp3 playing at 1× in a long audible segment. Run all eight values 0.25×, 0.5×, 0.75×, 1×, 1.25×, 1.5×, 1.75×, 2×.
## Actions
1. Tap the multiplier beside +15 seconds, scroll the wheel to the row's speed and tap it. Read the resulting multiplier.
2. Record the displayed position and start the external stopwatch, wait 60 real seconds while audio plays, then record the displayed position again. Compare position change with 60 × row speed seconds, allowing ±2 seconds; record measured values and audible continuity.
3. Restore 1× before the next row.
## Expected observations
Every selected value is displayed, actual playback progression over 60 real seconds is within ±2 seconds of 60 × selected speed, and audio continues; all eight rows must pass independently.
## Failure conditions
Missing value, incorrect display/rate or stopped audio with valid fixture is FAIL; unavailable accurate stopwatch, position display or fixture is ENVIRONMENT_ERROR, not PASS from label alone.
## Cleanup
Pause and reset speed to 1× using visible controls.

# QA-AUDIOBOOK-001-S11 — Independent progress per book

## Purpose
Verify AC-AUDIOBOOK-11. Gherkin feature AUDIOBOOK-001-F03; scenario AUDIOBOOK-001-S11.
## Preconditions
Shared environment; both Atlas and Voyage present with valid output.
## Initial state
Use visible controls to pause Atlas at 00:01:00 and Voyage at 00:02:00; verify both values before navigating away.
## Actions
1. Return to Atlas from library and read its position before pressing Play.
2. Return to Voyage from library and read its position before pressing Play.
## Expected observations
Atlas displays 00:01:00 and Voyage 00:02:00; the two positions are not conflated.
## Failure conditions
Incorrect/missing saved position is FAIL; fixture or public position control unavailable is ENVIRONMENT_ERROR.
## Cleanup
Pause; return to library.

# QA-AUDIOBOOK-001-S12 — Restore progress and speed after phone reboot

## Purpose
Verify AC-AUDIOBOOK-12. Gherkin feature AUDIOBOOK-001-F03; scenario AUDIOBOOK-001-S12.
## Preconditions
Shared environment; operator-approved restart of dedicated device, stable storage and unlocked device access after reboot.
## Initial state
Atlas added and paused at exactly 00:01:00 with speed 1.5× selected; verify settings in player before restarting.
## Actions
1. Restart the phone through public device controls, without clearing app data or moving fixture files.
2. Reopen the audiobook app and Atlas; read position and speed before starting.
3. Resume playback and verify audio begins at the stored position at selected speed.
## Expected observations
00:01:00 and 1.5× are displayed and used after reboot, without a fresh-start reset.
## Failure conditions
Lost position or speed, wrong resume point or silent playback with valid output is FAIL; inability to reboot the dedicated test device safely is ENVIRONMENT_ERROR.
## Cleanup
Pause; restore 1× and normal device settings.

# QA-AUDIOBOOK-001-S13 — Background notification controls

## Purpose
Verify AC-AUDIOBOOK-13. Gherkin feature AUDIOBOOK-001-F04; scenario AUDIOBOOK-001-S13.
## Preconditions
Shared environment; notification presentation permitted through public Android settings, audio output available.
## Initial state
Atlas playing with notification access allowed on the dedicated device.
## Actions
1. Switch to another app and listen to Atlas.
2. Open notification shade; locate audiobook controls and tap pause.
3. Verify silence and stable position, then tap resume and verify audible continuation from that position.
## Expected observations
Playback continues in other app; playback notification exposes pause/resume and both work without reopening audiobook UI.
## Failure conditions
Playback stops unexpectedly, notification absent under valid settings or controls ineffective is FAIL; test-device notification/audio access unavailable is ENVIRONMENT_ERROR.
## Cleanup
Pause; return to audiobook app, restore notification settings if changed.

# QA-AUDIOBOOK-001-S14 — Locked-screen controls

## Purpose
Verify AC-AUDIOBOOK-14. Gherkin feature AUDIOBOOK-001-F04; scenario AUDIOBOOK-001-S14.
## Preconditions
Shared environment; public Android settings allow media controls on lock screen; safe dedicated-device lock access and audible output.
## Initial state
Atlas playing and the phone unlocked.
## Actions
1. Lock phone and turn screen off; verify audio remains audible.
2. Wake screen without unlocking; locate playback controls.
3. Pause and verify silence/stable position; resume and verify audio continues from paused position.
## Expected observations
Audio continues with screen off; visible locked-screen pause/resume controls work without unlocking.
## Failure conditions
Unexpected stop, controls absent under valid system settings or ineffective control is FAIL; lock-screen/media access unavailable in fixture is ENVIRONMENT_ERROR.
## Cleanup
Unlock; pause and restore the test device's original lock-screen settings.

# QA-AUDIOBOOK-001-S15 — Skip before first playback

## Purpose
Verify AC-AUDIOBOOK-15. Feature AUDIOBOOK-001-F02; scenario AUDIOBOOK-001-S15.
## Preconditions
Dedicated test device with a playable Voyage.m4a fixture; use a fresh library entry with no saved listening position.
## Initial state
Voyage open at 00:00:00; Play visible and not yet pressed.
## Actions
1. Tap the printed `15` under the rewind icon; read elapsed time.
2. Tap the printed `15` under the forward icon twice; read elapsed time.
3. Tap the rewind `15` once more; read elapsed time and inspect the transport state.
## Expected observations
The three readings are 00:00:00, 00:00:30 and 00:00:15 respectively; Play stays available and audio never starts.
## Failure conditions
Wrong readings, a non-responsive `15` label or audio starting is FAIL. An unavailable fixture or unusable test device is ENVIRONMENT_ERROR.
## Cleanup
Return to the library; use a fresh entry or separate test library for the next run.

# QA-AUDIOBOOK-001-S16 — Tap and drag the timeline while paused

## Purpose
Verify AC-AUDIOBOOK-16. Feature AUDIOBOOK-001-F02; scenario AUDIOBOOK-001-S16.
## Preconditions
Dedicated test device; independently verified Voyage.m4a fixture of exactly 00:05:00 and controllable audio output.
## Initial state
Voyage open and paused at 00:00:00 with 00:05:00 shown at right.
## Actions
1. Tap halfway between the visible endpoints of the timeline. Record elapsed time and the play/pause state.
2. Use the in-app back arrow and reopen Voyage. Read elapsed time before touching the timeline again.
3. Drag the marker to the right endpoint, release, and record both times.
4. Drag the marker to the left endpoint, release, and record elapsed time and the play/pause state.
## Expected observations
The midpoint reads 00:02:29–00:02:31 inclusive and the same displayed position is restored on reopening. The endpoints read 00:05:00 and 00:00:00 respectively. Right-hand total remains 00:05:00 at the right endpoint. No operation starts playback.
## Failure conditions
Incorrect midpoint, endpoint, restored position, right-hand total, or playback starting is FAIL. Unavailable verified fixture or touch input is ENVIRONMENT_ERROR.
## Cleanup
Leave playback paused and return to the library.

# QA-AUDIOBOOK-001-S17 — Seek across folder tracks during playback

## Purpose
Verify AC-AUDIOBOOK-17. Feature AUDIOBOOK-001-F02; scenario AUDIOBOOK-001-S17.
## Preconditions
Dedicated test device with audible output. Use the Récit fixture with exactly three direct compatible files of 65 seconds each and distinct audible sections.
## Initial state
Récit is open and playing the opening of 01.mp3, at 1×.
## Actions
1. Tap 75% of the distance from the left endpoint to the right endpoint of the timeline. Observe the active chapter and listen to the transition.
2. Drag the marker back to 25% of that same distance and release. Observe the chapter, listen again and confirm that elapsed time advances without pressing Play.
## Expected observations
After the tap, 03.mp3 is shown and heard. After the drag, 01.mp3 is shown and heard from the earlier position; elapsed time advances without a separate Play action.
## Failure conditions
Wrong chapter or audio, wrong direction of seek, or a pause requiring an explicit resume is FAIL. Unavailable fixtures, touch input or audible output are ENVIRONMENT_ERROR.
## Cleanup
Pause and return to the library.

# QA-AUDIOBOOK-001-S18 — Adjust speed directly or with the wheel

## Purpose
Verify AC-AUDIOBOOK-18. Feature AUDIOBOOK-001-F03; scenario AUDIOBOOK-001-S18. Actual rate is measured separately in S10.
## Preconditions
Dedicated Android test device, including a 320 dp wide portrait viewport at normal text scale to reproduce the reported layout issue; playable chapterless Voyage.m4a.
## Initial state
Voyage is open at 1×. No chooser is open and no media is playing.
## Actions
1. Inspect the value beside +15 seconds. Swipe up starting near the bottom of its touch target and finishing near the top, then release.
2. Read the updated multiplier and confirm no chooser opened. Tap the value and scroll vertically until 0.75× is visible; tap that choice.
3. Check that the wheel is closed and the multiplier shows 0.75×. Swipe down over the same target, reversing the direction of step 1, and read the value again.
## Expected observations
At rest, the same transport row shows +15 seconds immediately followed by only 1×, without border, side chevrons or a visible `Vitesse` caption on the control. Upward swipe raises the multiplier without opening the wheel. A tap opens a vertical wheel; tapping 0.75× closes it and displays 0.75×. Downward swipe lowers it without opening a chooser. No exact count of increments per swipe is required.
## Failure conditions
Wrong placement or rest appearance, no change or wrong direction on a swipe, chooser opened by a swipe, or inability to select and close via the vertical wheel is FAIL. Unavailable fixture, required viewport or touch input is ENVIRONMENT_ERROR.
## Cleanup
Reset to 1× using the wheel; return to the library.

# QA-AUDIOBOOK-001-S19 — Identify Audiobooks in the launcher

## Purpose
Verify AC-AUDIOBOOK-19. Feature AUDIOBOOK-001-F01; scenario AUDIOBOOK-001-S19.
## Preconditions
Dedicated test device with an app drawer that displays names and icons; the Audiobooks build under review is installed.
## Initial state
Android home screen visible; app not in the foreground.
## Actions
1. Open the Android app drawer and locate the app entry; record the label and icon.
2. Tap that entry and verify the screen that opens.
## Expected observations
The label is `Audiobooks`, its icon depicts a book, and tapping the entry opens the audiobook library.
## Failure conditions
Wrong or missing label, missing book icon, or failure to open the library is FAIL. A launcher that does not expose a labelled app drawer is ENVIRONMENT_ERROR for this procedure.
## Cleanup
Return to the Android home screen without clearing app data.
