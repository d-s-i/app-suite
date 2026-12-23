# MUSIC-001 — Accès à la file depuis Musiques

Emplacement approuvé : icône de file existante à droite de « Musiques », visible même sans lecture. La rangée Aléatoire et Lecture/Pause est inchangée. Le bouton ouvre le panneau existant ; son bouton Bibliothèque ramène à la liste.

`LibraryHeader.kt` et `MusicLibraryScreen.kt` réutilisent l’action existante. `LibraryQueueAccessTest.kt` vérifie l’ouverture à froid, la file vide et le retour. 25 tests JVM, lint, compilation et [25 tests Android](coder-library-queue-acceptance.xml) réussis sur le seul `monorepo-001-test` hors ligne. APK normal installé en place sur `android-dev` (`emulator-5554`), Calendar rouvert, 21 fichiers préservés.

La mesure Cleaner précédente porte sur la version avant cet ajout. Pas de nouvelle mesure CRAP/DRY ni de QA indépendante pour cette révision.
