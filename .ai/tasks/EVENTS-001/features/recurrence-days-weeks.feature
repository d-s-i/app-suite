Feature: EVENTS-001-F03 Repeat events by calendar days or weeks
  Recurrence repeats events, not merely their notifications.

  Background:
    Given the calendar contains no events
    And the phone time zone is UTC
    And the phone language is English United States
    And the phone uses 24-hour time

  Scenario Outline: EVENTS-001-S10 Continue after the first three day or week occurrences
    When the owner creates Course at 09:00 starting <start_date> every <interval> <unit> without an ending choice
    Then Course starts at 09:00 on <start_date>, <second_date> and <third_date>
    And Course also starts at 09:00 on <next_date>
    And each timed occurrence lasts 60 elapsed minutes

    Examples:
      | unit | interval | start_date | second_date | third_date | next_date |
      | days | 3 | 2027-01-30 | 2027-02-02 | 2027-02-05 | 2027-02-08 |
      | weeks | 2 | 2027-12-27 | 2028-01-10 | 2028-01-24 | 2028-02-07 |
      | days | 1 | 2028-02-28 | 2028-02-29 | 2028-03-01 | 2028-03-02 |

  Scenario Outline: EVENTS-001-S11 Continue past the former date limit
    When the owner creates Course at 09:00 starting <start_date> every <interval> <unit> without an ending choice
    Then Course starts three times from <start_date> through <end_date>
    And Course starts at 09:00 on <end_date>
    And Course also starts at 09:00 on <next_date>

    Examples:
      | unit | interval | start_date | end_date | next_date |
      | days | 3 | 2027-01-30 | 2027-02-05 | 2027-02-08 |
      | weeks | 2 | 2027-12-27 | 2028-01-24 | 2028-02-07 |

  Scenario: EVENTS-001-S12 A series without an end remains available in a later window
    When the owner creates Course at 09:00 starting 2027-01-01 every 1 days without an ending choice
    And the owner navigates to 2030-01-01 through 2030-01-03
    Then Course starts at 09:00 on each of those 3 dates
    And its recurrence details show Every day without an end choice

  Scenario Outline: EVENTS-001-S13 Glide inline or tap to scroll bounded recurrence choices
    Given the owner opened event creation with + for Course on 2027-02-06
    When the owner glides the inline controls to every <interval> <unit>
    And the owner cancels a scrolled popup then taps <interval> <unit> to apply popup choices immediately
    Then the inline number control offers 1 through <maximum> for <unit>
    And the editor shows every <interval> <unit> without a text input or popup left open
    When the owner abandons the editor
    Then no event named Course exists

    Examples:
      | interval | unit | maximum |
      | 1 | days | 31 |
      | 31 | days | 31 |
      | 1 | weeks | 5 |
      | 5 | weeks | 5 |

  Scenario: EVENTS-001-S14 New recurrence has no count or date ending control
    Given the owner opened event creation with + for Course on 2027-02-06
    When the owner chooses daily recurrence without choosing an end
    Then no ending count or date control is offered in the editor
    When the owner abandons the editor
    Then no event named Course exists

  Scenario: EVENTS-001-S49 A recurring timed event retains its chosen elapsed duration
    When the owner creates Course starting 2027-01-30 at 09:00 ending at 11:00 every 1 days without an ending choice
    Then Course starts at 09:00 on 2027-01-30, 2027-01-31 and 2027-02-01
    And each occurrence has a saved end at 11:00 on its starting date
    And each occurrence lasts 120 elapsed minutes
    And Course also starts at 09:00 on 2027-02-02

  Scenario: EVENTS-001-S15 Save daily recurrence without any end date
    Given the owner opened event creation with + for Course on 2027-02-10
    When the owner chooses daily recurrence and saves without an end date
    Then Course starts at 09:00 on 2027-02-10 and 2027-02-11
    And no ending date is shown in the recurrence details
