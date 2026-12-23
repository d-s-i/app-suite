# MUSIC-001-F04 — Organisation du lecteur et de la file

Écran « En cours de lecture » ajouté dans `NowPlayingView.kt` : visuel carré avec l’icône de fichier audio partagée, titre et progression, Lecture/Pause au centre et file en bas à droite. `QueueView.kt` sépare le morceau courant des titres à venir, garde les poignées à droite et place les commandes d’aléatoire et de répétition sous la liste. `MainActivity.kt` relie la navigation et la position du lecteur ; aucune commande hors périmètre ni copie d’asset Spotify. `MusicSteps.kt` vérifie les positions et les contrôles réellement affichés. Gherkin inchangé ; entrée S11 générée par la chaîne existante.

- `nix develop .#android --command ./gradlew --offline --max-workers=1 :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS, 12 tests unitaires dont 2 pour les bornes et le format de progression. Un premier essai de compilation a échoué sur des accesseurs de géométrie de test ; corrigé avant le run final.
- `ANDROID_SERIAL=emulator-5580 ./gradlew --offline --max-workers=1 :music:acceptanceTest` : PASS sur `monorepo-001-test` (AOSP API 35 hors ligne), [18/18](coder-f04-acceptance.xml) dont S11 et la régression F01–F03 ; zéro échec ni cas ignoré.
- AVD dédié arrêté. `android start` a restauré `android-dev` vérifié sur `emulator-5554` ; `adb install -r` du nouvel APK debug réussi, Calendar lancé, 21 fichiers toujours présents.

La comparaison QA indépendante côte à côte avec Spotify Android reste à faire, ainsi que l’approbation du périmètre QA. Aucune publication ni vérification GrapheneOS.
