Feature: EVENTS-001-F06 Delete one occurrence or the whole event
  A new recurring series is unbounded; cancelling one occurrence does not create a replacement or affect its neighbours.

  Background:
    Given the calendar contains no events
    And the phone time zone is UTC
    And the phone language is English United States
    And the phone uses 24-hour time

  Scenario Outline: EVENTS-001-S28 Delete a one-time event without deleting its neighbour
    Given Remove is <mode> on 2027-02-06
    And Keep is all-day on 2027-02-06 with description Unrelated
    When the owner deletes Remove and confirms
    Then Remove is absent from Month, Week and Day for 2027-02-06
    And Keep is still available with description Unrelated

    Examples:
      | mode |
      | all-day |
      | timed |

  Scenario Outline: EVENTS-001-S29 Delete only the chosen occurrence or the whole series
    Given Course repeats daily at 09:00 from 2027-06-01 without an ending with description Base
    When the owner deletes the occurrence on 2027-06-03 with scope <scope> and confirms
    Then exactly <remaining_count> Course starts remain from 2027-06-01 through 2027-06-10
    And the 2027-06-03 occurrence is absent
    And the 2027-06-01 occurrence is <first_presence>
    And the 2027-06-05 occurrence is <last_presence>
    And the 2027-06-06 occurrence is <next_presence>

    Examples:
      | scope | remaining_count | first_presence | last_presence | next_presence |
      | this occurrence | 9 | present | present | present |
      | whole series | 0 | absent | absent | absent |

  Scenario Outline: EVENTS-001-S30 Cancel a deletion without changing the series
    Given Course repeats daily at 09:00 from 2027-06-01 without an ending with description Base
    When the owner requests deletion from 2027-06-03 with scope <scope> but cancels before confirmation
    Then Course still starts at 09:00 on each date from 2027-06-01 through 2027-06-05
    And Course still starts at 09:00 on 2027-06-06

    Examples:
      | scope |
      | this occurrence |
      | whole series |

  Scenario: EVENTS-001-S31 An individual cancellation survives navigation
    Given Course repeats daily at 09:00 from 2027-06-01 without an ending with description Base
    When the owner deletes the occurrence on 2027-06-03 with scope this occurrence and confirms
    And the owner leaves June and returns to 2027-06-03
    Then Course is absent on 2027-06-03 but present on 2027-06-02 and 2027-06-04
    And Course still starts at 09:00 on 2027-06-06
