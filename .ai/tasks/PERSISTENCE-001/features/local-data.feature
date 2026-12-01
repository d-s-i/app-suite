Feature: PERSISTENCE-001-F01 Keep personal calendar data locally through normal use
  Saved events and their settings remain available without an online account.

  Scenario: PERSISTENCE-001-S01 Reopen the app offline without losing events
    Given the app contains no events on the dedicated test device
    And the device is offline and has no Google Play services
    When the owner creates a timed event named Dentist on 2028-02-15 at 09:00 with description Checkup
    And the owner closes the app and launches it again
    Then Dentist appears on 2028-02-15 at 09:00
    And its details show description Checkup and an automatic one-hour interval
    And no sign-in or network connection was required

  Scenario: PERSISTENCE-001-S02 Keep a recurring series and an exception after device restart
    Given the owner saved an all-day series named Course repeating daily from 2028-02-15 with no end date
    And the owner changed only the 2028-02-16 occurrence title to Custom
    When the owner restarts the dedicated device and opens Calendar offline
    Then the series has exactly one occurrence titled Course on each of 2028-02-15, 2028-02-17 and 2028-02-18
    And the series has exactly one occurrence on 2028-02-16 and it is titled Custom

  Scenario: PERSISTENCE-001-S03 Keep calendar data across a compatible in-place APK update
    Given an older signed Calendar APK has saved an all-day event named Picnic on 2028-02-15
    When the owner installs a newer compatible Calendar APK in place and launches it
    Then Picnic still appears as an all-day event on 2028-02-15
    And no import or sign-in is required

  Scenario: PERSISTENCE-001-S13 Preserve configured reminders when reminder controls exist
    Given the owner saved an event named Dentist with reminders one hour and one day before
    When the owner closes the app and launches it again offline
    Then Dentist still has reminders one hour and one day before
    When the owner exports Calendar data and imports it into an empty Calendar installation
    Then Dentist still has reminders one hour and one day before

  Scenario: PERSISTENCE-001-S04 Keep saved edits and deletions after relaunch
    Given the owner saved events named Keep and Remove on 2028-02-15
    When the owner changes Keep description to Updated and deletes Remove
    And the owner closes the app and launches it again
    Then Keep still has description Updated on 2028-02-15
    And Remove is still absent on 2028-02-15
