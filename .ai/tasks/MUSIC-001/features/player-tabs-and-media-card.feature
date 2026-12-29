Feature: MUSIC-001-F06 Onglets des lecteurs et carte média du volet Android

  Scenario Outline: MUSIC-001-S26 Changer de bibliothèque depuis un lecteur sans modifier le transport
    Given le lecteur <lecteur> est ouvert et son contenu est <etat>
    And les onglets Musique et Livres sont visibles sous le lecteur
    When l’auditeur touche l’onglet <destination>
    Then le lecteur se ferme et la bibliothèque <destination> s’affiche avec cet onglet sélectionné
    And le contenu conserve son état de lecture et la file musicale reste inchangée

    Examples:
      | lecteur | etat       | destination |
      | Musique | en lecture | Livres      |
      | Musique | en pause   | Livres      |
      | Livres  | en lecture | Musique     |
      | Livres  | en pause   | Musique     |

  Scenario: MUSIC-001-S27 Aligner Lecture/Pause tout en gardant Chapitres accessible sur écran court
    Given les deux lecteurs sont comparés sur un même profil d’écran haut
    Then Lecture/Pause est centré et à la même hauteur dans les deux lecteurs
    When le lecteur de livres est ouvert sur chacun des deux profils paysage F05
    Then Lecture/Pause, Chapitres et les deux onglets restent accessibles sans défiler et sans chevauchement
    And Chapitres reste à gauche de Lecture/Pause

  Scenario Outline: MUSIC-001-S28 Afficher les commandes du livre actif dans le volet Android
    Given un livre est actif et <etat>
    When l’auditeur affiche la carte média du volet Android avec Flow à l’arrière-plan
    Then la carte propose Reculer de 15 secondes, Lecture/Pause, Avancer de 15 secondes et Vitesse
    And ces commandes sont utilisables sans rouvrir Flow

    Examples:
      | etat       |
      | en lecture |
      | en pause   |

  Scenario: MUSIC-001-S29 Franchir une frontière de chapitre avec les sauts du volet
    Given un livre actif est en pause à 00:35 et son premier chapitre dure 40 secondes
    When l’auditeur touche Avancer de 15 secondes dans la carte média
    Then le livre reste en pause à 00:50 dans le deuxième chapitre
    When l’auditeur touche Reculer de 15 secondes dans la carte média
    Then le livre reste en pause à 00:35 dans le premier chapitre
    When l’auditeur rejoue ces deux sauts en lecture à proximité de la même frontière
    Then les deux sauts franchissent la frontière dans leur sens respectif sans mettre la lecture en pause

  Scenario: MUSIC-001-S30 Borner les sauts au début et à la fin du livre
    Given un livre actif est à moins de 15 secondes de son début
    When l’auditeur recule depuis la carte média
    Then la position se cale au début du livre
    When l’auditeur avance depuis la carte média à moins de 15 secondes de la fin du livre
    Then la position ne dépasse pas la fin et aucun autre livre ne démarre

  Scenario Outline: MUSIC-001-S31 Passer au palier de vitesse suivant depuis le volet
    Given un livre est en lecture à <vitesse> et Flow est à l’arrière-plan
    When l’auditeur touche Vitesse une fois dans la carte média
    Then la vitesse <suivante> est appliquée et identifiable dans la carte sans rouvrir Flow

    Examples:
      | vitesse | suivante |
      | 0,25×   | 0,5×     |
      | 0,5×    | 0,75×    |
      | 0,75×   | 1×       |
      | 1×      | 1,25×    |
      | 1,25×   | 1,5×     |
      | 1,5×    | 1,75×    |
      | 1,75×   | 2×       |
      | 2×      | 0,25×    |

  Scenario: MUSIC-001-S32 Conserver la vitesse et la reprise après un changement en pause
    Given un livre actif est en pause à une position non nulle
    When l’auditeur change la vitesse depuis la carte média
    Then le livre reste en pause à la même position
    When l’auditeur rouvre Flow puis redémarre le téléphone
    Then la position et la vitesse choisie sont restaurées

  Scenario: MUSIC-001-S33 Adapter les commandes Android à la source active
    Given un livre a une position de reprise et une file musicale est préparée
    When l’auditeur passe du livre à la musique
    Then la carte affiche Précédent, Lecture/Pause et Suivant sans commandes de livre
    And une commande de livre périmée ne modifie pas la lecture musicale
    When l’auditeur ouvre le lecteur de livres sans lancer la lecture
    Then la carte continue de contrôler la musique
    When l’auditeur reprend le livre
    Then la carte retrouve les commandes de livre et Flow conserve la reprise du livre et la file musicale

  Scenario: MUSIC-001-S34 Préserver l’arrêt en fin de morceau dans Musique
    Given un morceau joue et la file musicale contient un titre à venir
    When l’auditeur active Arrêter après ce morceau dans le lecteur Musique
    Then le morceau finit sans répétition ni enchaînement et la file reste inchangée
    And Arrêter après ce morceau n’est pas proposé dans le lecteur de livres
