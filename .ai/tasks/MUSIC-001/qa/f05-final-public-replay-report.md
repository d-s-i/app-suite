# QA Report — MUSIC-001-F05

## Statut : PASS sur le périmètre approuvé

13/13 scénarios publics sur le même APK (`1c0902269a413ce9404eedcfd6df1643af38c2ab20358909e0df266165057ab0`), sur `monorepo-001-test` hors ligne. Audibilité et repères oraux dispensés par le propriétaire ; ils ne sont pas déclarés vérifiés.

## Derniers parcours rejoués

| ID | Résultat | Preuve |
|---|---|---|
| S13 | PASS | [Atlas et Solo seuls ; ordre des chapitres correct](evidence/f05-final-public-replay/s13.log). |
| S14 | PASS | [Neuf apparaît au retour dans l’onglet, sans import individuel](evidence/f05-final-public-replay/s14.log). |
| S15 | PASS | [Prologue en tête ; Traversée conservé, 0:59 puis 1:29 sur la timeline augmentée de 30 s](evidence/f05-final-public-replay/s15.log). |
| S16 | PASS | [Les filtres classent les livres témoins ; Terminé reste dans Terminés après réouverture](evidence/f05-final-public-replay/s16.log). |
| S18 | PASS | [Lecteur ouvert en pause ; sélection de Traversée sans lecture ; progression après Reprendre](evidence/f05-final-public-replay/s18.log). |
| S20 | PASS | [Départ puis Traversée atteints à leur début, sans quitter la pause](evidence/f05-final-public-replay/s20.log). |

S17, S19 et S21–S25 sont documentés dans le [résultat consolidé](result.json) avec leurs preuves publiques sur ce même APK.

## Vérification et changements

- Réutilisation de `qa/scripts/public-view.mjs` et des fixtures parlées QA sur l’AVD dédié. Aucun code, test, script, contrat ni configuration modifié. Preuves et suivi uniquement.
- [Contrôles Gherkin](evidence/f05-final-public-replay/gherkin-dry.json) exécutés. [Régression F05 29/29 et JVM/lint/build](evidence/f05-final-timing/regression-final.log) acquis sur le même code avant cette dernière reprise publique ; pas de nouvelle suite Gradle. CRAP/DRY Cleaner restent valides.
- [Fixtures retirées et AVD de test arrêté](evidence/f05-final-public-replay/cleanup.log) ; `android-dev` est resté arrêté, sans installation.

## Suite

Aucun contrôle QA restant dans le périmètre approuvé. Hardener et publication restent séparés.
