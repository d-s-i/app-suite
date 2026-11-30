# EVENTS-001 — Events behavior specification

## Review status

All clarification decisions D1–D4 were approved. The owner subsequently changed event end behavior: timed ends default to +1 hour but are editable, and all-day ranges can span multiple dates with an inclusive end. This revision preserves existing scenario IDs and adds S41–S48 where needed. The owner also confirmed how editable ends recur: timed occurrences retain the chosen elapsed duration across DST, and all-day occurrences retain the same inclusive number of calendar dates. F04 and the owner-approved revised F05 are implemented in development. F07's S33/S36/S51 criterion/Gherkin/public QA now remove obsolete count-limited *new* series and are **ready for owner review, not authorization to code**. Parser checks alone do not authorize implementation. This F07 revision selects no new production behavior, architecture or storage technology.

## Owner revision — new recurrences without ending choices

The owner explicitly removed Never/On date/After count as selectable endings for **new** series. They now continue until an occurrence or the whole series is deleted. Deletion offers only **this occurrence** and **whole series** (one-time events delete as one event); “this and future” is no longer a deletion choice. Previously saved UNTIL/COUNT series retain their original bounds without expanding or silently resetting data. This supersedes the earlier R08 ending UI and deletion part of R09 below. F03, F04 and F06 have since been revised and verified in development; historical finite-case reports remain historical. F05's revised scenarios/public QA likewise use unbounded *new* series and finite **observation windows**, including a future-scoped rule change, instead of an ending selector. The F05 revision was owner-approved and verified in development. F07's revised DST/date windows retain S33/S36/S51 and corresponding AC/QA IDs; its separate owner-review gate remains open.

## Confirmed human requirements

| Requirement | Human source |
|---|---|
| R01 Required title, optional description; all-day or timed; + is the only creation entry | Owner field answers and explicit rejection of empty-slot creation |
| R02 Timed end initially +1 hour, then editable end date/time; manual cross-date ranges allowed; all-day start/end dates inclusive | Owner's later explicit B choice and two confirmed default/range clarifications supersede fixed-end/single-day restrictions |
| R03 Form defaults, contextual date, owner-revised 08:00 initial timed hour, save/cancel navigation | Approved D1; later owner-approved timed default supersedes the explicit-hour-only rule |
| R04 Events visible in Month/Week/Day; Month uses owner-selected Proton-style continuous colored bars with one visible title per weekly span (not a separate title per occupied date), while each occupied date stays visibly covered and the bar is tappable across its span. The sole local calendar uses its existing fixed brand color—no color picker, per-event color field or new permission. Month overflow still exposes the full Day and counts each distinct event on the date. In Week/Day, timed events occupy colored blocks at their displayed hour (overlaps use independent lanes); Week all-day bars align with their date columns and span occupied dates, while Day retains a scrollable all-day list | Original calendar/product decisions plus owner-approved Proton-style private-local rendering |
| R05 Repeat every positive integer X days/weeks/calendar months. Bounded inline choices glide directly (days 1–31, weeks 1–5, unit and monthly targets) without a popup on swipe; **tapping any inline choice** opens a scrollable popup with the selected item centered; scrolling snaps the selected item to the center without changing the inline draft until Select. Tapping a popup row immediately applies that value to the draft and closes the popup, without requiring Select; the event itself still needs Save. No keyboard is opened. The unbounded monthly interval remains a numeric input. Older saved intervals outside new day/week UI choices retain their values | Owner recurrence answers and subsequent tap-popup approval; this repeats the event itself |
| R06 Free monthly numbered-date or ordinal-weekday rule, last-corresponding-date fallback without drift | Owner monthly clarification |
| R07 First match on/after the chosen lower bound; interval counted from that first match | Approved January 20 → February 1 → April 5 example |
| R08 New series have no selectable ending and continue until deletion; existing finite UNTIL/COUNT bounds remain honored | Owner's later explicit no-ending revision supersedes the original ending-choice approval |
| R09 Deletion: only one occurrence or whole series; editing scope remains a separate pending F05 contract | Owner's later deletion-scope revision supersedes three-option deletion |
| R10 Preserve individual text overrides; confirmed reset for affected temporal/mode/recurrence changes | Approved D3, including warning about reappearing deleted occurrences |
| R11 Retained timed origin zone, current-phone-zone display, literal all-day dates | Owner approval after Proton source explanation |
| R12 Shift gaps; choose earlier overlapping start and first valid overlapping end after start; label editing zone; default one-hour interval | Approved D2 plus later chosen-end clarification |
| R13 Automatic or manually selected midnight/multi-day range is one logical occurrence; timed end exclusive, all-day end inclusive | Approved D4 plus later B/range clarifications |
| R15 A recurring chosen timed end keeps its elapsed duration across DST; a recurring all-day end keeps the inclusive count of calendar dates | Owner approval after the end-range revision |
| R14 Fully local/private, offline, no Google Play services/shared Android calendars | Original project decisions |

