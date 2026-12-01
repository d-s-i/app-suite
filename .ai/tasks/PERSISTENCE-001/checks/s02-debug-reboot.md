# PERSISTENCE-001-S02 — Dedicated offline reboot

**PASS on the debug fixture (2026-11-30 UTC).** Used dedicated AOSP API 35 `persistence-s03-test` (`emulator-5584`) with the existing `app.local.calendar` debug build, version code 3 and the certificate recorded in `s03-debug-upgrade.md`. No installation was necessary. Airplane mode was enabled, Wi-Fi was disabled and Google Play services were not installed before or after reboot.

Created the all-day daily Course series from February 15, 2028 using Calendar's + form. Changed only the February 16 occurrence, using the This occurrence scope, to Custom. Used `adb -s emulator-5584 reboot` for the actual OS restart, not an activity recreation; the kernel boot ID changed. Relaunched Calendar and revisited the four days. The calendar's Day view showed exactly one series entry per day and the details UI confirmed its date, All day and Every day:

| February 2028 | Before | After |
| --- | --- | --- |
| 15 | Course | Course |
| 16 | Custom | Custom |
| 17 | Course | Course |
| 18 | Course | Course |

Before/after UI XML, screenshots, boot IDs and launch log: `/tmp/persistence-s03.EFnqVG/s02/`. Deleted the synthetic series through Calendar and stopped only the dedicated fixture. No owner emulator, phone, package signing or production code changed. This is separate device-boundary evidence; the generated instrumentation case remains skipped because the reboot kills its runner. No release or GrapheneOS claim.
