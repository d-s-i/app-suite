Feature: REMINDERS-001-F01 Configure advance reminders for events

  Scenario: REMINDERS-001-S01 Save several distinct reminders on one event
    Given the owner opens a new event
    Then no reminder is selected
    And the available delays are 1 hour, 4 hours, 1 day, 3 days, 1 week, 2 weeks and 1 month
    When the owner selects 1 hour and 1 day and saves the event
    Then reopening the editor shows exactly 1 hour and 1 day once each
    When the owner removes the 1 hour reminder and saves the event
    Then reopening the editor shows only the 1 day reminder

  Scenario: REMINDERS-001-S02 Reminder choices belong to the entire series
    Given Course is a daily series with a 1 hour reminder and a title exception named Custom on its second occurrence
    When the owner changes the reminder choices from Custom to 4 hours and 1 week
    Then the reminder change applies to the entire series, with no reminder change limited to an occurrence or future occurrences
    And both Course and Custom show exactly the 4 hours and 1 week reminders
    And their titles remain different
