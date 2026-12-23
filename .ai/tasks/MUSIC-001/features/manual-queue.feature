Feature: MUSIC-001-F02 Ajouter et réorganiser les titres de la file manuelle

  Scenario: MUSIC-001-S06 Modifier la file sans interrompre le morceau en cours
    Given A est en cours de lecture et la file manuelle est vide
    And B, C et D sont disponibles dans la bibliothèque
    When l’auditeur utilise « Ajouter à la file d’attente » dans le menu … de B puis de C
    Then la file affiche seulement B puis C à venir et A reste en cours
    When l’auditeur fait glisser C devant B
    Then la file affiche seulement C puis B à venir et A reste en cours
