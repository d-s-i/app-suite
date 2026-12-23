# MUSIC-001 — Cleaner : PASS du seuil combiné

Gherkin, QA et assertions précédentes inchangés. Aucun changement de permission, de module ou d’API publique.

## Changements

- `MusicFolder.kt` : normalisation des tags et de la durée séparée du lecteur de métadonnées ; `TrackMetadataTest.kt` vérifie les valeurs absentes, vides, mal formées et négatives.
- `MusicLibraryAccess.kt` : restauration du dossier, acceptation du résultat SAF et chargement asynchrone ont des responsabilités distinctes. `FolderChoiceTest.kt` vérifie annulation, sous-dossier, octroi et refus d’accès.
- `MusicIconButton.kt` et `TransportFeedbackTest.kt` : même rendu ; contrôle de la réduction à l’appui, du retour à la taille initiale et de l’anneau de focus indépendant via l’indication utilisée en production.
- `MainActivity.kt`, `MusicPanel.kt`, `MusicLibraryScreen.kt`, `QueueView.kt` : isolation du suivi de progression, de la transition lecteur, du geste de poignée, de la commande de lecture de la bibliothèque et de la liste à venir avec sa prévisualisation de déplacement. `LibraryPlaybackTest.kt` vérifie le premier titre, le choix dans la bibliothèque en aléatoire et le basculement seulement si le titre est prêt.

## Vérification

- Référence avant modification : 23 JVM / 18 Android sans échec. Final : **25 JVM, 24 Android** (18 cas Gherkin inchangés et 6 tests ciblés), lint et build debug OK. [Acceptation sur APK normal](cleaner-final-acceptance.xml) ; [24/24 aussi avec JaCoCo](cleaner-final-android.log), uniquement sur l’AVD `monorepo-001-test` hors ligne.
- [CRAP combiné](cleaner-final-crap.log) : sortie **0**, **107 fonctions**, **0 écart**, maximum **6** contre **10,2**. JVM relancée ; données `.exec` et `.ec` finales fusionnées dans le rapport JaCoCo existant via les deux init scripts temporaires de l’expérience précédente, sans exclusion ni changement Gradle versionné. `withMetadata` 5,24 ; `draw` 3 ; `acceptFolder` 5 ; `QueueView` 2 ; `rememberMusicLibrary` 5,04. Le générateur Node n’a pas de score JaCoCo ; il reste dans le périmètre DRY/scan et ses cas générés sont exécutés en acceptation.
- [DRY](cleaner-final-dry.log) : aucun candidat. [Scan](cleaner-final-scan.log) : maximum 42 sites/fichier, aucun mutant exécuté. Diagramme et overlay UML actualisés.
- APK normal reconstruit et vérifié sans `$jacocoInit` avant installation en place sur `android-dev` (`emulator-5554`). AVD de test arrêté, Calendar rouvert, 21 fichiers préservés.

## Suite

Aucun découpage Architect supplémentaire requis pour le seuil mesuré. Confirmer le périmètre de la QA indépendante ; S11 conserve la comparaison côte à côte avec Spotify Android. Ni Hardener, ni QA indépendante, ni publication exécutés.
