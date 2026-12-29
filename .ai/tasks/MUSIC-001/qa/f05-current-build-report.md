# QA Report — MUSIC-001-F05, build courant

## Status

**QA publique partielle.** Le propriétaire a validé de poursuivre sans les contrôles d’audibilité et de repères parlés. Ces contrôles ne sont pas déclarés réussis ; les autres critères F05 restent inchangés. APK debug `2474f7753677e9819df2b0b9ca40be8dc749a36f5dd92c1dbda6833c72905293`, exécuté sur `monorepo-001-test` hors ligne. Les observations des builds précédents restent historiques.

## QA scenarios

| ID | Scénario | Résultat | Preuve |
|---|---|---|---|
| S14 | Détecter un livre au retour dans l’onglet | PASS | [Journal](evidence/f05-final-public/s14.log) : Neuf absent avant le transfert, une occurrence après retour, Première piste visible sans import individuel. |
| S16 | Filtrer selon la progression | PASS | [Journal](evidence/f05-final-public/s16.log) : les livres témoins ont les actions Écouter, Reprendre et Réécouter dans leurs filtres respectifs. Le livre terminé reste dans Terminés au retour dans l’onglet. |
| S18 | Ouvrir le lecteur sans démarrer la lecture | PASS | [Journal](evidence/f05-final-public/s18.log) : Départ à 0:00, sélection de Traversée en pause à 0:40, progression seulement après Reprendre. |

S24, observation visuelle partielle : le menu Android a déclenché [un vrai redémarrage](evidence/f05-final-public/s24-uptime-after.log). Atlas retrouve Traversée à **0:51**, **1,5×**, puis avance après Reprendre ([journal](evidence/f05-final-public/s24.log)). Le contrôle du repère oral reste ouvert.

## Failures

| ID | Attendu | Observé | Classification | Reproduit |
|---|---|---|---|---|
| Prévol audible | Sortie sonore de l’AVD accessible | `Failed to initialize PA context` / `Could not init 'pa' audio driver` | [Prérequis de sortie audio incomplet](evidence/f05-final-public/audio-preflight.log), pas un verdict produit | Oui, sur ce nouveau démarrage aussi |

## Changes made

- Réutilisation de `scripts/public-view.mjs` avec `ANDROID_SERIAL=emulator-5562` et `MUSIC_QA_EVIDENCE` pointant sur `evidence/f05-final-public`. Fichiers parlés QA indépendants transférés dans le stockage partagé du test ; le titre embarqué de la copie Neuf a été aligné sur « Première piste ». [Préparation](evidence/f05-final-public/setup.log). Suppression des seuls fichiers de la campagne avant la régression.
- Aucun script, fichier produit, test, critère ou paramètre permanent modifié. Mise à jour du suivi et des captures.
- `ANDROID_SERIAL=emulator-5562 ./gradlew --offline --max-workers=1 -Dorg.gradle.jvmargs=-Xmx1536m :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05` dans le shell Android : [build réussi](evidence/f05-final-public/regression.log), [29/29 cas d’acceptation](evidence/f05-final-public/regression.xml). Parseur et [contrôle Gherkin](evidence/f05-final-public/gherkin-dry.json) exécutés. CRAP/DRY Cleaner actuels sur production inchangée, pas de nouveau calcul ni de mutation.
- AVD dédié arrêté ; `android-dev` [rétabli avec Calendar](evidence/f05-final-public/restore.log), sans installation ni fixture.

## Remaining issues

S13, S15, S17, S19–S25 n’ont pas tous un verdict public complet sur ce build ; S23 a passé la régression automatisée, pas la QA publique. Les cas incomplets restent non classés et ne sont pas déclarés `NOT_RUN` ou `ENVIRONMENT_ERROR`. Le téléphone dédié reste reporté. Pas de publication.

## Human decisions required

Aucune décision audio supplémentaire requise pour cette campagne. Reste à terminer les parcours publics non sonores, dont la mesure de progression S23.
