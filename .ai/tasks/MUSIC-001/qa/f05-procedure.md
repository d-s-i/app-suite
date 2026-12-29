# QA-MUSIC-001-F05 — Livres audio dans Flow

## Environnement et verdicts communs

Installer le build Flow candidat sur l’AVD AOSP dédié hors ligne `monorepo-001-test`, par l’interface de test publique existante. Ne pas utiliser l’émulateur ni le téléphone du propriétaire. La revue UX couvre la bibliothèque et le lecteur ; l’accueil Livres suit la présentation de Flow Musique et le lecteur le parcours d’Audiobooks. Les parcours portent les mêmes identifiants que le Gherkin F05.

Préparer les fichiers originaux de QA listés ci-dessous, sans DRM, avec une phrase distincte par fichier et des repères parlés croissants. Vérifier les durées, le décodage et les repères avec un lecteur public indépendant avant l’essai. Préparer l’arborescence par l’interface Android publique. Si une fixture ou une autorisation est indisponible, noter `ENVIRONMENT_ERROR`; une assertion produit contredite avec fixtures valides est `FAIL`; succès complet `PASS`; non tenté `NOT_RUN`.

| Chemin relatif | Durée indicative | Usage |
| --- | ---: | --- |
| `Audiobooks/Atlas/01 - Départ.mp3` | 40 s | Chapitre initial |
| `Audiobooks/Atlas/02 - Traversée.m4a` | 50 s | Chapitre de reprise |
| `Audiobooks/Atlas/03 - Arrivée.mp3` | 60 s | Dernier chapitre |
| `Audiobooks/Atlas/Annexes/99 - Bonus.mp3` | 20 s | Fichier imbriqué à ignorer |
| `Audiobooks/Racine.mp3` | 20 s | Fichier à la racine à ignorer |
| `Audiobooks/Solo/01 - Livre.mp3` | 20 s | Livre à un seul fichier |
| `Audiobooks/Neuf/01 - Première piste.mp3` | 20 s | Découverte d’un nouveau livre |
| `Audiobooks/Atlas/00 - Prologue.mp3` | 30 s | À ajouter après enregistrement de la reprise dans Traversée |
| `Audiobooks/Pas commencé/01 - Départ.mp3` | 5 s | Statut initial |
| `Audiobooks/En cours/01 - Départ.mp3` | 20 s | Statut partiel |
| `Audiobooks/Terminé/01 - Départ.mp3` | 5 s | Statut terminé après écoute de bout en bout |
| `Music/A - Morceau.mp3` | 90 s | Morceau en lecture avant changement |
| `Music/B - File.mp3` | 90 s | Morceau placé dans la file manuelle |

# QA-MUSIC-001-S13 — Grouper les fichiers directs par dossier-livre

## Purpose
Vérifier AC-MUSIC-13 et `MUSIC-001-S13` : chaque sous-dossier direct non vide forme un livre, avec uniquement ses pistes MP3/M4A directes.

## Preconditions
Environnement commun ; autorisation de lecture de `Audiobooks/` accordée dans le sélecteur Android.

## Initial state
La bibliothèque n’a pas encore scanné les fixtures Atlas et Solo. Les deux fichiers Atlas, le fichier Solo, Racine et Bonus sont présents aux chemins exacts du tableau.

## Actions
1. Ouvrir Livres audio dans Flow.
2. Ouvrir Atlas, relever les chapitres et leur ordre ; ouvrir Solo et relever ses chapitres.
3. Parcourir la bibliothèque jusqu’à la fin.

## Expected observations
- Atlas apparaît une seule fois avec Départ puis Traversée.
- Solo apparaît comme un livre avec Livre comme unique chapitre.
- Ni Racine ni Bonus n’apparaît comme livre ou chapitre.

## Failure conditions
Livre direct ou imbriqué proposé, piste directe ignorée, ordre non alphabétique, ou dossier affiché plusieurs fois : `FAIL`.

## Cleanup
Arrêter la lecture et retirer uniquement les fixtures de cet essai.

# QA-MUSIC-001-S14 — Découvrir un livre au prochain accès à l’onglet

## Purpose
Vérifier AC-MUSIC-14 et `MUSIC-001-S14` : l’ajout d’un dossier-livre est détecté sans import manuel.

## Preconditions
Environnement commun ; un scan initial de `Audiobooks/` a déjà eu lieu.

## Initial state
Neuf n’existe pas dans la bibliothèque. Son dossier et son unique fichier sont maintenant présents dans `Audiobooks/Neuf/`.

