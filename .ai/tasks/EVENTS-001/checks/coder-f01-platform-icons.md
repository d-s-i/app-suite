# EVENTS-001-F01 — platform icons, 14sp date/time, short install helper

Owner explicitly rejected native emoji and requested proper icons, consistent alignment and smaller font; also asked for a shorter Calendar installation command. Replaced the four emoji in `EventEditor.kt` with actual Android framework drawable resources (`android.R.drawable.ic_menu_today`, `ic_menu_compass`, `ic_menu_rotate`, `ic_menu_edit`), displayed as 24dp native `ImageView`s in the existing 40dp form gutter via already-present Compose UI interop. Kept the outer icon alignment, no new asset/code copied from Proton and no new library dependency. Normal date/hour rows are now **14sp**, down from 16sp; dates still wrap at enlarged device fonts. Existing storage and 1–24-hour, then minute, picker logic untouched. The targeted UI layout test now rejects emoji text, checks aligned icon positions and asserts 14sp date text.

For a no-argument `android install` from `app-suite` root, the existing canonical user-managed `~/nixos-config/common/android-commands.sh` now selects `apps/calendar-app/build/outputs/apk/debug/calendar-debug.apk` when present; explicit APK arguments still win and other projects retain the old default. Two dependency-free tests were added in `~/nixos-config/common/android-commands.test.mjs`, with documentation updated in `~/nixos-config/common/android-dev.md`. No new script, lockfile, emulator settings or credentials were added. `android install` requires the emulator already running (otherwise `android start` first); it does not silently create/boot another emulator. This helper change is not an app-suite module or a new APK.

Checks (repository root unless indicated):

```sh
./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance :calendar:assembleDebug :calendar:assembleDebugAndroidTest
ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:acceptanceTest :calendar:lintDebug :design:lintDebug
node --test ~/nixos-config/common/android-commands.test.mjs ~/nixos-config/common/android-shell.test.mjs
```

Results: 28 JVM, 5 generator and **81 Android tests** passed (49 CAL, 24 F01, 3 storage, 5 editor); lint 0 errors/8 advisory warnings; **15 helper tests** passed. Inspected `/tmp/events-native-icons-form.png` on isolated offline AOSP `events-f01-test` emulator-5582, stopped afterward. Owner's persistent `android-dev` verified on emulator-5554; installed **in place** with the new no-argument helper (Success, `firstInstallTime` unchanged), launched Calendar (Status ok/RESUMED), left AVD running. No uninstall, data clear, wipe, signing change, commit or push. Framework icons are Android-provided and visually differ from Proton's own icon set; exact parity, Android-17 GrapheneOS external QA and a release APK remain unverified.