Title and description are the requested content fields. Location, invitations, multiple calendars, synchronization, standalone notifications and other Proton features are not implicitly adopted.

## Vocabulary and exact rules

### Event and time

- A one-time event has a required nonblank title and an optional description. Whitespace-only input is not a title. A description may be empty.
- All-day means a literal start and **inclusive** end calendar date, without requested hours; a single-day all-day event defaults to the same start/end date. The selected range retains its calendar dates when the phone zone changes. End before start is rejected; end equal to start is valid for one day.
- Timed means an explicitly chosen start date and HH:mm in the event's origin zone, plus an editable end date and HH:mm in that zone. Once a start is chosen, the **initial proposed end is start +60 elapsed minutes**, including across midnight/DST. The owner can change the end; no separate duration field is required. The resulting end instant must be strictly after the start instant; equal/earlier is rejected without saving. A previously stored recurrence's legacy ending bound (if any) is distinct from an occurrence's editable end; no new-series ending control is reintroduced.
- Read-only event details organize the title, human-readable locale-formatted full date, actual start/end times and optional recurrence on three aligned lines in the event-info section, with nonblank description in a separate section; omit the visible time-zone label without changing the retained origin zone (which remains labelled in the editor). Omit an absent/blank description and do not invent a reminder section before REMINDERS-001. The title flows directly into the date/time/recurrence information without a divider; one continuous fixed-brand left bar runs the entire event-info block from title through date, time and optional recurrence (not just the title). The Back/Edit/Delete actions sit in an unseparated top icon bar, with 48dp labelled hit targets; deletion confirmation remains unchanged; recurring Edit offers the approved one-occurrence, whole-series and this-and-future scopes. They must not recompute a user-chosen end back to +1 hour. A previously saved legacy one-time event with only start data retains its original date/title/description/zone and initial derived +1-hour end when the new editor opens; no silent loss or reset of existing rows. Migration and compatible APK update coverage belongs to PERSISTENCE-001.
- In the creation/edit form, + appears to the **right** of Today; an X closes without saving; the all-day mode is a labelled switch with start/end date-selection controls (Proton-inspired behavior, not a copy of Proton code/assets). Timed mode also exposes start/end time selection. The owner subsequently requested one visible 1–24-hour dial (24 means midnight), advancing to a separate minute face after the hour is chosen, with exact minute editing and no AM/PM; editor hours use 24-hour display even if the phone clock uses 12-hour time. Exact visual parity remains unverified.
- Display dates/times and overlap fragments use the current phone zone. A timed event can occupy multiple displayed dates and an all-day range includes every selected date. One event has one identity across its fragments. A timed end exactly at midnight is exclusive and does not occupy the next date.
- One occurrence remains one logical occurrence regardless of how many date fragments render it. Deleting/editing that occurrence affects all its fragments. Notification delivery/deduplication belongs to REMINDERS-001, not this task.

### Creation and navigation

- + opens an empty-title/empty-description, one-time, **timed** form with start/end dates and right-aligned tappable time values. The owner changed the default from all-day to timed after the F01 delivery, then explicitly authorized Proton's initial **08:00** hour; the timed end initially follows the app's +1 elapsed hour rule (**09:00** on normal dates). The draft can be saved with those displayed hours unchanged; both remain editable. Switching to all-day removes requested hours and uses an inclusive end date. Existing saved all-day/timed events retain their own mode when edited. This owner-specific timed default differs from Proton's all-day default when its start time is unspecified.
- Day defaults to its displayed date. Month/Week default to today if it belongs to the displayed month/week, otherwise the first date of that month/week. A neighbouring spillover date in a Month cell is not the first day of the displayed month.
- Creation Save returns to the originating view mode on the first resulting occurrence's display date. Editing Save returns to that mode on the selected occurrence if it remains, otherwise on the first resulting affected occurrence. Cancel/Back commits nothing and restores the original calendar period. A discard confirmation is allowed; error/discard wording is not fixed.
- Month date taps and Week date-header taps keep opening Day as specified by CAL-001. Empty timed slots do not create events. The + form, not a slot click, is the creation interface.
- Invalid mandatory input keeps the draft available and saves no event. A UI may prevent an invalid numeric value from being selected instead of accepting it and then showing an error; either way the invalid value must not become the saved rule. Do not substitute a default and claim an invalid-input test passed.