## Actions
1. Quitter puis rouvrir l’onglet Livres audio.
2. Parcourir la bibliothèque et ouvrir Neuf.

## Expected observations
Neuf apparaît une fois, sans action d’import livre par livre, et sa liste contient Première piste.

## Failure conditions
Neuf manque, apparaît plusieurs fois ou exige de sélectionner son sous-dossier manuellement : `FAIL`.

## Cleanup
Retirer uniquement la fixture Neuf et arrêter toute lecture.

# QA-MUSIC-001-S15 — Ajouter un chapitre en conservant la reprise

## Purpose
Vérifier AC-MUSIC-15 et `MUSIC-001-S15` : la découverte d’un chapitre ne perd pas la position déjà enregistrée dans un autre fichier du même livre.

## Preconditions
Environnement commun ; Atlas scanné.

## Initial state
Lancer Atlas et chercher jusqu’à un repère oral connu dans Traversée ; mettre en pause et noter le temps écoulé affiché. Ajouter ensuite `00 - Prologue.mp3` dans Atlas sans toucher aux autres fichiers.

## Actions
1. Revenir à la bibliothèque, fermer puis rouvrir Livres audio.
2. Ouvrir Atlas et consulter la liste des chapitres.
3. Reprendre Atlas et observer le fichier courant et la position.

## Expected observations
Atlas demeure un seul livre ; Prologue apparaît avant Départ puis Traversée et Arrivée. La reprise revient à Traversée et au même repère/temps noté avant le scan.

## Failure conditions
La piste existante disparaît, le livre est dupliqué, ou la reprise passe à un autre fichier/instant : `FAIL`.

## Cleanup
Arrêter la lecture et retirer uniquement les quatre pistes ajoutées à Atlas pour cet essai.

# QA-MUSIC-001-S16 — Filtrer les statuts de progression

## Purpose
Vérifier AC-MUSIC-16 et `MUSIC-001-S16` : les trois vues ne contiennent que les livres correspondant à leur statut automatique.

## Preconditions
Environnement commun ; les trois dossiers de statut du tableau sont autorisés et indexés.

## Initial state
Pas commencé n’a jamais été lu ; En cours a été lancé puis mis en pause avant sa fin ; Terminé a été lu jusqu’à la fin de son unique chapitre. Aucun autre livre de fixture ne partage ces noms.

## Actions
1. Ouvrir Pas commencés et parcourir les résultats.
2. Ouvrir En cours et parcourir les résultats.
3. Ouvrir Terminés et parcourir les résultats.

## Expected observations
- Pas commencés contient Pas commencé, mais ni En cours ni Terminé.
- En cours contient En cours, mais ni Pas commencé ni Terminé.
- Terminés contient Terminé, mais ni Pas commencé ni En cours.

## Failure conditions
Un statut doit être marqué manuellement, une transition de lecture ne met pas à jour la vue, ou un livre apparaît dans une vue incorrecte : `FAIL`.

## Cleanup
Arrêter la lecture et retirer uniquement les trois dossiers de statut de test.

# QA-MUSIC-001-S17 — Conserver la file musique et la progression livre

## Purpose
Vérifier AC-MUSIC-17 et `MUSIC-001-S17` : l’unique lecteur passe d’un contenu à l’autre sans lecture simultanée, sans effacer la file ni la reprise du livre.

## Preconditions
Environnement commun ; les bibliothèques Musique et Livres audio sont autorisées.

## Initial state
A est en lecture ; B a été ajouté explicitement à la file musicale. Atlas est dans Traversée à une position orale reconnaissable.

## Actions
1. Depuis Livres audio, lancer Atlas.
2. Revenir à Musique et ouvrir la file ; observer B.
3. Lancer A, puis relancer Atlas.

## Expected observations
Le livre interrompt la lecture musicale. B demeure dans la file. Aucune lecture des deux contenus ne se chevauche. Atlas revient à Traversée au repère noté.

## Failure conditions
La file est vidée, la position d’Atlas est perdue, ou les deux contenus jouent simultanément : `FAIL`.

## Cleanup
Arrêter le lecteur et retirer uniquement A et B de la file et des bibliothèques de test.

# QA-MUSIC-001-S18 — Ouvrir le lecteur directement sans démarrer le son

## Purpose
Vérifier AC-MUSIC-18 et `MUSIC-001-S18` : toucher un livre non commencé ouvre le lecteur en pause.

## Preconditions
Environnement commun ; Atlas a été scanné et dispose de durées lisibles.

## Initial state
Atlas est présent dans la bibliothèque et n’a jamais été lu.

