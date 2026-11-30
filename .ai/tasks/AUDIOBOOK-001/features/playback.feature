Feature: AUDIOBOOK-001-F02 Listen and navigate within a book
  The listener controls playback and navigates available chapters.

  Scenario: AUDIOBOOK-001-S05 Pause and resume a book
    Given Atlas.mp3 is in the library and the player is paused at 00:01:00
    When the listener starts playback
    Then the position advances and the remaining time decreases from 01:59:00
    When the listener pauses playback
    Then the position stops advancing
    When the listener resumes playback
    Then playback continues from the paused position

  Scenario: AUDIOBOOK-001-S06 Jump fifteen seconds in each direction
    Given Atlas.mp3 is paused at 00:01:00
    When the listener skips forward once
    Then the displayed position is 00:01:15
    And the displayed remaining time is 01:58:45
    When the listener skips backward once
    Then the displayed position is 00:01:00
    And the displayed remaining time is 01:59:00

  Scenario: AUDIOBOOK-001-S07 Navigate the tracks of a folder
    Given the Récit book contains 01.mp3, 02.m4a and 03.mp3 in that order
    And the listener is playing 01.mp3
    When the listener chooses the next chapter
    Then 02.m4a is the playing chapter
    When the listener selects 03.mp3 from the chapter list
    Then 03.mp3 is the playing chapter
    When the listener chooses the previous chapter
    Then 02.m4a is the playing chapter

  Scenario: AUDIOBOOK-001-S08 Listen to a file without chapter information
    Given Voyage.m4a has no chapter information and is in the library
    When the listener opens Voyage.m4a in the player
    Then the player offers continuous playback
    And the chapter list and chapter navigation controls are hidden

  Scenario: AUDIOBOOK-001-S09 Navigate chapters within a single file
    Given Atlas.mp3 has three embedded chapters named Start, Middle and End
    And Start is playing
    When the listener chooses the next chapter
    Then Middle is the playing chapter
    When the listener selects End from the chapter list
    Then End is the playing chapter
    When the listener chooses the previous chapter
    Then Middle is the playing chapter
