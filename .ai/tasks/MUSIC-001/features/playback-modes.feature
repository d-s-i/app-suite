Feature: MUSIC-001-F03 Enchaîner les morceaux et choisir le mode de répétition

  Scenario: MUSIC-001-S07 Jouer la file puis reprendre l’ordre de la bibliothèque
    Given la bibliothèque affiche A puis B puis C puis D
    And A vient d’être lancé depuis la bibliothèque en mode Jouer le titre suivant, sans aléatoire
    And la file manuelle contient D puis C
    When les morceaux arrivent successivement à leur fin
    Then D puis C sont joués avant B
    And la file manuelle est vide lorsque B commence

  Scenario: MUSIC-001-S08 Donner la priorité à la file même en aléatoire
    Given A est le dernier titre affiché dans la bibliothèque et est en cours de lecture en mode Jouer le titre suivant, avec l’aléatoire activé
    And la file manuelle contient D puis C
    When les morceaux arrivent successivement à leur fin
    Then D puis C sont joués dans cet ordre
    And le titre suivant est choisi dans la bibliothèque en mode aléatoire
    And la file manuelle reste vide pendant ce titre

  Scenario: MUSIC-001-S09 Désactiver la répétition du morceau et jouer la file une seule fois
    Given A est en cours de lecture avec une file manuelle contenant B puis C
    When l’auditeur active puis désactive la répétition du morceau
    And les morceaux arrivent successivement à leur fin
    Then les deux morceaux suivants sont B puis C et la file manuelle est vide

  Scenario: MUSIC-001-S10 Répéter la chanson en cours sans consommer la file
    Given A est en cours de lecture en mode Répéter la même chanson et la file manuelle est vide
    When l’auditeur utilise « Ajouter à la file d’attente » dans le menu … de B
    And A atteint sa fin
    Then A redémarre depuis le début et B reste dans la file manuelle
    When l’auditeur sélectionne Jouer le titre suivant et A atteint sa fin
    Then B commence et n’est plus dans la file manuelle
