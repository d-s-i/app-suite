Feature: EVENTS-001-F05 Edit events with explicit series scope
  Text edits preserve local overrides; temporal changes reset affected exceptions only with consent.

  Background:
    Given the calendar contains no events
    And the phone time zone is UTC
    And the phone language is English United States
    And the phone uses 24-hour time

  Scenario: EVENTS-001-S20 Edit a one-time event without creating a duplicate
    Given Dentist starts at 09:30 on 2027-02-06 with description Checkup
    When the owner edits Dentist to Consultation at 11:00 on 2027-02-07 with description Followup and saves
    Then Consultation is represented at 11:00 on 2027-02-07
    And its details show description Followup
    And the computed interval is 2027-02-07 11:00 to 2027-02-07 12:00 in UTC
    And no event named Dentist exists
    And exactly 1 event exists from 2027-02-06 through 2027-02-07

  Scenario Outline: EVENTS-001-S21 Change between all-day and timed modes
    Given Switch is <original_mode> on 2027-02-06
    When the owner changes Switch to <target_mode>, choosing 09:00 if timed
    Then the end controls match <end_behavior>
    When the owner saves Switch
    Then Switch details show <target_mode> on 2027-02-06
    And exactly 1 event named Switch exists

    Examples:
      | original_mode | target_mode | end_behavior |
      | all-day | timed | editable date and time with one-hour initial end |
      | timed | all-day | editable inclusive date without an hour |

  Scenario: EVENTS-001-S46 Edit the end without changing the start or duplicating an event
    Given Dentist starts at 09:30 on 2027-02-06 with description Checkup
    When the owner changes only Dentist end to 2027-02-07 08:45 and saves
    Then the saved interval is 2027-02-06 09:30 to 2027-02-07 08:45 in UTC
    And Dentist remains one event with description Checkup
    And the event is represented on 2027-02-06 and 2027-02-07

  Scenario: EVENTS-001-S22 Move and customize only one recurring occurrence
    Given Course repeats daily at 09:00 from 2027-06-01 without an ending choice with description Base
    When the owner edits only the occurrence originally on 2027-06-03 to Custom at 11:00 on 2027-06-04 with description Local and saves
    Then no Course occurrence starts on 2027-06-03
    And Custom starts at 11:00 on 2027-06-04 with description Local
    And Course starts at 09:00 on 2027-06-01, 2027-06-02, 2027-06-04, 2027-06-05 and 2027-06-06
    And Course continues at 09:00 on 2027-06-07

  Scenario Outline: EVENTS-001-S23 Series text edits preserve individual fields and cancellations
    Given the Course exception fixture is prepared
    When the owner changes the series title to Renamed and description to Shared with scope <scope> from 2027-06-03 and saves
    Then the 2027-06-01 occurrence has title <first_title> and description <first_description> at 09:00
    And the 2027-06-02 occurrence keeps title Custom and description Local at 09:00
    And the 2027-06-03 occurrence inherits title Renamed and description Shared but stays at 11:00
    And the 2027-06-04 occurrence remains deleted
    And the 2027-06-05 occurrence has title Renamed and description Shared at 09:00
    And the 2027-06-06 occurrence has title Renamed and description Shared at 09:00
    And the renamed original series continues on 2027-06-07 at 09:00 with description Shared

    Examples:
      | scope | first_title | first_description |
      | whole series | Renamed | Shared |
      | this and future | Course | Base |

  Scenario Outline: EVENTS-001-S24 Confirm before resetting temporal exceptions
    Given the Course exception fixture is prepared
    When the owner changes the series time to 10:00 with scope <scope> from 2027-06-03 and attempts to save
    Then a warning identifies that affected individual modifications will reset and deleted occurrences may return
    When the owner confirms the reset
    Then the 2027-06-01 occurrence starts at <first_time>
    And the 2027-06-02 occurrence has title <second_title> at <second_time>
    And Course starts at 10:00 on 2027-06-03, 2027-06-04 and 2027-06-05
    And no affected occurrence remains at 11:00
    And Course continues at 10:00 on 2027-06-06 and 2027-06-07

    Examples:
      | scope | first_time | second_title | second_time |
      | whole series | 10:00 | Course | 10:00 |
      | this and future | 09:00 | Custom | 09:00 |

  Scenario Outline: EVENTS-001-S25 Cancelling a reset warning changes no saved event
    Given the Course exception fixture is prepared
    When the owner changes the series time to 10:00 with scope <scope> from 2027-06-03 and attempts to save
    And the owner cancels the reset warning and abandons the editor
    Then the Course exception fixture remains unchanged

    Examples:
      | scope |
      | whole series |
      | this and future |

  Scenario Outline: EVENTS-001-S26 Recurrence interval edits keep an unbounded tail
    Given Course repeats daily at 09:00 from 2027-06-01 without an ending choice with description Base
    When the owner changes the recurrence interval to 2 days with scope <scope> from 2027-06-03 and saves without an ending choice
    Then Course starts at 09:00 on exactly <expected_dates> from 2027-06-01 through 2027-06-11
    And no Course occurrence starts on <absent_date>

    Examples:
      | scope | expected_dates | absent_date |
      | whole series | 2027-06-01, 2027-06-03, 2027-06-05, 2027-06-07, 2027-06-09, 2027-06-11 | 2027-06-02 |
      | this and future | 2027-06-01, 2027-06-02, 2027-06-03, 2027-06-05, 2027-06-07, 2027-06-09, 2027-06-11 | 2027-06-04 |

  Scenario: EVENTS-001-S27 A future-scoped rule change preserves the prior days and continues
    Given Course repeats daily at 09:00 from 2027-06-01 without an ending choice with description Base
    When the owner changes the recurrence from daily to weekly with scope this and future from 2027-06-03 and saves without an ending choice
    Then Course starts at 09:00 on exactly 2027-06-01, 2027-06-02, 2027-06-03, 2027-06-10, 2027-06-17 and 2027-06-24 from 2027-06-01 through 2027-06-24
    And no Course occurrence starts on 2027-06-04 or 2027-06-11

  Scenario Outline: EVENTS-001-S40 Other structural fields also require reset consent
    Given the Course exception fixture is prepared
    When the owner changes series field <field> to <value> with scope whole series from 2027-06-03 and attempts to save
    Then a warning identifies that affected individual modifications will reset and deleted occurrences may return
    When the owner cancels the reset warning and abandons the editor
    Then the Course exception fixture remains unchanged

    Examples:
      | field | value |
      | starting date | 2027-06-02 |
      | end date | 2027-06-04 |
      | end time | 12:00 |
      | mode | all-day |
      | recurrence interval | 2 days |
