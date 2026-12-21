Feature: AUDIOBOOK-001-F02 Listen and navigate within a book
  The listener controls playback and navigates available chapters.

  Scenario: AUDIOBOOK-001-S05 Pause and resume a book
    Given Atlas.mp3 is in the library and the player is paused at 00:01:00
    When the listener starts playback
    Then the elapsed time on the left advances from 00:01:00
    And the total duration on the right stays at 02:00:00
    When the listener pauses playback
    Then the position stops advancing
    When the listener resumes playback
    Then playback continues from the paused position

  Scenario: AUDIOBOOK-001-S06 Jump fifteen seconds in each direction
    Given Atlas.mp3 is paused at 00:01:00
    When the listener skips forward once
    Then the displayed position is 00:01:15
    And the total duration on the right stays at 02:00:00
    When the listener skips backward once
    Then the displayed position is 00:01:00
    And the total duration on the right stays at 02:00:00
    And playback remains paused

  Scenario: AUDIOBOOK-001-S15 Skip before first playback
    Given Voyage.m4a is open at 00:00:00 and has not been played
    When the listener taps the 15 beneath the rewind icon
    Then the displayed position is 00:00:00
    When the listener taps the 15 beneath the forward icon twice
    Then the displayed position is 00:00:30
    When the listener taps the 15 beneath the rewind icon
    Then the displayed position is 00:00:15
    And playback has not started

  Scenario: AUDIOBOOK-001-S16 Seek by tapping and dragging while paused
    Given Voyage.m4a lasts 00:05:00 and is paused at 00:00:00
    When the listener taps the midpoint of the timeline
    Then the elapsed time is between 00:02:29 and 00:02:31 inclusive
    And playback remains paused
    When the listener returns to the library and reopens Voyage.m4a
    Then the elapsed time is the same as just before leaving the player
    When the listener drags the timeline marker to the right endpoint
    Then the elapsed time is 00:05:00
    And the total duration on the right stays at 00:05:00
    When the listener drags the timeline marker to the left endpoint
    Then the displayed position is 00:00:00
    And playback remains paused

  Scenario: AUDIOBOOK-001-S17 Seek across folder tracks during playback
    Given Récit has three 65-second tracks named 01.mp3, 02.m4a and 03.mp3
    And 01.mp3 is playing from the start of the book
    When the listener taps three quarters of the way along the book timeline
    Then 03.mp3 is the playing chapter
    When the listener drags the timeline marker back to one quarter of the book timeline
    Then 01.mp3 is the playing chapter
    And playback continues from the earlier position without pressing Play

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
