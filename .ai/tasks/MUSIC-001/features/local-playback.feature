Feature: MUSIC-001-F01 Parcourir Music et écouter ses fichiers locaux
  Dans une application Android distincte d’Audiobook, écouter le son des fichiers pris en charge placés directement dans Music/, sans connexion.

  Scenario: MUSIC-001-S01 Parcourir les morceaux à la racine de Music hors ligne
    Given l’application de musique et Audiobook sont installées et l’appareil est hors ligne
    And Racine.mp3 est directement dans Music/, Album.mp3 dans Music/Album/ et Externe.mp3 dans Download/
    When l’auditeur ouvre la liste des morceaux
    Then l’entrée de lancement d’Audiobook reste distincte
    And la liste affiche Racine sans extension, mais ni Album ni Externe

  Scenario: MUSIC-001-S02 Ne proposer aucun morceau si la racine de Music est vide
    Given aucun fichier n’est placé directement dans Music/ et Album.mp3 est dans Music/Album/
    When l’auditeur ouvre la liste des morceaux
    Then aucun morceau n’est proposé et aucun son n’est joué par l’application

  Scenario Outline: MUSIC-001-S03 Écouter chaque format audio confirmé
    Given <fichier> est directement dans Music/ et l’appareil est hors ligne
    And <fichier> est un fichier audio lisible
    When l’auditeur sélectionne <fichier> dans la liste des morceaux et lance sa lecture
    Then le son de <fichier> est audible

    Examples:
      | fichier          |
      | Piste-MP3.mp3    |
      | Piste-M4A.m4a    |
      | Piste-FLAC.flac  |
      | Piste-Vorbis.ogg |
      | Piste-Opus.opus  |
      | Piste-WAV.wav    |
      | Piste-AAC.mp4   |

  Scenario Outline: MUSIC-001-S04 Écouter le son d’une vidéo sans voir son image
    Given <fichier> est directement dans Music/ et l’appareil est hors ligne
    And <fichier> est une vidéo lisible avec une piste audio
    When l’auditeur sélectionne <fichier> dans la liste des morceaux et lance sa lecture
    Then le son de <fichier> est audible
    And aucune image de la piste vidéo de <fichier> n’est affichée

    Examples:
      | fichier         |
      | Clip-MP4.mp4    |
      | Clip-Ogg.ogv    |

  Scenario: MUSIC-001-S05 Mettre en pause et reprendre un morceau
    Given un morceau local est en cours de lecture et n’est ni au début ni à la fin
    When l’auditeur met la lecture en pause
    Then le son du morceau s’arrête
    When l’auditeur reprend la lecture
    Then le même morceau continue au point de pause, sans repartir du début ni sauter la portion mise en pause
