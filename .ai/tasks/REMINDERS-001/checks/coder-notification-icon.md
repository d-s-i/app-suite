# REMINDERS-001 — Dedicated status-bar icon

The owner approved a dedicated small icon for Calendar reminders. `AndroidReminders.kt` now uses `ic_calendar_notification.xml`: a 24 dp monochrome calendar glyph occupying 20 × 20 units of its viewport. The adaptive launcher icon still uses its original monochrome layer. No reminder logic, dependency, permission or launcher resource changed.

Verification: `nix develop .#android --offline -c ./gradlew --offline :calendar:assembleDebug :calendar:testDebugUnitTest :calendar:lintDebug --max-workers=1 -Dorg.gradle.jvmargs=-Xmx640m` passed (164 JVM tests). At delivery preflight, `android-dev` was stopped and swap was effectively exhausted (16 KiB free); the emulator was not started. No install or visual notification check performed. No commit, push or release.
