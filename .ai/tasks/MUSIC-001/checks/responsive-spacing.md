# MUSIC-001 F04 — espacement du lecteur sur deux formats

Les espacements verticaux tiennent compte de la part de hauteur déjà occupée par la pochette. La bibliothèque passe à 64 dp par rangée en hauteur normale, comme la référence observée ; elle conserve 60 dp quand la hauteur manque. Pas de changement de lecture, ni de publication.

- [Lecteur 360 × 640 dp](responsive-spacing/player-360.png) : même piste en pause, Music à gauche et Spotify Android 9.2.10.3040 à droite, captures à 540 × 960 px. Le centre de Lecture/Pause est vers y=695 dans Music contre y=696 dans Spotify (auparavant y≈725 dans Music). Cette mesure ne couvre que ce bouton sur ce profil.
- [Lecteur 320 × 640 dp](responsive-spacing/player-320.png) : vérification sur `android-dev` avec un morceau de démonstration déjà présent. Centre de Lecture/Pause vers y=459 sur 640 px, environ 77 % de la zone utile. Pas de capture Spotify au même format.
- [Bibliothèque 360 × 640 dp](responsive-spacing/library-360.png) : densité des rangées rapprochée. Les hauteurs des éléments et l’ancrage du mini-lecteur ne sont pas déclarés identiques, notamment en l’absence de la barre d’onglets Spotify dans Music.
- `./gradlew --offline --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` dans `nix develop .#android` : succès, 30 tests JVM. Nouvelle tentative de `:music:acceptanceTest` : la garde de ressources a arrêté `monorepo-001-test` à 802 656 Kio de swap libre, avant l’exécution des tests. La couverture des sept profils et des animations reste à confirmer.
- APK debug installé sur `android-dev` (`emulator-5554` vérifié), Calendar au premier plan et 21 fichiers préservés. Ni test avec fixtures sur l’AVD propriétaire, ni publication.