### Recurrence, boundaries and counts

- X and N are positive integers. Day recurrence advances X origin-calendar dates; week recurrence advances 7×X origin-calendar dates, keeping the weekday. Timed occurrences keep the requested local clock time in their retained origin zone.
- For monthly recurrence, freely choose day 1–31 or ordinal weekday (first through fifth, or last; Monday through Sunday). Find the first matching date on/after the lower bound, searching successive calendar months. Then use its month as the X-month interval anchor.
- Missing numbered date uses that target month's last date. Missing ordinal weekday uses its last matching weekday. The requested target stays unchanged: January 31 → February 28 → March 31, not March 28; fifth Monday may use a fourth Monday then return to a real fifth Monday.
- New series have no selectable end; they are generated only for finite displayed windows and may be stopped by deleting the series or an individual occurrence. For previously stored UNTIL rules, the saved date still applies inclusively to nominal starts; for saved COUNT rules, the first scheduled position remains included. Neither old bound is silently removed.
- An individual deletion excludes only that nominal position without a compensating tail. The UI no longer says “Never”: no artificial end is added to new series, which are exercised in bounded future windows instead of enumerating infinity.
- Each timed recurrence starts at its scheduled local clock time in the retained origin zone and ends after the same **elapsed duration** selected on the first occurrence (default 60 minutes unless changed). The wall-clock end can therefore differ across DST. Each all-day recurrence spans the same **inclusive number of calendar dates** as the selected first range, even if a free monthly rule's first matching start is later than the chosen lower-bound start date. A three-date range from a January lower bound with a first matching start February 1 occupies February 1–3, then repeats its three-date length on each scheduled start. Neither rule creates extra logical occurrences.
- New series have no user-selected ending date or count; stored finite legacy rules remain bounded and are not converted on read. F04 and F05 acceptance inspect explicit finite date windows without treating the last observed occurrence as an ending. An edited unbounded series continues past those windows until deletion.

### Local-time gaps and repeated hours

- Capture the phone zone when the form is opened for new timed information, including all-day-to-timed conversion. Existing timed editing uses its retained zone, labelled in the editor; do not silently replace it with the current display zone.
- Resolve a missing local start **or user-selected end** forward by the actual gap duration. Show the adjustment before saving. A series still requests its original start clock time on normal dates; resolving one occurrence does not rewrite the rule.
- Resolve a repeated local start to the earlier instant and create one start only. For a repeated user-selected end, choose the first occurrence of that local end that is **strictly after the resolved start**; if neither is after, reject. Paris 2026-10-25 02:30 first occurs at 00:30 UTC; its default +1-hour end is 01:30 UTC, which is the second local 02:30. A chosen 02:30 end for that 02:30 start likewise selects the second occurrence. All-day dates do not undergo time resolution.
- These special-time choices are owner-approved app behavior, not a claim that the running Proton app was tested. Source/reference evidence is in reference-time-zones.md and approved decisions in remaining-decisions.md.

### Editing scopes and individual changes

- A series is identified by the user's creation/edit history, not by a title that must remain globally unique. An individual change records only changed fields; unmodified fields continue to inherit series values.
- A nominal occurrence is a scheduled series position before its individual move/customization. This-and-future follows nominal series order, not the chronological position of a moved instance on the current screen. Whole series includes past and future.
- One-occurrence edits/deletions do not change any other occurrence. A moved instance replaces its original position; it does not leave both original and moved copies.
- Series title/description edits keep local overrides: locally changed fields win; other fields inherit the new common value. Existing cancellations remain cancelled.
- Start date/time, **event end date/time**, all-day/timed mode or recurrence edits reset affected individual changes/cancellations only after a warning and explicit confirmation. Warn that deleted instances may return. Rejecting the warning and abandoning the editor leaves the complete saved dataset unchanged. Outside the selected scope, nothing changes.
- Starting a recurrence edit from a later nominal occurrence must not silently move the unchanged original series start. An unbounded new series stays unbounded after whole-series or this-and-future edits; in a future edit, the prior nominal positions keep their original rule and the selected position anchors the new unbounded rule (e.g. daily June 1/2, then weekly June 3/10/17/24). A whole-series interval edit with start unchanged stays anchored on the original June 1 start (e.g. every two days June 1/3/5/7/9/11). For previously stored COUNT-ending rules edited without changing the bound, earlier positions still consume their saved budget; an unchanged legacy UNTIL date remains the saved date. No new finite ending selector or new future count can be applied to a new unbounded series. Public-GUI F05 fixtures cover unbounded new series; legacy edit/migration coverage needs a separately approved preloaded legacy fixture, not an impossible + creation.

