Feature: PERSISTENCE-001-F02 Export and import a complete local backup on demand
  The owner chooses when and where a backup file is created or restored.

  Scenario: PERSISTENCE-001-S05 Export and restore the event collection on another device
    Given Calendar contains a timed event named Dentist with description Checkup on 2028-02-15 at 09:00
    And Calendar contains an all-day series named Course with a changed occurrence named Custom on 2028-02-16
    When the owner exports Calendar data to a chosen local file
    And the owner imports that file into an empty Calendar installation on another dedicated device
    Then Dentist appears with description Checkup at 09:00 on 2028-02-15
    And Course and Custom retain their dates and recurrence settings
    And no Google account or automatic synchronization was required

  Scenario: PERSISTENCE-001-S06 Import replaces existing data only after confirmation and a recovery copy
    Given the app contains an event named Existing
    And the owner has a valid local export containing an event named Imported but not Existing
    When the owner chooses that file for import
    Then the app offers a recovery copy of Existing before replacing any data
    And the app warns that importing will replace Existing rather than merge it
    When the owner confirms replacement after preserving the recovery copy
    Then Imported appears exactly once
    And Existing is absent from the calendar
    And the recovery copy can restore Existing through the normal import action

  Scenario: PERSISTENCE-001-S07 Cancelling replacement preserves the current calendar
    Given the app contains an event named Existing
    And the owner has a valid local export containing an event named Imported but not Existing
    When the owner chooses that file for import but cancels replacement
    Then Existing remains available with its original details
    And Imported does not appear

  Scenario Outline: PERSISTENCE-001-S08 Invalid imports cannot replace saved data
    Given the app contains an event named Existing
    When the owner chooses <file_kind> for import
    Then the app reports that the file cannot be imported
    And Existing remains available with its original details
    And no partially imported events appear

    Examples:
      | file_kind |
      | a plain text file that is not a Calendar export |
      | a truncated Calendar export |
