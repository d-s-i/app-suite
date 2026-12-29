# AUDIOBOOK-001 — Écouter et reprendre des livres audio locaux dans une application dédiée

L’intégration des livres audio dans Flow est suivie dans [MUSIC-001 — F05](../MUSIC-001/task.md), sans migration des données. Cette tâche conserve le suivi de l’application indépendante.

## Demande initiale

« créer la tache de ce projet de lecteur audio book avec ces features » — renvoie à la liste de fonctionnalités de base discutée juste avant cette demande.

## Objectif et utilisateur concerné

Permettre à une personne d'écouter ses livres audio dans une nouvelle application Android indépendante du Calendrier et de reprendre chaque livre là où elle l'avait laissé.

## Contexte vérifié et contraintes confirmées par le dépôt

- Le dépôt ne contient actuellement que l'application Calendar et le module partagé de présentation ; aucune application de livres audio ni tâche équivalente n'a été trouvée.
- Une nouvelle application doit conserver sa propre identité Android, ses données privées, ses permissions, sa version et ses éventuels identifiants de signature externes ; ne pas modifier l'identité ni les données de Calendar.
- Le module `:design` ne partage que de la présentation, pas de comportement métier. Aucune dépendance externe ni comportement hors périmètre ne doit être introduit sans accord préalable.
- Ne pas implémenter de code de production dans cette initialisation ; le propriétaire gère les commits, pushes et publications.

## Périmètre proposé pour la première version

- Accéder à des livres audio locaux dans une bibliothèque affichant, lorsque disponibles, titre, auteur, couverture et durée.
- Lecture et pause, saut de 15 secondes en avant/arrière (confirmé), navigation entre chapitres, consultation de leur liste et accès direct à un chapitre lorsqu'ils existent.
- Afficher le temps écoulé et restant ; mémoriser et reprendre la progression séparément pour chaque livre.
- Régler la vitesse de lecture : 0,25×, 0,5×, 0,75×, 1×, 1,25×, 1,5×, 1,75× et 2× (confirmé par le propriétaire).
- Continuer la lecture écran éteint ou application en arrière-plan, avec commandes dans la notification et sur l'écran verrouillé.
- La spécification devra traiter les cas sans chapitres, sans métadonnées et de fichiers devenus indisponibles, sans présumer ici de leur comportement exact.

## Disposition du lecteur confirmée ultérieurement

À partir de la capture Audible fournie par le propriétaire (`~/Images/Screenshots/screenshot-2026-11-28_04-06-22-39bfb62d.png`), reprendre l'organisation spatiale, pas les visuels ni les ressources Audible : grande couverture centrée, accès aux chapitres sous la couverture, progression et temps, commande Lecture/Pause centrale, sauts ±15 secondes de part et d'autre, précédent/suivant chapitre aux extrémités si disponibles, vitesse en bas à gauche. Ne pas reprendre les options Clips, voiture ou minuterie. « Stop » signifie pause conservant la position. Cette demande concerne l'UI du lecteur ; elle ne valide pas les autres scénarios de l'application encore incomplets.

## Raffinement visuel validé ultérieurement

Le propriétaire a demandé une interface plus soignée pour **la bibliothèque et le lecteur**, sans nouvelle fonctionnalité. Utiliser le thème, la palette, la typographie, les icônes et les commandes partagés via `:design`, tout en gardant les surfaces de livre/progression spécifiques à Audiobook. Préserver les actions, tags de test, durées et positions validés. La capture Audible reste une référence d'organisation spatiale uniquement : aucune couverture, ressource ou composant Audible n'est copié. Ce raffinement ne dispense pas de QA externe et ne change pas les scénarios Gherkin approuvés.

## Nouvelle demande : déplacement sur la ligne de temps

Le propriétaire a précisé qu'il veut « revenir en arrière dans la lecture de l'audio » **sur la ligne de temps** : permettre de toucher ou faire glisser la barre pour choisir un instant, au lieu de se limiter aux sauts de 15 secondes. Le lecteur doit pouvoir chercher dans le livre entier, notamment à travers les pistes d'un dossier, sans perdre l'état de lecture/pause, et garder la nouvelle position comme les autres progressions locales. Les fichiers indisponibles ne doivent pas être lus/cherchés. Cette extension explicite est implémentée comme suivi d'AUDIOBOOK-001-F02 ; les Gherkin et la procédure QA d'origine ne couvrent pas encore cette interaction. Le Specifier devra créer un contrat d'acceptation/QA traçable avant de déclarer cette extension acceptée. Ne pas modifier silencieusement les scénarios existants.

## Correction d'affichage et de saut demandée ensuite

Le propriétaire veut que le temps affiché **à droite** de la ligne de temps soit la durée totale du livre, et non le temps restant. Il signale aussi que les commandes ±15 secondes n'actualisent pas le temps. L'interface doit permettre le saut avant la première lecture et rendre le chiffre « 15 » tactile avec son icône ; pendant la lecture ou la pause, les sauts existants doivent continuer de modifier la position conservée. Ce choix **remplace** l'ancien contrat de temps restant de F02-S05/S06 et de la procédure QA associée ; ces sources doivent être révisées par le Specifier, sans adapter silencieusement les assertions côté Coder. La spécification du déplacement direct sur la ligne de temps reste aussi en attente.