## Feature slices, criteria and traceability

Feature IDs abbreviate EVENTS-001-F01…F07. Scenario IDs below expand to EVENTS-001-Snn, QA IDs to QA-EVENTS-001-Snn. Process features sequentially in the shared workspace; no feature has started.

| Criterion | Exact acceptance outcome | Requirement | Feature / scenario | QA |
|---|---|---|---|---|
| AC-EVENTS-01 | Contextual start/end dates, empty one-time/timed form and date/time pickers | R01–R03 | F01 / S01 | S01 |
| AC-EVENTS-02 | All-day save retains content and returns to originating mode/date | R01,R03 | F01 / S02 | S02 |
| AC-EVENTS-03 | Offline timed creation proposes +1-hour editable end and saves the unchanged default | R01,R02,R14 | F01 / S03 | S03 |
| AC-EVENTS-04 | Empty/whitespace title cannot create an event | R01 | F01 / S04 | S04 |
| AC-EVENTS-05 | Cancel/Back/X restores original period and creates nothing | R03 | F01 / S05 | S05 |
| AC-EVENTS-06 | Tapping empty timed slots never creates/opens creation | R01 | F01 / S06 | S06 |
| AC-EVENTS-07 | Saved all-day/timed data can be found in all three views; Month multiday bars cover each occupied date with one title per week, Week/Day timed events occupy time-grid blocks; Week all-day bars cover only their occupied date columns and remain accessible from the far end, while Day all-day entries remain independently accessible above the grid | R04 | F02 / S07 | S07 |
| AC-EVENTS-08 | Simultaneous timed events have separate side-by-side blocks in Day/Week and remain independently accessible | R04; assumption A1 | F02 / S08 | S08 |
| AC-EVENTS-09 | Visible single-day short event bars/titles plus per-date overflow account for every distinct event; full Day exposes all. Multiday bars need only one visible title per weekly span but remain clickable on each occupied date | R04 | F02 / S09 | S09 |
| AC-EVENTS-10 | Day/week spacing continues after the first three starts with unchanged timed duration | R02,R05,R08 | F03 / S10 | S10 |
| AC-EVENTS-11 | New recurrence continues beyond the former end-date checkpoint | R08 | F03 / S11 | S11 |
| AC-EVENTS-12 | Unbounded new series remains present in a later bounded window | R08 | F03 / S12 | S12 |
| AC-EVENTS-13 | Bounded day/week interval and unit controls glide in place with no popup on swipe; tapping opens a scrollable choice popup with the active item centered; scrolling updates only the centered pending choice; Cancel preserves the inline draft and Select applies the pending choice, while tapping any popup value applies it immediately and closes the popup. Event Save still controls persistence. No text keyboard for these selectors; invalid backend inputs remain unit-tested | R05 | F03 / S13 | S13 |
| AC-EVENTS-14 | New recurrence has no ending count or date controls | R08 | F03 / S14 | S14 |
| AC-EVENTS-15 | New daily recurrence saves without an ending date | R08 | F03 / S15 | S15 |
| AC-EVENTS-16 | Free numbered-month targets clamp without drift and anchor at first match; exactly the expected starts occur in the bounded observation window. The inline day/unit selectors also offer the approved scroll-or-direct-tap popup, without an ending control | R05,R06,R07,R08 | F04 / S16 | S16 |
| AC-EVENTS-17 | Free ordinal/last weekday, including absent fifth, respects X-month spacing within the observed window; inline pattern/ordinal/weekday selectors also open the scrollable popup with immediate selection when a value is tapped | R05,R06,R07,R08 | F04 / S17 | S17 |
| AC-EVENTS-18 | A lower bound after January's first Monday skips the remainder of January; the first February match anchors an unbounded two-month series through April and June | R07,R08 | F04 / S18 | S18 |
| AC-EVENTS-19 | Day 31 clamps in February/April/June without rewriting the requested rule and continues in May and beyond the former ending checkpoint | R06,R08 | F04 / S19 | S19 |
| AC-EVENTS-20 | One-time edit changes saved data without an old copy | R09 | F05 / S20 | S20 |
| AC-EVENTS-21 | All-day/timed conversion creates no duplicate and exposes the matching editable end controls | R01,R02,R09 | F05 / S21 | S21 |
| AC-EVENTS-22 | Only the selected recurring position moves/customizes while the original unbounded series continues into later observed dates | R09 | F05 / S22 | S22 |
| AC-EVENTS-23 | Scoped text changes preserve local fields and deletions while the original unbounded series continues | R09,R10 | F05 / S23 | S23 |
| AC-EVENTS-24 | Confirmed temporal reset affects only the chosen portion, can restore cancellations and preserves the unbounded tail | R09,R10 | F05 / S24 | S24 |
| AC-EVENTS-25 | Rejecting reset and abandoning commits no changes | R10 | F05 / S25 | S25 |
| AC-EVENTS-26 | Scoped two-day interval edit preserves the pre-boundary daily starts for future scope or the original start anchor for whole-series scope; the unbounded new series continues through June 11 within the observation window | R05,R08,R09,R10 | F05 / S26 | S26 |
| AC-EVENTS-27 | A future-scoped change from daily to weekly retains June 1/2 and starts weekly June 3/10/17/24 in the inspected window, with no newly selectable ending | R05,R08,R09 | F05 / S27 | S27 |
| AC-EVENTS-28 | One-time deletion removes only its target in every view | R09 | F06 / S28 | S28 |
| AC-EVENTS-29 | Recurring deletion offers one occurrence or whole series; one cancellation does not replace or stop the unbounded tail | R08,R09 | F06 / S29 | S29 |
| AC-EVENTS-30 | Cancelling deletion preserves all saved occurrences | R09 | F06 / S30 | S30 |
| AC-EVENTS-31 | A deleted individual occurrence stays absent after navigating away and back | R09,R10 | F06 / S31 | S31 |
| AC-EVENTS-32 | Display converts dates/hours but edit uses labelled origin zone | R11,R12 | F07 / S32 | S32 |
| AC-EVENTS-33 | Unbounded weekly rule keeps its 09:00 Paris origin clock; New York display starts 04:00 before Paris DST then 03:00 on March 28, April 4 and the continuing April 11 position, with 60 elapsed minutes each | R11 | F07 / S33 | S33 |
| AC-EVENTS-34 | All-day dates stay literal across extreme display-zone shifts | R11 | F07 / S34 | S34 |
| AC-EVENTS-35 | New timed information added to all-day uses the current phone zone | R11,R12 | F07 / S35 | S35 |
| AC-EVENTS-36 | The first 02:30 Paris gap shifts visibly to 03:30 without changing the requested recurrence clock; UTC has three distinct nominal starts within March 28–30 and a continuing March 31 start, not a two-position ending | R12 | F07 / S36 | S36 |
| AC-EVENTS-37 | Autumn repeated hour creates only the earlier start, lasting 60 minutes | R02,R12 | F07 / S37 | S37 |
| AC-EVENTS-38 | Default +1-hour midnight overlap/exclusive end renders fragments of one occurrence | R02,R13 | F07 / S38 | S38 |
| AC-EVENTS-39 | New timed forms start at 08:00 with a +1h end and can save unchanged; supersedes the former explicit-hour-only default | R03 | F01 / S39 | S39 |
| AC-EVENTS-40 | Start/end date/time, mode and recurrence changes require consent before resetting exceptions | R10 | F05 / S40 | S40 |
| AC-EVENTS-41 | + sits right of Today and X closes the form without saving | R01,R03 | F01 / S41 | S41 |
| AC-EVENTS-42 | User-chosen timed end across dates persists instead of reverting to +1 hour | R02,R13 | F01 / S42 | S42 |
| AC-EVENTS-43 | All-day inclusive range is present on every selected date | R02,R13 | F01 / S43 | S43 |
| AC-EVENTS-44 | Nonpositive timed interval is rejected without saving | R02 | F01 / S44 | S44 |
| AC-EVENTS-45 | All-day end before start is rejected without saving | R02 | F01 / S45 | S45 |
| AC-EVENTS-46 | Editing an occurrence's end retains start and single identity | R02,R09 | F05 / S46 | S46 |
| AC-EVENTS-47 | Chosen DST-gap/fold end resolves to first instant after start | R11,R12 | F07 / S47 | S47 |
| AC-EVENTS-48 | Repeated end with no instant after start is rejected | R12 | F07 / S48 | S48 |
| AC-EVENTS-49 | Timed day recurrence retains a selected two-hour elapsed duration | R05,R15 | F03 / S49 | S49 |
| AC-EVENTS-50 | Monthly all-day occurrences retain a three-date inclusive span on February/April/June and continue into August; exactly four starts occur in the inspected window. Each range has one continuous weekly Month bar/title with all occupied dates visibly covered and touch-accessible, not a finite count limit | R04,R06,R07,R08,R15 | F04 / S50 | S50 |
| AC-EVENTS-51 | Unbounded weekly 01:30 Paris starts retain the chosen 120-minute elapsed duration on March 21, March 28, April 4 and the continuing April 11 occurrence | R11,R12,R15 | F07 / S51 | S51 |

