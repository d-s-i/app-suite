# MUSIC-001 — Cleaner après Architect (état d’écran) : REVISE

La base post-Architect passe les tests JVM et les 18 acceptations Android. Aucun changement de fonctionnalité, d’interface, du Gherkin ni de procédure QA.

## Nettoyage

- `apps/music-app/src/main/java/app/local/music/MainActivity.kt` : le panneau d’actions d’un titre possède désormais sa propre mémoire du dernier titre, utile pendant l’animation de sortie. L’ordre des callbacks (ajout puis fermeture, ou fermeture puis ouverture de la file) est conservé. `MusicView` : CC 11 → 8 ; CRAP JVM 132 → 72. Le composant extrait `TrackActionsPanel` mesure 20 à 0 % JVM. Aucune assertion changée et aucun doublon à retirer.

## Vérification

- `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug` : succès, 23 tests JVM. `:music:acceptanceTest` sur le seul `monorepo-001-test`, AOSP API 35 hors ligne : [18/18](cleaner-state-acceptance.xml), aucun ignoré. Une tentative de second démarrage du même AVD a été arrêtée avant les tests ; le périphérique initial identifié est resté seul.
- `crap 'nix develop .#android --command ./gradlew --offline --max-workers=1 :music:coverage --rerun-tasks' apps/music-app/src/main --threshold 6` : [sortie 2](cleaner-state-crap.log), maximum **110** contre **132** au départ de la passe. **96 fonctions mesurées, 26 > 6**, contre 95 et 25 au départ. Mesure JVM uniquement ; les tests Android ne sont pas inclus. Le générateur Node est exercé par l’acceptation, sans score JaCoCo.
- [DRY](cleaner-state-dry.log) : aucun candidat. [Scan](cleaner-state-scan.log) : maximum **42** sites/fichier, aucun mutant exécuté. Diagramme et overlay UML régénérés, serveur arrêté.
- AVD d’acceptation arrêté. APK installé en place sur `android-dev` (`emulator-5554` vérifié), Calendar lancé, 21 fichiers préservés. Ni QA indépendante ni publication.

## Décision proposée

`QueueView` (CC 10 / CRAP 110), `rememberMusicLibrary` (CC 9 / 90), `MusicView` et `MusicPanel` (CC 8 / 72) restent les premières zones ; toutes sont à 0 % JVM. Les 26 écarts sont détaillés dans le rapport complet. La prochaine mesure la plus informative est une collecte JaCoCo Android opt-in, séparée du debug livré, à fusionner avec les compteurs JVM sur les mêmes classes, comme l’expérimentation déjà validée pour Audiobook. Demander l’accord pour Music avant de la mettre en place. Même à couverture complète, CC > 6 ne peut pas atteindre le seuil ; après la mesure, proposer le plus petit découpage restant, notamment le rendu de file séparé des interactions et la gestion du chargement SAF séparée de la composition locale. Aucun seuil modifié ni exclusion de production.
