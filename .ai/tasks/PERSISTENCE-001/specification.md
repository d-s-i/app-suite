# PERSISTENCE-001 — Local calendar data and manual backup

## Status and confirmed decisions

Ready for owner review, **not** permission to implement. The owner confirmed:

- Fully local, app-private data; events and later reminder settings survive normal app/device restarts and compatible in-place APK updates. No Google services, shared Android Calendar Provider, or synchronization (including Syncthing) in scope.
- Manual export/import to a user-chosen local file. Import validates the complete file, offers a pre-import recovery copy, warns and replaces only after confirmation; never silently merges or overwrites. Invalid import leaves existing data unchanged.
- Cloud backup and automatic device-to-device transfer remain disabled (as the current manifest/rules already specify). Manual exports are not scheduled automatically; loss of a device without a previous external export can mean loss of data.
- On failed save/deletion: don't claim success, don't partially alter saved data, show an error and keep the attempted edit for retry. Back after a failed save warns before discarding the unsaved edit.
- If stored data becomes unreadable: notify the owner; don't silently reset/overwrite it. No special automatic recovery UI was requested. Previously exported valid data can still be imported through the normal import action if available; this cannot recover changes made after that export.

No specific storage library/file format has been approved. Source layout: Calendar is `:calendar` in `apps/calendar-app/`; project tasks stay at the repository root. Only one Calendar app exists; shared `:design` is presentation-only and must not own app data.

## Vocabulary / boundaries

"Saved" means the user receives success only after the change is durably accepted and becomes visible through the normal calendar UI. A draft still visible in the editor is **not** saved. For a failed delete the original remains; for a failed edit the old value remains authoritative. If the user declines a discard warning, retain the attempted change. If they confirm discard, saved data remains unchanged. A full recovery copy must be user-accessible using the same local-file export/import workflow, not an unreachable internal snapshot; declining or failing to preserve it must prevent replacement.

An export must preserve sufficient event identity, content, recurrence, individual edits/cancellations and later reminder choices for lossless restoration through the app. This is a user-visible round-trip contract, **not** a commitment to JSON, ICS, SQLite, a file extension, a storage library or interoperability with other calendar apps. Import validates the whole file before replacement, including format/version and all records; partial import does not count as success. No automatic merge, conflict resolver or network sync is required.

Compatible in-place updates preserve package identity/signing and the accepted saved data. No rollback/restore guarantee after uninstall, Clear Storage, lost device or an incompatible app downgrade is asserted. Unreadable/unsupported data stays intact and an error is shown; it must never be displayed as a safe empty dataset that can be overwritten by an ordinary save. Special recovery actions other than normal import of an earlier valid export are out of scope.

## Slices, acceptance criteria and traceability

| Criterion | Confirmed outcome | Feature / scenario | QA procedure |
|---|---|---|---|
| AC-PERSISTENCE-01 | Offline event survives close/relaunch with fields | F01 / PERSISTENCE-001-S01 | QA-PERSISTENCE-001-S01 |
| AC-PERSISTENCE-02 | A daily series with no end date and its individual title edit survive device restart; the fourth occurrence is retained | F01 / PERSISTENCE-001-S02 | QA-PERSISTENCE-001-S02 |
| AC-PERSISTENCE-03 | Same-identity, same-signature compatible APK update retains data | F01 / PERSISTENCE-001-S03 | QA-PERSISTENCE-001-S03 |
| AC-PERSISTENCE-04 | Saved edit/deletion survives relaunch | F01 / PERSISTENCE-001-S04 | QA-PERSISTENCE-001-S04 |
| AC-PERSISTENCE-05 | Manual file export restores complete event/exception data to another app installation | F02 / PERSISTENCE-001-S05 | QA-PERSISTENCE-001-S05 |
| AC-PERSISTENCE-06 | Valid import offers recovery copy, warns and replaces after consent, allowing restoration | F02 / PERSISTENCE-001-S06 | QA-PERSISTENCE-001-S06 |
| AC-PERSISTENCE-07 | Cancelling import leaves data unchanged | F02 / PERSISTENCE-001-S07 | QA-PERSISTENCE-001-S07 |
| AC-PERSISTENCE-08 | Invalid/truncated file cannot partially replace saved data | F02 / PERSISTENCE-001-S08 | QA-PERSISTENCE-001-S08 |
| AC-PERSISTENCE-09 | Failed save leaves old data authoritative and draft retryable | F03 / PERSISTENCE-001-S09 | QA-PERSISTENCE-001-S09 |
| AC-PERSISTENCE-10 | Back warns before losing failed unsaved edit | F03 / PERSISTENCE-001-S10 | QA-PERSISTENCE-001-S10 |
| AC-PERSISTENCE-11 | Failed delete leaves event and can be retried | F03 / PERSISTENCE-001-S11 | QA-PERSISTENCE-001-S11 |
| AC-PERSISTENCE-12 | Unreadable local data shows an error, not a false empty calendar or automatic reset | F03 / PERSISTENCE-001-S12 | QA-PERSISTENCE-001-S12 |
| AC-PERSISTENCE-13 | When reminder controls exist, choices survive relaunch and manual round-trip | F01 / PERSISTENCE-001-S13 | QA-PERSISTENCE-001-S13 |

F01: local durability; F02: manual transfer; F03: failure safety. Feature IDs and procedure IDs remain stable. Process features sequentially in one shared workspace; PERSISTENCE-001 does not implement event or reminder semantics. S13 depends on REMINDERS-001 controls: it must be explicitly NOT_RUN until those controls exist, never marked PASS by storing placeholder values. Do not publish an event-bearing release while its durability contract remains unverified.

## Non-Gherkin security checks and QA limits

- Confirm the released Android manifest still has platform backup disabled and rules exclude cloud backup and device transfer. These are static release-artifact checks; a calendar UI assertion cannot prove a backup subsystem's policy on every OEM device. No Gherkin scenario falsely claims to prove universal absence of cloud transfers.
- Confirm storage stays within Calendar's app-private area and no Calendar Provider/network path is introduced. This requires source/manifest review in addition to offline UI behavior; no Gherkin step refers to private paths.
- Fault injection into app-private storage is not generally possible through the public GUI. S09–S11 require an operator-approved dedicated device with a genuine, reproducible OS-level storage failure established through public Settings/file-manager actions (e.g. exhausted writable storage); if it cannot be established safely, report ENVIRONMENT_ERROR or NOT_RUN with reason, never PASS. Unit/integration fault tests in the coder phase cannot be substituted for external GUI QA.
- S12 requires an actual incompatible saved dataset produced through a genuine older/newer signed app version or a naturally occurring unreadable-data condition; no test-only private file mutation. If no fixture exists, report ENVIRONMENT_ERROR or NOT_RUN, not a fabricated success.

## Assumptions and unverified surfaces

- Export format, storage technology and internal versioning are implementation choices subject to any new-dependency approval. The lossless file round-trip and import failure/consent behavior are product requirements. No speculative CSV/ICS compatibility, encryption feature or scheduled backup is inferred.
- No maximum data size, speed benchmark or automatic backup frequency was requested; do not invent one. Backups are only as current as the last explicitly exported file.
- Error wording and widget layout are not fixed; only visible error, preservation, confirmation and safe retry are required.
- Android backup/transfer configuration is presently observed in the repository; effectiveness on the owner's GrapheneOS device still requires separate verification. No external QA or phone testing was performed by the specifier.

No acceptance-critical product question remains. Owner must review this contract before any implementation. `checks/specifier.md` records actual parser/check results; those are not product tests.
