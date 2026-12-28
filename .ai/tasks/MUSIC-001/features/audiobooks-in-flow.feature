Feature: MUSIC-001-F05 Intégrer les livres audio locaux dans Flow

  Scenario: MUSIC-001-S13 Regrouper les fichiers directs par dossier-livre
    Given Audiobooks/Atlas/01 - Départ.mp3 et Audiobooks/Atlas/02 - Traversée.m4a sont présents
    And Audiobooks/Solo/01 - Livre.mp3, Audiobooks/Racine.mp3 et Audiobooks/Atlas/Annexes/99 - Bonus.mp3 sont présents
    When l’auditeur ouvre Livres audio dans Flow
    Then la bibliothèque affiche Atlas avec les chapitres 01 - Départ puis 02 - Traversée
    And la bibliothèque affiche Solo avec un seul chapitre
    And la bibliothèque n’affiche ni Racine ni Bonus

  Scenario: MUSIC-001-S14 Découvrir automatiquement un livre ajouté après le premier scan
    Given Flow a déjà affiché les livres du dossier Audiobooks/
    And Audiobooks/Nouveau/01 - Première piste.mp3 vient d’être ajouté
    When l’auditeur ouvre Livres audio dans Flow
    Then la bibliothèque affiche Nouveau sans ajout manuel du livre
    And la bibliothèque affiche Première piste comme son unique chapitre

  Scenario: MUSIC-001-S15 Ajouter un chapitre sans perdre la reprise du chapitre existant
    Given le livre Atlas est en pause dans Traversée à une position connue
    And Audiobooks/Atlas/00 - Prologue.mp3 vient d’être ajouté
    When l’auditeur ouvre Livres audio dans Flow
    Then Atlas reste un seul livre et ses chapitres apparaissent dans l’ordre alphabétique des fichiers
    And la reprise d’Atlas reste dans Traversée à la même position

  Scenario Outline: MUSIC-001-S16 Filtrer les livres selon leur progression automatique
    Given Départ n’a jamais été lu
    And Traversée a été commencé mais n’a pas atteint la fin du livre
    And Arrivée a atteint la fin du dernier chapitre
    When l’auditeur affiche <statut>
    Then la bibliothèque affiche uniquement <livre_visible>

    Examples:
      | statut        | livre_visible |
      | Pas commencés | Départ        |
      | En cours      | Traversée     |
      | Terminés      | Arrivée       |

  Scenario: MUSIC-001-S17 Conserver les états musique et livre lors du changement de contenu
    Given A est en lecture dans Musique et B est le prochain morceau de la file manuelle
    And Atlas a une progression enregistrée dans Traversée
    When l’auditeur lance Atlas depuis Livres audio
    Then la lecture de A s’arrête et B reste dans la file manuelle
    When l’auditeur revient à Musique puis relance Atlas
    Then la file manuelle contient toujours B
    And Atlas reprend Traversée à sa position enregistrée
    And Musique et Atlas ne sont jamais audibles simultanément

  Scenario: MUSIC-001-S18 Ouvrir le lecteur depuis un livre non commencé
    Given Atlas contient Départ, Traversée et Arrivée dans cet ordre
    When l’auditeur touche Atlas dans la bibliothèque
    Then Flow ouvre le lecteur sur Départ sans lancer la lecture
    When l’auditeur ouvre la liste des chapitres
    Then les trois chapitres d’Atlas sont affichés dans l’ordre avec leur durée
    When l’auditeur sélectionne Traversée sans démarrer la lecture
    Then Flow affiche Traversée en pause
    When l’auditeur lance Atlas
    Then la lecture commence dans Traversée

  Scenario Outline: MUSIC-001-S19 Choisir un chapitre depuis le lecteur
    Given Atlas est en <etat> dans Traversée
    When l’auditeur ouvre la liste des chapitres et choisit Départ
    Then Flow sélectionne Départ et reste en <etat>
    And la liste des chapitres se ferme

    Examples:
      | etat    |
      | pause   |
      | lecture |

  Scenario: MUSIC-001-S20 Naviguer entre chapitres sans quitter la pause
    Given Atlas est en pause au milieu de Traversée
    When l’auditeur choisit Chapitre précédent
    Then Flow place la lecture au début de Départ et reste en pause
    When l’auditeur choisit Chapitre suivant
    Then Flow place la lecture au début de Traversée et reste en pause

  Scenario Outline: MUSIC-001-S21 Afficher les informations et commandes sur chaque profil téléphone
    Given Atlas a un titre, un auteur, une couverture et assez de chapitres pour défiler
    And le téléphone affiche <largeur> par <hauteur> dp en <orientation> avec un texte à <taille_texte>
    When l’auditeur consulte Atlas dans la bibliothèque puis ouvre son lecteur
    Then couverture, titre, auteur, statut et liste de chapitres restent accessibles par défilement
    When l’auditeur lance Atlas
    Then le lecteur présente la couverture, le chapitre courant, la progression du livre et ses commandes sans chevauchement ni découpe

    Examples:
      | largeur | hauteur | orientation | taille_texte |
      | 320     | 640     | portrait     | 100 %        |
      | 320     | 640     | portrait     | 150 %        |
      | 360     | 800     | portrait     | 100 %        |
      | 412     | 915     | portrait     | 130 %        |
      | 480     | 960     | portrait     | 150 %        |
      | 640     | 320     | paysage      | 100 %        |
      | 800     | 360     | paysage      | 130 %        |

  Scenario: MUSIC-001-S22 Sauter de quinze secondes à travers une frontière de chapitre
    Given Atlas joue à 35 secondes de Départ, dont la durée est de 40 secondes
    When l’auditeur avance de quinze secondes
    Then Flow place la lecture dans Traversée à 10 secondes
    When l’auditeur recule de quinze secondes
    Then Flow replace la lecture dans Départ à 35 secondes

  Scenario Outline: MUSIC-001-S23 Choisir et appliquer chaque vitesse de narration
    Given Atlas est en lecture
    When l’auditeur choisit la vitesse <vitesse>
    Then le lecteur affiche <vitesse> comme vitesse active
    And après 60 secondes réelles, la progression avance de <progression> à une tolérance de 2 secondes

    Examples:
      | vitesse | progression |
      | 0,25×   | 15 secondes |
      | 0,5×    | 30 secondes |
      | 0,75×   | 45 secondes |
      | 1×      | 60 secondes |
      | 1,25×   | 75 secondes |
      | 1,5×    | 90 secondes |
      | 1,75×   | 105 secondes |
      | 2×      | 120 secondes |

  Scenario: MUSIC-001-S24 Conserver la progression et la vitesse après redémarrage
    Given Atlas est à une position connue dans Traversée avec la vitesse 1,5×
    When l’auditeur ferme Flow et redémarre le téléphone
    And l’auditeur rouvre Flow et reprend Atlas
    Then Flow reprend Traversée à la position enregistrée
    And le lecteur affiche et applique toujours la vitesse 1,5×

  Scenario: MUSIC-001-S25 Passer de Musique à Livres audio par la navigation inférieure
    Given Flow affiche la bibliothèque Musique
    And la navigation inférieure affiche les libellés Musique et Livres sous leurs icônes
    When l’auditeur touche Livres dans la navigation inférieure
    Then Flow affiche la bibliothèque de livres audio
    And la navigation inférieure indique Livres comme section sélectionnée
    When l’auditeur touche Musique dans la navigation inférieure
    Then Flow affiche la bibliothèque Musique
    And la navigation inférieure indique Musique comme section sélectionnée
