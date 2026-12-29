# QA Report — MUSIC-001-F05 / candidat après correctif du nom de fichier

## Status — FAIL

Le nom de fichier sans extension est désormais correct sur les quatre surfaces. En revanche, **S22 échoue dans le parcours public** : dans le même lecteur, une recherche sur la barre cesse de déplacer la lecture après le passage de la consultation à la lecture. Le verdict ne vaut pas feu vert pour la publication.

## QA scenarios

| ID | Scenario | Result | Evidence |
|---|---|---|---|
| S13 | Atlas et Solo seuls ; ordre, nom du chapitre et quatre surfaces | PASS | [Parcours](evidence/f05-011-filename-final/first.log), [notification Solo](evidence/f05-011-filename-final/s13-notification.png). |
| S14 | Neuf découvert au retour dans l’onglet ; nom affiché sans extension | PASS | [Parcours](evidence/f05-011-filename-final/first.log), [notification Neuf](evidence/f05-011-filename-final/s14-notification.png). |
| S15 | Ajout du Prologue en tête et reprise dans Traversée | PASS | [Rescan](evidence/f05-011-filename-final/library-final.log) : position globale augmentée de la durée du prologue, même chapitre et même position dans le fichier. |
| S16 | Filtres de statut | PASS | [Passage des trois livres témoins](evidence/f05-011-filename-final/library-final.log). |
| S17 | File et reprise conservées | PASS | [Relance publique](evidence/f05-011-filename-final/queue-retry.log) avec A et B présents avant le lancement de Flow ; B reste dans la file et le lecteur retrouve Traversée à 00:00:59. L’[essai initial](evidence/f05-011-filename-final/queue.log) n’avait pas trouvé A immédiatement après copie dans l’app déjà ouverte ; pas de verdict produit sur cet essai. |
| S18 | Ouverture en pause puis lecture explicite | PASS | [Parcours](evidence/f05-011-filename-final/part2.log). |
| S19 | Choix d’un chapitre en pause et en lecture | PASS | [Parcours](evidence/f05-011-filename-final/part2.log). |
| S20 | Précédent puis suivant en pause | PASS | [Parcours](evidence/f05-011-filename-final/part2.log) : 00:00:00, puis 00:00:40, toujours en pause. |
| S21 | Sept profils, accessibilité et utilisation du sélecteur | Vérification partielle | [Sept parcours de base](evidence/f05-011-filename-final/profiles-replay.log) réussis. En paysage, le balayage n’a pas ouvert Chapitres ; les boutons Cancel/Select ont été touchés et le dialogue s’est fermé sans basculer lecture/pause. [Vitesse](evidence/f05-011-filename-final/speed-replay.log) passe de 1× à 1,25× sans popup. Le script ne vérifie pas assez précisément le chapitre retenu après chaque Select dans les deux orientations ; pas de verdict global S21 sur la demande étendue. |
| S22 | Recherche et passages de chapitre à ±15 s | FAIL | [Reproduction contrôlée](evidence/f05-011-filename-final/boundary.log) et [premier essai/rejeu](evidence/f05-011-filename-final/s22-replay.log). |
| S23 | Huit vitesses, 60 secondes réelles, ±2 s | PASS | [Captures](evidence/f05-011-filename-final/elapsed.png) et [bornes monotones autour de 60 s](evidence/f05-011-filename-final/timing-final.log) : 15, 30, 45, 60, 75, 90, 105, 120 s affichées. |
| S24 | Reprise après vrai redémarrage | PASS | [Redémarrage et identifiant de démarrage différent](evidence/f05-011-filename-final/reboot-replay.log), Traversée, 00:00:59, 1,5×, lecture relancée. |
| S25 | Navigation Musique ↔ Livres | PASS | [Livres sélectionné](evidence/f05-011-filename-final/s25-books-visible.png) puis [Musique sélectionné](evidence/f05-011-filename-final/s25-music-returned.png). |

Audibilité et repères parlés dispensés : non vérifiés. Les autres verdicts n’impliquent pas une vérification audio physique.

## Failures

| ID | Expected | Observed | Classification | Reproduced |
|---|---|---|---|---|
| S22 | Un toucher sur la barre permet de déplacer la lecture sur la durée du livre pendant la lecture. | Atlas, 150 s : ouvert en pause puis toucher `(114,636)` → 00:00:35. Sans quitter le lecteur, démarrer et toucher `(237,636)` (vers 01:28 dans Traversée) → reste dans Départ à 00:00:36. En rouvrant le lecteur, le toucher vers 35 s fonctionne de nouveau. Les boutons ±15 s répondent, mais ne compensent pas le défaut de recherche directe. | Défaut produit via l’interface publique, lié à la transition de consultation à lecture dans le même écran ; cause interne non vérifiée. | Oui : premier parcours et reproduction indépendante avec contraste avant/après lecture. |

## Changes made

- Réutilisation de `public-view.mjs`, `f05-profiles.sh`, `f05-timing.sh` et des fixtures parlées de QA. Aucun fichier de production, test instrumenté, spécification ni configuration modifié. Les journaux, captures et le suivi ont été ajoutés.
- APK debug non instrumenté unique pour les parcours publics : `0ac926e3885f3664f29a75ff76f01dab9eff563eb813f4decdc44351f5f1504d`. Installation, fixtures et tests uniquement sur `monorepo-001-test` hors ligne, un AVD à la fois. Fixtures ajoutées retirées ; AVD de test arrêté. Aucune intervention sur les données du propriétaire.
- Contrôles distincts : `nix develop .#android --command ./gradlew --offline --max-workers=1 :music:testDebugUnitTest --rerun :music:lintDebug :music:assembleDebug` [réussi](evidence/f05-011-filename-final/build.log). `ANDROID_SERIAL=emulator-5562 ./gradlew --offline --max-workers=1 :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05` [29/29 en un passage](evidence/f05-011-filename-final/acceptance.xml). Gherkin parsé et rapport DRY enregistré ; CRAP/DRY source de Hardener non recalculés, aucun mutant exécuté.

## Remaining issues

Corriger la recherche directe pendant la lecture et rejouer le scénario S22 avec un passage pause → lecture sans quitter l’écran. Reprendre S21 avec assertion explicite du chapitre choisi après Select. Ne pas publier ce candidat.

## Human decisions required

Aucune décision produit : la recherche sur la durée totale pendant la lecture fait partie du comportement approuvé. Aucun commit, push ni publication.