## Simplification du contrôle de vitesse demandée ensuite

Le propriétaire précise que l'intitulé « Vitesse » est trop envahissant : **conserver le choix des huit vitesses**, mais afficher uniquement le multiplicateur courant (« 1× », « 1,5× »…). Présenter ce choix comme un petit bouton sobre utilisant la commande Proton partagée. Le propriétaire a ensuite demandé de le placer **à côté de l'avance de 15 secondes** dans la rangée de transport, plutôt qu'à côté de Chapitres ou sur une ligne entière. Sur son `android-dev` (320dp de largeur), la première disposition adaptative l'a pourtant placé dessous : il a confirmé vouloir le voir **sur la même rangée**, sans bordure. Les commandes Chapitre précédent/suivant peuvent être regroupées autour du titre de chapitre pour libérer la rangée de transport ; le multiplicateur reste un petit contrôle textuel utilisant la typographie et les couleurs Proton partagées, avec une cible tactile d'au moins 48dp. Ce déplacement n'autorise aucun changement des huit vitesses ni des autres comportements. Les livres sans chapitres conservent l'accès à la vitesse. Aucun changement de vitesse par défaut, de liste de choix ni de logique de lecture n'est demandé ; les Gherkin F03 décrivent toujours la valeur affichée, pas le mot « Vitesse ».

## Hors périmètre proposé

- Marque-pages, minuterie de sommeil, téléchargement, catalogue distant, streaming et synchronisation entre appareils (présentés comme évolutions ultérieures dans la discussion).
- Toute intégration fonctionnelle ou partage de données avec Calendar, refonte visuelle de Calendar, publication ou configuration de signature de release pendant cette initialisation.

## Hypothèses explicites à confirmer pendant la spécification

- Les livres proviennent de fichiers locaux MP3 et M4A (confirmé par le propriétaire). Un fichier isolé forme un livre ; un dossier forme un livre avec uniquement ses pistes MP3/M4A directes, dans l'ordre des noms de fichiers et accessibles comme chapitres. Autres fichiers et sous-dossiers ignorés (confirmé).
- Une seule tâche couvre la capacité initiale ; le specifier pourra découper les fonctionnalités en unités séquentielles dans ce même répertoire.
- Cas incomplets confirmés par le propriétaire : sans métadonnées, afficher le nom du fichier (ou du dossier) comme titre, « Auteur inconnu » et une couverture générique ; sans chapitres, lecture continue et liste/commandes de chapitres masquées ; fichier devenu indisponible, conserver le livre avec « Fichier introuvable », bloquer sa lecture et préserver sa progression.
- La progression de chaque livre et la vitesse choisie doivent être conservées après fermeture de l'application et redémarrage du téléphone (confirmé par le propriétaire).

## Questions ouvertes pour la spécification

- La vitesse réelle est vérifiée en QA externe sur 60 secondes réelles, avec une tolérance de ±2 secondes sur la progression attendue (règle proposée puis confirmée par le propriétaire).
- Si une piste d'un dossier devient introuvable, faut-il bloquer tout le livre ou seulement cette piste ? Un dossier sans piste compatible peut-il être ajouté ? Hors scénarios actuels jusqu'à décision.
- Import/export des progressions et sauvegarde hors du téléphone : non demandés ; hors périmètre provisoire, indépendamment de la conservation locale après redémarrage.

Ces décisions précisent les cas d'usage et doivent être arbitrées avant de figer les scénarios correspondants ; elles ne bloquent pas le début du travail du specifier.

## Décision de dépendance postérieure à la spécification

Le propriétaire a explicitement autorisé l'ajout d'AndroidX Media3 (« Ok go je valide ») pour poursuivre le lecteur et la prise en charge des chapitres MP3/M4A. Il a ensuite confirmé que l'outillage Android partagé devait être déclaré dans le monorepo plutôt que dans sa configuration personnelle lorsqu'il peut y rester. Le devshell versionné à la racine fournit les plateformes 35 et 36 ; Audiobook utilise `compileSdk 36` avec `targetSdk 35` inchangé. Le helper `android start` reste dans la configuration personnelle car il pilote l'émulateur persistant de l'utilisateur. Cette autorisation n'est ni une validation des comportements non testés ni une permission de publier ou de modifier Calendar.

## Question d'architecture historique

Quel mécanisme Android de lecture en arrière-plan et de contrôle système répondra aux comportements validés, avec les permissions et dépendances strictement nécessaires ? Ne pas choisir ici à l'initialisation.

## Rôle suivant

Specifier : préciser le périmètre avec le propriétaire si nécessaire, rédiger les critères d'acceptation, scénarios Gherkin et procédure QA. Aucune architecture ni aucun critère d'acceptation définitif n'est établi ici.
