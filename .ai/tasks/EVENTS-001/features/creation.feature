Feature: EVENTS-001-F01 Create and inspect local events
  Events are created only through +, with a required title and optional description.

  Background:
    Given the calendar contains no events
    And the phone time zone is UTC
    And the phone date is 2027-01-20
    And the phone language is English United States
    And the phone uses 24-hour time

  Scenario: EVENTS-001-S39 Timed creation starts with an editable 08:00–09:00 interval
    Given the owner opened event creation with + for Dentist on 2027-02-06
    When the owner leaves the initial timed hours unchanged
    Then the proposed interval is 2027-02-06 08:00 to 09:00 in UTC
    When the owner saves Dentist with the initial interval
    Then Day displays the period containing 2027-02-06
    When the owner opens Dentist details
    Then the saved interval is 2027-02-06 08:00 to 2027-02-06 09:00 in UTC

  Scenario Outline: EVENTS-001-S01 Open the form with contextual defaults
    Given <view> displays the period containing <view_date>
    When the owner opens event creation with +
    Then the start and end dates are <default_date>
    And the title and description are empty
    And timed mode with initial 08:00 and 09:00 and no repetition is selected
    And the start and end dates can be selected from date pickers

    Examples:
      | view | view_date | default_date |
      | Day | 2027-02-06 | 2027-02-06 |
      | Month | 2027-01-01 | 2027-01-20 |
      | Month | 2027-02-01 | 2027-02-01 |
      | Week | 2027-01-18 | 2027-01-20 |
      | Week | 2027-02-01 | 2027-02-01 |

  Scenario Outline: EVENTS-001-S02 Save an all-day event and return to the originating view
    Given <view> displays the period containing 2027-01-20
    When the owner creates Picnic with + as all-day on 2027-02-06 with description Bring papers
    Then <view> displays the period containing 2027-02-06
    And Picnic is represented on 2027-02-06
    When the owner opens Picnic details
    Then the details show title Picnic and description Bring papers
    And the details show an all-day range from 2027-02-06 through 2027-02-06 without requested hours

    Examples:
      | view |
      | Month |
      | Week |
      | Day |

  Scenario: EVENTS-001-S03 Create a timed event offline with a one-hour default end
    Given the phone has no network connection and no Google Play services
    And Day displays the period containing 2027-02-06
    When the owner opens + and chooses Dentist at 09:30 on 2027-02-06 without a description
    Then the proposed end is 2027-02-06 10:30 in UTC
    And the event end date and time can be changed
    When the owner saves Dentist without changing the proposed end
    Then Day displays the period containing 2027-02-06
    And Dentist is represented at 09:30 on 2027-02-06
    When the owner opens Dentist details
    Then the details omit a blank description
    And the saved interval is 2027-02-06 09:30 to 2027-02-06 10:30 in UTC
    And the computed duration is 60 elapsed minutes
    And no sign-in, network or shared Android calendar is required

  Scenario Outline: EVENTS-001-S04 Reject missing mandatory event input
    Given the owner opened event creation with + for 2027-02-06
    When the owner attempts to save a timed event at 09:30 with title input <title_input>
    Then the editor remains open and identifies the title as required
    When the owner abandons the editor
    Then no event was created on 2027-02-06

    Examples:
      | title_input |
      | empty |
      | three spaces |

  Scenario Outline: EVENTS-001-S05 Abandoning a draft restores the original calendar period
    Given Month displays the period containing 2027-01-20
    And the owner opened event creation with +
    And the draft is Draft at 10:00 on 2027-02-06 with description Unsaved
    When the owner abandons the editor using <action>
    Then Month displays the period containing 2027-01-20
    When the owner navigates to 2027-02-06
    Then no event named Draft exists

    Examples:
      | action |
      | Cancel |
      | system Back |
      | X |

  Scenario: EVENTS-001-S41 The new-event control is to the right of Today
    When the owner opens Month for 2027-01-20
    Then the + control is to the right of the Today control
    When the owner opens event creation with +
    Then an X control is available in the editor
    When the owner taps X
    Then the editor closes without saving

  Scenario: EVENTS-001-S42 Save a user-chosen timed end on another date
    Given Day displays the period containing 2027-02-06
    When the owner creates Night with + from 2027-02-06 23:30 through 2027-02-07 01:15 in UTC
    Then Day displays the period containing 2027-02-06
    When the owner opens Night details
    Then the saved interval is 2027-02-06 23:30 to 2027-02-07 01:15 in UTC
    And the saved duration is 105 elapsed minutes
    When the owner returns to the calendar and visits 2027-02-06 and 2027-02-07
    Then Night is one event visible on both dates

  Scenario: EVENTS-001-S43 Save an all-day range with an inclusive end date
    Given Month displays the period containing 2027-02-06
    When the owner creates Picnic with + as all-day from 2027-02-06 through 2027-02-08
    Then Picnic is represented on 2027-02-06, 2027-02-07 and 2027-02-08
    And Picnic is absent on 2027-02-05 and 2027-02-09
    When the owner opens Picnic details
    Then the details show an all-day range from 2027-02-06 through 2027-02-08 without requested hours
    When the owner opens Picnic for editing
    Then the end date can be changed without adding a time

  Scenario Outline: EVENTS-001-S44 Reject a timed end that does not follow the start
    Given the owner opened event creation with + for Dentist on 2027-02-06
    When the owner chooses start 2027-02-06 09:30 and end <end_date> <end_time> in UTC and attempts to save
    Then the editor identifies that the end must follow the start
    When the owner abandons the editor
    Then Dentist is not saved

    Examples:
      | end_date | end_time |
      | 2027-02-06 | 09:30 |
      | 2027-02-06 | 09:29 |
      | 2027-02-05 | 11:30 |

  Scenario: EVENTS-001-S45 Reject an all-day end date before the start
    Given the owner opened event creation with + for Picnic on 2027-02-06
    When the owner selects an all-day end date of 2027-02-05 and attempts to save
    Then the editor identifies that the all-day end date must not precede the start
    When the owner abandons the editor
    Then Picnic is not saved

  Scenario Outline: EVENTS-001-S06 Empty time slots do not open event creation
    Given <view> displays the period containing 2027-02-06
    When the owner taps an empty time slot at 09:30 on 2027-02-06
    Then <view> remains active with no event editor open
    And no event was created on 2027-02-06

    Examples:
      | view |
      | Day |
      | Week |
