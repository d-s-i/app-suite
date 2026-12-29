# QA Report — MUSIC-001-F05 / candidat Flow 0.1.11 corrigé

## Status — FAIL

S13 et S14 : Flow affiche le titre intégré au fichier lorsqu’il diffère du nom de fichier, contrairement à la convention F05 approuvée. Le défaut du dialogue en paysage n’a pas été reproduit. La campagne publique est partielle ; ne pas publier ce candidat.

## QA scenarios

| ID | Scenario | Result | Evidence |
|---|---|---|---|
| S13 | Regroupement et chapitre unique de Solo | FAIL | [Premier parcours](evidence/f05-011-final/library-first.log), [dialogue rouvert](evidence/f05-011-final/solo-reproduced.png). Atlas et Solo seuls ; ordre Atlas correct. |
| S14 | Détection d’un nouveau livre et affichage de son chapitre | FAIL | [Neuf découvert sans réimport](evidence/f05-011-final/library-repro.log), [dialogue](evidence/f05-011-final/s14-reproduced.png). Libellé de chapitre non conforme. |
| S21 | Dialogue sur sept profils et actions en paysage | PASS | [Sept parcours](evidence/f05-011-final/profiles.log), [Cancel et Select en pause/lecture sur les deux profils paysage](evidence/f05-011-final/landscape.log), [balayage Vitesse](evidence/f05-011-final/speed-replay.log). Le premier geste Vitesse était trop court (bornes du texte), le geste via le contrôle entier a changé la valeur de 1× à 1,5× sans ouvrir de dialogue. |
| S23 | Progression affichée après 60 s aux huit vitesses | PASS | [Chronométrage monotone](evidence/f05-011-final/timing.log), [positions initiales](evidence/f05-011-final/elapsed-start.png) et [après 60 s](evidence/f05-011-final/elapsed.png). Deltas : 15, 30, 45, 60, 75, 90, 105, 120 s. |
| S24 | Reprise après vrai redémarrage | PASS | [Replay](evidence/f05-011-final/reboot-replay.log) : identifiant de démarrage changé ; Traversée, 00:00:59, 1,5×, puis reprise. La première tentative avait démarré à 2× malgré les clics du script ; résultat non utilisé pour valider la consigne à 1,5×. |

S15–S20, S22 et S25 restent sans verdict public complet sur ce candidat. L’audibilité et les repères parlés sont dispensés et non vérifiés.

## Failures

| ID | Expected | Observed | Classification | Reproduced |
|---|---|---|---|---|
| S13 | Le fichier `Solo/01 - Livre.mp3` fournit l’unique chapitre, nommé d’après le fichier | `Livre solo` (titre intégré) | Écart produit à la convention de nommage F05 | Oui, en rouvrant le dialogue Chapitres |
| S14 | `Neuf/01 - Première piste.mp3` donne le chapitre Première piste après actualisation | `Nouveau livre` (titre intégré) | Même écart produit | Oui, libellé visible dans le lecteur puis dans le dialogue |

Reproduction : placer les fixtures originales générées par `prepare-f05-media.sh` dans `Audiobooks/`, autoriser le dossier par SAF, puis ouvrir Solo ou Neuf et toucher Chapitres. Les assertions portent sur l’interface publique. Le code courant privilégie `track.title` à `track.name` dans le lecteur. Le contrat écrit demande le nom de fichier sans extension ; les tests instrumentés existants utilisent des valeurs qui ne mettent pas ce conflit en évidence.

## Changes made

- `qa/scripts/f05-timing.sh` : utiliser le bouton public Chapitres, pas l’ancien libellé du chapitre courant.
- Aucun fichier de production, test instrumenté, critère ou configuration modifié.
- Un seul APK public debug non instrumenté : `202c18058780ccfd7df2ed9d3c622ee3f3c5f1ca905207559300ad2649d1ddfd` ; installations et mesures uniquement sur `monorepo-001-test` hors ligne. Fixtures de campagne retirées ; AVD de test arrêté. Aucune intervention sur les données du propriétaire.
- Contrôles distincts : `:music:testDebugUnitTest --rerun :music:lintDebug :music:assembleDebug` [réussit](evidence/f05-011-final/build.log). `ANDROID_SERIAL=emulator-5562 ./gradlew --offline --max-workers=1 :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05` [29/29](evidence/f05-011-final/acceptance.xml). Gherkin parsé, vérification DRY Gherkin enregistrée. CRAP/DRY source valides de Hardener, non recalculés ; aucun mutant rejoué.

## Remaining issues

Corriger ou clarifier le contrat d’affichage des titres, puis reprendre la QA publique complète sur le candidat résultant. Aucun commit, push ni publication.

## Human decisions required

Le contrat actuel dit d’afficher le **nom de fichier**. Si la préférence a changé et que le **titre intégré** doit primer, faire confirmer cette règle explicitement avant d’adapter la spécification ou les attentes. Aucun changement de règle n’a été décidé en QA.
