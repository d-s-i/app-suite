# AUDIOBOOK-001 — Cleaner final

**PASS — full-scope CRAP ≤6.** Canonical `crap` exited 0 on 106 functions, zero above 6, max 6.0; scope was `apps/audiobook-app/src/main` plus shared `SuiteWheelPicker.kt`, without exclusions. The single Audiobook JaCoCo XML uses real JVM and Android execution data. Compared with the previous combined run: `PlaybackService.finishTrack` 10.3→4.0, `onStartCommand` 7.7→3.1, and shared `SuiteWheelPicker` remains at 5.1. No unknown mappings reported.

## Changes and verification

- `PlaybackService.kt`: separates foreground lifecycle synchronization and failed-start recovery from intent dispatch, preserving call/catch order, persistence, and cleanup. Recovery itself remains unexercised (0% measured JVM+Android, CRAP 2); threshold PASS is not a claim of exhaustive error-path coverage.
- `TimelineSeekTest.kt`: new natural completion regression verifies playback advances to the second track, then stops at the last track and saves the exact book duration. The first run failed because the new test assumed 195,000 ms rather than the fixture's actual 195,240 ms. The retry computes the expected exact saved duration from metadata, independently checks the second-resolution UI, and passes without changing existing assertions. See [first run](cleaner-final-android-first-attempt.txt) and [final run](cleaner-final-android.txt).
- 29/29 JVM, 37/37 Android development tests (26 generated + 11 focused), lint, normal debug APK and test APK build PASS. Android suite ran on dedicated offline `monorepo-001-test`; lock setting restored to `None` and verified, test AVD stopped.
- [DRY](cleaner-final-dry.txt): exit 0, no duplicate candidates. [Mutation scan](cleaner-final-scan.txt): exit 0, max 90 sites/file; no mutants executed. UML diagram and CRAP/coverage overlay refreshed. No missing tools.
- Normal uninstrumented debug APK installed in place on verified `android-dev` (`emulator-5554`); first-install time unchanged and Calendar confirmed focused. No fixtures or instrumentation used on the owner emulator.

## Reproducing combined measurement

The normal coverage command remains JVM-only. The Android instrumentation opt-in is the Gradle init script in [the approved experiment](combined-coverage-experiment.md). Build with that init script and collect a fresh `.ec` from a passing suite on the guarded, verified offline test AVD (`AndroidJUnitRunner -e coverage true`). Use the production classes matching those APKs. A temporary merge init script appends—not replaces—the device input after project evaluation:

```groovy
gradle.afterProject { p ->
    if (p.path != ':audiobook') return
    p.tasks.named('coverage', org.gradle.testing.jacoco.tasks.JacocoReport).configure { report ->
        def ec = p.file(System.getenv('AUDIOBOOK_ANDROID_EC'))
        assert ec.isFile() && ec.length() > 0
        report.executionData.from(ec)
        report.doFirst { println "JaCoCo inputs: ${report.executionData.files}" }
    }
}
```

```sh
AUDIOBOOK_ANDROID_EC=/path/to/fresh.ec crap \
  'nix develop .#android -c ./gradlew -I /path/to/merge.init.gradle :audiobook:coverage --rerun-tasks --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m' \
  apps/audiobook-app/src/main shared/design/src/main/java/app/suite/design/SuiteWheelPicker.kt --threshold 6
```

JaCoCo class IDs matched the final debug production trees for recorded classes in both inputs: 24 Audiobook classes with JVM hits, 49 Audiobook and 11 design classes with Android hits. See [full CRAP output](cleaner-final-crap.txt).

## Remaining gates

Full mutation testing, independent public QA (including audible playback, real reboot and file-manager removal), release signing and review of Proton licensing obligations remain open. No publication or task closure.
