# MUSIC-001 — Cleaner : REVISE

Périmètre : le module Music, son adaptateur de génération, et les vérifications liées à la spécification approuvée. Aucun changement de fonctionnalité, d’interface, de Gherkin ni de procédure QA. État de départ : 18/18 acceptations Android sur l’AVD dédié.

## Nettoyage

- `LocalAudio.kt` : séparation de la lecture d’une page Ogg, de son en-tête et de la sélection du flux Vorbis. `copyVorbisStream` : CRAP 11 → 6.
- `PlaybackOrder.kt` : séparation de l’historique, du choix dans la bibliothèque et de la règle de file. `after` : 13,1 → 5 ; `previous` : 6,5 → 4. Tests supplémentaires pour le précédent sans historique et le cycle de répétition.
- `MainActivity.kt`, `MusicLibraryAccess.kt`, `LibraryHeader.kt` : isolation locale du sélecteur/droit d’accès et de l’en-tête/confirmation. `MusicScreen` : 930 → 462 ; `MusicView` : 702 → 552.
- `apps/music-app/build.gradle.kts` : `:music:coverage` utilise JaCoCo 0.8.13 comme les autres modules, avec toutes les classes Music, sans exclusion. Aucun runtime ajouté ni APK instrumenté pour la livraison.

## Vérification finale

- JVM **18/18**, `:music:lintDebug` et `:music:assembleDebug` réussis. `:music:coverage --rerun-tasks` produit `apps/music-app/build/reports/jacoco/debug/jacoco.xml`.
- L’AVD initial a été arrêté par la garde avant la suite Gradle finale. Relance sur le seul `monorepo-001-test` AOSP API 35 hors ligne, avec les APK compilés et `adb shell am instrument -w` : [**18/18**](cleaner-android.log), aucun cas ignoré. AVD arrêté ensuite, `android-dev` et Waydroid laissés fermés ; pas de nouvelle livraison ni de QA indépendante.
- [CRAP](cleaner-crap.log) : sortie 2, **62 fonctions mesurées, 21 au-dessus de 6**, maximum **552** (930 au départ). Mesure JVM seulement : 0 % sur du code Compose/Android n’implique pas que l’instrumentation ne l’exécute pas. Le script de génération est hors mesure JaCoCo et est exercé par l’acceptation, sans score CRAP attribué.
- [DRY](cleaner-dry.log) : aucun candidat. [Scan](cleaner-scan.log) : maximum **83** sites/fichier, aucun mutant exécuté. Diagramme `uml` et overlay `uml-quality` rafraîchis ; serveur UML arrêté après génération.

## Décision nécessaire

Le seuil n’est pas atteint. Les points structurants encore hors seuil sont `MusicView` (CC 23 / CRAP 552), `MusicScreen` (CC 21 / 462), `QueueView` (CC 16 / 272), `rememberMusicLibrary` (CC 10 / 110) et `MusicPanel` (CC 8 / 72) ; le log contient le détail des 21 écarts. Proposition : revue Architect limitée à la séparation des transitions du lecteur, du glisser-déposer et de la présentation des panneaux, puis décision séparée sur la collecte JaCoCo de l’instrumentation Android pour Music. La couverture seule ne peut pas faire passer une fonction de CC > 6. Pas de changement de seuil, pas de tests affaiblis, Hardener non demandé.
