# AUDIOBOOK-001 — Approved JVM + Android coverage experiment

**Experiment verified; CRAP threshold not met.** No production source, dependency, versioned Gradle configuration or owner device was changed. A single combined report was generated in the ordinary Audiobook JaCoCo XML location. The standard Gradle command without the temporary init scripts remains JVM-only. Historical JVM baseline: 104 functions, 17 above 6, max 30.

## Instrumentation and bytecode verified

In a temporary Gradle init script (not normal build configuration), opt in only `:audiobook` debug:

```groovy
gradle.beforeProject { p ->
    if (p.path != ':audiobook') return
    p.plugins.withId('com.android.application') {
        p.androidComponents.finalizeDsl { dsl ->
            dsl.buildTypes.getByName('debug').enableAndroidTestCoverage = true
        }
    }
}
```

`nix develop .#android -c ./gradlew -I /tmp/audiobook-coverage-experiment.init.gradle :audiobook:testDebugUnitTest :audiobook:assembleDebug :audiobook:assembleDebugAndroidTest --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m` succeeded. AGP 8.13.2 ran `:audiobook:jacocoDebug` and instrumented the shared library dependency without changing its build file. JaCoCo 0.8.13's `CRC64.classId` on the uninstrumented debug classes matched the IDs embedded in the AGP-produced `$jacocoInit` methods inspected via `javap`:

| Probe class | Matching signed ID |
|---|---:|
| `app.local.audiobook.PlaybackService` | -1366627093174754550 |
| `app.suite.design.SuiteWheelPickerKt` | 8913725175423291285 |

These are bytecode spot checks, not evidence that the device collected counters or that every class maps. Rebuilt both normal debug APKs without the init script afterward. No APK installed on the owner emulator for this experiment.

## Device and merge verification

The initial attempt was blocked by the swap guard. After resources recovered, the first device run had 6 layout failures (no Compose hierarchy). The retry explicitly woke the verified offline `monorepo-001-test` and confirmed keyguard was not showing before invoking `AndroidJUnitRunner` with `-e coverage true`: **36/36 passed** without changing tests. Used only the retry's `coverage.ec`. Restored and verified the original `None` lock setting; stopped the test AVD. See [first run](combined-android-first-attempt.txt) and [full passing retry](combined-android.txt).

A temporary Gradle init script configured `:audiobook:coverage` after project evaluation, appending the Android `.ec` via `executionData.from(ec)` to the existing JVM `.exec`. An earlier initialization-order attempt generated JVM-only counters and was discarded. Final input log shows both files. JaCoCo class IDs matched the report inputs for all recorded app/design classes present in the debug production class trees. The device run contributed hit probes in 47 Audiobook and 11 design classes. The JVM run hit 24 Audiobook classes. XML comparison: 310 methods with identical identities and instruction totals, 212 gained coverage and none lost it. `onStartCommand` gained 28 covered instructions of 73; `SuiteWheelPicker` reached 83.2%.

[Canonical combined CRAP](combined-crap.txt): exit 2, **104 functions measured, 2 above 6**, no unknown mappings reported. `PlaybackService.finishTrack` scores **10.3** (26.7%); `PlaybackService.onStartCommand` scores **7.7** (38.4%). `SuiteWheelPicker` passes at **5.1**. UML quality overlay refreshed. DRY and scan previously verified on the same production source; no new DRY or mutation run. This confirms measurement feasibility, not threshold PASS or independent QA. Next investigate targeted coverage of service end-of-track and startup/error paths, without replacing assertions or gaming the metric.
