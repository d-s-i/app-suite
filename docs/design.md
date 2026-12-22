# Reusing the existing design

The shared module is [`:design`](../shared/design/build.gradle.kts), mapped in
[`settings.gradle.kts`](../settings.gradle.kts). Its public API includes
[`app.suite.design.SuiteColors`](../shared/design/src/main/java/app/suite/design/SuiteColors.kt)
and five `R.drawable.ic_proton_*` resources for the event form and creation control. With the owner's approval for private local use, it also depends on genuine GPLv3-or-later Proton Core `presentation:36.2.0` and `presentation-compose:36.2.0`. Both actual consumers, Calendar and Audiobook, inherit `ProtonTheme.Calendar` as their platform theme and wrap their Compose roots in `SuiteTheme`. `SuiteColors.current()` resolves the Core day/night resources into the existing color roles:

| Token | Usage in Calendar |
| --- | --- |
| `Ink` / `Muted` | Core `text_norm` / `text_weak` |
| `Accent` | Core theme attribute `brand_norm` |
| `Line` / `Soft` | Core `separator_norm` / `background_secondary` |
| `Background` | Core `background_norm` |
| `OnAccent` / `Error` | Core `white` / `notification_error` |

An Android Kotlin/Compose app in this repository consumes the definitions rather
than copying them. Add to that app module's `dependencies`:

```kotlin
implementation(project(":design"))
```

Apply `SuiteTheme` inside each app's `setContent`: it wraps Core's actual Compose `ProtonTheme`, mapping its semantic colors to `SuiteColors.current()`. Capture the palette before drawing in a Canvas. Existing static `SuiteColors.Ink` etc. remain fallback values for isolated unwrapped previews/tests, not the themed runtime palette. The platform `AppTheme` in each app derives from `ProtonTheme.Calendar` for dialogs/system bars. `SuiteTextAction` adapts Core's real `ProtonTextButton` to the common 48dp touch target in Calendar and Audiobook ([`SuiteControls.kt`](../shared/design/src/main/java/app/suite/design/SuiteControls.kt)). For recurrence the owner replaced typed input and the unit dropdown with two directly draggable inline selectors; the shared [`SuiteWheelPicker`](../shared/design/src/main/java/app/suite/design/SuiteWheelPicker.kt) is our original Compose presentation component using Proton's theme colors, not a copied upstream picker. It offers touch swipes on the value itself without opening anything, accessibility-adjustable progress, and—on tap—a Core-colored choice wheel with the selected row centered and snapped scrolling. Touching a popup value applies it immediately and closes; scrolling alone keeps a pending centered choice until Select, while Cancel discards it. Bounded selectors never open a keyboard; Calendar's unbounded monthly interval remains a distinct numeric text input. The inline controls and `Every` label use the same Core default typography so their baselines align; the controls keep a shared 12dp text inset, a compact 64dp number and readable 96dp unit width with consistent 8dp spacing. To match the quiet surrounding event form, their surfaces are transparent at rest; only while dragging does the Core secondary surface and 1dp brand-accent outline/indicator appear. Calendar alone chooses the allowed values (1–31 days/1–5 weeks, Month with a positive numeric interval and numbered/ordinal weekday target) and owns recurrence data. The same inline selector presentation is reused for F04's month-pattern controls; narrow screens with enlarged fonts stack those app-specific rows instead of clipping their labels. Neither Core's different `ProtonOutlinedTextField` nor Proton Calendar's separate native recurrence screen is used. BasicText and manually drawn Compose views do **not** acquire Proton colors merely by inheriting an Android XML theme, hence the explicit palette bridge.

Consumer apps use `SuiteIcons` for icon IDs and `SuiteIcon`/`SuiteIconButton` for their themed rendering. The shared 48dp icon button supplies a 24dp icon, accessible action label, optional brand-filled primary state and optional mirroring (for backward/forward controls). `SuiteIcons` covers the existing Proton vectors for Calendar's form plus actual Back/Add/Menu/Edit/Delete and Audiobook's Play/Pause/Skip/Chapter/AudioFile roles. The underlying upstream vectors retain their GPL provenance and private-local-use limit; no new icon dependency or asset is introduced. Calendar (`:calendar`)
consumes this module in
[`apps/calendar-app/build.gradle.kts`](../apps/calendar-app/build.gradle.kts).
[`CalendarApp.kt`](../apps/calendar-app/src/main/java/app/local/calendar/CalendarApp.kt),
[`MonthGridPieces.kt`](../apps/calendar-app/src/main/java/app/local/calendar/MonthGridPieces.kt),
[`TimedCalendar.kt`](../apps/calendar-app/src/main/java/app/local/calendar/TimedCalendar.kt),
[`TimedCalendarPieces.kt`](../apps/calendar-app/src/main/java/app/local/calendar/TimedCalendarPieces.kt) and
[`TimedGridPieces.kt`](../apps/calendar-app/src/main/java/app/local/calendar/TimedGridPieces.kt)
read `SuiteColors.current()` into app-local presentation state; `TimedGrid.kt` now delegates drawing to those pieces. This is not a second palette. Change the versioned shared definition, not a per-app copy.
The module uses the same pinned Compose UI dependency as Calendar and exposes Proton Core's MaterialComponents DayNight platform theme and actual Compose components through the approved dependencies. Each app removes the dependency's unrelated force-update activity, HTTPS queries and AndroidX startup/profile components from its merged manifest. No INTERNET permission or app-specific business behavior is added. Its five unmodified
Proton Core 36.2.0 icon vectors carry **GPLv3-or-later** copyright notices:
see [`THIRD_PARTY_ICONS.md`](../shared/design/THIRD_PARTY_ICONS.md). The [app-suite application license](../LICENSE.md) covers project-owned code; preserve upstream notices and verify the corresponding source before distributing binaries.