## Actions
1. Toucher le titre Atlas (et non le bouton de lecture rapide).
2. Ouvrir Chapitres ; comparer l’ordre et les durées à la fixture.
3. Choisir Traversée, vérifier la pause, puis toucher Lecture.

## Expected observations
Le lecteur s’ouvre sur Départ sans lancer l’audio. La liste présente Départ, Traversée et Arrivée, avec leurs durées. La sélection positionne le lecteur sur Traversée, en pause ; seule la commande Lecture démarre Traversée.

## Failure conditions
Un écran intermédiaire apparaît, l’audio démarre avant la commande Lecture, un chapitre manque ou la lecture commence au mauvais chapitre : `FAIL`.

## Cleanup
Mettre en pause et retirer uniquement Atlas.

# QA-MUSIC-001-S19 — Choisir un chapitre depuis le lecteur

## Purpose
Vérifier AC-MUSIC-19 et `MUSIC-001-S19` en pause et en lecture.

## Preconditions
Environnement commun ; Atlas comprend au moins deux chapitres.

## Initial state
Exécuter séparément avec Atlas en pause puis avec Atlas en lecture dans Traversée.

## Actions
1. Ouvrir la liste des chapitres depuis le lecteur.
2. Toucher Départ.
3. Observer le chapitre, l’état de lecture et la fermeture de la liste.

## Expected observations
Départ est sélectionné ; la liste se ferme. Le lecteur reste en pause si le livre était en pause et continue la lecture s’il jouait déjà.

## Failure conditions
La sélection change l’état lecture/pause, ne change pas le chapitre ou laisse la liste ouverte : `FAIL`.

## Cleanup
Mettre en pause et remettre Atlas dans l’état initial si la suite de test continue.

# QA-MUSIC-001-S20 — Précédent puis suivant en pause

## Purpose
Vérifier AC-MUSIC-20 et `MUSIC-001-S20`.

## Preconditions
Environnement commun ; Atlas a trois chapitres dans l’ordre déclaré.

## Initial state
Atlas est en pause au milieu de Traversée.

## Actions
1. Toucher Chapitre précédent.
2. Observer le chapitre et la progression ; toucher Chapitre suivant.
3. Observer de nouveau le chapitre et l’état de lecture.

## Expected observations
Après Précédent, Départ est sélectionné à son début et la lecture reste en pause. Après Suivant, Traversée est sélectionné à son début et la lecture reste en pause.

## Failure conditions
Un autre chapitre est choisi, la position n’est pas au début du chapitre cible, ou la lecture démarre : `FAIL`.

## Cleanup
Arrêter la lecture et retirer uniquement Atlas.

# QA-MUSIC-001-S21 — Vérifier l’information et les surfaces du parcours livre

## Purpose
Vérifier AC-MUSIC-21 par la seule interface publique, sans exiger une copie visuelle de la marque Audible.

## Preconditions
AVD AOSP dédié ; Atlas avec titre, auteur, couverture disponible et assez de chapitres pour défiler. Exécuter séparément chacun des sept profils S21 : 320×640 dp portrait à 100 % et 150 % ; 360×800 portrait à 100 % ; 412×915 portrait à 130 % ; 480×960 portrait à 150 % ; 640×320 paysage à 100 % ; 800×360 paysage à 130 %. Relever les dimensions et l’échelle effectives avant chaque essai.

## Initial state
Atlas est présent dans la bibliothèque et n’est pas en lecture. Le profil de téléphone demandé est configuré dans l’AVD.

## Actions
1. Relever l’élément Atlas dans la bibliothèque et le statut affiché.
2. Toucher Atlas pour ouvrir le lecteur, ouvrir la liste, défiler jusqu’au dernier chapitre, puis fermer la liste.
3. Lancer le livre et relever les informations du lecteur.
4. Répéter à partir d’un état propre pour chaque profil du tableau.

## Expected observations
Sur chacun des sept profils, la bibliothèque présente couverture, titre, auteur et statut ; le lecteur présente couverture, titre, auteur, chapitre courant, progression globale et commandes de lecture. Ces éléments restent accessibles sans chevauchement ni découpe ; le dernier chapitre est atteignable par défilement. Les éléments correspondent au même livre.

## Failure conditions
Une information obligatoire manque, le contexte du livre change sans action de l’auditeur, ou une commande requise est masquée/inaccessible : `FAIL`.

## Cleanup
Arrêter le lecteur, retirer uniquement Atlas et ses fixtures, puis restaurer les dimensions, l’orientation et l’échelle de texte initiales de l’AVD. Ne pas modifier le téléphone de l’utilisateur.

# QA-MUSIC-001-S22 — Sauts ±15 s et timeline à travers les chapitres

