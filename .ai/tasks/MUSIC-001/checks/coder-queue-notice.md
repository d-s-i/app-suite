# MUSIC-001 — Aspect du bandeau de confirmation

Référence : capture Spotify Android `local-add-result.png` observée sur Waydroid. `LibraryHeader.kt` applique au bandeau un fond blanc, un rayon de 6 dp, un retrait de 8 dp, du texte noir et l’action verte « Ouvrir » avec une cible de 48 dp. Ce traitement local est propre à la confirmation Music ; les contrôles partagés ne sont pas modifiés. `MusicLibraryScreen.kt` préserve les marges du reste de la bibliothèque et l’espace au-dessus du mini-lecteur. Aucun asset Spotify repris. Durée et action inchangées.

25 tests JVM, lint, compilation et [25 tests Android](coder-queue-notice-acceptance.xml) OK sur le seul `monorepo-001-test` hors ligne. APK normal installé en place sur `android-dev` (`emulator-5554`), Calendar rouvert, 21 fichiers préservés. Pas de comparaison pixel à pixel ni de QA indépendante sur cette révision. Mesures CRAP/DRY toujours à refaire sur les nouvelles sources.

Correction de teinte : `LibraryHeader.kt` utilise désormais `#127E38`, valeur RGB (18, 126, 56) mesurée dans les pixels pleins du texte « Open » de la capture. Tests JVM, lint et compilation réussis ; APK réinstallé sur `android-dev` (`emulator-5554`), Calendar au premier plan et 21 fichiers préservés. Pas de nouvelle vérification visuelle de l’APK pour cette correction.
