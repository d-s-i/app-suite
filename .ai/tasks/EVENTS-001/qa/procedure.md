# EVENTS-001 — Public-interface end-to-end QA

## Environment, determinism and evidence

- All procedures are NOT_RUN at specification time; no EVENTS implementation/candidate exists yet. Test a supplied candidate claiming the feature: missing/broken product functionality is FAIL, not a setup excuse. No executable QA scripts are created here.
- Use a dedicated offline device/test environment without Play services or accounts, preferably the target Pixel 9 Pro / Android 17 GrapheneOS. Record device/OS/APK identity, locale, density/font scale, hour format, phone zone, clock date/time and installed zone-rule data. API-35 development acceptance is not GrapheneOS external QA.
- Initial calendar must be empty. Establish it using app GUI deletion of identified QA data; a fresh installation or Android Settings storage reset is allowed only on an operator-approved dedicated fixture. Never clear/uninstall a personal phone or owner emulator as a default setup.
- Default observation language: English United States, 24h, portrait, default display/font scale; all events/data in these procedures are synthetic. F01 requires phone date 2027-01-20 UTC for default-date assertions. Configure dates/zones/hour format only through public device Settings on the dedicated fixture; restore originals afterward. Do not mutate the owner's real appointment clock/network.
- Set the feature's starting zone: UTC for F01–F06, Europe/Paris for F07; cases that explicitly change it override this. No Google account, internet or shared Android calendar may be required to create the data.
- Run each Scenario Outline row independently. Inputs and exact expected values come from that scenario's Examples table; substitute identically named row values in these instructions/observations. Record the row values alongside the stable QA/scenario ID. Do not skip a row or ignore an input.
- Dates use ISO notation here to identify public GUI dates, not to mandate literal ISO UI strings. View labels and widgets may be localized; use their public meaning. There is no time limit/performance benchmark.
- All observations require the rendered app GUI: calendar, details, editor or public scope/confirmation dialog. No database reads/writes, injected event repositories, internal flags, test-only APIs, private functions, direct recurrence-engine calls or app-private CLI. Even Given fixtures must be created through +.
- Start/end interval assertions use the public form and read-only details. A timed form initially proposes +1 hour but allows changing its end date/time; all-day end dates are inclusive. No separate duration field is required. If necessary open/close details for each occurrence. Representation assertions may navigate the public calendar to the stated dates; navigation-return assertions must be checked immediately after Save/Cancel before inspecting other dates.
- Preserve shared app-private data during the flow, including Settings trips. A candidate that loses saved data during required UI flows fails integration; do not silently reseed it. Restart/migration/storage failures are separately owned by PERSISTENCE-001, whose implementation must be coordinated before a usable release.

## Public setup/navigation vocabulary

1. To reach a date: select Month in the navigation drawer, swipe previous/next until month/year matches, tap the date to open Day, and select Week when required. Do not assume a private date-jump command. For Month input view_date, display that month; for Week, its Monday-Sunday range; for Day, that exact date.
2. Create one event: open +, enter the exact title/description (empty if unspecified), choose date/mode, explicitly confirm the given hour for timed, choose recurrence if specified (no ending choice for a new series), then Save. A setup phrased timed without a given hour (Switch/Remove fixtures) uses 09:30; this is a fixture value, never an app default.
3. Create Course series: through + set Course, description Base unless otherwise stated, date/start 09:00 and daily interval 1 with no ending choice for June fixtures. Inspect the result before testing edits within the stated observation window. Use the scenario's date/interval/ending for other series.
4. Choose edit/delete scope through the app's public detail/action UI, at the point the UI offers it. For edits, set only the fields stated; do not re-enter unrelated values and accidentally turn them into individual overrides. Save means complete the public Save flow. For reset tests stop at the warning until the procedure explicitly confirms/cancels.
5. Named Course original-series assertions track the fixture's history even after titles change or an instance moves. Navigate to the known actual dates/times to inspect it, not an internal ID or an old-title-only search. Nominal dates mean original positions before individual moves.
6. Numeric invalid-input rows: empty means clear the field if possible; other cells are literal values. If the public control prevents an invalid entry, verify that restriction/options/disabled boundary; do not invent an invalid private state or substitute a valid value. Capture rejection evidence.

## Course exception fixture (S23–S25, S40)

Create Course daily at 09:00 UTC from 2027-06-01 with no ending choice, description Base. Then through the GUI:

1. Edit only June 2: title Custom, description Local; leave date/hour unchanged.
2. Edit only June 3: hour 11:00; leave title/description/date unchanged.
3. Delete only June 4 and confirm.

Verify the baseline before each case:

| Nominal date | Visible date/time | Title | Description |
|---|---|---|---|
| 2027-06-01 | June 1 09:00 | Course | Base |
| 2027-06-02 | June 2 09:00 | Custom | Local |
| 2027-06-03 | June 3 11:00 | Course | Base |
| 2027-06-04 | absent | — | — |
| 2027-06-05 | June 5 09:00 | Course | Base |
| 2027-06-06 | June 6 09:00 | Course | Base |
| 2027-06-07 | June 7 09:00 | Course | Base |

The June 3 hour-only change must not freeze its inherited title/description. June 6/7 are observation checkpoints demonstrating an unbounded tail, not an ending. Use a fresh fixture per Examples row.

## Classification and cleanup rules

- PASS: every expected observation for that case/row verified publicly.
- FAIL: setup is valid and a product result contradicts any observation, including a crash, saved invalid input, silent data loss, hidden event or wrong scope.
- ENVIRONMENT_ERROR: wrong/unavailable device/build installation, required Settings/time-zone control unavailable, or initial fixture cannot be established for a reason external to the claimed candidate. Missing product controls/behavior are not automatically environment errors.
- NOT_RUN: not attempted.

Record feature/scenario/QA ID, row values, initial/setup state, actual actions/results, screenshots/details and exact failure/setup reason. No PASS from parser success or private-state assertions. Cleanup uses public GUI: delete only the known QA-created one-time events; delete the whole original QA series from a remaining occurrence where necessary, including moved/customized members. If a case deleted everything, verify absence. Restore device settings and record cleanup failures; never erase unrelated user data.

# QA-EVENTS-001-S07 — Find all-day and timed events in each calendar view

## Purpose

Read saved all-day and timed data from all views.

