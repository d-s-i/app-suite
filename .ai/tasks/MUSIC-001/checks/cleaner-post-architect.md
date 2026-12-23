# MUSIC-001 — Cleaner après Architect : REVISE

La base post-Architect passe les 20 tests JVM et les 18 acceptations Android. Aucun changement de fonctionnalité, d’interface, de Gherkin ni de procédure QA durant cette passe.

## Nettoyage

- `MainActivity.kt` et `MusicLibraryScreen.kt` : extraction de la présentation de la bibliothèque, sans changer l’ordre de composition, les commandes, les libellés ou la sémantique des éléments masqués. `MusicView` : CC 23 → 11, CRAP 552 → 132 ; `MusicLibraryScreen` : CC 13, CRAP 182 (0 % JVM).
- `MusicTransportTest.kt` : test ciblé du retour depuis l’historique, du redémarrage au seuil et de la conservation de la file. `MusicTransport.previous` : CRAP 12 → 3, 100 % JVM.

## Vérification

- **21/21 JVM**, lint, compilation APK et instrumentation : succès. La tentative Gradle post-nettoyage a été interrompue après neuf résultats par la garde mémoire de l’AVD. Suite complète relancée avec les mêmes APK par `adb shell am instrument -w` sur `monorepo-001-test` AOSP API 35 hors ligne : [18/18](cleaner-post-architect-android.log), aucun cas ignoré.
- `crap 'nix develop .#android --command ./gradlew --offline --max-workers=1 :music:coverage --rerun-tasks' apps/music-app/src/main --threshold 6` : [sortie 2](cleaner-post-architect-crap.log), 70 fonctions mesurées, 21 > 6, maximum 272 (552 au départ). JaCoCo JVM uniquement ; les tests Android ne sont pas inclus dans les compteurs. Le générateur Node est exercé par l’acceptation, sans score JaCoCo.
- [DRY](cleaner-post-architect-dry.log) : aucun candidat. [Scan](cleaner-post-architect-scan.log) : maximum 64 sites/fichier, aucun mutant exécuté. Diagramme et overlay UML rafraîchis après remplacement de l’ancien overlay qui référençait `MusicScreen.switchTo` ; serveur local arrêté après génération.
- AVD d’acceptation arrêté ; APK installé en place sur `android-dev` (`emulator-5554` vérifié), Calendar lancé, 21 fichiers préservés. Ni QA indépendante ni publication.

## Décision proposée

Les trois plus grands écarts sont `QueueView` (CC 16 / CRAP 272), `MusicScreen` (CC 15 / CRAP 240) et `MusicLibraryScreen` (CC 13 / CRAP 182), tous à 0 % JVM. `MusicView` reste à CC 11 / CRAP 132. Le détail des 21 écarts est dans le rapport. Nouvelle revue Architect ciblée proposée : séparer du rendu l’état et le dépôt du glisser-déposer, puis isoler le cycle de chargement Media3 de la composition d’écran. L’intégration d’une mesure JaCoCo Android opt-in reste une décision distincte ; elle n’a pas été activée et ne suffit pas pour CC > 6. Aucun seuil modifié ni assertion affaiblie.
