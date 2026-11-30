# Architect Report — EVENTS-001 (post-Cleaner review)

## Status

**PASS for EVENTS-001 architecture/development verification.** No production code, build dependency, task scenario, QA procedure, expected result or signing state was changed in this review. The current Cleaner report is still fresh: complete full-scope JVM-only CRAP **exit 0**, **341** measured functions, **0** above 6/unknown. This does **not** close Hardener, independent GrapheneOS QA, Audiobook's separate Android suite or the private-local Proton publication gate.

## Inputs reviewed

- **Specification and criteria:** `.ai/tasks/EVENTS-001/{task.md,specification.md,features/}`, including F01–F07 creation/display/recurrence/scoped edit/deletion/zone contracts, retained legacy finite rules and data compatibility. Matching `qa/procedure.md` was read for public-interface expectations.
- **History:** `checks/coder-f07.md`, `checks/cleaner.md`, prior `checks/architect.md`, `.ai/architecture.md`, `docs/quality.md`, `.metrics/{crap,dry}.edn`, and the current 196-case Android XML.
- **Actual source/tests:** Gradle settings and all three module build manifests; `CalendarApp`, `CalendarScreenState`, `CalendarSession`, `CalendarScreenPieces`, `CalendarEventActions`, `LocalEvents`, `EventDraft`, `Recurrence`, `SeriesEditing`, Month/TimedGrid/TimedCalendar presentation and `shared/design` icons/wheel. Relevant JVM `CalendarScreenStateTest`, `CalendarSessionTest`, `LocalEventPolicyTest` and the existing Android `EventSteps`, `LocalEventsTest`, plus Audiobook's actual imports/consumer tests.

## Findings

| Severity | Location | Finding | Action |
|---|---|---|---|
| None | `settings.gradle.kts`, both app Gradle files, `shared/design` | Resolved runtime graphs show `:calendar → :design ← :audiobook`; no observed app-to-app or design-to-app project dependency. Shared components contain presentation only, not Calendar event models/storage. | Preserve graph; no extra module or architecture scanner needed. |
| Low, intentional boundary | `CalendarScreenState.kt`, `CalendarSession.kt`, `CalendarScreenPieces.kt` | Navigation and app-private write policy are app-local and JVM-testable via the internal `CalendarEventStore`; Compose mutable state stays at the application/UI edge, not in pure recurrence/domain policy. The public `CalendarApp(testStore: LocalEvents?)` concrete compatibility entry remains unchanged. | No redesign: keeping state observable to Compose is proportionate to a single-app screen. Avoid widening the public adapter API solely to satisfy a diagram. |
| Low, future refactor only | `TimedGridPieces.kt:GridSegment`, `MonthGridPieces.kt` | Month reuses a small grid-line value from the timed presentation file in the same app package. This is a file-ownership coupling, not a Gradle cycle or policy→IO dependency. | Leave in place for this behavior-preserving review; move to shared app-local geometry only if a further real consumer/change reason appears. |
| Reliability follow-up | F03-S13 (plus earlier S14/F04-S16) | The unchanged suite has sometimes failed on Repeat controls in historical full runs; the current independent full 196-case run passed. The root cause is not verified. | Preserve assertions; investigate reliability under a separately scoped test/product task rather than relabel intermittent failures as proof of product correctness. |
| Separate Audiobook prerequisite | `.ai/tasks/AUDIOBOOK-001/acceptance/generated/`, missing `AudiobookSteps` | Audiobook production build/lint/JVM pass, but `:audiobook:connectedDebugAndroidTest` cannot compile its pre-existing generated scenarios. The owner explicitly separated Audiobook from EVENTS-001. | No cross-app Android PASS. Do not hand-edit generated acceptance or introduce a fake runner inside EVENTS-001. |
| External gates | QA S07/S49 prose; Proton assets | QA S07 still says recurring Edit unavailable despite F05; S49 contradicts Gherkin on February 2. GPL/Apache assets are approved for private local use, not publication. | Specifier/QA owner resolves prose before independent QA; licensing review before publication. |

