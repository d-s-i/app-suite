# QA Report — MUSIC-001-F05

## Status

**BLOCKED — vérification indépendante partielle.** La sortie audio audible de `monorepo-001-test` n’a pas pu être prévalidée : QEMU échoue à initialiser son backend PulseAudio. Des parcours visuels restent également à exécuter. Aucun verdict global PASS et aucun défaut produit établi par cette campagne.

## QA scenarios

Build debug Flow `bde008c86107376b1d97411b0c2faec4c6553787efb9ccb006e520983468d721`, installé sur `monorepo-001-test` (`emulator-5562`, AOSP hors ligne). Fixtures parlées originales [générées et décodées par FFmpeg](evidence/f05/media.log), sans réutiliser les fichiers d’acceptation. Les actions Flow passent par l’interface publique, via `public-view.mjs` et les commandes de saisie Android. Aucun accès aux données privées de Flow.

| ID | Scénario | Résultat | Preuve |
|---|---|---|---|
| S20 | Précédent puis suivant depuis Traversée en pause | PASS | [Actions et assertions](evidence/f05/s20.log) : Départ à 0:00, Traversée à 0:40, commande « Reprendre le livre » dans les deux cas. |
| S25 | Basculer entre les deux bibliothèques | PASS | [Actions](evidence/f05/s25-final.log), [sélection](evidence/f05/public-assertions.log) et captures [Livres](evidence/f05/s25-book-final.png) / [Musique](evidence/f05/s25-music-final.png). A visible dans Musique ; Atlas dans Livres. |

S24 : **observation partielle**, non classée. Restart via le menu Android, [uptime remis à zéro](evidence/f05/s24-uptime-after.log), puis [réouverture d’Atlas](evidence/f05/s24-resume-ready.xml) au même chapitre Traversée, à 1:02 et 1,5×, sans réimportation. La position progresse après Reprendre. Le repère oral n’a pas été vérifié en sortie audible.

S13–S19, S21–S24 restent sans verdict complet. Ils ne sont pas déclarés `NOT_RUN` ni `ENVIRONMENT_ERROR` : les préparations et actions spécifiques de tous ces scénarios n’ont pas été achevées. En particulier, S17 n’a pas de preuve audible indépendante et S23 sur téléphone est reporté par le propriétaire.

## Failures

| ID | Attendu | Observé | Classification | Reproduit |
|---|---|---|---|---|
| Prévol audio | Sortie audible indépendante | `Failed to initialize PA context` / `Could not init 'pa' audio driver` | [Prérequis de sortie audio incomplet](evidence/f05/audio-preflight.log), pas un verdict produit | Même erreur consignée lors des contrôles QA précédents |
| S16 (acceptation) | Profil Terminés, seul Arrivée visible | Assertion de visibilité échouée | Échec de régression automatisée ; cause non établie | Non, le cas passe en relance ciblée |
| S17 (acceptation) | Préparation de la lecture A et file B | `Failed to inject touch input` dans le Given | Échec de saisie de l’automatisation avant l’observation attendue | Non, le cas passe en relance ciblée |

Commande de régression dans `nix develop .#android` : `ANDROID_SERIAL=emulator-5562 ./gradlew --offline --max-workers=1 -Dorg.gradle.jvmargs=-Xmx1536m :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05`. [JVM, lint et build](evidence/f05/regression.log) exécutés ou à jour ; [acceptation : 27/29](evidence/f05/regression.xml), puis [relance ciblée : 2/2](evidence/f05/regression-retry.log). La relance ne remplace pas la suite. S23 passe dans cette régression ; ce n’est pas une validation QA publique. `parse-gherkin` et `check-gherkin-dry` ont réussi. Rapports CRAP/DRY précédents consultés, pas relancés en l’absence de changement produit.

## Changes made

- `scripts/prepare-f05-media.sh` : génération des fixtures indépendantes. Exécution : `ESPEAK=/chemin/espeak-ng bash .ai/tasks/MUSIC-001/qa/scripts/prepare-f05-media.sh <dossier-vide>` ; réutilisation de `scripts/public-view.mjs` pour les actions et captures.
- Aucun fichier produit, test existant, critère, paramètre permanent ni procédure modifié. Les fixtures publiques copiées pour cette campagne ont été retirées avant la régression. L’AVD de test est arrêté ; `android-dev` est resté arrêté.

## Remaining issues

Achever les parcours publics et la vérification audible de S17 et S24. Reprendre S23 sur le téléphone dédié lorsque disponible ; ne pas assimiler les résultats automatisés à un verdict indépendant. Aucune publication.

## Human decisions required

Rétablir la sortie audio de l’AVD ou approuver une méthode d’observation audible équivalente sur matériel dédié avant de conclure les parcours concernés.