## Visual rules for both consuming apps and future apps

For equivalent roles, use `SuiteTheme`, `SuiteColors.current()`, `SuiteTextAction`, and `SuiteIcons` with `SuiteIcon`/`SuiteIconButton`; do not reproduce a control in each app with Unicode text glyphs, a Canvas icon, or `android.R.drawable` when a shared in-app icon exists. Keep icons in one source and preserve the same touch size, tint and accessibility labels. Notifications may use system-compatible small icons, which are not Compose UI buttons. Product-specific icons and controls stay local until an actual second use justifies sharing; document intentional exceptions rather than inventing a universal screen component. After any shared visual change, verify **both** current consumers and every later consumer. This rule does not force a calendar grid and an audio player to have identical controls.

Use Core headline/default/caption typography for comparable text roles and keep the Core day/night semantic palette. Prefer quiet neutral backgrounds, Core 8dp medium shapes, and the existing 8/16/24dp spacing rhythm; use purple for active choices and important actions, not permanent decoration on every control. A custom control may stay visually transparent at rest if its drag/click affordance and accessible 48dp target remain clear; show the Core secondary surface and accent only while interacting. Match these rules in every actual consuming app without sharing their data, permissions or navigation. This is a visual language, **not** a claim that every screen reuses Proton-authored components or matches a Proton product pixel-for-pixel.

## Calendar-only Proton event rendering

Calendar's Month bars and Week/Day hour-positioned chips are app-owned presentation adaptations, **not** a new shared event engine in `:design`. They reuse the fixed Core brand accent, 4dp rounded fills, contrasting titles and leading strip without a per-event color field or picker. Month multiday occurrences use one bar/title per calendar week; the bar remains touch-accessible across occupied dates and `+N` still opens the complete Day view. Day keeps a scrollable all-day list above the grid; Week positions all-day bars beneath the dates, spanning their occupied day columns, with vertical scrolling when crowded. Timed appointments occupy the hourly grid in both views, with independent lanes for overlaps. See [`THIRD_PARTY_PROTON_RENDERING.md`](../apps/calendar-app/THIRD_PARTY_PROTON_RENDERING.md) for GPL Month/Apache WeekView provenance and private-local-only publication restrictions. This is an app-specific visual adaptation, not a direct import of Proton accounts, data or entire view implementations.

Calendar's read-only event details are likewise an app-owned Compose adaptation of Proton's details structure: a single brand bar runs beside the event title, readable localized date, saved time range and optional recurrence on separate aligned lines; nonblank description has its own icon-led section, and a top Back/Edit/Delete icon bar has labelled 48dp targets reusing existing Proton Core resources; reminder content is absent until REMINDERS-001 implements real settings. See the same provenance notice above. No other consumer needs an event-details component in `:design`.

## Deliberately not shared

Both consuming apps use Core headline/body/caption typography where a matching role exists: Calendar's Month toolbar and editor/details headings, Audiobook's library heading and labels. Calendar's measured hour-axis labels, dates and cell layout retain their tested sizing rather than being forced into a generic text role. Audiobook chapter actions use `SuiteTextAction` and playback icons use `SuiteIconButton`. The speed multiplier beside +15 seconds now uses the same `SuiteWheelPicker` as Calendar's bounded repeat interval: drag vertically on the value to adjust it directly, or tap to open the scrollable picker. Calendar's app-specific dimensions remain at the relevant call sites, not in a speculative component catalogue. The authentic Proton colors/theme adapt to light/dark mode; this is **not** an import of Proton Calendar's complete event screens or Compose component library. Audiobook retains its own presentation and interactions.

Date calculations, period navigation, gestures, semantics/test tags, local
clock/locale inputs, hour-label measurement and all calendar rendering behavior
stay in Calendar. `:design` does not depend on `:calendar`, Android activities, event
storage or application navigation. Future business logic must not be added to
this palette module merely because multiple apps could use it.

Calendar and Audiobook both currently consume `:design`. Both APKs package Proton Core `presentation`/`presentation-compose` and the five locally shared icons; Audiobook also uses the existing Core icon resources through `SuiteIcons`. Their use is approved **only privately and locally**; no commit, push or APK distribution until the owner reviews GPLv3-or-later obligations for both apps. Build/test both actual consumers after shared changes; do not add components speculatively.

## Check changes

Follow the Calendar checks in the [app guide](../apps/calendar-app/README.md#verify), including
all 49 generated UI acceptance cases on a dedicated offline test emulator,
`./gradlew :design:lintDebug`, debug/release builds and release-artifact checks.
Check all real consuming apps when others exist. Preserve full single-line hour
labels at fractional densities and large fonts; changing a palette must not
change date/navigation behavior. Rebuild and install Calendar debug in place on
the owner's verified `android-dev` emulator after approved implementation changes.
