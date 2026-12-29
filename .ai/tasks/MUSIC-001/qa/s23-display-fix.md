# MUSIC-001-F05 — Rafraîchissement du compteur S23

`MainActivity.kt` échantillonne la position réelle toutes les 100 ms pendant la lecture du livre affiché. Le rappel Android est limité à la durée de vie du lecteur visible. `MusicPlaybackService.kt` expose une lecture seule qui vérifie la source, le livre, la timeline et l’état de lecture. En pause ou en transition, le lecteur revient à la position publiée par le service. Aucun changement de sauvegarde, de cadence de notification, d’arrondi ni de tolérance.

- [Build final, tests JVM et lint](evidence/f05-s23-display/build-retry.log) : réussis. Une première version du rafraîchissement a échoué sur les deux mesures S23 instrumentées ; le remplacement de sa boucle Compose par un rappel Android sur le thread principal a donné [5/5 essais ciblés](evidence/f05-s23-display/target-retry.log), dont S16, S20, S22 et les deux vitesses rapides.
- [Acceptation F05 complète](evidence/f05-s23-display/full.xml) : **29/29** sur `monorepo-001-test` hors ligne. [Traces](evidence/f05-s23-display/full-trace.log) : **104 s à 1,75×** et **119 s à 2×** après 60 s réelles, pour 105 et 120 s attendues. La tolérance de ±2 s est inchangée.
- [Livraison](evidence/f05-s23-display/delivery.log) : APK debug Flow installé en place sur `android-dev` (`emulator-5554`), Flow lancé et Calendar remis au premier plan. AVD de test arrêté.

La QA audible sur matériel dédié reste ouverte. Les mesures historiques CRAP/DRY ne valident pas la nouvelle révision du code ; aucune mutation ni publication lancée.
