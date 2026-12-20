# PERSISTENCE-001 — Public-interface QA procedure

## Shared environment and classification

Use the candidate Calendar APK on a **dedicated offline AOSP test device**, no Google Play services or personal data. Record device/OS/build version/application ID/signing identity, and obtain operator approval for every fresh-install, reboot, storage-exhaustion or in-place APK-upgrade fixture. Do not uninstall, wipe, clear data or change the owner emulator/phone. Create test events only through Calendar's + form; choose export/import through public UI and Android's system file picker. Do not use app-private files, internal APIs, injected repositories or test-only hooks. Use the existing EVENTS-001 contract for a one-time event and a recurrence with a single changed occurrence. Restore altered device Settings and remove only synthetic events/files via public UI after each case. Record screenshots and observed field values.

Classification per scenario: **PASS** only after all observations; **FAIL** if the product contradicts an observation with valid setup; **ENVIRONMENT_ERROR** if required device/OS/file-manager setup or an older compatible build cannot be established safely; **NOT_RUN** if not attempted. A failed product save/import is FAIL, not ENVIRONMENT_ERROR, when the environmental setup is valid. Scenarios dependent on EVENTS-001/REMINDERS-001 cannot be marked PASS until their public controls exist. No procedure is executed at specification time.

# QA-PERSISTENCE-001-S01 — Reopen saved data offline

## Purpose
Verify an event survives a normal app close/relaunch without cloud access.

## Preconditions
Dedicated offline device, no Play services; EVENTS-001 creation/details available.

## Initial state
Calendar has no synthetic events; prepare date 2028-02-15 through the public date picker.

## Actions
1. Create Dentist, 09:00, description Checkup; save and verify success.
2. Leave Calendar through the launcher or system navigation, close it using the system recent-apps interface, then relaunch from the launcher without clearing data.
3. Navigate to February 15 and open Dentist details.

## Expected observations
Dentist appears at 09:00, retains Checkup and computed 10:00 end; no sign-in or network needed.

## Failure conditions
Any missing/altered event, failed launch or required account/network is FAIL; unavailable fixture is ENVIRONMENT_ERROR.

## Cleanup
Delete Dentist through the app; restore device Settings, preserve evidence.

# QA-PERSISTENCE-001-S02 — Restart with series exception

Gherkin: PERSISTENCE-001-F01 / PERSISTENCE-001-S02.

## Purpose
Verify that a daily series with no end date and its single-occurrence title change survive a device restart.

## Preconditions
Dedicated rebootable fixture; EVENTS-001 recurrence and per-occurrence editing available.

## Initial state
Through Calendar’s + form, create an all-day event named Course on February 15, 2028, repeating every day with no end date. Edit the February 16 occurrence, choose the scope for that occurrence only, and save its title as Custom.

## Actions
1. Before restarting, verify one occurrence on each date: Course on February 15, Custom on February 16 instead of Course, and Course on February 17 and 18.
2. Restart the dedicated device using its normal system controls, unlock it, keep it offline, and open Calendar.
3. Revisit February 15–18 and check the title and number of occurrences of this series on each date.

## Expected observations
Course appears once on each of February 15, 17 and 18. February 16 has exactly one occurrence of the series, titled Custom rather than Course.

## Failure conditions
A missing or duplicate occurrence or an incorrect title is FAIL; inability to restart the dedicated fixture is ENVIRONMENT_ERROR.

## Cleanup
Delete the complete synthetic series via its public controls, retaining evidence and restoring settings.

# QA-PERSISTENCE-001-S03 — Compatible in-place APK update

## Purpose
Check retention during an actual same-identity/same-signature version increase.

## Preconditions
Two genuine compatible, signed Calendar APK builds with increasing version code, approved for the dedicated fixture. Verify package/signature/version metadata using documented Android SDK commands; do not use debug over release or regenerate a key.

## Initial state
Install the older APK on the dedicated test device and save Picnic all-day February 15, 2028. Record app details and first-install metadata if publicly available.

