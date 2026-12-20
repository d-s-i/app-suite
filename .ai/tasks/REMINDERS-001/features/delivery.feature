Feature: REMINDERS-001-F02 Deliver private local notifications

  Background:
    Given the dedicated phone is offline and has no Google Play services
    And Android is not deferring alarms due to deep sleep during this test

  Scenario Outline: REMINDERS-001-S03 Deliver each advance delay without Calendar on screen
    Given the phone is on and has been unlocked since startup
    And the Android access needed for reminders is granted
    And Dentist starts on 2028-04-15 at 12:00 UTC with only a <delay> reminder
    When the phone clock reaches <target> with Calendar in the background
    Then exactly one reminder for Dentist arrives between <target> and 60 seconds after it inclusive, not before

    Examples:
      | delay   | target               |
      | 1 hour  | 2028-04-15 11:00 UTC |
      | 4 hours | 2028-04-15 08:00 UTC |
      | 1 day   | 2028-04-14 12:00 UTC |
      | 3 days  | 2028-04-12 12:00 UTC |
      | 1 week  | 2028-04-08 12:00 UTC |
      | 2 weeks | 2028-04-01 12:00 UTC |
      | 1 month | 2028-03-16 12:00 UTC |

  Scenario Outline: REMINDERS-001-S04 An unavailable Android access does not erase reminder choices
    Given Dentist has a future 1 hour reminder and <access> is unavailable in Android
    When the owner opens Dentist reminder settings
    Then the 1 hour reminder is still selected
    And Calendar reports that delivery is unavailable and offers to open Android settings
    When the owner opens Android settings from that notice and grants the missing access before the target time
    Then the same reminder is delivered within 60 seconds after its target time, not before, without editing Dentist again

    Examples:
      | access                   |
      | notification delivery    |
      | reliable reminder timing |

  Scenario: REMINDERS-001-S05 Respect Android settings that hide lock-screen notifications
    Given Dentist starts at 12:00 on 2028-04-15 in the current phone zone with description Checkup and a 1 hour reminder
    And Android access is granted and Android is configured to hide notifications on the lock screen
    And Android is configured for silent reminders without vibration
    When the target time passes while the phone is locked after its first unlock since startup
    Then no Dentist reminder is displayed on the lock screen, not even a generic notification
    And the reminder makes no sound and does not vibrate
    When the owner unlocks the phone after the 60-second delivery window and opens the notification shade
    Then the reminder shows Dentist and the occurrence date and time, without Checkup