Existing CAL-001-S04/S08 retain the approved date-to-Day navigation; they are not duplicated under new IDs here. They must be included in regression after implementation. All current EVENTS criteria map to the matching scenario and QA procedure. No scenarios are generated for architecture/library choices.

## Assumptions and presentation freedom

- A1: No conflict-prevention or unique-title rule was requested. Independent valid events, including simultaneous ones, are accepted. Distinct fixture titles make their public details identifiable. Grouping is permitted only when every underlying event remains reachable; it is not deduplication.
- A2: Description is plain text. Input precision is minutes, and test language/format are English United States / 24h unless a case changes them. Text/error wording, field widget type and nonessential visual styling are not fixed by this task.
- A3: The month cell's exact visible capacity/order is not fixed here. Short fixture titles must be represented by at least one visible title plus a correct hidden count; when all fit, no overflow is required. QA counts distinct events, not text lines. No arbitrary event-font size, cell capacity or performance threshold is invented.
- A4: Every X weeks uses the starting weekday; multiple weekdays per week and a separate yearly control were not requested. Twelve months is a valid monthly interval, not a new yearly feature.
- A5: Numerical validation may be preventive (e.g. a control cannot select zero) or show an error after entry. Tests must actually verify the requested value is refused, not silently ignore it. No Proton server-specific year/count limits are adopted.
- A6: Time-zone fixtures rely on the device's installed zone rules. Europe/Paris and named conversion zones must be available and match the supplied offset fixtures; if not, classify setup as ENVIRONMENT_ERROR rather than rewriting expected values. No user phone clock/network is changed by this document.

