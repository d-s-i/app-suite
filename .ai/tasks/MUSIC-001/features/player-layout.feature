Feature: MUSIC-001-F04 Présenter le lecteur et la file selon la disposition de référence

  Scenario: MUSIC-001-S11 Afficher les fonctions demandées dans le lecteur et la file
    Given A est en cours de lecture et la file manuelle contient B puis C
    When l’auditeur ouvre En cours de lecture
    Then un visuel carré domine la partie haute, au-dessus du titre et de la progression
    And le lecteur affiche Liste de lecture en haut, le titre centré et cinq commandes alignées avec la file en dessous
    When l’auditeur ouvre la file depuis cet accès
    Then A figure au-dessus des titres à venir et B puis C ont chacun une poignée de déplacement à droite
    And la file ne propose pas les commandes Aléatoire et Répéter
    And ni le lecteur ni la file ne proposent minuteur, paroles, recommandations, partage, diffusion ou enregistrement de playlist

  Scenario Outline: MUSIC-001-S12 Garder les écrans Music utilisables sur chaque profil téléphone
    Given A est en cours de lecture et la file manuelle contient B puis C
    And la bibliothèque contient assez de morceaux pour défiler jusqu’à une dernière piste identifiable et D porte un nom long
    And le téléphone affiche <largeur> par <hauteur> dp en <orientation> avec un texte à <taille_texte>
    When l’auditeur consulte la bibliothèque
    Then les commandes de bibliothèque et le mini-lecteur restent accessibles sans chevauchement ni découpe
    And les commandes de bibliothèque restent près du titre et la pochette, le titre et Lecture/Pause sont regroupés dans le mini-lecteur
    And la progression apparaît juste sous la rangée du mini-lecteur
    And la dernière piste est atteignable par défilement, même si les noms longs sont ellipsés
    When l’auditeur ouvre les options de D dans la bibliothèque
    Then les actions du panneau restent accessibles sans chevauchement ni découpe
    When l’auditeur ajoute ce morceau à la file d’attente
    Then la confirmation d’ajout et son accès à la file restent visibles au-dessus du mini-lecteur
    When l’auditeur ouvre En cours de lecture
    Then le visuel, le titre, la progression, les commandes et l’accès à la file restent accessibles sans chevauchement ni découpe
    And le titre suit le visuel avant la progression et les commandes, sans autre contrôle intercalé
    When l’auditeur ouvre la file depuis cet accès
    Then A figure comme morceau en cours et B, C puis D restent atteignables avec leurs poignées de déplacement, sans chevauchement ni découpe
    And le morceau en cours reste visuellement distinct des titres à venir

    Examples:
      | largeur | hauteur | orientation | taille_texte |
      | 320     | 640     | portrait     | 100 %        |
      | 320     | 640     | portrait     | 150 %        |
      | 360     | 800     | portrait     | 100 %        |
      | 412     | 915     | portrait     | 130 %        |
      | 480     | 960     | portrait     | 150 %        |
      | 640     | 320     | paysage      | 100 %        |
      | 800     | 360     | paysage      | 150 %        |
