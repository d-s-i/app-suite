# QA Report — MUSIC-001-F05, candidat post-S22

## Status

**PASS — 13/13 scénarios publics (S13–S25)** sur le même APK debug non instrumenté (`app.local.music`, métadonnées debug 0.1.10 / code 11 ; candidat aux sources de 0.1.11, pas un artefact de publication). SHA-256 : `e454de4a223e990c781d311511a088c7b0679a3cd8ca8556fe8769da5c50db01`.

## QA scenarios

| ID | Observation publique | Result | Evidence |
|---|---|---|---|
| S13 | Deux dossiers-livres, ordre exact, racine et sous-dossier ignorés ; `01 - Livre` au lecteur, au sélecteur, au mini-lecteur et dans Android | PASS | [Parcours](evidence/f05-011-s22/replay.log), [notification](evidence/f05-011-s22/s13-notification.png) |
| S14 | Neuf découvert au retour dans Livres ; `01 - Première piste` sur les quatre surfaces | PASS | [Parcours](evidence/f05-011-s22/replay.log), [notification](evidence/f05-011-s22/s14-notification.png) |
| S15 | Prologue ajouté avant Traversée ; même chapitre repris, temps global +30 s | PASS | [Journal](evidence/f05-011-s22/library-final.log) |
| S16 | Livres répartis entre Pas commencés, En cours et Terminés | PASS | [Journal](evidence/f05-011-s22/library-final.log) |
| S17 | B reste dans la file musique ; Atlas reprend Traversée à `00:01:32` après retour par Musique | PASS | [Journal](evidence/f05-011-s22/queue-retry.log) |
| S18 | Le toucher sur Atlas ouvre le lecteur à zéro, sans lecture automatique | PASS | [Journal](evidence/f05-011-s22/part2.log) |
| S19 | Choix direct d’un chapitre, état lecture/pause conservé | PASS | [Journal](evidence/f05-011-s22/part2.log) |
| S20 | En pause : précédent → Départ à 0 s, suivant → Traversée à 40 s | PASS | [Journal](evidence/f05-011-s22/part2.log) |
| S21 | Sept profils ; Chapitres accessible sans défiler. Sur 640 × 320 dp à 100 % et 800 × 360 dp à 130 %, **Select** conserve le choix centré : chapitre 16 en pause, Départ en lecture. **Cancel** depuis Départ centré laisse le chapitre 16 en pause. Un balayage direct ne change pas de chapitre ni n’ouvre le dialogue ; Vitesse passe de 1× à 1,5× en ligne dans la vérification complémentaire | PASS | [Sept profils](evidence/f05-011-s22/profiles.log), [640 × 320](evidence/f05-011-s22/landscape-edge-swipe.log), [800 × 360](evidence/f05-011-s22/landscape-final.log), [captures](evidence/f05-011-s22/matrix-playing.png), [gestes](evidence/f05-011-s22/skips.log) |
| S22 | En pause Départ `00:35` ; +15 → Traversée `00:50`, −15 → Départ `00:35`. Lecture lancée sans quitter le lecteur : toucher vers `01:24`, capture à `01:25` dans Traversée, toujours en lecture. Déplacement effectué quelques secondes avant 01:28 pour constater le résultat avant la frontière suivante à 01:30. Relance complémentaire : ±15 s traversent aussi la frontière dans les deux sens en lecture | PASS | [Avant](evidence/f05-011-s22/s22-before-live.png), [après](evidence/f05-011-s22/s22-live.png), [journal](evidence/f05-011-s22/part2.log), [sauts en lecture](evidence/f05-011-s22/skips.log) |
| S23 | Huit vitesses : 15/30/45/60/75/90/105/120 s affichées après 60 s réelles, dans ±2 s pour chaque vitesse | PASS | [Captures](evidence/f05-011-s22/s23-grid.png), [horloge et mesures](evidence/f05-011-s22/timing.log) |
| S24 | Redémarrage réel (identifiant de démarrage différent) ; Traversée, `00:00:59` et `1.5×` restaurés ; reprise déclenchée | PASS | [Journal](evidence/f05-011-s22/reboot-replay.log) |
| S25 | Note et livre ouvert au-dessus des libellés, bascule puis retour ; piste A et Atlas vérifiés dans leurs bibliothèques respectives | PASS | [Livres](evidence/f05-011-s22/subst-s25-back.png), [Musique](evidence/f05-011-s22/subst-s25-music-again.png), [journal](evidence/f05-011-s22/skips.log) |

## Failures

Aucun échec produit confirmé sur le candidat. Les premières tentatives S21 ont été affectées par une liste encore à trois chapitres après ajout des fixtures, une bascule de l’onglet lors du changement de configuration et un second balayage du lecteur depuis une zone où apparaît la barre de progression. Reprise avec 16 chapitres visibles après relance, sélection explicite de Livres et un seul balayage depuis la couverture si le chapitre est sous le pli. La sélection finale a été comparée au choix *coché* du dialogue, pas déduite de sa fermeture. Journaux intermédiaires conservés. S13/S14 : `uiautomator` n'a pas obtenu l’état inactif du volet Android animé ; vérification visuelle sur les deux captures publiques. Premier complément S22 : `0.25×` était hors écran dans le menu ; le complément passe après défilement, sans changement de produit.

## Changes made

- Scripts QA : `qa/scripts/f05-live-seek.sh` et `qa/scripts/f05-landscape-select.sh`, avec l’aide publique `public-view.mjs` et les fixtures existantes. `f05-live-seek.sh` part d’Atlas en pause avec ses trois chapitres ; `f05-landscape-select.sh` part de Livres et d’Atlas avec les 16 chapitres. `f05-profiles.sh` et `f05-timing.sh` réutilisés tels quels. Lancer les scripts avec `bash` dans `nix develop .#android`, `ANDROID_SERIAL` pointant sur l’AVD de test et `MUSIC_QA_EVIDENCE` désignant le dossier de captures.
- Aucun fichier produit, test instrumenté, spécification ni configuration modifiés. Fixtures uniquement sur `monorepo-001-test` hors ligne, port 5562 ; fixtures retirées et AVD arrêté. `android-dev` sur Calendar, sans réinstallation.
- `./gradlew --offline --max-workers=1 :music:testDebugUnitTest :music:lintDebug :music:assembleDebug` : succès. `parse-gherkin` et `check-gherkin-dry` exécutés sur `audiobooks-in-flow.feature` ; pas de contradiction constatée pour les contrôles exécutés.
- Acceptation instrumentée **distincte** : `ANDROID_SERIAL=emulator-5562 ./gradlew --offline --max-workers=1 :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05` : [29/29 sur cette passe](evidence/f05-011-s22/acceptance.xml). L’ancienne passe 28/29 suivie du succès isolé de S20 reste historique. [Cleaner post-S22](../checks/cleaner-f05-011-s22-live-seek.md) : 299 fonctions, CRAP max. 6, DRY sans candidat ; non relancé par QA.

## Remaining issues

Audibilité et repères parlés dispensés et **non vérifiés**. Pas de validation d’un APK signé, ni d’installation Obtainium ou sur téléphone dans cette passe.

## Human decisions required

Accord explicite distinct requis avant commit/push et publication de Flow 0.1.11. Aucun de ces actes n’a été effectué.