## Actions
1. Install the newer APK **in place** through normal Android APK installation; no uninstall/clear.
2. Launch Calendar offline; navigate to February 15 and open Picnic.

## Expected observations
Picnic remains all-day on February 15; no manual import/account; app is running newer version with same identity.

## Failure conditions
Data loss, signature mismatch/installation failure caused by candidate build or new account gate is FAIL; missing compatible fixture is ENVIRONMENT_ERROR.

## Cleanup
Keep the test device at its newest compatible build; delete only Picnic through the UI. Never downgrade/wipe as cleanup.

# QA-PERSISTENCE-001-S04 — Relaunch after edit and deletion

## Purpose
Prove updates and deletions, not only initial creates, are durable.

## Preconditions
Dedicated device with EVENTS-001 edit/delete controls.

## Initial state
Create separate events Keep and Remove on February 15, 2028 through +.

## Actions
1. Edit Keep description to Updated and save; delete Remove and confirm.
2. Close/relaunch Calendar normally without clearing app data.
3. Inspect February 15 and Keep details.

## Expected observations
Keep has Updated; Remove remains absent.

## Failure conditions
Reversion, duplication or missing Keep is FAIL.

## Cleanup
Delete Keep via the app and preserve evidence.

# QA-PERSISTENCE-001-S13 — Reminder preferences survive when available

## Purpose
Verify storage and manual export/import of actual reminder choices, not delivery.

## Preconditions
REMINDERS-001 controls must be implemented; otherwise mark NOT_RUN with dependency reason, not PASS.

## Initial state
Create Dentist with exactly one-hour and one-day advance choices using the public editor.

## Actions
1. Close/relaunch Calendar normally and inspect Dentist's reminder settings.
2. Export to a user-chosen local file; import into an empty Calendar installation on another operator-approved dedicated device.
3. Open Dentist there and inspect the two settings.

## Expected observations
Exactly the one-hour and one-day preferences remain after relaunch and import. No notification-delivery success is inferred.

## Failure conditions
Missing, changed or duplicate settings is FAIL; unavailable reminder UI is NOT_RUN as a dependency, not a fake PASS.

## Cleanup
Delete only synthetic Dentist and backup file from test fixtures after preserving evidence.

# QA-PERSISTENCE-001-S05 — Manual round-trip to another installation

## Purpose
Verify lossless local export/import without synchronization.

## Preconditions
Two operator-approved dedicated installations; both have compatible Calendar versions and public +/export/import controls. No Play or network is needed.

## Initial state
On device A create Dentist at 09:00 on February 15, 2028 with Checkup; create all-day Course with recurrence covering February 16, then customize only that occurrence's title to Custom. Device B has no events.

## Actions
1. From A choose Export, choose a local file through the system picker and complete export; verify the resulting file is selectable.
2. Transfer that saved file to B using user-facing file transfer/file manager, not app-private data access or live sync.
3. In B choose Import and select the file; confirm if requested. Open both events, series details and the individual exception.

## Expected observations
Dentist/Checkup/09:00, Course rule and Custom date/title are preserved; no Google account or background sync needed.

## Failure conditions
Missing/duplicate data, changed recurrence/exception or mandatory network is FAIL; no second approved device/transfer facility is ENVIRONMENT_ERROR.

## Cleanup
Delete only QA events and test backup file from dedicated fixtures via public UI.

# QA-PERSISTENCE-001-S06 — Valid replacement and recovery copy

## Purpose
Verify controlled replacement and usable recovery of prior data.

## Preconditions
Dedicated installation and user-chosen local document location with enough space for an additional backup copy.

## Initial state
Through UI save Existing; separately prepare a valid Calendar export containing only Imported. Restore Existing as the current calendar before this case.

