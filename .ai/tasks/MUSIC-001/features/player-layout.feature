Feature: MUSIC-001-F04 Présenter le lecteur et la file selon la disposition de référence

  Scenario: MUSIC-001-S11 Afficher les fonctions demandées dans le lecteur et la file
    Given A est en cours de lecture et la file manuelle contient B puis C
    When l’auditeur ouvre En cours de lecture
    Then un visuel carré domine la partie haute, au-dessus du titre et de la progression
    And Lecture ou Pause est au centre des commandes et l’accès à la file est en bas à droite
    When l’auditeur ouvre la file depuis cet accès
    Then A figure au-dessus des titres à venir et B puis C ont chacun une poignée de déplacement à droite
    And la file ne propose pas les commandes Aléatoire et Répéter
    And ni le lecteur ni la file ne proposent minuteur, paroles, recommandations, partage, diffusion ou enregistrement de playlist
