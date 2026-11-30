# AUDIOBOOK-001 — Écouter et reprendre des livres audio locaux dans une application dédiée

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

## Question d'architecture

Quel mécanisme Android de lecture en arrière-plan et de contrôle système répondra aux comportements validés, avec les permissions et dépendances strictement nécessaires ? Ne pas choisir ici.

## Rôle suivant

Specifier : préciser le périmètre avec le propriétaire si nécessaire, rédiger les critères d'acceptation, scénarios Gherkin et procédure QA. Aucune architecture ni aucun critère d'acceptation définitif n'est établi ici.