## Actions
1. Choose Import of the Imported-only file and inspect the replacement warning.
2. Before confirmation, choose/save the offered recovery copy of Existing to a user-chosen accessible file; verify it is available in the system picker.
3. Confirm replacement. Inspect events: Imported once and Existing absent.
4. Import the recovery copy with confirmation as needed; inspect restored Existing and absence of Imported.

## Expected observations
The copy precedes replacement, the warning explicitly states replace rather than merge, no partial intermediate data, and the copy can restore Existing through the same public import action.

## Failure conditions
Silent replacement, unusable copy, merged duplicates, lost Existing before consent or inability to restore the saved copy is FAIL.

## Cleanup
Remove synthetic events and both test files via public UI, restoring test Settings.

# QA-PERSISTENCE-001-S07 — Cancelled import preserves saved data

## Purpose
Ensure preview/cancel does not overwrite current events.

## Preconditions
Dedicated device and two valid exports from the same compatible Calendar version.

## Initial state
Current calendar contains Existing; user-chosen file contains Imported only.

## Actions
1. Choose Import and select the Imported-only file.
2. Cancel at the replacement prompt; return to calendar and inspect event details.

## Expected observations
Existing retains its original details, Imported does not appear.

## Failure conditions
Any overwrite, partial import or lost event on cancel is FAIL.

## Cleanup
Delete synthetic Existing and test files through public UI, not app data reset.

# QA-PERSISTENCE-001-S08 — Reject invalid and truncated files

## Purpose
Reject a bad file before any replacement.

## Preconditions
Dedicated device with a public text editor/file manager and valid exported Calendar file; do not access app-private storage. Execute both Examples rows independently.

## Initial state
Save Existing through Calendar with original details. For the first row create an ordinary plain text file unrelated to Calendar export; for the second row make a visibly truncated copy of an export in the user-chosen documents folder through user-facing file editing/transfer. Record the row file type.

## Actions
1. Use Import to select the row file; inspect error/confirmation state.
2. Return to Calendar, inspect Existing details and the complete synthetic event list.

## Expected observations
A file-validation error is visible, Existing remains unchanged and no partial imported event exists. No replacement consent can turn an invalid file into an accepted import.

## Failure conditions
Accepted/truncated data, lost Existing, partially imported events or silent success is FAIL; inability to produce a truncated file using public tools is ENVIRONMENT_ERROR for that row.

## Cleanup
Remove synthetic data/files via public UI after evidence is preserved.

# QA-PERSISTENCE-001-S09 — Failed save and retry

Owner-approved exception (2026-12-03), also applicable to S10 and S11: the shell may prepare and verify genuine guest storage exhaustion on the disposable offline AOSP emulator using synthetic files in shared Downloads. No app-private access or injected failures. Calendar actions and assertions remain public GUI only; free space through Files. Retained public captures may be reviewed without a live replay using `node .ai/tasks/PERSISTENCE-001/qa/scripts/storage-evidence.mjs`. This exception does not apply to S12.

## Purpose
Verify a real storage failure never claims success or loses a pending edit.

## Preconditions
Operator-approved dedicated test device only. Establish inability to write through public OS storage controls/file manager (e.g. safely exhaust available writable space) without touching app-private files; record how this was achieved and verify it is a genuine environmental write failure. If this setup cannot be safely produced, record ENVIRONMENT_ERROR or NOT_RUN, not PASS.

## Initial state
Save Existing with description Original before inducing the failure.

## Actions
1. Open Edit, change description to Revised and press Save under the verified failure condition.
2. Read error and verify Revised remains in the editor; do not call it saved.
3. Restore free storage through public UI, then press Retry/Save; reopen details and inspect Revised.
4. In a separate fresh run of the same fixture, repeat steps 1–2, use the discard warning to leave the failed draft, then relaunch and inspect that Original was never overwritten by the failed save.

## Expected observations
No success on failure; retryable Revised; Original authoritative until successful retry; after retry Revised is saved. No partial write.

## Failure conditions
False success, lost draft without warning, Old value changed before retry or retry fails under valid restored conditions is FAIL.

