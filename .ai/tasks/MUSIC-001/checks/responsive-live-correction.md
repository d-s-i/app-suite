# MUSIC-001 F04 — correction du placement du lecteur après comparaison live

Suite à `responsive-live-recheck.md` — mesures en portrait dans la même fenêtre Waydroid, viewport documenté 360 × 640 dp. Le précédent relevé est conservé comme état avant correction.

## Correction ciblée

Dans `NowPlayingView.kt`, la comparaison montrait une pochette trop petite et le bloc titre/progression/transport mal placé. La formule de taille a été élargie et le bloc repositionné à partir de ces mesures. Aucun contrôle ou comportement de lecture n’a été ajouté. `PhoneLayoutTest.kt` suit les nouvelles proportions et positions.

## Vérification visuelle après correction

Capture Music locale : [`music-reader-after.png`](responsive-live-recheck/music-reader-after.png). Référence Spotify inchangée : [`spotify-reader.png`](responsive-live-recheck/spotify-reader.png).

Sur ce profil, la pochette Music mesure maintenant environ 437 px et commence vers y=78 ; Spotify est également à environ 437 px et commence vers y=79. Le titre et l’artiste sont à quelques pixels de la référence et la progression est proche. Transport et accès file restent environ 10–15 px plus hauts que Spotify ; l’écart initial de taille de pochette et de 27–40 px de placement du bloc est ainsi fortement réduit. La piste Music était en lecture près du début et celle de Spotify en pause à la fin ; les commandes n’étaient donc pas dans le même état, mais leurs positions restent observables.

Cette observation ne vaut que pour ce profil portrait ; aucune parité pixel à pixel n’est recherchée. La file, la bibliothèque, les menus et le mini-lecteur n’ont pas été retouchés dans cette correction.

## Vérification technique

- `nix develop .#android --command ./gradlew --offline --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m :music:testDebugUnitTest :music:lintDebug :music:assembleDebug` : `BUILD SUCCESSFUL`, **30 tests JVM, 0 échec/erreur/ignoré**, lint et APK debug construits.
- `:music:assembleDebugAndroidTest` : `BUILD SUCCESSFUL` (tâches `UP-TO-DATE`), compilation de l’APK d’instrumentation ; aucune instrumentation exécutée.
- Dernier APK debug installé dans Waydroid par `waydroid app install`, puis application redémarrée via Force stop Android Settings, sans désinstallation ni effacement des données. ADB n’a pas servi à la comparaison.
- S12 et ses sept profils restent non exécutés : environ 9 Mio de swap libre, sous la garde d’exécution AVD. `android-dev` n’a pas été utilisé.

F04 reste en cours jusqu’à la vérification du profil matrix et des surfaces/gestes restantes ; ce résultat n’est pas une QA indépendante.

## Tentative S12 — 2026-12-23 UTC

L’utilisateur a autorisé la reprise des sept profils avec au plus deux instances. État initial : Waydroid + `android-dev`, AVD `monorepo-001-test` arrêté. Swap libre : 4 Mio, sous la garde de 900 Mio. Arrêt canonique d’`android-dev` pour tenter de libérer de la mémoire ; la swap est restée à 80 Kio, donc aucun AVD de test n’a été démarré et aucun test/fixture S12 n’a été lancé. Restauration canonique d’`android-dev` vérifiée (`sys.boot_completed=1`), puis Calendar relancé et confirmé `topResumedActivity=app.local.calendar/.MainActivity`. Waydroid est resté démarré. Maximum de deux instances respecté ; S12 reste bloqué par la mémoire, sans toucher aux données de l’AVD propriétaire. L’inspection du bureau a ensuite révélé plusieurs fenêtres/toplevels d’apps Waydroid, bien qu’il n’y ait qu’un seul conteneur. Après redémarrage de la session Waydroid, il ne reste qu’une fenêtre Music ; l’AVD Android est l’unique autre fenêtre. État courant vérifié : Waydroid RUNNING + `android-dev` RUNNING, exactement deux instances ; Calendar est toujours `topResumedActivity`. Swap libre : environ 70 Mio, toujours sous la garde.

## Tentative S12 après récupération temporaire

La swap est ensuite remontée à 1 097 816 Kio (> 921 600 Kio). `android-dev` a été arrêté canoniquement ; Waydroid est resté l’unique autre instance. Démarrage du seul `monorepo-001-test` (port 5580, SwiftShader, 1 CPU, 1536 Mio, sans fenêtre ni snapshot) : pendant le boot, la swap a chuté à 20 532 Kio avant `sys.boot_completed=1`. La garde a arrêté l’AVD immédiatement ; aucune fixture n’a été installée et aucun test d’acceptation n’a commencé. Après arrêt confirmé du QEMU de test, `android-dev` a été restauré canoniquement et Calendar vérifié au premier plan. État final : Waydroid + `android-dev`, au plus deux instances ; S12 reste bloqué par la chute de swap observée au boot.

## Reprise des tests ciblés

Une première exécution complète sur l’AVD dédié hors ligne a donné [29/33 tests réussis, dont 4/7 profils S12](responsive-live-correction-acceptance.xml). Après analyse, `MusicSteps.kt` ne demande le défilement du lecteur que s’il existe un parent défilable ; les assertions de visibilité et de découpe sont conservées. S06 vérifie l’ordre et les exclusions dans la section « À venir » et vérifie séparément le morceau courant. La préparation S12 rapporte désormais le profil réel et les réglages `wm` si la configuration attendue n’est pas atteinte. Aucun changement de code produit dans cette reprise. `:music:assembleDebugAndroidTest` : BUILD SUCCESSFUL.

À la relance suivante, la garde mémoire a arrêté `monorepo-001-test` au démarrage (393 Mio de swap libre) avant toute installation ou exécution de test. L’arrêt du seul QEMU de test a été vérifié ; `android-dev` n’a pas été utilisé. Les quatre cas ciblés puis la suite complète restent à rejouer.