## Purpose
Vérifier AC-MUSIC-22 et `MUSIC-001-S22`.

## Preconditions
Environnement commun ; Atlas/ Départ dure 40 secondes, Traversée dure 50 secondes, fichiers lisibles.

## Initial state
Atlas est en lecture à 35 secondes dans Départ ; le lecteur affiche la progression du livre.

## Actions
1. Toucher Avance de 15 secondes.
2. Relever le chapitre courant et le temps écoulé.
3. Toucher Retour de 15 secondes.
4. Relever le chapitre courant et le temps écoulé.

## Expected observations
Après l’avance, le lecteur est dans Traversée à 10 secondes. Après le retour, il est dans Départ à 35 secondes. La progression représente le livre complet, pas seulement la piste courante.

## Failure conditions
Le saut s’arrête à la frontière sans poursuivre, le temps cible est incorrect, ou la timeline ne progresse pas sur le livre entier : `FAIL`.

## Cleanup
Mettre en pause et retirer uniquement Atlas.

# QA-MUSIC-001-S23 — Huit vitesses de narration

## Purpose
Vérifier AC-MUSIC-23 et `MUSIC-001-S23` pour chaque ligne de vitesse.

## Preconditions
Environnement commun ; horloge de test observable ; audio Atlas continue pendant 60 secondes réelles par vitesse.

## Initial state
Atlas joue un segment identifiable avec assez de durée restante. Relever la position exacte avant l’essai.

## Actions
1. Sélectionner l’une des vitesses 0,25×, 0,5×, 0,75×, 1×, 1,25×, 1,5×, 1,75× ou 2×.
2. Vérifier la vitesse affichée, attendre 60 secondes réelles avec l’application en lecture, puis relever la position.
3. Repartir d’un segment propre et recommencer pour chacune des huit vitesses.

## Expected observations
La vitesse affichée correspond à la sélection. Après 60 secondes réelles, la progression augmente de 15, 30, 45, 60, 75, 90, 105 ou 120 secondes selon le choix, avec une tolérance de ±2 secondes.

## Failure conditions
Une vitesse manque, la valeur affichée diffère de la sélection ou la progression sort de la tolérance : `FAIL`.

## Cleanup
Mettre en pause, rétablir 1× et retirer uniquement Atlas.

# QA-MUSIC-001-S24 — Reprise après redémarrage du téléphone

## Purpose
Vérifier AC-MUSIC-24 et `MUSIC-001-S24` par les interfaces publiques Android.

## Preconditions
AVD AOSP dédié avec fixtures Atlas ; ne pas utiliser l’appareil du propriétaire.

## Initial state
Atlas joue Traversée à un repère oral connu ; la vitesse active est 1,5×.

## Actions
1. Quitter Flow, redémarrer l’AVD depuis l’interface Android, puis rouvrir Flow.
2. Lancer Reprendre pour Atlas.
3. Relever le fichier/chapitre, le repère ou temps de lecture et la vitesse affichée.

## Expected observations
Flow reprend Traversée au même repère enregistré et la vitesse active est 1,5×.

## Failure conditions
Flow repart d’un autre chapitre/instant, perd le statut ou la vitesse, ou nécessite une nouvelle importation : `FAIL`.

## Cleanup
Arrêter la lecture, remettre la vitesse à 1× et retirer uniquement Atlas et ses fixtures.

# QA-MUSIC-001-S25 — Naviguer entre les deux bibliothèques

## Purpose
Vérifier AC-MUSIC-25 et `MUSIC-001-S25` : Musique et Livres audio sont des destinations explicites de la navigation inférieure.

## Preconditions
Environnement commun ; Musique contient A ; `Audiobooks/Atlas/` a été scanné et apparaît dans Livres audio.

## Initial state
Flow affiche la bibliothèque Musique ; aucune action de lecture n’est requise.

## Actions
1. Vérifier la note de musique et le livre ouvert, avec les libellés Musique et Livres placés sous leurs icônes.
2. Toucher Livres, relever l’écran et l’état sélectionné de la navigation.
3. Toucher Musique, relever de nouveau l’écran et l’état sélectionné.

## Expected observations
Les deux onglets affichent leur icône au-dessus du libellé. Chaque toucher affiche la bibliothèque correspondante et marque la destination active dans la navigation.

## Failure conditions
Une destination n’a qu’une icône sans libellé, ne répond pas, affiche la mauvaise bibliothèque ou n’indique pas la section sélectionnée : `FAIL`.

## Cleanup
Laisser Flow sur Musique et retirer uniquement les fixtures de cet essai.
