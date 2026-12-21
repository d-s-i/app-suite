Feature: AUDIOBOOK-001-F01 Add and browse local audiobooks
  The listener adds a local file or a folder of tracks as one book.

  Scenario: AUDIOBOOK-001-S19 Identify Audiobooks in the launcher
    Given the audiobook app is installed
    When the listener opens the Android app drawer
    Then the app is listed as Audiobooks with a book icon
    When the listener opens Audiobooks from that entry
    Then the audiobook library is displayed

  Scenario: AUDIOBOOK-001-S01 Add a local file with bibliographic information
    Given the local file Atlas.mp3 has title Atlas, author Alice Martin, cover art and a duration of 02:00:00
    When the listener adds Atlas.mp3 to the library
    Then the library contains one book titled Atlas
    And that book displays Alice Martin, its cover art and a duration of 02:00:00

  Scenario: AUDIOBOOK-001-S02 Add an M4A file without bibliographic information
    Given the local file Voyage.m4a contains playable audio but no title, author or cover art
    When the listener adds Voyage.m4a to the library
    Then the library contains one book titled Voyage.m4a
    And that book displays Auteur inconnu and a generic cover

  Scenario: AUDIOBOOK-001-S03 Add a folder of ordered tracks as one book
    Given the local folder Récit contains playable 01.mp3, 02.m4a and 03.mp3 files without bibliographic information
    And the folder also contains cover.txt and a subfolder containing 04.mp3
    When the listener adds the folder Récit to the library
    Then the library contains one book titled Récit
    And that book displays Auteur inconnu and a generic cover
    And its chapter list contains 01.mp3, 02.m4a and 03.mp3 in that order
    And neither cover.txt nor the subfolder track appears in its chapter list

  Scenario: AUDIOBOOK-001-S04 Keep a book when its local file is no longer available
    Given Voyage.m4a is in the library and its saved position is 00:01:00
    When the listener moves Voyage.m4a away using the device file manager
    And the listener reopens the library
    Then Voyage.m4a remains in the library with the message Fichier introuvable
    And starting Voyage.m4a does not begin playback
    And the timeline does not allow seeking in Voyage.m4a
    And its saved position remains 00:01:00
