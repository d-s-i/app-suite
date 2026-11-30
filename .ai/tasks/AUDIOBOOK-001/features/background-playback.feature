Feature: AUDIOBOOK-001-F04 Control playback outside the app
  The listener continues listening with the screen off and controls playback through the system.

  Scenario: AUDIOBOOK-001-S13 Keep playing and use notification controls
    Given Atlas.mp3 is playing in the audiobook app
    When the listener switches to another app
    Then Atlas.mp3 keeps playing
    And the audiobook playback notification offers pause and resume controls
    When the listener pauses playback from the notification
    Then playback pauses
    When the listener resumes playback from the notification
    Then playback continues from the paused position

  Scenario: AUDIOBOOK-001-S14 Keep playing and use lock-screen controls
    Given Atlas.mp3 is playing in the audiobook app
    When the listener locks the phone and turns its screen off
    Then Atlas.mp3 keeps playing
    When the listener turns the screen on without unlocking the phone
    Then the lock screen offers playback controls
    When the listener pauses playback on the lock screen
    Then playback pauses
    When the listener resumes playback on the lock screen
    Then playback continues from the paused position
