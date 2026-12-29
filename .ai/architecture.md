# app-suite architecture

The original sections below are the **historical MONOREPO-001 snapshot**, when Calendar was the only app and no event store existed. For the actual three-module graph and EVENTS-001 boundary review, see **Current topology and EVENTS-001** at the end. Historical claims in the snapshot must not be used as descriptions of the present tree.

## Module and ownership graph

```text
Root Gradle settings / plugin versions / single wrapper
    registers :calendar and :design (no root runtime app)

:calendar  apps/calendar-app/
    └── implementation(project(":design"))
            :design  shared/design/
                └── api(androidx.compose.ui:ui:1.7.8)
```

There is one internal runtime-module edge, `:calendar → :design`. The library has no project dependency back to Calendar. Source inspection and resolved `debugRuntimeClasspath` reports confirm this graph; neither the old GitHub repository nor task files are runtime dependencies.

| Boundary | Owns | Must not own |
| --- | --- | --- |
| Repository root | Module registration, repository policy, pinned plugin versions, single Gradle wrapper | Calendar scripts, signing state or a second app wrapper |
| `apps/calendar-app/` | Android identity/version/permissions, activity, views, navigation/date logic, tests, local tooling and public signing pin | A copied shared palette or automatic sharing of future app data/keys |
| `shared/design/` | Existing reusable presentation tokens | App navigation, date calculations, clock/device access, storage, permissions or signing |
| `.ai/` | Shared original task IDs, approved Gherkin, QA, generated test entrypoints and evidence | Per-app duplicate task sources or production app data |
| `docs/` | Developer guides for consumption, independent apps, quality and publication | A generic multi-app framework or unapproved delivery automation |

See [design consumption](../docs/design.md) and [adding apps](../docs/adding-apps.md).

## Shared API and encapsulation

The intended cross-module API is `app.suite.design.SuiteColors`: five read-only `Color` values (`Ink`, `Muted`, `Accent`, `Line`, `Soft`) with the original Calendar palette values. Calendar imports this object as `CalendarColors`; that alias is not another definition.

Compose `Color` is intentional at a **presentation** boundary. `api` exposes the existing Compose UI dependency needed by public presentation types; this is not a domain-policy API or an attempt to make the library framework-independent. There are no Calendar types, mutable app state, callbacks, filesystem paths or credential DTOs in this API.

Typography, dimensions, date headers, time-axis measurement and calendar-specific gestures remain local. Extract further presentation only for a demonstrated approved use; do not share business logic merely because another app may need it. No second consumer was created or claimed tested.

## Calendar data/control flow

```text
Android lifecycle / resources / DateFormat
    → MainActivity.refreshEnvironment()
    → CalendarEnvironment(Clock, Locale, is24Hour)
    → CalendarApp: selected date, period, active view, drawer state
        → pure CalendarDates functions
        → MonthGrid / TimedCalendar / private TimeGrid
        → shared SuiteColors for presentation
```

- `MainActivity` is the device-input adapter. Environment values are plain clock/locale/format inputs; no activity/resource object is passed as an application policy contract.
- Date/range/format helpers use `java.time` and `Locale`, not Android IO. Existing JVM tests exercise leap days, consecutive date ranges, navigation, formats and capitalization without a real device.
- `CalendarView` is an app-local presentation enum, physically in `CalendarApp.kt`; date navigation references it inside the same app module. That pre-existing placement is not a reverse Gradle-module edge or a shared-domain API. A separate policy module/port layer is not justified by this migration.
- Lifecycle-driven ticking (`Handler`/`Looper`) stays at the timed UI edge. UI selection/drawer/scroll state is local, not exposed through the design singleton.
- No event repository, database, network client, account service or reminder engine exists yet. Their future interfaces belong to separately approved tasks, not placeholder abstractions here.

## Build, signing and tooling boundaries

- Root repositories/plugin versions are common; app signing/version settings remain in Calendar. The design module is a library, not an independently signed APK.
- Calendar identity remains `app.local.calendar`; version and credentials are independent of the repository/folder/module names. Private keys/passwords stay outside Git and the Nix store; only the public certificate pin is app-local/versioned. Missing credentials fail release packaging, never regenerate a key or fall back to debug signing.
- All commands run from the root wrapper. App `Exec` tasks invoke `apps/calendar-app/tools/` from that app's directory. `:calendar:coverage` additionally reads design class outputs for measurement only; this does not create a runtime edge from design to Calendar.
- The existing acceptance chain is root `.feature` → canonical `parse-gherkin` IR → Calendar's generator → root task-scoped generated Kotlin → Calendar Android tests/explicit regex handlers. Unknown/ambiguous handlers fail; no second parser/runner is introduced.
- JVM unit tests, generated UI acceptance and public-interface QA remain distinct. Development input injection at `CalendarEnvironment`/composition boundaries is not a public device-Settings or GrapheneOS QA claim.
- Publication is code plus an app-specific signed APK asset in app-suite. Future multi-app release/filter organization remains a decision for actual future products, not an implemented framework.