Gherkin feature: EVENTS-001-F02. Scenario: EVENTS-001-S07. Criterion: AC-EVENTS-07. Feature source: [calendar-display.feature](../features/calendar-display.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Through + create Picnic, all-day 2027-02-06, description Outside; Dentist, timed 2027-02-06 09:30 UTC, description Checkup. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Open the row calendar view and February 6; inspect both events and neighbouring dates. In Month, verify single-day events appear as fixed-brand rounded colored bars with contrasting titles, not plain purple text. In Week/Day, Dentist is a colored block at 09:30 in the hour grid while Picnic remains separately available above it. In Week, inspect Picnic under its date column rather than in a full-width list; a multiday all-day event must span its occupied day columns and be openable from either end. In Day, all-day entries remain in a scrollable list.
2. Open Picnic details and read its full localized written date on the first event-info line and All day on the second; the single date must not be duplicated. Verify the title flows into the date without a horizontal separator, and the same continuous colored bar at the left runs from beside the title through the date and All day line (and through recurrence when present). Return to the calendar.
3. Open Dentist details and read its full localized written date on the first line and exact saved time interval on the next, without a displayed time-zone label; if recurring, the rule is on the third aligned line. The event's origin zone is still labelled in the editor and must not be erased from saved data. Inspect its nonblank description separately. No empty description or invented reminder row should appear. Back/Edit/Delete are accessible icon controls in the top bar, each with a 48dp touch target and an accessible name; there is no horizontal rule beneath this bar. Confirm Delete still asks before changing event data; for recurring details, Edit offers the approved occurrence, whole-series and this-and-future scopes.

## Expected observations

- Picnic and Dentist are represented on 2027-02-06.
- neither event is represented on 2027-02-05 or 2027-02-07.
- the details show an all-day range from 2027-02-06 through 2027-02-06 without requested hours.
- the computed interval is 2027-02-06 09:30 to 2027-02-06 10:30 in UTC.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S08 — Keep simultaneous events independently accessible

## Purpose

Keep simultaneous appointments distinct and reachable.

Gherkin feature: EVENTS-001-F02. Scenario: EVENTS-001-S08. Criterion: AC-EVENTS-08. Feature source: [calendar-display.feature](../features/calendar-display.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Through + create Alpha/First and Beta/Second at 2027-02-06 09:30 UTC. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Open the row view and inspect the 09:30 representation: Alpha and Beta must occupy independently touchable, side-by-side colored blocks in the hour grid.
2. Open Alpha and verify First, then return and open Beta and verify Second. Scroll the grid if the 09:30 hour is off-screen; do not treat truncated narrow titles as lost event identities.
3. Record that neither appointment was rejected, merged or hidden without a public route.

## Expected observations

- both events can be opened from the representation at 09:30.
- Alpha details show description First.
- Beta details show description Second.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S09 — Account for every event in a populated month cell

## Purpose

Verify title/overflow accounting without inventing a cell capacity.

Gherkin feature: EVENTS-001-F02. Scenario: EVENTS-001-S09. Criterion: AC-EVENTS-09. Feature source: [calendar-display.feature](../features/calendar-display.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Through + create exactly 18 one-time all-day events E01, E02, ..., E18 on 2027-02-06; no other data. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Open Month February 2027. Count distinct visible E-title labels on colored bars C in the February 6 cell, not glyph lines; the calendar uses its fixed brand color rather than a per-event color picker.
2. Require at least one short title. If C is less than 18, require a visible +N where N = 18 - C; if all fit, no overflow is required.
3. Tap overflow when present; otherwise tap the date cell. In Day, open/inspect every distinct E01-E18 once; use any public grouping/scrolling, not database inspection.

## Expected observations

- the date cell shows at least one of those event titles.
- its visible titles and any +N overflow account for exactly 18 distinct events.
- an overflow control is shown whenever any of those titles are hidden.
- Day displays 2027-02-06.
- every event E01 through E18 can be opened exactly once from that day.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S39 — Timed creation starts at 08:00–09:00

## Purpose

Verify the owner-approved initial timed interval, without changing either hour.

Gherkin feature: EVENTS-001-F01. Scenario: EVENTS-001-S39. Criterion: AC-EVENTS-39. Feature source: [creation.feature](../features/creation.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Empty calendar; + draft Dentist on 2027-02-06, UTC and 24-hour time. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Open + in default timed mode and inspect start/end hour without opening either picker.
2. Enter title Dentist; Save without changing either hour.
3. Inspect the saved interval in Dentist details.

## Expected observations

- the initial start is 2027-02-06 08:00 and the end is 2027-02-06 09:00 in UTC.
- the unchanged default interval saves successfully and appears in details; both hour fields remain selectable from their real time pickers.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S01 — Open the form with contextual defaults

## Purpose

Inspect contextual defaults.

Gherkin feature: EVENTS-001-F01. Scenario: EVENTS-001-S01. Criterion: AC-EVENTS-01. Feature source: [creation.feature](../features/creation.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Empty calendar; phone date 2027-01-20 UTC. Run every S01 row. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Use calendar navigation to establish the row view and view_date (Month means that month; Week means its Monday-Sunday range; Day means that date).
2. Tap + and inspect the initial start and end dates, title/description, unselected all-day switch, populated 08:00/09:00 hours, recurrence and date/time pickers without entering values.

## Expected observations

- the start and end dates are <default_date>.
- the title and description are empty.
- timed mode and no repetition are selected; the start hour is 08:00 and the end hour is 09:00 (UTC, 24-hour phone setting).
- the start and end dates can be selected from date pickers.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S02 — Save an all-day event and return to the originating view

## Purpose

Save and reopen an all-day event from every mode.

Gherkin feature: EVENTS-001-F01. Scenario: EVENTS-001-S02. Criterion: AC-EVENTS-02. Feature source: [creation.feature](../features/creation.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Empty calendar; establish each row view in January 2027. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Open +, turn on All day, set title Picnic, description Bring papers, start and inclusive end date both 2027-02-06, no repetition; Save.
2. Immediately verify the returned view mode/date before further navigation.
3. Open Picnic from its date and inspect all saved details.

## Expected observations

- <view> displays the period containing 2027-02-06.
- Picnic is represented on 2027-02-06.
- the details show title Picnic and description Bring papers.
- the details show an all-day range from 2027-02-06 through 2027-02-06 without requested hours.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S03 — Create a timed event offline with an automatic hour

## Purpose

Create a timed event offline and inspect its automatic hour.

Gherkin feature: EVENTS-001-F01. Scenario: EVENTS-001-S03. Criterion: AC-EVENTS-03. Feature source: [creation.feature](../features/creation.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

No accounts, no Play services, network off; Day 2027-02-06; UTC. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Tap +, enter Dentist, choose timed and explicitly select 2027-02-06 09:30. Inspect the proposed 10:30 end in the same zone and confirm its date/time controls can be changed; do not change them.
2. Save. Inspect the returned Day view and open details to read the saved interval/duration.
3. Verify no login, network or shared calendar prerequisite was requested.

## Expected observations

- Day displays the period containing 2027-02-06.
- Dentist is represented at 09:30 on 2027-02-06.
- the proposed end is 2027-02-06 10:30 in UTC, and the event end date and time can be changed before saving.
- the details omit the description section when it is empty.
- the saved interval is 2027-02-06 09:30 to 2027-02-06 10:30 in UTC.
- the computed duration is 60 elapsed minutes.
- no sign-in, network or shared Android calendar is required.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S04 — Reject missing mandatory event input

## Purpose

Reject blank titles rather than creating an untitled event.

Gherkin feature: EVENTS-001-F01. Scenario: EVENTS-001-S04. Criterion: AC-EVENTS-04. Feature source: [creation.feature](../features/creation.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Empty calendar; + draft date 2027-02-06, timed 09:30. Run both title_input rows. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Enter no title for empty, or exactly three ASCII spaces for three spaces.
2. Attempt Save (if disabled, inspect the indicated required title state); observe that the editor remains.
3. Cancel/Back out, accepting discard if offered, then inspect February 6 for any accidental event.

## Expected observations

- the editor remains open and identifies the title as required.
- no event was created on 2027-02-06.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S05 — Abandoning a draft restores the original calendar period

## Purpose

Abandon a draft without changing the original view or data.

Gherkin feature: EVENTS-001-F01. Scenario: EVENTS-001-S05. Criterion: AC-EVENTS-05. Feature source: [creation.feature](../features/creation.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Month January 2027, then + draft Draft on 2027-02-06 10:00 UTC, description Unsaved. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Use the row action: Cancel, Android system Back or the editor X control. Confirm discard if offered.
2. Inspect the returned Month period before navigating.
3. Navigate to February 6 and verify the draft was never saved.

## Expected observations

- Month displays the period containing 2027-01-20.
- no event named Draft exists.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S06 — Empty time slots do not open event creation

## Purpose

Prevent accidental event creation from an empty timed area.

Gherkin feature: EVENTS-001-F01. Scenario: EVENTS-001-S06. Criterion: AC-EVENTS-06. Feature source: [creation.feature](../features/creation.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

No events; open each row view for 2027-02-06. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Tap the empty 09:30 area, not a date header or +.
2. Inspect the mode, editor visibility and date for any new event.

## Expected observations

- <view> remains active with no event editor open.
- no event was created on 2027-02-06.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S28 — Delete a one-time event without deleting its neighbour

## Purpose

Delete one-time data, not a same-date neighbour.

Gherkin feature: EVENTS-001-F06. Scenario: EVENTS-001-S28. Criterion: AC-EVENTS-28. Feature source: [deletion.feature](../features/deletion.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Create Remove in row mode on 2027-02-06 (timed fixture 09:30 UTC); Keep all-day same date, description Unrelated. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Open Remove, Delete and confirm.
2. Inspect Month, Week, Day for absence of Remove; open Keep and verify Unrelated.

## Expected observations

- Remove is absent from Month, Week and Day for 2027-02-06.
- Keep is still available with description Unrelated.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S29 — Delete this occurrence or the whole series

## Purpose

Delete only one nominal occurrence or the entire unbounded series; the former future scope is removed.

Gherkin feature: EVENTS-001-F06. Scenario: EVENTS-001-S29. Criterion: AC-EVENTS-29. Feature source: [deletion.feature](../features/deletion.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Course daily from June 1 at 09:00 UTC, Base, with no ending choice; fresh per row. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Open June 3 details; Delete, select this occurrence or whole series and confirm.
2. Inspect every date June 1-10, count remaining_count starts, and check June 1/3/5 presences from the row.
3. Check June 6: deleting one position must not stop or compensate for the rest of the unbounded series.

## Expected observations

- exactly <remaining_count> Course starts remain from 2027-06-01 through 2027-06-10.
- the 2027-06-03 occurrence is absent.
- the 2027-06-01 occurrence is <first_presence>.
- the 2027-06-05 occurrence is <last_presence>.
- the 2027-06-06 occurrence is <next_presence>.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S30 — Cancel a deletion without changing the series

## Purpose

Cancel deletion for either available scope.

Gherkin feature: EVENTS-001-F06. Scenario: EVENTS-001-S30. Criterion: AC-EVENTS-30. Feature source: [deletion.feature](../features/deletion.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Course daily from June 1 at 09:00 UTC, Base, with no ending choice; fresh per row. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. From June 3 request Delete with this occurrence or whole series, but cancel before final confirmation.
2. Inspect every June 1-5 position at 09:00 and verify June 6 remains present.

## Expected observations

- Course still starts at 09:00 on each date from 2027-06-01 through 2027-06-05.
- Course still starts at 09:00 on 2027-06-06.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S31 — Individual cancellation survives navigation

## Purpose

Verify a deleted occurrence stays absent after leaving and returning to its date.

Gherkin feature: EVENTS-001-F06. Scenario: EVENTS-001-S31. Criterion: AC-EVENTS-31. Feature source: [deletion.feature](../features/deletion.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Course daily from June 1 at 09:00 UTC, Base, with no ending choice. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Open June 3, delete only this occurrence and confirm.
2. Leave June, then return to June 3 using public calendar navigation.
3. Check June 3 is still absent and June 2, June 4 and June 6 remain.

## Expected observations

- Course is absent on June 3 but present on June 2 and June 4.
- Course still starts at 09:00 on June 6.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S20 — Edit a one-time event without creating a duplicate

## Purpose

Edit one-time data without retaining its old copy.

Gherkin feature: EVENTS-001-F05. Scenario: EVENTS-001-S20. Criterion: AC-EVENTS-20. Feature source: [editing.feature](../features/editing.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Create Dentist on 2027-02-06 09:30 UTC, Checkup. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Open Dentist details, Edit; change title to Consultation, description Followup, date February 7 and hour 11:00; Save.
2. Inspect the new event/details and old February 6 placement; count one event across February 6-7, not an old plus a new copy.

## Expected observations

- Consultation is represented at 11:00 on 2027-02-07.
- its details show description Followup.
- the computed interval is 2027-02-07 11:00 to 2027-02-07 12:00 in UTC.
- no event named Dentist exists.
- exactly 1 event exists from 2027-02-06 through 2027-02-07.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S21 — Change between all-day and timed modes

## Purpose

Convert a one-time event between modes.

Gherkin feature: EVENTS-001-F05. Scenario: EVENTS-001-S21. Criterion: AC-EVENTS-21. Feature source: [editing.feature](../features/editing.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Create Switch on 2027-02-06 in original_mode; timed fixture starts 09:30 UTC. Run both rows. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Open Switch for Edit, choose target_mode and explicitly choose 09:00 only when switching to timed.
2. Before Save verify the end controls for the chosen target_mode: timed proposes a +1-hour end with editable date/time; all-day offers an editable inclusive end date and no hour.
3. Save and inspect one saved event and its selected mode/date.

## Expected observations

- The end controls match <end_behavior> before Save.
- Switch details show <target_mode> on 2027-02-06 after Save.
- exactly 1 event named Switch exists.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S22 — Move and customize only one recurring occurrence

## Purpose

Customize only the selected recurring position.

Gherkin feature: EVENTS-001-F05. Scenario: EVENTS-001-S22. Criterion: AC-EVENTS-22. Feature source: [editing.feature](../features/editing.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Create unbounded Course daily from June 1, 2027, 09:00 UTC, Base, with no ending control. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Open June 3, Edit this occurrence; change to June 4 11:00, title Custom, description Local; Save.
2. Inspect original June 3, both June 4 times and June 1–7. June 6/7 must keep the original daily rule, not be treated as an extra tail.

## Expected observations

- no Course occurrence starts on 2027-06-03.
- Custom starts at 11:00 on 2027-06-04 with description Local.
- Course starts at 09:00 on 2027-06-01, 2027-06-02, 2027-06-04, 2027-06-05 and 2027-06-06.
- Course continues at 09:00 on 2027-06-07.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S23 — Series text edits preserve individual fields and cancellations

## Purpose

Preserve field overrides and cancellations on scoped text changes.

Gherkin feature: EVENTS-001-F05. Scenario: EVENTS-001-S23. Criterion: AC-EVENTS-23. Feature source: [editing.feature](../features/editing.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Prepare the Course exception fixture defined above. Run each scope on a fresh fixture. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Open the June 3 occurrence and Edit the row scope. Change only common title to Renamed and description to Shared; Save.
2. Inspect nominal June 1–7 positions against the row and fixed expected observations, including the preserved custom fields, 11:00 move and still-cancelled June 4.
3. Inspect June 6/7 as continued occurrences of the renamed original series, not as a finite-series extension. Do not find it by its old title alone after renaming.

## Expected observations

- the 2027-06-01 occurrence has title <first_title> and description <first_description> at 09:00.
- the 2027-06-02 occurrence keeps title Custom and description Local at 09:00.
- the 2027-06-03 occurrence inherits title Renamed and description Shared but stays at 11:00.
- the 2027-06-04 occurrence remains deleted.
- the 2027-06-05 occurrence has title Renamed and description Shared at 09:00.
- the 2027-06-06 occurrence has title Renamed and description Shared at 09:00.
- the renamed original series continues on 2027-06-07 at 09:00 with description Shared.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S24 — Confirm before resetting temporal exceptions

## Purpose

Warn before resetting temporal overrides/cancellations.

Gherkin feature: EVENTS-001-F05. Scenario: EVENTS-001-S24. Criterion: AC-EVENTS-24. Feature source: [editing.feature](../features/editing.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Prepare the Course exception fixture defined above, fresh for each row. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. From June 3 choose Edit with row scope; set common start time 10:00 and press Save.
2. Read the warning; require reset information and possible restoration of individually deleted occurrences before confirming.
3. Confirm, then inspect June 1–7. Outside-scope data must remain; June 3 resets from 11:00 and June 4 is restored if generated, while the new rule continues past June 5.

## Expected observations

- a warning identifies that affected individual modifications will reset and deleted occurrences may return.
- the 2027-06-01 occurrence starts at <first_time>.
- the 2027-06-02 occurrence has title <second_title> at <second_time>.
- Course starts at 10:00 on 2027-06-03, 2027-06-04 and 2027-06-05.
- no affected occurrence remains at 11:00.
- Course continues at 10:00 on 2027-06-06 and 2027-06-07.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S25 — Cancelling a reset warning changes no saved event

## Purpose

Reject a reset without any saved change.

Gherkin feature: EVENTS-001-F05. Scenario: EVENTS-001-S25. Criterion: AC-EVENTS-25. Feature source: [editing.feature](../features/editing.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Fresh Course exception fixture for each scope. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. From June 3 choose Edit with scope, set 10:00 and press Save.
2. Cancel the reset warning, then abandon the editor/discard its draft.
3. Compare every fixture field/date/time/cancellation to the baseline matrix above, including the continuing June 6/7 tail.

## Expected observations

- the Course exception fixture remains unchanged.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S26 — Recurrence interval edits keep an unbounded tail

## Purpose

An interval change affects only the selected edit scope, and the new unbounded tail continues beyond the former fifth-occurrence checkpoint.

Gherkin feature: EVENTS-001-F05. Scenario: EVENTS-001-S26. Criterion: AC-EVENTS-26. Feature source: [editing.feature](../features/editing.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Unbounded Course daily from June 1, 09:00 UTC, Base, with no ending choice and no exceptions. Fresh for each row. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. From June 3 edit row scope; change only interval to 2 days, without selecting any recurrence ending; Save.
2. Visit June 1–11 and compare the complete start-date set **within that window** with expected_dates; inspect absent_date.
3. For future scope, June 1/2 remain unchanged and the June 3 onward rule continues at two-day intervals past June 9. For whole-series scope, the unchanged June 1 starting anchor is retained.

## Expected observations

- Course starts at 09:00 on exactly <expected_dates> from 2027-06-01 through 2027-06-11; June 11 is an observation checkpoint, not an ending.
- no Course occurrence starts on <absent_date>.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S27 — A future-scoped rule change preserves the prior days and continues

## Purpose

Changing a new unbounded series from daily to weekly from the selected nominal occurrence keeps prior daily starts and continues weekly without a new ending choice.

Gherkin feature: EVENTS-001-F05. Scenario: EVENTS-001-S27. Criterion: AC-EVENTS-27. Feature source: [editing.feature](../features/editing.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Unbounded Course daily from June 1, 09:00 UTC, Base, with no ending choice. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. From June 3 choose Edit this and future; change recurrence from daily to weekly, leaving 09:00 unchanged and choosing no ending; Save.
2. Inspect **every** date June 1–24. June 1/2 are prior daily starts; June 3 anchors the future weekly rule, which appears again June 10/17/24 rather than stopping at the former fifth position.

## Expected observations

- Course starts at 09:00 on exactly 2027-06-01, 2027-06-02, 2027-06-03, 2027-06-10, 2027-06-17 and 2027-06-24 from 2027-06-01 through 2027-06-24.
- no Course occurrence starts on 2027-06-04 or 2027-06-11.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S10 — Continue after the first day/week occurrences

## Purpose

Verify day/week spacing and that a new series does not stop after three starts.

Gherkin feature: EVENTS-001-F03. Scenario: EVENTS-001-S10. Criterion: AC-EVENTS-10. Feature source: [recurrence-days-weeks.feature](../features/recurrence-days-weeks.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Empty calendar; run all S10 Examples rows. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Through + create timed Course 09:00 UTC on start_date, repeat every interval unit without an ending choice; Save.
2. Visit the three expected dates and all intermediate dates; count exactly three starts in that span.
3. Verify the next_date also has a start; inspect the first three saved intervals for 60 elapsed minutes.

## Expected observations

- Course starts at 09:00 on <start_date>, <second_date> and <third_date>.
- Course also starts at 09:00 on <next_date>.
- each timed occurrence lasts 60 elapsed minutes.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S11 — Continue past the former ending date

## Purpose

Verify day/week spacing continues after the old fixture's third-date checkpoint.

Gherkin feature: EVENTS-001-F03. Scenario: EVENTS-001-S11. Criterion: AC-EVENTS-11. Feature source: [recurrence-days-weeks.feature](../features/recurrence-days-weeks.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Empty calendar; run all S11 Examples rows. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Create Course 09:00 at start_date, repeat every interval unit without choosing an end; Save.
2. Visit the full start_date-to-end_date span, count three and inspect the last start at 09:00.
3. Visit next_date and verify that the series continues instead of stopping.

## Expected observations

- exactly 3 Course occurrences start from <start_date> through <end_date>.
- Course starts at 09:00 on <end_date>.
- Course also starts at 09:00 on <next_date>.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S12 — A series without an end remains available in a later window

## Purpose

Verify an unbounded new series using a finite later observation window.

Gherkin feature: EVENTS-001-F03. Scenario: EVENTS-001-S12. Criterion: AC-EVENTS-12. Feature source: [recurrence-days-weeks.feature](../features/recurrence-days-weeks.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

No events; create Course 09:00 UTC from 2027-01-01, every day, with no ending control. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Using Month navigation, visit January 2030 (36 forward month transitions from January 2027), then inspect January 1-3.
2. Open each of the three starts and recurrence details to verify 09:00 and the rule Every day without an ending label. Do not enumerate an infinite series.

## Expected observations

- Course starts at 09:00 on each of those 3 dates.
- its recurrence details show Every day without an ending choice.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S13 — Bounded glissable inline recurrence controls

## Purpose

Verify the owner-approved inline drag controls remain popup-free **during swipes**, while tapping either bounded selector opens a scrollable value popup instead of a keyboard; choices remain 1–31 days or 1–5 weeks. The prior invalid-input cases 0, -1, empty and 1.5 are no longer reachable through the public UI; backend validation remains covered by JVM tests. Preserve the S13 and AC-EVENTS-13 IDs and historical checks.

Gherkin feature: EVENTS-001-F03. Scenario: EVENTS-001-S13. Criterion: AC-EVENTS-13. Feature source: [recurrence-days-weeks.feature](../features/recurrence-days-weeks.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. Execute each Examples row independently.

## Initial state

Open + for Course on 2027-02-06 and activate Repeat. Use only the public GUI.

## Actions

1. Glide directly on Day/Week to the row's unit and directly on the number to the row's interval; neither swipe opens a popup.
2. Glide the number control to both endpoints 1 and <maximum>; check values outside this range cannot be selected, then return to the row's interval. For Week, check a day value greater than five is brought into range when switching units.
3. **Tap** the number; verify its current option is centered. Glide the popup list without tapping a row: the highlighted choice snaps to the center, including first/last bounds, but the inline draft has not yet changed. Cancel and confirm the original inline value remains. Reopen the number popup, scroll to <interval> and **tap that row**: it applies immediately and closes, without requiring Select. Tap the unit popup and tap <unit> to apply it immediately too. Separately verify scrolling without tapping a row still waits for Select and that Cancel discards it. Neither selector opens a keyboard; no popup remains open.
4. Check the row still shows the chosen number and unit, then abandon the form and verify Course was not created.

## Expected observations

- the inline number control offers 1 through <maximum> for <unit> (31 for days, 5 for weeks), and both controls respond to dragging in place without a popup;
- tapping each opens a scrollable choice popup whose active item is centered at entry and after scrolling (even at either bound); scrolling alone does not update the inline draft until Select, and Cancel discards it. Tapping a popup value applies that value immediately and closes the popup without Select. Event Save remains the only persistence action; the editor then shows every <interval> <unit> without a text input or popup left open;
- no event named Course exists.

Substitute each row's values exactly; do not type or inject invalid data to emulate a nonexistent public control.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S14 — New recurrence has no ending count/date controls

## Purpose

Verify the owner-removed ending controls are absent for a new series.

Gherkin feature: EVENTS-001-F03. Scenario: EVENTS-001-S14. Criterion: AC-EVENTS-14. Feature source: [recurrence-days-weeks.feature](../features/recurrence-days-weeks.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Open + for Course on 2027-02-06 and select daily recurrence. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Inspect the form for the absence of Never/On date/After count selectors and ending count/date fields.
2. Abandon and verify no Course was created.

## Expected observations

- no count or date ending control is offered for the new series.
- no event named Course exists.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S15 — Save recurrence without a date ending

## Purpose

A new daily series can be saved without an ending date.

Gherkin feature: EVENTS-001-F03. Scenario: EVENTS-001-S15. Criterion: AC-EVENTS-15. Feature source: [recurrence-days-weeks.feature](../features/recurrence-days-weeks.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Open + for Course from 2027-02-10. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Select daily recurrence and start at 09:00 without selecting an ending date, then Save.
2. Inspect February 10–11 and open the rule details.

## Expected observations

- Course starts at 09:00 on February 10 and 11.
- recurrence details show Every day and no ending date.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S16 — Repeat a freely chosen numbered day without date drift

## Purpose

Verify free numbered-month targets, clamping and first-match anchoring.

Gherkin feature: EVENTS-001-F04. Scenario: EVENTS-001-S16. Criterion: AC-EVENTS-16. Feature source: [recurrence-months.feature](../features/recurrence-months.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Empty calendar; open Month containing the row lower_bound; execute all S16 rows. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Open +, choose Course, all-day, starting lower_bound; custom repeat every interval calendar months and freely choose month_day. Verify the unit and numbered-day inline controls also open scrollable popups with the current value centered on tap (while retaining inline swipes); tapping a popup value applies it immediately without Select, while Cancel preserves the intended choice. Confirm no monthly ending date/count selector is offered, then Save.
2. Immediately check Month now contains first_date; inspect the inclusive bounded window lower_bound through third_date, including intervening dates. Require exactly the three expected starts **within that window**, not that the series stops afterward.
3. Open saved recurrence details without changing the series and verify the requested numbered target did not drift after a clamped occurrence.

## Expected observations

- the calendar returns to the originating view on the first occurrence date <first_date>.
- Course is all-day on exactly <first_date>, <second_date> and <third_date> in the inclusive window from <lower_bound> to the third occurrence.
- its monthly rule still requests day <month_day>; no new-series ending selector was used.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S17 — Repeat a freely chosen ordinal weekday

## Purpose

Verify ordinal/last weekdays and absent-fifth fallback.

Gherkin feature: EVENTS-001-F04. Scenario: EVENTS-001-S17. Criterion: AC-EVENTS-17. Feature source: [recurrence-months.feature](../features/recurrence-months.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Empty calendar; open Month containing lower_bound; run all S17 rows. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Create all-day Course through + with lower_bound, interval calendar months and the row ordinal and weekday. Verify the pattern, ordinal and weekday inline controls each open the same centered-selection scrollable popup on tap; tapping a popup value applies and closes immediately, while swiping the inline control remains possible. There is no new-series ending control.
2. Inspect exactly the expected three starts in the inclusive lower_bound-to-third_date **observation window**, including absence of an extra start on a nonmatching lower_bound. Do not interpret that window as a stored series limit.
3. Inspect the saved rule; a fifth-weekday target must not silently become fourth merely because one target month had only four.

## Expected observations

- Course is all-day on exactly <first_date>, <second_date> and <third_date> in the inclusive window from <lower_bound> to the third occurrence.
- its monthly rule still requests the <ordinal> <weekday>.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S18 — Find the first matching month without an ending window

## Purpose

Verify the lower bound skips a nonmatching partial month and anchors an unbounded two-month series at its first eligible month.

Gherkin feature: EVENTS-001-F04. Scenario: EVENTS-001-S18. Criterion: AC-EVENTS-18. Feature source: [recurrence-months.feature](../features/recurrence-months.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Open + for Course from 2027-01-20. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Configure every 2 calendar months on first Monday without a count/date ending control, then Save.
2. Check there is no Course start January 20–31, that February 1 is the first start, and that April 5 and June 7 also contain starts; check intervening dates and the monthly rule without imposing an end.

## Expected observations

- Course has no start from 2027-01-20 through 2027-01-31.
- Course first starts on 2027-02-01.
- Course continues on 2027-04-05 and 2027-06-07.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S19 — Continue after a clamped monthly occurrence

## Purpose

Verify a requested day 31 clamps to shorter months, resumes on 31 when present and continues beyond the former ending checkpoint.

Gherkin feature: EVENTS-001-F04. Scenario: EVENTS-001-S19. Criterion: AC-EVENTS-19. Feature source: [recurrence-months.feature](../features/recurrence-months.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Empty calendar; UTC. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Create all-day Course from 2027-01-30, every calendar month on day 31 without an ending choice.
2. Inspect January 30 through June 30 inclusive: January 31, February 28, March 31, April 30, May 31 and June 30 are the only starts in this **bounded inspection window**. Check intervening dates for no additional start.
3. Inspect the saved rule; it must still request day 31 after both February and April/June clamping.

## Expected observations

- Course is all-day on exactly 2027-01-31, 2027-02-28, 2027-03-31, 2027-04-30, 2027-05-31 and 2027-06-30 within 2027-01-30 through 2027-06-30.
- its monthly rule still requests day 31 after the clamped months.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S32 — Convert display without changing the editing zone

## Purpose

Convert viewing time while retaining labelled origin editing time.

Gherkin feature: EVENTS-001-F07. Scenario: EVENTS-001-S32. Criterion: AC-EVENTS-32. Feature source: [time-zones-and-boundaries.feature](../features/time-zones-and-boundaries.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

While phone zone Europe/Paris, create Dentist 2027-01-15 09:00, Checkup. Fresh per zone row. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Using public device Settings, choose display_zone and return to Calendar; navigate to display_date.
2. Inspect Dentist at display_time, then open Edit without changing fields.
3. Read origin date/hour/zone, cancel and inspect that display_date/display_time remain unchanged.

## Expected observations

- Dentist is represented at <display_time> on <display_date>.
- the editing date and hour are 2027-01-15 and 09:00.
- the editing zone is identified as Europe/Paris.
- Dentist is represented at <display_time> on <display_date>.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S33 — Keep the origin clock time when DST offsets change

## Purpose

Preserve origin-local clock recurrence across different DST transitions.

Gherkin feature: EVENTS-001-F07. Scenario: EVENTS-001-S33. Criterion: AC-EVENTS-33. Feature source: [time-zones-and-boundaries.feature](../features/time-zones-and-boundaries.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

In Europe/Paris create unbounded Course Sundays 09:00 from 2027-03-21, weekly with no ending choice. Observe four starts through April 11; this is not a series limit. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Set phone display zone America/New_York through Settings, return and visit March 21, March 28, April 4 and April 11.
2. Inspect local start times 04:00, 03:00, 03:00, 03:00 and computed one-hour durations. April 11 confirms the rule continues after the old third-position cutoff.
3. Open each of the four for editing without saving; inspect 09:00 Europe/Paris, then Cancel.

## Expected observations

- Course is represented at 04:00 on 2027-03-21.
- Course is represented at 03:00 on 2027-03-28 and 2027-04-04.
- Course continues at 03:00 on 2027-04-11.
- each of the four inspected occurrences still requests 09:00 in Europe/Paris.
- each computed duration is 60 elapsed minutes.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S34 — All-day dates do not shift with the display zone

## Purpose

Keep all-day literal dates in extreme zones.

Gherkin feature: EVENTS-001-F07. Scenario: EVENTS-001-S34. Criterion: AC-EVENTS-34. Feature source: [time-zones-and-boundaries.feature](../features/time-zones-and-boundaries.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Create Picnic all-day 2027-01-15, Outside, while phone zone Europe/Paris. Fresh per row. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Change phone zone to display_zone through Settings and return to Calendar.
2. Inspect January 14-16; Picnic stays on January 15 as all-day.

## Expected observations

- Picnic is all-day on 2027-01-15.
- Picnic is not represented on 2027-01-14 or 2027-01-16.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S35 — Adding an hour to an all-day event captures the current phone zone

## Purpose

Capture the current zone for newly added timed information.

Gherkin feature: EVENTS-001-F07. Scenario: EVENTS-001-S35. Criterion: AC-EVENTS-35. Feature source: [time-zones-and-boundaries.feature](../features/time-zones-and-boundaries.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Create Picnic all-day January 15, 2027 in Europe/Paris, Outside; then change phone zone to Asia/Tokyo. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Open Edit in Tokyo, switch Picnic to timed and explicitly choose 09:00, same date; Save.
2. Reopen Edit, verify Asia/Tokyo zone label, then cancel.
3. Change phone zone to UTC, inspect January 15 00:00 and exactly one Picnic.

## Expected observations

- the editing zone is identified as Asia/Tokyo.
- Picnic is represented at 00:00 on 2027-01-15.
- exactly 1 event named Picnic exists.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S36 — Shift a nonexistent hour without drifting the recurrence clock

## Purpose

Resolve a spring gap visibly without shifting the future rule clock.

Gherkin feature: EVENTS-001-F07. Scenario: EVENTS-001-S36. Criterion: AC-EVENTS-36. Feature source: [time-zones-and-boundaries.feature](../features/time-zones-and-boundaries.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Europe/Paris; open + Course from 2027-03-28. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Select timed 02:30 and repeat daily **without an ending choice**. Before Save inspect the 03:30 first-start adjustment and retained requested rule clock 02:30.
2. Save and inspect origin-zone intervals March 28 03:30–04:30 and March 29 02:30–03:30.
3. Change phone zone to UTC; inspect starts 01:30 on March 28 and 00:30 on March 29/30/31. Count exactly three starts **within March 28–30**; March 31 is the continuing fourth start, not a finite-series endpoint.

## Expected observations

- the editor shows that the first start is adjusted to 03:30 in Europe/Paris.
- the requested recurrence clock remains 02:30.
- the computed interval is 2027-03-28 03:30 to 2027-03-28 04:30 in Europe/Paris.
- the next occurrence is 2027-03-29 02:30 to 2027-03-29 03:30 in Europe/Paris.
- Course starts at 01:30 on 2027-03-28 and at 00:30 on 2027-03-29.
- exactly 3 Course starts exist within 2027-03-28 through 2027-03-30; the third is March 30 at 00:30 UTC.
- Course continues at 00:30 on 2027-03-31; no new-series ending control was used.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S37 — Choose the first repeated local hour only once

## Purpose

Use the earlier repeated start once, with a real elapsed hour.

Gherkin feature: EVENTS-001-F07. Scenario: EVENTS-001-S37. Criterion: AC-EVENTS-37. Feature source: [time-zones-and-boundaries.feature](../features/time-zones-and-boundaries.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Europe/Paris, no events; use October 25, 2026 (past date is intentional). Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Create Night through +, timed 02:30 on October 25, no description.
2. Inspect the original date for one start, then change phone zone to UTC.
3. Open details and verify 00:30-01:30 UTC, 60 minutes, with no second start at 01:30.

## Expected observations

- exactly 1 Night start exists on 2026-10-25.
- the computed interval is 2026-10-25 00:30 to 2026-10-25 01:30 in UTC.
- the computed duration is 60 elapsed minutes.
- no second Night start exists at 01:30 on 2026-10-25 in UTC.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S38 — Automatic midnight overlap is one occurrence

## Purpose

Render an overnight tail without creating two events.

Gherkin feature: EVENTS-001-F07. Scenario: EVENTS-001-S38. Criterion: AC-EVENTS-38. Feature source: [time-zones-and-boundaries.feature](../features/time-zones-and-boundaries.feature).

## Preconditions

Apply the shared environment/public-interface rules and the feature's starting zone. Candidate APK installed; no previous case's data. For an outline, execute every row of its Examples table independently.

## Initial state

Run every S38 row independently. Set phone zone UTC; establish row view on January 15, 2027. Setup is through the public GUI vocabulary above, never direct data injection.

## Actions

1. Create Night through + on January 15 at start_time; inspect read-only computed interval against end_date/end_time.
2. Inspect January 15 and January 16 in the row view. Require next_day_presence; an exact-midnight end must not make a next-day representation.
3. Open every visible fragment: its start remains January 15 start_time.
4. Delete Night once from the starting date, confirm, then inspect both dates for absence.

## Expected observations

- the computed interval is 2027-01-15 <start_time> to <end_date> <end_time> in UTC.
- Night is represented on 2027-01-15.
- its representation on 2027-01-16 is <next_day_presence>.
- opening any visible fragment identifies the same start 2027-01-15 <start_time>.
- Night is absent from both 2027-01-15 and 2027-01-16.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

Any missing/contradictory observation, wrong value/date/count/scope, unintended saved copy, clipping of required data or crash is FAIL. Use the shared rules to separate setup ENVIRONMENT_ERROR and unattempted NOT_RUN; PASS requires every observation.

## Cleanup

Delete only this case's synthetic events/series through the GUI, including renamed/moved instances and restored cancellations. Confirm the next case's empty calendar, return to Month/Today, preserve evidence, and restore original phone zone/date/language/hour settings at session end. No personal-device reset.

# QA-EVENTS-001-S40 — Other structural fields also require reset consent

## Purpose

Verify date, mode and recurrence changes use the same reset-consent protection as a time change. Feature: EVENTS-001-F05. Scenario: EVENTS-001-S40. Criterion: AC-EVENTS-40. Source: [editing.feature](../features/editing.feature).

## Preconditions

Use the shared dedicated public-GUI environment and UTC. Run each Examples row independently on a fresh Course exception fixture.

## Initial state

Prepare and verify the exact Course exception baseline above through +, one-occurrence editing and deletion.

## Actions

1. Open the June 3 occurrence for Edit with scope whole series.
2. Change only the row field to value: starting date 2027-06-02, end date 2027-06-04, end time 12:00, mode all-day, or recurrence interval 2 days. The end-date/time rows require the updated event end selector.
3. Attempt Save; read the reset/restoration warning before any confirmation.
4. Cancel the warning, abandon the editor and compare every baseline occurrence/date/time/title/description/cancellation, including the June 6/7 unbounded continuation.

## Expected observations

- a warning identifies that affected individual modifications will reset and deleted occurrences may return.
- the Course exception fixture remains unchanged.

Substitute row values exactly. Check the complete stated date spans, including explicit absent/next dates, through the public GUI.

## Failure conditions

A missing reset warning, silent reset, restored deletion or any saved baseline change after cancellation is FAIL. External setup failure is ENVIRONMENT_ERROR; unattempted is NOT_RUN; PASS requires every row's observations.

## Cleanup

Delete only known fixture data using the public GUI, restore original Settings at session end, preserve evidence and clear no personal data.

# QA-EVENTS-001-S41 — + position and X exit

## Purpose
Verify the owner-approved toolbar arrangement and explicit exit from event creation. Feature: EVENTS-001-F01. Scenario: EVENTS-001-S41. Criterion: AC-EVENTS-41.

## Preconditions
Use a dedicated fixture with phone date 2027-01-20 UTC, English United States, no events; follow the shared QA environment rules above.

## Initial state
Month displays January 2027 with the editor closed.

## Actions
1. Inspect the toolbar order and capture + relative to Today.
2. Tap + and verify the editor's X is available; then tap X without saving.

## Expected observations
- + lies to the right of Today.
- X is available in the editor, then closes it without saving. The month remains visible and no event was created.

## Failure conditions
Wrong order, absent X, saving on X or an app crash is FAIL. Missing fixture is ENVIRONMENT_ERROR; unattempted is NOT_RUN.

## Cleanup
Return to Month/Today; restore device settings and leave other data intact.

# QA-EVENTS-001-S42 — Explicit timed end across dates

## Purpose
Verify an editable end persists rather than silently reverting to +1 hour. Feature: EVENTS-001-F01. Scenario: EVENTS-001-S42. Criterion: AC-EVENTS-42.

## Preconditions
Dedicated empty offline fixture, UTC, 24-hour display; follow shared QA setup.

## Initial state
Day displays 2027-02-06, no Night event.

## Actions
1. Tap +; choose Night and start 2027-02-06 23:30. Inspect the initial proposed end on February 7 at 00:30.
2. Use the visible end date/time controls to choose 2027-02-07 01:15 and Save. Inspect the returned Day period before navigating.
3. Open Night details, read saved start/end and elapsed duration. Return to calendar and inspect both dates, opening any visible fragments.

## Expected observations
- Saved interval is 2027-02-06 23:30 through 2027-02-07 01:15 UTC, duration 105 elapsed minutes.
- Both dates show the same single Night event; its start stays February 6 23:30.

## Failure conditions
End reset to 00:30, omitted date, duplicate event or wrong duration is FAIL. Fixture unavailable is ENVIRONMENT_ERROR; unattempted is NOT_RUN.

## Cleanup
Delete only Night through the public GUI, restore Month/Today and original Settings.

# QA-EVENTS-001-S43 — Inclusive all-day range

## Purpose
Verify all-day multi-date selection and inclusive display. Feature: EVENTS-001-F01. Scenario: EVENTS-001-S43. Criterion: AC-EVENTS-43.

## Preconditions
Empty dedicated offline fixture, UTC; follow shared QA setup.

## Initial state
Month displays February 2027 without Picnic.

## Actions
1. Tap +; turn the initially timed form's All day switch on; use date pickers to set start February 6 and end February 8; Save.
2. Inspect February 5–9, open Picnic details and read the range; open Edit without committing and inspect the inclusive end-date control.

## Expected observations
- Picnic occupies February 6, 7 and 8, but not February 5 or 9.
- Details show February 6 through 8 without requested hours; the end date can be edited without adding a time.

## Failure conditions
Missing middle/end day, extra day, hours added, or absent end selector is FAIL. Fixture unavailable is ENVIRONMENT_ERROR; unattempted is NOT_RUN.

## Cleanup
Cancel Edit, delete only Picnic using the public GUI, restore device settings.

# QA-EVENTS-001-S44 — Reject timed end not after start

## Purpose
Ensure no zero/negative timed interval can be saved. Feature: EVENTS-001-F01. Scenario: EVENTS-001-S44. Criterion: AC-EVENTS-44.

## Preconditions
Empty dedicated fixture, UTC. Run each of the three Examples rows independently.

## Initial state
Creation form for Dentist on 2027-02-06.

## Actions
1. Set start February 6 09:30 and explicitly choose the row end_date/end_time through public controls.
2. Attempt Save; inspect validation and retained draft. Abandon using X/Cancel; inspect calendar for absence.

## Expected observations
- An end equal to or before the start is rejected and explained; Dentist is not saved for any row.

## Failure conditions
Saved nonpositive interval, silently altered time or loss of uncommitted draft on validation is FAIL. Fixture unavailable is ENVIRONMENT_ERROR; unattempted is NOT_RUN.

## Cleanup
Discard the draft and restore Month/Today, preserving unrelated data.

# QA-EVENTS-001-S45 — Reject reversed all-day dates

## Purpose
Ensure the inclusive all-day end cannot precede the start. Feature: EVENTS-001-F01. Scenario: EVENTS-001-S45. Criterion: AC-EVENTS-45.

## Preconditions
Empty dedicated fixture, UTC; follow shared QA setup.

## Initial state
Creation form for Picnic with start 2027-02-06.

## Actions
1. Turn on All day, choose end 2027-02-05, attempt Save and inspect validation.
2. Abandon the editor and inspect February 5–6.

## Expected observations
- A reversed all-day range is rejected; no Picnic event is saved.

## Failure conditions
Saved reversed dates or silent overwrite of the chosen end is FAIL. Fixture unavailable is ENVIRONMENT_ERROR; unattempted is NOT_RUN.

## Cleanup
Discard only this draft, restore device settings.

# QA-EVENTS-001-S46 — Edit only a timed end

## Purpose
Verify a custom end can change without changing the start or identity. Feature: EVENTS-001-F05. Scenario: EVENTS-001-S46. Criterion: AC-EVENTS-46.

## Preconditions
Dedicated UTC fixture with one Dentist saved as specified, using public +; no unrelated event data.

## Initial state
Dentist starts 2027-02-06 09:30, description Checkup, end initially 10:30.

## Actions
1. Open Dentist details and Edit; change only the end date/time to February 7 08:45, then Save.
2. Read saved details and inspect February 6–7 for the single identity and preserved start/description.

## Expected observations
- Details show 2027-02-06 09:30 through 2027-02-07 08:45 UTC.
- Exactly one Dentist event remains, with Checkup, represented on both dates.

## Failure conditions
Reversion to +1 hour, changed start, lost description or two events is FAIL. Fixture unavailable is ENVIRONMENT_ERROR; unattempted is NOT_RUN.

## Cleanup
Delete only Dentist via the public UI; restore the original period and Settings.

# QA-EVENTS-001-S47 — Chosen end at spring gap or autumn overlap

## Purpose
Check the approved end-time resolution in both DST cases. Feature: EVENTS-001-F07. Scenario: EVENTS-001-S47. Criterion: AC-EVENTS-47.

## Preconditions
Dedicated device with Europe/Paris zone rules and UTC setting available; 24-hour time, no events. Execute both Examples rows independently; verify zone-rule offsets match the row before testing, otherwise ENVIRONMENT_ERROR.

## Initial state
Creation form for Night on start_date in Europe/Paris.

## Actions
1. Select start_date/start_time and end_date/end_time from the row; inspect the resolved end shown before Save.
2. Save and verify Night is listed exactly once on start_date in the origin zone.
3. Switch phone display zone to UTC through Settings, return to Calendar, open Night details and inspect both UTC endpoints, duration and count.

## Expected observations
- Night is listed once on start_date in Europe/Paris before changing zones.
- March gap: chosen 02:30 is shown adjusted to 03:30, saving 00:30–01:30 UTC.
- October overlap: after the first 02:30 start, end 02:30 chooses the second local occurrence, saving 00:30–01:30 UTC.
- Each row yields one event with exactly the specified elapsed minutes; no duplicate start.

## Failure conditions
No visible adjustment, wrong UTC instant, end at/before start or duplicated event is FAIL. Fixture unavailable is ENVIRONMENT_ERROR; unattempted is NOT_RUN.

## Cleanup
Delete only Night, restore original phone zone/clock/settings and Month/Today.

# QA-EVENTS-001-S48 — Reject repeated end before the start

## Purpose
Verify that the same local calendar date is not enough to establish a positive interval. Feature: EVENTS-001-F07. Scenario: EVENTS-001-S48. Criterion: AC-EVENTS-48.

## Preconditions
Empty dedicated Europe/Paris fixture with correct October 2026 rollback zone rules; no private API access.

## Initial state
Creation form for Night on 2026-10-25.

## Actions
1. Select start 03:00 on October 25, then end 02:30 on the same date; attempt Save.
2. Inspect error and retained draft, abandon and verify absence of Night.

## Expected observations
- Neither 02:30 occurrence is after 03:00; editor explains the invalid interval and saves nothing.

## Failure conditions
Saved event or auto-substituted end without explicit user consent is FAIL. Fixture unavailable is ENVIRONMENT_ERROR; unattempted is NOT_RUN.

## Cleanup
Discard draft and restore device date/zone and calendar period.

# QA-EVENTS-001-S49 — Recurring timed event keeps chosen duration

## Purpose
Verify that a user-selected two-hour end, not the original one-hour default, propagates to each daily occurrence. Feature: EVENTS-001-F03. Scenario: EVENTS-001-S49. Criterion: AC-EVENTS-49.

## Preconditions
Dedicated offline empty Calendar fixture, UTC, English United States, 24h clock, using public GUI only.

## Initial state
Month January 2027 with no Course.

## Actions
1. Open +; set Course on January 30 at 09:00, explicitly set the end to 11:00 the same date, repeat every day without a recurrence ending; Save.
2. Navigate through January 30–February 2; open details for the first three starts and verify the saved start/end and elapsed duration; check the next start exists.

## Expected observations
- Course starts at 09:00 on January 30, January 31, February 1 and February 2.
- Each of the first three occurrences ends at 11:00 on its own date and lasts 120 elapsed minutes; February 2 also starts at 09:00 and no second event was created for an end.

## Failure conditions
An occurrence reverting to the one-hour default, a wrong start/count or a missing end is FAIL. Missing setup is ENVIRONMENT_ERROR; unattempted is NOT_RUN; PASS needs every observation.

## Cleanup
Delete only the synthetic Course series via the GUI. Restore Month/Today and original settings without clearing app storage.

# QA-EVENTS-001-S50 — Recurring all-day range keeps its inclusive length

## Purpose
Verify that a free monthly rule and a later first match still carry a user-chosen three-date inclusive range. Feature: EVENTS-001-F04. Scenario: EVENTS-001-S50. Criterion: AC-EVENTS-50.

## Preconditions
Dedicated empty offline Calendar fixture, UTC, 24h, with public Month/Day navigation. No private record editing.

## Initial state
Month January 2027; no Course.

## Actions
1. Open +, choose lower bound January 20 and an inclusive three-date all-day range (January 20–22); configure first Monday every two calendar months without a count/date ending selector; Save.
2. Visit February 1–4, April 5–8, June 7–10 and August 2–5 using calendar navigation. In Month each three-date range is one continuous brand-colored weekly bar with a **single visible title**, visually covering every occupied date. Tap the bar from its far-end date and confirm it opens the same logical Course details; count logical starts **within February 1–August 4**, without treating August as an end.

## Expected observations
- Exactly four logical Course starts occur within February 1–August 4: February 1, April 5, June 7 and August 2, not January 20.
- The four inclusive ranges span February 1–3, April 5–7, June 7–9 and August 2–4. Each Month bar has one title per week yet spans and remains tappable on every included date. No fragments appear on February 4, April 8, June 10 or August 5.
- The selected rule is still first Monday every two months; the range length did not shrink to a single day.

## Failure conditions
A lower-bound occurrence, skipped included date, extra start/date, or incorrect rule/range is FAIL. Setup failure is ENVIRONMENT_ERROR; unattempted is NOT_RUN.

## Cleanup
Delete only Course via its public series action; restore original settings and do not clear other data.

# QA-EVENTS-001-S51 — Recurring elapsed duration across Paris DST

## Purpose
Verify stable 01:30 origin-zone start and two elapsed hours per occurrence even as the wall-clock end changes. Feature: EVENTS-001-F07. Scenario: EVENTS-001-S51. Criterion: AC-EVENTS-51.

## Preconditions
Dedicated fixture with Europe/Paris time-zone rules matching the March 2027 spring transition; 24h clock and empty calendar. A mismatched/missing zone-rule fixture is ENVIRONMENT_ERROR, not grounds to change expected results. Use only public Settings and UI.

## Initial state
Calendar in Europe/Paris on March 21, 2027, with no Course.

## Actions
1. Open +; set Course starting March 21 at 01:30 and ending March 21 at 03:30, repeat weekly **without an ending choice**; Save.
2. Visit March 21, March 28, April 4 and April 11; open details for each start/end and verify elapsed durations. April 11 is a fourth observed occurrence of the same unbounded series, not an end point.

## Expected observations
- In Paris the first interval is March 21 01:30–03:30, the second March 28 01:30–04:30 across the clock gap, the third April 4 01:30–03:30 and the continuing fourth April 11 01:30–03:30.
- All four inspected intervals last 120 elapsed minutes despite the changed March 28 wall-clock end. Start time stays 01:30 in Paris; April 11 must be present.

## Failure conditions
A start drifting from 01:30, an end reverting to +1 hour, an incorrect elapsed duration or a missing/duplicate April 11 occurrence is FAIL. Missing fixture is ENVIRONMENT_ERROR; unattempted is NOT_RUN.

## Cleanup
Delete only Course through public series controls; restore the original time zone and other device settings, without touching personal app data.

