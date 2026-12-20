Feature: REMINDERS-001-F03 Keep future reminders aligned with saved events and device time

  Scenario: REMINDERS-001-S06 A day before a timed event means 24 elapsed hours across a clock change
    Given the phone zone is Europe/Paris with reminder access granted
    And Dentist starts on 2028-03-26 at 12:00 in Europe/Paris with a 1 day reminder
    When the phone clock passes 2028-03-25 at 11:00 in Europe/Paris
    Then exactly one reminder for Dentist arrives from 11:00 through 11:01 Europe/Paris on 2028-03-25 inclusive, not before
    And no second reminder arrives at the same local hour as the event, 12:00, through 12:01

  Scenario: REMINDERS-001-S07 Keep an all-day reminder anchored to the current phone zone
    Given Trip is all-day from 2028-04-15 through 2028-04-16 with a 1 hour reminder and reminder access granted
    And the phone zone is UTC
    When the owner changes the phone zone to Europe/Paris before either target time
    Then exactly one reminder for Trip arrives on 2028-04-15 between 08:00 and 08:01 Europe/Paris inclusive, not before
    And no reminder arrives at the former UTC target or for the second day of Trip

  Scenario Outline: REMINDERS-001-S08 Retire an obsolete reminder when an event changes
    Given Dentist starts at 12:00 UTC on 2028-04-15 with a 1 hour reminder and reminder access granted
    When the owner <change> before 11:00 UTC
    Then no Dentist reminder arrives in the 11:00 to 11:01 UTC window on 2028-04-15
    And <outcome>

    Examples:
      | change                               | outcome                                                                                      |
      | moves Dentist to 12:10 UTC           | exactly one reminder arrives at the new target from 11:10 through 11:11 UTC, not before       |
      | removes the reminder from Dentist    | reopening Dentist shows no reminder selected                                                 |
      | deletes Dentist                      | Dentist no longer appears on 2028-04-15                                                      |

  Scenario: REMINDERS-001-S09 Remind for the moved occurrence but not the cancelled occurrence
    Given Course starts at 12:00 UTC daily from 2028-04-15 with a 1 hour reminder and reminder access granted
    When the owner moves only the 2028-04-15 occurrence to 12:10 UTC and cancels only the 2028-04-16 occurrence before their targets
    Then no Course reminder arrives in the 11:00 to 11:01 UTC window on 2028-04-15
    And exactly one Course reminder arrives between 11:10 and 11:11 UTC on 2028-04-15, not before
    And no Course reminder arrives in the 11:00 to 11:01 UTC window on 2028-04-16
    And exactly one Course reminder arrives between 11:00 and 11:01 UTC on 2028-04-17, not before that day's target

  Scenario: REMINDERS-001-S10 Skip elapsed reminders when saving an upcoming event
    Given reminder access is granted and it is 10:00 UTC on 2028-04-15
    When the owner saves Dentist for 12:00 UTC that day with 4 hours and 1 hour reminders
    Then no reminder for the elapsed 4 hours target is delivered after saving
    And exactly one reminder for Dentist arrives from 11:00 through 11:01 UTC on 2028-04-15 inclusive, not before

  Scenario: REMINDERS-001-S11 Skip a missed reminder and restore the next one after restart
    Given Dentist starts at 12:00 UTC on 2028-04-15 with 4 hours and 1 hour reminders and reminder access granted
    When the phone is off at 08:00 UTC and starts and is unlocked before 11:00 UTC without opening Calendar
    Then no missed 08:00 UTC reminder for Dentist is shown
    And exactly one reminder for Dentist arrives from 11:00 through 11:01 UTC on 2028-04-15 inclusive, not before
