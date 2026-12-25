# F04 — proportions des commandes du lecteur

Les repères de la capture Spotify portrait (en excluant la navigation système) placent le centre de Lecture/Pause à environ 78,4 % de la hauteur utile et l’accès à la file à 89,6 %. `NowPlayingView.kt` ancre désormais ces centres plutôt que les bords supérieurs des rangées et rapproche les commandes extérieures des bords, sans réduire leurs zones tactiles. Le lecteur garde le défilement en hauteur réduite et avec du texte agrandi ; il l’utilise aussi si les commandes ancrées ne tiennent pas. Aucun changement de lecture, de file, de mini-lecteur ni de thème.

- `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : BUILD SUCCESSFUL, 36 tests JVM sans échec, dont les nouvelles vérifications d’ancrage, d’espacement et de repli.
- `ANDROID_SERIAL=emulator-5580 ./gradlew :music:acceptanceTest` : [34/34 réussis](coder-f04-proportions-acceptance.xml) sur `monorepo-001-test` hors ligne, dont les sept profils S12. AVD de test arrêté.
- APK debug installé sur `android-dev` / `emulator-5554` vérifié, 21 fichiers préservés, Calendar au premier plan. Pas de publication ni de verdict QA indépendant. Les proportions ont été dérivées de la référence portrait ; aucun contrôle visuel final de parité multi-profils avec Spotify n’est revendiqué.