No framework objects, SQLite cursor/row shapes, Android provider or storage credentials have been introduced into `EventDraft`, `Recurrence` or `SeriesEditing` domain policy. The sole concrete SQLite implementation remains at the Calendar edge; transaction/order/schema v7 and retained IDs were not changed by this Architect pass.

## Changes made

- **Files:** this report, task tracking, and a current-review note in `.ai/architecture.md` only. Copied the actual fresh connected-test XML to `checks/architect-post-cleaner-tests.xml`. No production/test logic change.
- **Module/boundary, dependency direction, public API, encapsulation:** no changes; independent source/manifest/dependency review found no correction proportionate to EVENTS-001.
- **Property tests:** none added: no new domain transformation/contract in this docs-only pass and no configured property-test task. Existing deterministic JVM tests cover rule/edit/DST/geometry examples; do not invent a generic property harness.
- **Architecture checks:** none configured. `debugRuntimeClasspath` resolution of both consuming apps and source/Gradle inspection are the concrete graph checks; no brittle regex framework added.

## Verification

- **Unit tests — PASS:** fresh `:calendar:testDebugUnitTest` **132**, `:calendar:testAcceptanceGenerator` **11**, `:audiobook:testDebugUnitTest` **4** using the repository wrapper in the Nix Android environment (768 MiB Gradle heap, one worker).
- **Acceptance — PASS for Calendar:** on only the dedicated offline AOSP `events-001-f07-test` AVD, fresh `ANDROID_SERIAL=emulator-5586 ./gradlew :calendar:acceptanceTest` **196/196**, 0 failures/errors (`checks/architect-post-cleaner-tests.xml`). Owner AVD was stopped via canonical `android stop` before fixtures; the fixture AVD alone was stopped afterward. Owner `android-dev` restarted with canonical `android start`; Calendar launched (`Status: ok`, RESUMED) and left open. Its schema and four private table counts matched the previous Cleaner post-install snapshot. No APK install was needed for this documentation-only review. This is development verification, not independent GrapheneOS QA.
- **Build/typecheck — PASS:** `:calendar:assembleDebug`, `:design:assembleDebug`, `:audiobook:assembleDebug`, Calendar/Design/Audiobook lint, `:calendar:assembleRelease :calendar:testReleaseArtifact` (**3/3**) and both resolved `debugRuntimeClasspath` reports.
- **Property tests — NOT RUN:** none configured/justified for docs-only changes.
- **Architecture check — PASS by resolved dependency/source review; no dedicated command configured.**
- **Audiobook Android tests — BLOCKED separately:** generated classes reference missing `AudiobookSteps`/`runScenario` (`checks/cleaner-shared-audiobook-android.log`); not a Calendar acceptance failure or shared-consumer Android PASS.

## CRAP / DRY report status

- **Reviewed, not regenerated:** current Cleaner `.metrics/crap.edn` is complete fresh full-scope **exit 0**, max 6, **341/341 measured** with no unknown; `.metrics/dry.edn` has three intentional, independently versioned SQLite-migration similarities; `mutate --scan` is an inventory with max 80 sites, **not** a mutation score.
- **Invalidated by Architect changes:** none; no source, tests or coverage pipeline were changed. **Cleaner need not rerun** because of this documentation-only review. Android UI tests were not inserted into JVM CRAP coverage per owner decision.

## Remaining risks

Hardener full mutation and independent public-interface/GrapheneOS QA have not run. F03 Repeat reliability and S07/S49 QA prose need separate investigation/correction. Audiobook's test runner and a public licensing decision remain outside EVENTS-001. Never mark the owner's release APK/GrapheneOS check PASS without owner feedback; no commit, push or publication.

## Human decisions required

None for the current architecture. Owner feedback is still required for the separate QA prose/licensing and eventual publication gates; Audiobook runner work requires separate scope.