These assumptions are visible for owner review, not hidden architecture decisions. The owner confirmed the recurring-end policy; no acceptance-critical product question remains for the revised contract. Exact date-picker visuals remain presentation freedom; visual fidelity to Proton cannot be claimed without an approved rendered baseline. The revised contract still needs explicit owner approval before implementation. Prior 16-case F01 development results and 40-scenario specification reports remain historical, not a PASS for the changed behavior.

## Dependencies and deliberately separate requirements

- PERSISTENCE-001 owns durable app-private storage, restart/update retention, migrations, storage errors and backup/export. Its existing compatible-update scenario S03 and round-trip scenario S05 must preserve prior F01 records (old one-hour/single-day derived ends) as well as newly chosen start/end dates/times and all-day inclusive ranges; no parallel EVENTS migration test or unapproved format is invented. Fully local/private storage is confirmed, not permission to use Android Calendar Provider or an implicit in-memory-only product decision. EVENTS tests assume saved data remains available during public UI flows, including Settings trips. Coordinate the data contract/implementation before claiming a usable release; no storage technology is prescribed by this specifier. Restart-specific QA belongs to PERSISTENCE-001.
- REMINDERS-001 owns reminder controls/delivery/rescheduling. Multiple offsets and the product's fixed 30-day "one month before" are not monthly recurrence arithmetic and are not redefined here. No notification-delivery scenario is added to EVENTS.
- CAL-001 owns the empty calendar layout/navigation; this task populates it and adds +/details/edit/delete behavior without unrelated redesign. Release signing, GitHub publication and Obtainium installation are unchanged.

## Verification boundary

The fully local/no-Calendar-Provider/no-network-permission constraints also require the coder's manifest/code review. An offline GUI scenario alone cannot prove absence of a hidden provider write or a declared permission; its behavioral portion is covered by S03, while private-storage/permission verification must be recorded in the implementation/PERSISTENCE checks. This explains why those security constraints do not get a fake private-state Gherkin assertion.

`checks/specifier.md` records actual parser/DRY/static results. Those are specification checks, not app tests. App execution, GrapheneOS external QA and executable QA scripts are not performed by the specifier. Stable feature IDs are registered as not_started, current_feature stays null, and state is ready_for_review only after document/check review.