## Cleanup
Restore device storage/Settings, remove QA event through public UI, preserve failure evidence. Do not run on owner phone/emulator.

# QA-PERSISTENCE-001-S10 — Warn before abandoning a failed edit

## Purpose
Verify Back gives the owner a chance to keep a failed, unsaved edit.

## Preconditions
Same dedicated real storage-failure setup as S09; no fault-injection private API.

## Initial state
Existing has saved Original; failed attempt to save Revised is visible in its editor.

## Actions
1. Press system Back; inspect discard warning before choosing an action.
2. Choose Continue editing and inspect Revised still in the editor.
3. Restore free storage and retry Save; inspect final details (or use warning-confirmed discard in a fresh independent fixture to verify Original stays saved).

## Expected observations
Warning identifies unsaved Revised, continuing keeps it retryable, saved data remains Original until successful retry.

## Failure conditions
Silent draft loss, missing warning, false success or changed saved value before retry is FAIL.

## Cleanup
Restore storage, delete only synthetic event, retain evidence.

# QA-PERSISTENCE-001-S11 — Failed deletion and retry

## Purpose
Verify a failed delete cannot remove saved data or report success.

## Preconditions
Same approved, reproducible dedicated storage failure setup as S09.

## Initial state
Existing is saved and visible before inducing failure.

## Actions
1. Request/delete Existing through normal details and confirm while failure condition holds.
2. Inspect error and confirm Existing is still available with its original details.
3. Restore storage, retry deletion through normal UI, inspect calendar and relaunch to verify absence.

## Expected observations
Error then intact event; after successful retry, event absent and remains absent.

## Failure conditions
False success, partial deletion, lost details or failed retry under restored conditions is FAIL.

## Cleanup
Restore original storage/Settings and retain evidence; do not clear app data.

# QA-PERSISTENCE-001-S12 — Unreadable local data reports error without reset

Owner-approved exception (2026-12-03) for the disposable offline AOSP emulator only: create a synthetic event through Calendar, stop the app, and damage only the header of that installation’s SQLite database. Launch Calendar normally and observe the public UI. Compare file hashes before and after the launch to verify non-modification, then discard the disposable fixture. This checks an induced failure, not naturally unreadable data or an incompatible signed upgrade. Replay from the repository root with `ANDROID_SERIAL=emulator-5582 bash .ai/tasks/PERSISTENCE-001/qa/scripts/s12-fixture.sh` in a unit limited to three minutes; set the SDK and `adb` on PATH. The original fixture requirements below remain the baseline outside this exception.

## Purpose
Do not portray corrupted/incompatible data as an empty calendar ready for new writes.

## Preconditions
A genuine, operator-approved dedicated device with saved data that the current signed APK cannot read (for example a real incompatible on-device format after a compatible-identity app update), obtained without app-private file tampering or a test-only API. If no safe public fixture exists, mark NOT_RUN/ENVIRONMENT_ERROR with reason; never simulate this using a bad Import file, which is S08.

## Initial state
Known prior saved event collection before the data becomes unreadable. Record the provenance of the real format/failure and retain any earlier manual export.

## Actions
1. Launch Calendar normally and inspect the visible error and calendar state.
2. Attempt to navigate/save only if the public UI permits it; do not confirm destructive operations or clear data.

## Expected observations
Visible unreadable-data error; no silent empty calendar presented as authoritative; no automatic erase/replace. The previously saved data bytes are not inspected directly through this public-interface QA; their preservation additionally requires coder/source and safe upgrade checks.

## Failure conditions
No error, silent replacement/empty acceptance or automatic reset is FAIL. Unavailable safe fixture is NOT_RUN/ENVIRONMENT_ERROR, not product PASS.

## Cleanup
Do not wipe/downgrade this fixture. Preserve it for diagnosis; restore through ordinary import of a *previously valid* export only with operator consent and after preserving any accessible recovery copy. Do not promise recovery without such a file.
