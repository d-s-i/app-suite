Feature: AUDIOBOOK-001-F03 Choose speed and resume each book
  The listener retains playback preferences and each book's position after a phone restart.

  Scenario Outline: AUDIOBOOK-001-S10 Select each supported playback speed
    Given Atlas.mp3 is playing at 1×
    When the listener selects <speed> playback speed
    Then the displayed playback speed is <speed>
    And audio continues playing at <speed>

    Examples:
      | speed |
      | 0.25× |
      | 0.5× |
      | 0.75× |
      | 1× |
      | 1.25× |
      | 1.5× |
      | 1.75× |
      | 2× |

  Scenario: AUDIOBOOK-001-S18 Adjust speed on the multiplier or with the wheel
    Given Voyage.m4a is open at 1× and has no chapters
    Then the speed control at rest shows only 1× without a border or side chevrons
    And it is on the transport row immediately to the right of forward 15 seconds
    When the listener swipes up directly on the multiplier
    Then a multiplier greater than 1× is displayed without opening a chooser
    When the listener taps the multiplier
    Then a vertically scrollable speed wheel opens
    When the listener selects 0.75× from the wheel
    Then the wheel closes and the multiplier shows 0.75×
    When the listener swipes down directly on the multiplier
    Then a multiplier less than 0.75× is displayed without opening a chooser

  Scenario: AUDIOBOOK-001-S11 Resume each book at its own saved position
    Given Atlas.mp3 was paused at 00:01:00
    And Voyage.m4a was paused at 00:02:00
    When the listener returns to Atlas.mp3 from the library
    Then the displayed position is 00:01:00
    When the listener returns to Voyage.m4a from the library
    Then the displayed position is 00:02:00

  Scenario: AUDIOBOOK-001-S12 Retain position and speed after a phone restart
    Given Atlas.mp3 was paused at 00:01:00 with playback speed 1.5×
    When the listener restarts the phone and reopens Atlas.mp3
    Then the displayed position is 00:01:00
    And the selected playback speed is 1.5×
    And resuming Atlas.mp3 begins from 00:01:00 at 1.5×