## Verification and proportionality

Use [Calendar's guide](../apps/calendar-app/README.md) and [quality commands](../docs/quality.md). The Architect review ran fresh unit/generator tests, all 49 UI acceptance cases, compilation, lint, debug/release/artifact checks, resolved Gradle module/dependency reports and an independent `:design:assembleDebug` library build. Evidence is in [the task Architect report](tasks/MONOREPO-001/checks/architect.md).

No separate architecture/property command is configured. For two small explicit Gradle modules, source/import/API review plus actual resolved dependency reports/builds are proportionate; no generic source-scanning framework or brittle regex check was added. This migration changes ownership/consumption, not algorithms, serialization or state transformations that need new property tests. Existing date invariants are already example-tested; new property machinery is not mechanically added, consistent with the owner's existing-test reuse decision.

The Architect pass changes documentation/tracking only: existing Cleaner CRAP/DRY reports are not invalidated or rerun. Their pre-existing global threshold findings remain documented, not a global quality PASS. Full mutation and independent QA remain separate roles.

Owner-emulator hardware rendering was unavailable during Cleaner. Architect's fresh UI regression used software rendering on the dedicated test AVD only, preserving all assertions/viewport inputs and leaving owner configuration/data untouched. This does not prove the owner's emulator is repaired or currently open. No new app implementation was made in this documentation-only pass.

## Current topology and EVENTS-001 (reviewed 2026-11-29)

`settings.gradle.kts` registers three modules: `:calendar` and `:audiobook` are independent apps, each depending on presentation-only `:design`; the design library has no app-module dependency. Both consumers use its theme/icon controls, while event models, recurrence and local SQLite remain in `:calendar`. The MONOREPO snapshot's one-app/no-storage descriptions above are historical. Private Proton-derived assets remain publication-gated.

Calendar's actual data/control flow is `MainActivity` (phone clock/zone/locale/hour format) → `CalendarApp` (thin Compose shell retaining the public `testStore: LocalEvents?` compatibility entry) → app-local `CalendarScreenState` (navigation/sheet lifetime), `CalendarSession` (load/write/refresh and storage-error gate), `CalendarScreenPieces` (toolbar/viewport/overlay presentation) → `CalendarEventActions` (save/edit/delete decision via internal `CalendarEventStore` port) → `SqliteCalendarEventStore` → `LocalEvents` (ordered transactional SQLite v1–v7 rows). Pure `EventDraft`, `Recurrence`, `SeriesEditing` and layout helpers remain app-local. No Android Calendar Provider, repository module, cloud edge or shared business logic is present. Current acceptance injects a **concrete** `LocalEvents` into `CalendarApp` with `CalendarEnvironment`; its database tests run as Android instrumentation and its UI suite is distinct from JVM unit coverage. `EventEditor` now remembers an app-local `EventEditorState` keyed exactly by the existing event ID; that holder owns draft fields and time/repeat transitions, while editor error/warning/dial lifetimes remain distinct and the editor renders Compose controls. `EventResetWarning` renders the existing consent UI but does not own save behavior. New JVM tests exercise the port via a fake store, draft state, Calendar session and navigation/overlay policy. The type-level module graph has no observed cycle; `CalendarApp` still chooses the concrete storage adapter at the outer composition edge, while the public test-injection parameter remains concrete for compatibility. Avoid changing that public signature without approved compatibility review.

**Approved architectural implementation, development-verified:** the owner approved the app-local session/editor boundary and declined Android coverage integration into CRAP. `CalendarEventActions` and its private SQLite adapter isolate save/edit/delete behind an internal port, with no new module/dependency or changed public `CalendarApp` signature. `EventEditorState` keeps draft state and transitions outside the composable; modal presentation is separate. The actions/consent split passed focused F05/F06 and a full 196-case regression before the editor-state change. The editor-state change passes **91 JVM**, **11 generator**, builds/lint and the latest dedicated offline AOSP full **196/196 Android** development run; the earlier failed/guarded runs remain recorded in `checks/architect.md` under EVENTS-001. The verified debug APK was installed in place on `android-dev` with first-install time and four private table counts unchanged; Calendar was left open. This is not independent GrapheneOS QA or a published release. Preserve `remember(existing?.id)` resets, draft retention, tags, labels, DST/finite bounds and warning semantics; the owner emulator must not be a synthetic fixture. `:design` remains independent; any `SuiteWheelPicker` change requires both consumers' verification.

**Coverage boundary:** the configured `:calendar:coverage --rerun-tasks` emits JVM JaCoCo XML and Node LCOV, not Android UI coverage. The canonical Kotlin reader scans all matching JaCoCo XMLs and requires exactly one method match per source function; adding a second, overlapping Android XML would make matches ambiguous (`coverage = unknown`), not add coverage. No Android execution file or `createDebugCoverageReport` task is currently configured. The owner explicitly **declined** adding Android-test coverage to CRAP, so no experiment or adapter change is planned; any future change would require fresh approval and demonstration of a unique, valid combined mapping. Do not replace real JVM zeros with guessed Android percentages, omit source files, alter the CRAP threshold, or change the user's Nix-managed reader without separate approval. The final Cleaner pass used cohesive app-local presentation/session boundaries and pure JVM-tested decisions to lower every measured function to the threshold without adding Android coverage to CRAP. See `checks/architect.md` and the current `checks/cleaner.md` under EVENTS-001. Fresh full-scope canonical JVM-only coverage→CRAP now exits **0** (341 functions, 0 above 6, max 6, no unknown counters), DRY exits 0 with three independently versioned migration candidates, and mutation-site scan exits 0 with max 80 sites/file. Calendar's separate 196-case Android development suite passes. Audiobook production build/lint/JVM tests pass, but its Android instrumentation compilation is blocked by its pre-existing missing `AudiobookSteps` implementation; the owner confirmed this is a separate Audiobook task, so no cross-app Android test PASS is claimed or needed to close EVENTS-001 Cleaner. No Android coverage experiment was performed, by owner decision.

**Post-Cleaner Architect review (2026-11-29):** independently checked all three resolved Gradle modules, the current Calendar session/navigation/SQLite and shared-presentation source graph, 132 Calendar + 4 Audiobook JVM cases, 11 generator cases, and a fresh 196/196 Calendar Android development acceptance run on the sole dedicated offline AVD. No new module, policy→IO reverse edge or justified architectural correction was found; this documentation-only review does not invalidate the Cleaner CRAP/DRY reports. Audiobook Android-test compilation remains blocked by its separate, pre-existing missing `AudiobookSteps`; the owner explicitly keeps that task separate. Report and actual XML: `.ai/tasks/EVENTS-001/checks/architect-post-cleaner.md` and `architect-post-cleaner-tests.xml`. Hardener/independent GrapheneOS QA and licensing remain separate gates.

## PERSISTENCE-001 review (2026-12-01)

The runtime module graph is unchanged: both apps depend independently on presentation-only `:design`. Calendar's ordinary write path is `CalendarSession` → `CalendarEventActions` → internal `CalendarEventStore` → `SqliteCalendarEventStore` → app-private `LocalEvents`. Save and its refresh share a SQLite transaction. Calendar hides the event grid and creation action when storage cannot be read; the corruption handler does not delete the database.

Manual transfer stays inside `:calendar`: the Compose edge owns document picker intents and adapts Android document URIs to streams. `CalendarBackup` owns the versioned format independently of SQLite. `CalendarTransferState` gates replacement on a separately saved recovery copy and explicit confirmation; `LocalEvents` checks the current snapshot and replaces the collection transactionally. No Android document or SQLite row types enter recurrence policy. The concrete SQLite helper is intentionally retained at this composition boundary until there is a demonstrated need for an additional port.

**F02 follow-up:** `CalendarBackup.read` now checks timed ranges and representable durations while decoding events, future series revisions, and timed overrides using the applicable segment’s zone. The transfer flow receives the decoded collection only after validation succeeds, before offering replacement. The format, SQLite schema, and module boundaries are unchanged. The separate CAL-001-S02 rendering assertion failed again in the full Architect regression; see [the Architect report](tasks/PERSISTENCE-001/checks/architect.md).

## REMINDERS-001 review (2026-12-02)

The runtime graph stays `:calendar → :design ← :audiobook`. `ReminderChoices` uses the shared theme and presentation controls; reminder state, scheduling, permissions and persistence are all Calendar-owned. In `:calendar`, `ReminderDelivery.kt` calculates targets and batches from events, an explicit instant and a zone, without Android or storage dependencies. The clock, current zone, SQLite reads, alarm registration and notification channel are supplied by `AndroidReminders`. The non-exported receivers are Android entrypoints, not public app integrations. They re-use the same adapter as the refresh triggered after the saved-event snapshot changes or Calendar resumes.

SQLite v8 stores choices on the root event; occurrence expansion inherits them. `CalendarBackup` v1/v2 is independent of the database schema, but deliberately shares the versioned reminder bit assignment. The scheduler's private pending-target record is derived device state, not backup data. Delivery checks an outstanding target against the saved events before posting; only title, occurrence date and time are exposed to the Android notification adapter. No calendar-provider, cloud or Play-services dependency is added. No module extraction or extra port was justified at this scale. See [the review](tasks/REMINDERS-001/checks/architect.md) for operational limits and verification.

## AUDIOBOOK-001 review (2026-12-21)

The module graph remains `:calendar → :design ← :audiobook`. `AudiobookApp` owns Compose lifetimes and adapts document picker results to an internal `LibraryState` with explicit cancelled, imported and failed outcomes. Permission acquisition, file/folder import and catalog refresh remain at the Android edge in that order. The library state resolves selection from the latest snapshot by ID, instead of holding a stale book object.

`PlaybackService` consumes framework-free `PlaybackTransitions` for identifying an available book and its resume position, selecting the next track or completing playback, and choosing transport behavior after a seek. `BookRules` supplies the book-relative track offset. The service retains the sequencing of Android effects: save progress before detaching the previous book, detach before clearing Media3, and apply seek/play/notification effects in callback order. No storage format, API, shared control or dependency changes. The normal coverage task remains JVM-only. Audiobook's approved opt-in combined JaCoCo run merges matching JVM and dedicated Android execution data into one XML without changing Calendar’s coverage. Cleaner verified CRAP ≤6 on all 106 measured functions. The [post-Cleaner architecture review](tasks/AUDIOBOOK-001/checks/architect-post-cleaner.md) found no structural change to make and did not invalidate that evidence. After an initial interruption by the host RAM guard, the normal debug APK passed all 37 development tests on the dedicated offline AVD without JaCoCo instrumentation. The separate instrumented Cleaner run also passed 37/37.

## MUSIC-001 review (2026-12-23)

The current four-module graph has three independent applications (`:calendar`, `:audiobook`, `:music`) consuming presentation-only `:design`. Music’s SAF permissions, media files, temporary Ogg extraction and playback remain app-local. `MusicTransport<T>` owns the manual queue and playback order and returns transport commands from observed state; it has no Android, Compose or Media3 dependency. `MainActivity` applies those commands on the player thread, owns Media3 and Compose lifetimes and exposes its internal player only to the existing instrumentation. `rememberMusicLibrary` owns selection of the permitted folder. Queue drag geometry stays presentation-local and mutations reach the transport through the existing move callback. No new Gradle module, runtime dependency, permission or public API. See [Architect report](tasks/MUSIC-001/checks/architect.md) for limits and regression evidence.

Follow-up: `MusicSourceLoader` owns source preparation and temporary Ogg lifetime. The selected-track Compose effect still determines when to cancel it. Preparation stays on IO, while Media3 control and readiness notification remain on the main thread. `QueueDrag` owns identity, displacement, preview offsets and drop calculation without Compose; the queue view owns gesture events and animations and commits only through `MusicTransport.move`. No new module or dependency. See the [follow-up report](tasks/MUSIC-001/checks/architect-drag-source.md).

Screen-state follow-up: `MusicScreenState` owns screen visibility, back priority, observable playback state and transport requests. It uses Compose snapshot state but does not invoke Media3, the document picker or IO. `MusicTransport` remains the framework-free policy. The activity retains event subscriptions, coroutine lifetimes and Media3 command application. At the SAF edge, accepting or rejecting a picker result is distinct from loading the accepted directory on IO. See [the screen-state review](tasks/MUSIC-001/checks/architect-state.md).

F05 follow-up: `FlowNavigationState` owns the selected tab, status filter and browsed book; `MainActivity` owns rendering and lifecycle coordination. The service retains the active-book reader request, which takes precedence over the browsed selection. `MediaCommandRouter` dispatches typed commands to the current source, while `MusicSessionControls` bridges Android callbacks and notification actions and `MusicPlaybackService` applies the actual transport effects. Flow still uses one player, service and media session. See [F05 verification](tasks/MUSIC-001/checks/architect-f05.md).

The [post-Cleaner F05 review](tasks/MUSIC-001/checks/architect-f05-post-cleaner.md) confirms the existing graph. `FlowShell` composes the active content while the activity coordinates navigation. `AudiobookRules` is independent of Android; the Flow-local catalog and SAF adapter own document access, metadata and private progress storage.

For the [F05 reader alignment review](tasks/MUSIC-001/checks/architect-f05-011.md), keep the common playback layout and mini-player inside Flow: they share presentation, not playback ownership, navigation or policy. Flow pins the audiobook transport and owns the tap-only chapter trigger and dialog visibility. `:design` exposes `SuiteChoicePopup` for caller-owned triggers and `SuiteWheelPicker` for inline adjustment plus a popup; it receives display labels and a selected index and emits an index, never media identity, transport commands or persisted state. `BookReadingView` resolves that index against the displayed book before dispatching by file ID or saving the inactive book’s draft. This keeps Calendar and standalone Audiobook independent of Flow.
