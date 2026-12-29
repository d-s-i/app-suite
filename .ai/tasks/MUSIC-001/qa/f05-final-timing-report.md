# QA Report — MUSIC-001-F05, S17 et S23 publics

## Statut

Les deux contrôles ciblés passent sur l’APK `1c0902269a413ce9404eedcfd6df1643af38c2ab20358909e0df266165057ab0`, sur `monorepo-001-test` hors ligne. Pas de PASS global sur ce build : S13, S14, S15, S16, S18 et S20 ont des preuves publiques sur une révision antérieure, pas de nouveau parcours public sur cet APK. Audibilité et repères oraux dispensés par le propriétaire.

## Scénarios QA

| ID | Résultat | Preuves |
|---|---|---|
| S17 | PASS sur les critères conservés | [Parcours public](evidence/f05-final-timing/s17.log) : A lancé et B ajouté en file, lancement d’Atlas, B toujours visible ; Atlas en pause dans Traversée à **0:57** avant retour à A, même chapitre à **0:57** avant Reprendre, puis progression à **0:59**. L’exclusivité sonore n’est pas déclarée vérifiée. |
| S23 | PASS | [Captures avant/après](evidence/f05-final-timing/s23-overview.png), [journal horodaté](evidence/f05-final-timing/s23.log) et [recontrôle autour de 60 s à 1,75×](evidence/f05-final-timing/bracket/review.png). |

Sur les huit vitesses croissantes, les progressions lues à l’écran sont **15, 29, 44, 60, 75, 90, 103 et 120 s** contre **15, 30, 45, 60, 75, 90, 105 et 120 s** attendues, tolérance ±2 s. Les positions ont été relevées exclusivement dans les captures publiques avant/après, toutes avec l’indicateur de lecture actif. À 1,75×, le premier relevé était à la borne ; le recontrôle montre **104 s avant 60 s** (borne haute de l’horodatage 59,885 s), puis **106 s après 60 s** (borne basse 60,098 s). Les chapitres supplémentaires d’un ancien essai étaient toujours référencés dans le catalogue ; seules les trois pistes Atlas réelles étaient présentes et le relevé ne les dépassait pas.

## Échecs et changements

- Aucun défaut produit observé. La tentative de remise à 1× a d’abord échoué car le choix était hors écran dans le menu ; le nettoyage et la régression ont été relancés. Fixtures de cette campagne supprimées.
- Ajout de `scripts/f05-timing.sh` : réutilise `public-view.mjs` pour les actions habituelles et capture l’écran avec un chronomètre monotone indépendant ; lecture du compteur manuelle. Exécution dans `nix develop .#android` avec `ANDROID_SERIAL=emulator-5562`, `MUSIC_QA_EVIDENCE` vers le répertoire de preuves, depuis le lecteur Atlas en pause, sélecteur fermé, et arguments `0.25× 0.5× 0.75× 1× 1.25× 1.5× 1.75× 2×`. `START_SPEED` indique la vitesse déjà affichée si différente de 1×. Aucun fichier produit, test existant, critère ou configuration permanente modifié.
- [Gherkin](evidence/f05-final-timing/gherkin-dry.json) vérifié avec les commandes du projet. `ANDROID_SERIAL=emulator-5562 ./gradlew --offline --max-workers=1 -Dorg.gradle.jvmargs=-Xmx1536m :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05` : [JVM/lint/build OK](evidence/f05-final-timing/regression-final.log), [29/29 acceptation](evidence/f05-final-timing/regression.xml). Les preuves CRAP/DRY Cleaner restent celles de la production inchangée ; aucun mutant exécuté.
- [AVD de test arrêté](evidence/f05-final-timing/stop.log). `android-dev` est resté arrêté, sans installation ni fixture.

## Points restants et décisions humaines

Aucune décision supplémentaire pour S17 ou S23. Pour une clôture publique sur un seul et même APK, rejouer les six scénarios dont les preuves publiques sont historiques. Hardener et publication restent séparés.
