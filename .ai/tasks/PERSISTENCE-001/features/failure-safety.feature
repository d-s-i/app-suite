Feature: PERSISTENCE-001-F03 Do not claim success or destroy data on storage failures
  An unsuccessful operation leaves saved data intact and tells the owner what happened.

  Scenario: PERSISTENCE-001-S09 A failed event save keeps the attempted change for retry
    Given the app contains an event named Existing with description Original
    And the dedicated device cannot complete a local save
    When the owner changes Existing description to Revised and taps Save
    Then the app reports that the save failed
    And the unsaved description Revised remains available for retry
    And the saved description Original remains unchanged
    When the device can save again and the owner retries Save
    Then Existing has saved description Revised

  Scenario: PERSISTENCE-001-S10 Back warns before discarding an edit that failed to save
    Given the app contains an event named Existing with description Original
    And the dedicated device cannot complete a local save
    When the owner changes Existing description to Revised and taps Save
    And the owner presses system Back
    Then the app warns that Revised was not saved
    When the owner chooses to continue editing
    Then the unsaved description Revised is still available for retry
    And the saved description remains Original

  Scenario: PERSISTENCE-001-S11 A failed deletion leaves the event in place
    Given the app contains an event named Existing
    And the dedicated device cannot complete a local deletion
    When the owner requests deletion of Existing and confirms
    Then the app reports that deletion failed
    And Existing remains available with its original details
    When the device can save again and the owner retries deletion
    Then Existing is absent from the calendar

  Scenario: PERSISTENCE-001-S12 Unreadable saved data is reported without silently resetting it
    Given the dedicated device contains Calendar data the installed app cannot read
    When the owner opens Calendar
    Then the app reports that saved data cannot be read
    And the app does not represent the unreadable data as an empty calendar ready to replace
    And the app does not automatically erase or replace the unreadable data
