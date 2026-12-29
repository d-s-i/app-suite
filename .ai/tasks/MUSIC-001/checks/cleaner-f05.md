# MUSIC-001-F05 — Cleaner : PASS, CRAP combiné ≤ 6

## Revalidation après les correctifs S16 et S23

`MainActivity.kt` sépare le choix de la position affichée du cycle de vie du rafraîchissement. `MusicPlaybackService.kt` isole la vérification du livre et de sa timeline avant lecture de la position. La cadence, la sauvegarde et les critères n’ont pas changé. Aucun test modifié par Cleaner.

La [campagne initiale](cleaner-f05-postfix-full.log) a fait **72/74** (AndroidAddedDateTest et S12 profil 3), puis les deux cas ont passé en [relance ciblée](cleaner-f05-postfix-retry.log). Le [CRAP initial](cleaner-f05-postfix-crap.edn) mesurait `rememberBookReadingPosition` à **9,0001** et `liveBookReadingPosition` à **7,0827**. Après refactoring : [JVM, lint et builds](cleaner-f05-postfix-final-build.log) réussis ; [suite Android complète](cleaner-f05-postfix-final-full.log) **74/74** sur l’AVD dédié hors ligne. [CRAP combiné frais](cleaner-f05-postfix-final-crap.edn) : **293 fonctions, maximum 6, aucune au-dessus de 6**, avec de nouveaux compteurs Android. Les deux fonctions sont désormais à **5,0007** et **5,0114** ; `audiobookTrackPosition` (S16) est à **4**.

[DRY](cleaner-f05-postfix-final-dry.log) sans candidat ; [scan](cleaner-f05-postfix-final-scan.log) sans mutants (157 sites dans le service). [UML](cleaner-f05-postfix-final-uml.log) a généré la couche qualité mais signale l’ancien membre `bookReadingPosition` : couche non entièrement vérifiée. Le [debug non instrumenté](cleaner-f05-postfix-final-debug.log) a été [installé en place](cleaner-f05-postfix-final-delivery.log) sur `android-dev` (`emulator-5554`), Flow lancé puis Calendar remis au premier plan. QA indépendante et Hardener ne sont pas clôturés par cette passe.

## Historique : validation finale sur le périmètre complet

[CRAP JVM + Android](cleaner-f05-finalgate-crap.log), [valeurs exactes](cleaner-f05-finalgate-crap.edn) : **287 fonctions mesurées, maximum 6, aucune au-dessus de 6**, sur toute la production de Flow et le sélecteur partagé `SuiteWheelPicker.kt`. Aucun nouveau filtre ni aucune exclusion. La [première campagne de régression complète](cleaner-f05-global-full.log) a étendu la couverture à F01–F05 et aux tests Android existants ; les [résultats intermédiaires](cleaner-f05-global-crap.edn) restent historiques.

- `MusicFolder.kt` sépare compatibilité Android, lecture MediaStore et gestion des erreurs attendues. `MediaStoreDateLookupTest.kt` vérifie les quatre exceptions tolérées, l’absence de date et la propagation d’une exception inattendue. `withOptionalMediaStoreDate` : CRAP **5**, couverture **100 %**.
- `AudiobookPlayerScreen.kt`, `AudiobookCatalog.kt`, `MusicPlaybackService.kt`, `MusicLibraryAccess.kt` et `LibrarySort.kt` séparent les choix de présentation, de métadonnées, de reprise, de cache et de tri de leurs appelants. `SuiteWheelPicker.kt` regroupe l’alignement et le retrait du libellé et isole le dessin de l’indicateur ; pas de changement de geste, d’API ou de données. Le sélecteur passe de **7,1584 à 5,0047**. Aucun scénario ni résultat attendu existant modifié.
- [Builds et JVM des trois apps](cleaner-f05-ceiling-build-retry.log), [build final et lint Flow](cleaner-f05-finalgate-build.log) : **49 Flow, 33 Audiobook, 164 Calendar**. [Deux tests MediaStore ciblés](cleaner-f05-finalgate-target.log), [74/74 essais Android Flow](cleaner-f05-finalgate-full.log), [6/6 régressions Audiobook](cleaner-f05-ceiling-audiobook.log) et [2/2 Calendar](cleaner-f05-ceiling-calendar.log) sur `monorepo-001-test` hors ligne. Les tests des deux consommateurs partagés ont utilisé la révision finale du sélecteur ; l’itération suivante ne concernait que Flow.
- La [baseline](cleaner-f05-global-baseline.log) a rencontré le garde ADB faute d’AVD de test démarré. L’[échec D8](cleaner-f05-global-build.log) a été résolu par un tas Gradle de 1,5 Gio ; le [lint intermédiaire](cleaner-f05-ceiling-build.log) a exigé l’annotation API 29 sur la fonction extraite, sans retirer le garde d’exécution.
- [DRY](cleaner-f05-finalgate-dry.log) sans candidat ; [scan](cleaner-f05-finalgate-scan.log) sans exécution de mutants (148 sites dans le service) ; [UML](cleaner-f05-finalgate-uml.log) actualisé.
- [APK debug Flow non instrumenté](cleaner-f05-finalgate-debug.log) [installé en place](cleaner-f05-finalgate-delivery.log) sur `android-dev` (`emulator-5554`). Flow a démarré avant le retour de Calendar au premier plan. Pas de QA indépendante ni de publication ; Hardener non exécuté.

## Historique : redémarrage d’un morceau terminé via MediaSession


`MusicSteps.kt` et `MusicMediaSessionTest.kt` ajoutent un test : un morceau isolé atteint `STATE_ENDED`, puis la commande Lecture du `MediaController` redémarre le même morceau près du début. La préparation accélère la fin par un seek ; elle ne remplace pas la commande média testée. Aucun changement de production, de scénario ni d’attente existante.

[Baseline](cleaner-f05-restart-baseline.log) : garde ADB, AVD dédié absent. [JVM, lint et builds](cleaner-f05-restart-build.log) : PASS (49 tests JVM). Sur `monorepo-001-test` hors ligne : [tests ciblés](cleaner-f05-restart-target.log) **2/2**, [suite F05 instrumentée](cleaner-f05-restart-full.log) **36/36**. `android-dev` (`emulator-5554`) restauré avec Calendar au premier plan ; APK de production inchangé depuis la livraison précédente.

[CRAP combiné frais](cleaner-f05-restart-crap.log) : **14/276 au-dessus de 6**, maximum **30** (`acceptFolder`, historique et non exercé). Le callback `onCreate.onPlaybackStateChanged` passe de **8,5133 à 6** ; `restartSelectedMusic` de **6 à 2,0023**. `applyMusic` baisse à **6,0334** (CC 6, couverture 90,24 %), toujours au-dessus du seuil malgré l’affichage arrondi à 6,0. Cibler les commandes encore non exercées, notamment la pause depuis l’interface (distincte de la pause MediaSession). DRY sans candidat, scan sans exécution de mutants (145 sites dans le service), couche qualité UML rafraîchie. Cleaner reste **REVISE**.

## Effets des commandes Musique

`MusicPlaybackService.kt` sépare l’application des commandes des effets propres à la reprise et au redémarrage, sans changer l’ordre des appels ni le lecteur. `MusicSteps.kt` et `MusicMediaSessionTest.kt` vérifient par le `MediaController` Android que la musique s’arrête sur pause puis reprend sa progression. Aucun scénario ni assertion existante modifié.

[Baseline](cleaner-f05-transport-baseline.log) : garde ADB, AVD dédié absent. [JVM, lint et builds](cleaner-f05-transport-build.log) : PASS (49 tests JVM). Sur `monorepo-001-test` hors ligne, [test ciblé](cleaner-f05-transport-target.log) **1/1**, [suite F05 instrumentée](cleaner-f05-transport-full.log) **35/35**. [Debug normal](cleaner-f05-transport-debug.log) [installé en place](cleaner-f05-transport-delivery.log) sur `android-dev` (`emulator-5554`), Flow lancé puis Calendar remis au premier plan.

[CRAP combiné frais](cleaner-f05-transport-crap.log) : **15/276 au-dessus de 6**, maximum **30** (`acceptFolder`, préexistant et non exercé). `applyMusic` **23,5 → 6,2** (CC 6, couverture 82,9 %), `resumeMusicFromSession` **20 → 4,2**, `playSelectedMusic` **4,4** et `restartSelectedMusic` **6,0** (0 %). La reprise est exercée, mais il reste à couvrir le redémarrage et les chemins de commande non exercés avant de conclure sur `applyMusic`. DRY sans candidat, scan sans exécution de mutants (145 sites dans le service, contre 144), UML actualisé. Le service demeure le point de coordination du lecteur unique ; pas de nouvelle séparation architecturale dans cette passe. Cleaner reste **REVISE**.

## Nettoyage local de FlowShell et de la position de lecture

`MainActivity.kt` choisit les deux onglets par une condition directe : le rapport de référence associait la branche manquante de `FlowShell` au `when` exhaustif sur l’énumération (ligne 136 avant modification), pas à un profil téléphone manquant. `BookReadingView` délègue le choix de la position et la construction de la progression initiale à des fonctions locales. Aucun test, scénario ni résultat attendu modifié.

La [commande initiale](cleaner-f05-reader-baseline.log) s’est arrêtée au garde ADB (AVD dédié absent), avant instrumentation. [Tests JVM, lint et builds](cleaner-f05-reader-build.log) : PASS ; [suite instrumentée F05](cleaner-f05-reader-full.log) : **34/34** sur `monorepo-001-test` hors ligne. Le [debug non instrumenté](cleaner-f05-reader-debug.log) a été [installé en place](cleaner-f05-reader-delivery.log) sur `android-dev` (`emulator-5554`) ; Flow a démarré puis Calendar a été remis au premier plan.

[CRAP combiné frais](cleaner-f05-reader-crap.log) : **16/274 au-dessus de 6**, maximum **30**. `FlowShell` **6,0021 → 5** et `BookReadingView` **8 → 6** ; les deux fonctions extraites sont mesurées à **3 et 1**. DRY sans candidat, scan sans mutants (144 sites dans le service), couche qualité UML rafraîchie. Les risques restants comprennent `applyMusic` (**23,5**, CC 9, 43,7 %), `AudiobookPlayerScreen` (**7**, CC 7, 100 %) et `SuiteWheelPicker` (**7,2**, CC 7, 85,2 %). Le maximum sur `acceptFolder` est historique et non exercé ici. Cleaner reste **REVISE** ; aucune QA indépendante.

## Revalidation complète après synchronisation S21

Sur `monorepo-001-test` hors ligne, [S20 seul](cleaner-f05-s20-target.log) passe **1/1** : le délai DocumentsUI n’est pas reproduit. La [suite instrumentée complète](cleaner-f05-s20-full.log) passe **34/34**, dont les sept profils S21. [Tests JVM et builds](cleaner-f05-s20-build.log) : PASS. Aucun changement de code pendant cette revalidation. `android-dev` (`emulator-5554`) restauré avec Calendar au premier plan, APK inchangé.

[CRAP combiné frais](cleaner-f05-s20-crap.log) : **18/272 au-dessus de 6**, maximum **30** ; `FlowShell` reste à **6,0021**. DRY sans candidat, scan sans mutants (144 sites dans le service), couche qualité UML rafraîchie. Cleaner reste **REVISE**.

## Diagnostic et synchronisation S21

Sur `monorepo-001-test` hors ligne, [la campagne ciblée S13–S21](cleaner-f05-s21-android.log) a reproduit trois échecs S21 : le nœud de la vraie couverture n’était pas encore disponible. `AudiobookCover` décode l’image sur IO et utilise un tag différent pour la couverture générique. `MusicSteps.kt` attend désormais le nœud de la vraie couverture (maximum 5 s) avant de défiler et de vérifier sa visibilité. Le substitut n’est pas accepté et aucun scénario ni code de production ne change.

[Après synchronisation](cleaner-f05-s21-sync-android.log), **S21 passe sur les sept profils** ; résultat ciblé global **17/18**, S20 ayant expiré à l’ouverture du sélecteur système DocumentsUI. La suite intégrale et le CRAP n’ont pas été relancés pour ce diagnostic ciblé ; les mesures précédentes restent identifiées comme historiques. `android-dev` restauré avec Calendar, sans nouvelle installation. Cleaner reste **REVISE**.

## Séparation approuvée du rendu des onglets

`MainActivity.kt` garde la coordination et les effets ; `FlowShell` ne reçoit que les contenus et la sélection d’onglet. La priorité du lecteur, la position du mini-lecteur et la fermeture des panneaux ne changent pas. Aucun test ni scénario modifié.

[Build, JVM et lint](architect-f05-shell-build.log) : PASS. [Campagne instrumentée sur l’AVD dédié](architect-f05-shell-android.log) : **31/34**. Les trois profils S21 ont échoué sur la visibilité de la couverture, puis [réussi en relance ciblée](architect-f05-shell-s21-retry.log) sur le même APK. La cause n’est pas établie. Les huit S23 passent ; [les deux vitesses rapides](architect-f05-shell-s23.log) restent à la borne basse. Le [debug non instrumenté](architect-f05-shell-debug.log) a été [installé en place](architect-f05-shell-delivery.log) sur `android-dev` (`emulator-5554`) ; Flow a démarré, puis Calendar a été remis au premier plan.

[CRAP frais JVM + Android](architect-f05-shell-crap.log) : **18/272 au-dessus de 6**, maximum **30**. `MusicScreen` passe de **10 à 5** ; `FlowShell` est à **6,0021** dans le [rapport EDN](architect-f05-shell-crap.edn) (CC 6, couverture 96,1 %), malgré l’affichage arrondi à 6,0. Cibler la couverture manquante après diagnostic S21. DRY sans candidat, 144 sites dans le service, aucun mutant exécuté ; UML actualisé. Cleaner reste **REVISE**.

## Erreurs de scan et état MediaSession

`AudiobookLibraryAccess.kt` simplifie la distinction entre accès refusé et échec d’actualisation, avec deux tests JVM dans `AudiobookScanFailureTest.kt`. `MusicSessionControls.kt` sépare le choix de l’état de sa sérialisation pour Android. Aucun scénario ni résultat attendu existant modifié.

[Baseline](cleaner-f05-errors-baseline.log) : tests JVM exécutés par Gradle, acceptation arrêtée au garde ADB (AVD dédié absent). [Vérification finale](cleaner-f05-errors-build.log) : **49 tests JVM**, lint et builds debug réussis. Sur l’AVD de test hors ligne, [33/34 essais instrumentés](cleaner-f05-errors-android.log) : S23 à 2× a affiché **117 s** au lieu des **120 s ±2 s** attendues, avec deux passages en buffering de 100 et 298 ms. La [relance ciblée](cleaner-f05-errors-s23-retry.log) passe sur les mêmes APK ; ces traces ne suffisent pas à établir la cause de l’écart. La suite complète n’est pas déclarée verte. `android-dev` (`emulator-5554`) restauré avec Calendar ; APK installé inchangé.

[CRAP combiné frais](cleaner-f05-errors-crap.log), basé sur la suite instrumentée à 33/34 : **18/271 au-dessus de 6**, maximum **30**. `scanFailureMessage` **12 → 2**, `playbackState` **7 → 2**, `sessionState` **6**, tous à 100 % dans ce rapport. DRY sans candidat, scan sans mutants (144 sites dans `MusicPlaybackService.kt`), couche qualité UML actualisée. `MusicScreen` (**10**, 100 %) reste un point de découpage du rendu ; le maximum concerne `acceptFolder`, historique et non exercé ici. Cleaner reste **REVISE**.

## Cohésion locale : scan, vue vide et session

`AudiobookLibraryAccess.kt` distingue le scan, son annulation et sa présentation ; `AudiobookScreens.kt` isole le choix du message de la vue vide ; `MusicSessionControls.kt` sépare la construction de l’état de lecture de sa publication. Aucun scénario ni test modifié.

La [commande initiale](cleaner-f05-cohesion-baseline.log) s’arrête au garde ADB (AVD dédié absent). Une [première instrumentation](cleaner-f05-cohesion-android.log) a été interrompue : [un ANR de SystemUI](cleaner-f05-cohesion-avd.log) gardait le focus devant DocumentsUI. Après redémarrage du seul AVD de test, [S13 et MediaSession](cleaner-f05-cohesion-target.log) passent (2/2), puis la [suite instrumentée](cleaner-f05-cohesion-android-retry.log) passe **34/34** sur les mêmes APK. [Tests JVM, lint et builds](cleaner-f05-cohesion-build.log) : PASS. S23 reste à la borne basse pour les deux vitesses rapides. Le [debug non instrumenté](cleaner-f05-cohesion-debug.log) a été [installé en place](cleaner-f05-cohesion-delivery.log) sur `android-dev` (`emulator-5554`) ; Flow a démarré, puis Calendar a été remis au premier plan. Pas de QA indépendante ni de publication.

[CRAP frais JVM + Android](cleaner-f05-cohesion-crap.log) : **20/270 au-dessus de 6**, maximum **30** (`acceptFolder`, historique et non exercé ici). `rememberAudiobookLibrary` **9 → 6**, `EmptyAudiobookLibrary` **8,2 → 3,2**, `update` **8 → 2**. La nouvelle construction `playbackState` reste à **7** (100 %), et la nouvelle fonction `scanFailureMessage` est à **12** (0 %) : vérifier les deux chemins d’erreur du scan et simplifier la construction de l’état avant une nouvelle passe. `MusicScreen` (**10**, 100 %) et `applyMusic` (**23,5**, 43,7 %) restent concernés par le découpage du rendu et des effets. DRY sans candidat, scan sans mutants (144 sites dans le service), couche qualité UML actualisée. Cleaner reste **REVISE**.

## Diagnostic S23 — échecs non reproduits

`MusicSteps.kt` ajoute des traces de position, vitesse et transitions du lecteur, sans modifier la mesure sur 60 secondes ni la tolérance de ±2 secondes. Aucun changement de production. [Build et tests JVM](cleaner-f05-s23-build.log) : PASS. [Campagne instrumentée complète](cleaner-f05-s23-android.log) sur l’AVD dédié hors ligne : **34/34**. Les vitesses 1,75× et 2× donnent respectivement 103 s et 118 s pour 105 s et 120 s attendues, soit exactement la borne basse. Les [traces](cleaner-f05-s23-trace.log) confirment les vitesses appliquées et montrent deux passages en buffering de 22 à 26 ms par profil rapide ; elles n’établissent pas la cause des échecs précédents. `android-dev` restauré avec Calendar, sans installation.

[CRAP frais JVM + Android](cleaner-f05-s23-crap.log) inchangé : **21/266 au-dessus de 6**, maximum **30**. DRY sans candidat, scan sans mutants (144 sites dans le service), couche qualité UML rafraîchie. Cleaner reste **REVISE**.

## Vérification des callbacks MediaSession et simplification des replis

`MusicPlaybackService.kt` réutilise la même résolution de chapitre pour la navigation et la progression, sans relire la position du lecteur pour retrouver son identifiant. `AudiobookRules.kt` mutualise la condition de fin entre reprise et déplacement. `MusicSteps.kt` et `AudiobookLibraryPlaybackTest.kt` ajoutent un test Android qui récupère le jeton de la notification et pilote le vrai `MediaController`, sans changer les assertions existantes.

[Build, lint et JVM](cleaner-f05-session-build.log) : PASS (47 tests JVM). [Test MediaSession ciblé](cleaner-f05-session-target.log) : 1/1. [Campagne instrumentée finale](cleaner-f05-session-android.log) sur `monorepo-001-test` hors ligne : **32/34**, dont les deux tests de commandes média réussis. S23 profils 7 et 8 échouent sur la position observée ; [relance ciblée](cleaner-f05-session-s23-retry.log) **2/2** sur le même APK, sans annuler l’échec en suite. Cause non établie. `android-dev` restauré avec Calendar au premier plan, APK inchangé depuis la livraison Architect.

[CRAP frais JVM + Android](cleaner-f05-session-crap.log), basé sur la suite à 32/34 : **21/266 au-dessus de 6**, maximum **30**. `navigateBookChapter` **8,6 → 4,0**, `resumeBook` **6,4 → 4,6**, `seekBook` **6,2 → 5,0**. DRY sans candidat, scan sans mutants (144 sites dans le service), couche qualité UML actualisée. Cleaner reste **REVISE**.

## Vérification des actions média du service

Ajout d’un test Android qui envoie au service les mêmes actions Intent que les boutons de notification : pause, chapitre suivant, chapitre précédent, reprise. Il vérifie le changement de chapitre sans reprise involontaire. Aucun changement de production ni d’attente existante. Ce test n’exerce ni le rendu de la notification ni les callbacks `MediaSession` du système.

La [commande d’acceptation initiale](cleaner-f05-media-baseline.log) s’est arrêtée sur le garde ADB, l’AVD de test n’étant pas démarré. Après démarrage du seul AVD de test vérifié et hors ligne : [test ciblé](cleaner-f05-media-target.log) **1/1**, [campagne complète instrumentée](cleaner-f05-media-android.log) **33/33**, [build et JVM](cleaner-f05-media-build.log) **47 tests JVM**. `android-dev` (`emulator-5554`) restauré avec Calendar au premier plan, APK inchangé.

[CRAP combiné frais](cleaner-f05-media-crap.log) : **24/264 au-dessus de 6**, maximum **30** (`acceptFolder`, historique, 0 % sur cette campagne). `navigateBookChapter` passe de **42 à 8,6** (58,2 %), `resumeBook` de **30 à 6,4** (61,8 %). Les cas de repli du chapitre et de reprise restent à exercer ou à simplifier localement. `MusicScreen` reste à **10** et `rememberAudiobookLibrary` à **9**, tous deux à 100 % : tester davantage ne suffira pas. DRY sans candidat, scan sans mutants (152 sites dans le service), couche qualité UML rafraîchie. Verdict **REVISE**.

## Vérification après la séparation Architect approuvée

La [séparation de la navigation et du routage média](architect-f05.md) a été suivie d’une mesure fraîche sur les nouvelles sources : [CRAP combiné](cleaner-f05-post-architect-crap.log) **24/264 au-dessus de 6**, maximum **42**. DRY sans candidat, scan sans mutants (152 sites dans le service), couche qualité UML rafraîchie. Les 47 tests JVM et les 32 essais instrumentés passent. Le routeur est couvert par des tests JVM ; les commandes via le système Android restent non vérifiées. Le verdict Cleaner reste **REVISE**.

## Historique : en-tête et autorisation de la bibliothèque

`AudiobookScreens.kt` isole l’en-tête et ses messages du rendu de la liste. `AudiobookLibraryAccess.kt` isole la validation et la persistance du droit SAF de l’orchestration Compose : le scan ne redémarre qu’après une autorisation réussie. Aucun test ni résultat attendu changé.

[Baseline](cleaner-f05-batch-baseline.log) : le garde ADB s’est arrêté avant instrumentation, le port de l’AVD de test étant absent. [Build final](cleaner-f05-batch-build.log) : tests JVM Music, lint et APK debug OK. Une seule [campagne finale instrumentée](cleaner-f05-batch-android.log) sur `monorepo-001-test` hors ligne : **32/32**, y compris les trois S16. La cause des échecs S16 historiques n’est pas établie. `android-dev` restauré avec Calendar au premier plan, sans installation ni fixture.

[CRAP JVM + Android](cleaner-f05-batch-crap.log) : **27/258 au-dessus de 6**, maximum **42**, sélecteur partagé inclus. `AudiobookLibraryScreen` **8 → 6**, `rememberAudiobookLibrary` **10 → 9**, nouvelles fonctions `AudiobookLibraryHeading` **3,2** et `authorizeAudiobookRoot` **3,1**. Le composable de bibliothèque à 9 est entièrement couvert : la part restante relève de la séparation de la coordination du scan et de son état Compose. `EmptyAudiobookLibrary` (8,2) et `SuiteWheelPicker` (7,2) restent candidats à une simplification locale ; aucun changement de `:design` dans cette passe. `MusicScreen` (12) et `MusicSessionControls.update` (8) sont entièrement couverts ; `navigateBookChapter` (42) ne l’est pas dans la campagne. L’approbation Architect reste nécessaire pour revoir ces responsabilités sans ajouter de service ni de lecteur. DRY sans candidat, scan sans mutants (155 sites dans le service), couche qualité UML rafraîchie.

## Historique : découpage local des cartes de bibliothèque

`AudiobookScreens.kt` sépare l’affichage de la progression de l’action de lecture rapide dans la carte, sans changer l’arbre des commandes, les libellés, les tags ou les callbacks. Aucun test modifié. [Build](cleaner-f05-card-build.log) : tests JVM Music, lint et deux APK debug OK. Le [garde de la commande d’acceptation initiale](cleaner-f05-card-baseline.log) a refusé le port absent, avant tout test. Après démarrage du seul AVD de test vérifié et hors ligne, [la campagne instrumentée](cleaner-f05-card-android.log) a fait **31/32** : S16 « En cours » comptait deux cartes au lieu d’une, à la différence de l’échec « Terminés » de la campagne précédente. [Les trois profils S16 relancés seuls](cleaner-f05-card-s16-retry.log) passent ; la cause reste non établie et la suite n’est pas déclarée verte.

[CRAP JVM + Android sur ce build](cleaner-f05-card-crap.log) : **28/256 au-dessus de 6**, maximum **42**, avec les compteurs de la suite à 31/32. `AudiobookBookCard` passe de **10 à 1** ; `AudiobookCardProgress` est à **5**, `AudiobookQuickPlayback` à **6**, les trois à 100 % mesurés. DRY sans candidat, scan sans mutants (48 sites dans `AudiobookScreens.kt` et 155 dans `MusicPlaybackService.kt`), couche UML actualisée. `android-dev` restauré avec Calendar au premier plan, sans installation ni fixture. Aucun changement de rôle ni d’état de feature.

## Historique : règle de réutilisation des métadonnées

`AudiobookRules.kt` sépare la fiabilité des valeurs remontées par SAF de leur comparaison avec le cache. Deux tests JVM exercent les valeurs absentes ou sentinelles, la taille zéro, le renommage, le changement de taille et la réapparition. Aucune attente Gherkin ni procédure QA modifiée. [Build](cleaner-f05-cache-build.log) : **44 tests JVM Music**, lint et deux APK debug OK.

La [commande d’acceptation initiale](cleaner-f05-cache-baseline.log) s’est arrêtée sur le garde ADB (port du test absent, erreur reproduite ; aucun test alors exécuté). Après arrêt temporaire de `android-dev`, le seul AVD connecté a été vérifié (`monorepo-001-test`, mode avion, sans Play Services). La [campagne instrumentée sur le nouveau code](cleaner-f05-cache-android.log) a donné **31/32** : S16 (profil « Terminés ») n’a pas affiché Arrivée à l’assertion. [Le même cas seul](cleaner-f05-cache-s16-retry.log) a ensuite passé sur le même APK, sans modification. La cause n’est pas établie ; ce résultat n’annule pas l’échec en suite. `android-dev` a été remis en service avec Calendar au premier plan ; aucune installation ni fixture sur cet AVD.

[CRAP frais JVM + Android](cleaner-f05-cache-crap.log), y compris le sélecteur partagé : **29/254 au-dessus de 6**, maximum **42**. La mesure utilise les compteurs produits par la campagne Android à 31/32, pas des compteurs historiques ni ceux de la relance isolée. `isUnchangedAudioDocument` passe de **8,1 à 5**, et `hasReliableMetadataStamp` mesure **4**, toutes deux couvertes à 100 % dans le rapport. DRY sans candidat, scan sans mutants (77 sites dans les règles et 155 dans le service), couche qualité UML rafraîchie. Les demandes Architect sous « Décision suivante » restent ouvertes ; côté Cleaner, le sélecteur reste à **7,2** et S16 demande un diagnostic en campagne complète avant une validation.

## Historique : mesure du sélecteur partagé

Sans changement des sources de production, le rapport JaCoCo a été régénéré en ajoutant les classes originales `:design` et leurs sources au rapport `:music:coverage` via un init script temporaire. Cette mesure relit les compteurs JVM et Android de la campagne finale ci-dessous ; ce n’est pas une nouvelle campagne Android. Le [rapport canonique](cleaner-f05-with-picker-crap.log) mesure Music et `SuiteWheelPicker.kt` : **30/253 au-dessus de 6, maximum 42**. Le composable `SuiteWheelPicker` mesure **7,2** (CC 7, couverture 85,2 %) ; les quatre autres entrées du fichier passent. Pas de mesure de l’ensemble de `:design` ni de nouvelle validation du consommateur Audiobook. Pour le sélecteur, la correction locale à vérifier est d’isoler la présentation du déclencheur du popup de sa gestion de geste et de sémantique, sans changer l’API ; toute modification du composant demande de revalider ses consommateurs.

DRY sans candidat et scan sans mutants à nouveau ; couche UML actualisée. Aucun code ni test changé dans ce complément. Le statut et l’escalade sur la navigation et la session restent inchangés.

## Reprise : Android vérifié, CRAP encore hors seuil

`android-dev` a été arrêté temporairement, puis `monorepo-001-test` identifié comme seul AVD AOSP connecté, hors ligne et sans Play Services. Le [premier passage instrumenté](cleaner-f05-combined-android.log) a réussi 32/32 essais. Après extraction de la vue vide `EmptyAudiobookLibrary` dans `AudiobookScreens.kt` (mêmes messages, filtres et actions), une nouvelle campagne [sur le code final](cleaner-f05-combined-final-android.log) a réussi **32/32** : 29 cas F05, 2 tests de survol/focus et lecture rapide. Le redémarrage S24 en développement reste le substitut documenté. Aucun Gherkin ni test attendu modifié.

La couverture finale fusionne les exécutions JVM et le fichier Android frais `cleaner_f05_final.ec` via les init scripts temporaires F04. Le [CRAP canonique Music final](cleaner-f05-combined-final-crap.log) est complet (sortie 2) : **29/248 entrées au-dessus de 6, max 42**. Avant extraction, [28/247, max 42](cleaner-f05-combined-crap.log). `AudiobookLibraryScreen` a baissé de CC/CRAP **14 → 8** (100 % sur les deux mesures), et la vue vide mesure CC 7, couverture combinée 70,6 %, CRAP **8,2**. Aucune exclusion ni réutilisation d'anciens compteurs. [Détail fonctionnel complet](cleaner-f05-combined-final-crap.edn). `SuiteWheelPicker` conserve la mesure JVM antérieure **56**, CC 7 : la fusion Music mesure `:music`, pas le composant partagé. Aucune validation combinée annoncée pour celui-ci.

`dryer` n’a trouvé aucun candidat ; `mutate --scan` n’a lancé aucun mutant (155 sites dans `MusicPlaybackService.kt`). `uml` a régénéré le diagramme et `uml-quality` a rafraîchi sa couche qualité après la mesure. `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` non instrumentés et `git diff --check` : PASS. AVD de test arrêté ; `android-dev` (`emulator-5554`) relancé avec Calendar au premier plan, données et APK déjà installé inchangés. Pas de QA indépendante ni de publication.

### Décision suivante

- **Navigation et état de bibliothèque :** `MusicScreen` 12, `rememberAudiobookLibrary` 10, `AudiobookBookCard` 10, `AudiobookLibraryScreen` et `BookReadingView` 8, `AudiobookPlayerScreen` 7. Leurs couvertures combinées sont déjà proches de 100 %. Côté architecture, la plus petite séparation proposée est d’isoler l’état de navigation et l’orchestration écran/lecture de la composition qui dessine chaque section.
- **Session de lecture :** `applyMusic` 23,5 (CC 9, 43,7 %), `control` 12 (CC 3, 0 %) et `MusicSessionControls.update` 8 (CC 8, 100 %). Isoler l’interprétation des commandes et l’état de notification par source de la coordination Android, en gardant un seul service et un seul lecteur. Les chemins `navigateBookChapter` 42, `controlBook`/`controlMusic`/`resumeBook` 30 et `resumeMusicFromSession` 20 ont 0 % sur cette suite instrumentée ; ils demandent également des essais des commandes réelles, pas des exclusions. `seekBook` et `loadBookTarget` sont à 6,2. Les fonctions de branchement existantes telles que `MusicDocument.readAndroidAddedAt` (11,1) et `LibrarySort.order` (6,6) restent visibles dans le rapport complet et ne sont pas attribuées à l'extraction de la vue vide.
- **À confirmer sous Architect :** cette séparation ciblée avant une nouvelle passe Cleaner. Toute modification nécessitera une nouvelle mesure ; pas de transfert automatique de ce verdict.

---

## Historique : première passe JVM

## Changements

- `MainActivity.kt` / `AudiobookLibraryAccess.kt` : extraction du sélecteur SAF et du scan incrémental vers un composable dédié, sans changer l’autorisation ni le déclenchement.
- `AudiobookScreens.kt` / `AudiobookPlayerScreen.kt` : séparation de la bibliothèque et du lecteur, sans changement de rendu ou d’interaction.
- `MusicPlaybackService.kt` : séparation des commandes et mises à jour média selon la source active ; factorisation de la sauvegarde d’une cible de lecture et du détachement de la notification en pause.
- `AudiobookRules.kt` / `AudiobookRulesTest.kt` : décision de reprise isolée et vérifiée pour un livre neuf, une position choisie avant lecture, une écoute commencée et un livre terminé. Aucun scénario ni seuil modifié.

## Résultats

- JVM et build : 42 tests Music, 33 Audiobook, 164 Calendar ; lint Music et APK debug/Android-test compilés. [Baseline JVM](cleaner-f05-jvm-baseline.log), [build final](cleaner-f05-build-final.log), `git diff --check` PASS.
- CRAP canonique JVM Music, [avant](cleaner-f05-crap-baseline.log) et [après](cleaner-f05-crap-final.log) : seuil 6, sortie 2, max **462 → 210**, 82/237 puis 88/247 fonctions au-dessus du seuil. Les extractions augmentent le nombre de fonctions mesurées ; le nombre de violations n’a pas diminué. `MusicScreen` 462 → 156, `control` 210 → 12, `updateControls` 156 → 12, `startBook` 72 → 42, `audiobookOpeningTarget` 3 à 100 % JVM. Le [rapport EDN](cleaner-f05-crap-final.edn) liste toutes les entrées. `SuiteWheelPicker` mesuré séparément avec `:audiobook:coverage` : CC 7, couverture JVM 0 %, CRAP 56, [sortie 2](cleaner-f05-crap-shared.log). Les chemins UI/Android à 0 % sont des compteurs JVM, pas des résultats de couverture combinée.
- [DRY](cleaner-f05-dry.log) : aucun candidat. [Scan](cleaner-f05-scan.log) : aucun mutant exécuté ; `AudiobookScreens.kt` 105 sites avant → 48 pour la bibliothèque et 57 pour le lecteur ; `MusicPlaybackService.kt` 168 → 155. Le service reste une zone à examiner avant Hardener. [UML](cleaner-f05-uml.log) : couche qualité écrite, mais diagramme non régénéré et membre inconnu ; overlay non validé.
- Acceptance Android avant et après : le garde `:music:verifyMusicAcceptanceDevice` rejette le lancement, `monorepo-001-test` étant absent. Seul `android-dev` est actif ; swap sous 200 Mio à la dernière vérification, pas de deuxième AVD démarré. [Baseline](cleaner-f05-android-baseline.log), [reproduction finale](cleaner-f05-android-final.log). Aucun scénario produit exécuté sur la révision Cleaner, aucune installation sur `android-dev`. Les 29+2 réussites du Coder restent historiques.

## Suite proposée

Confirmer l’arrêt temporaire d’`android-dev` pour utiliser le seul AVD de test hors ligne et rejouer F05 ainsi que la mesure JaCoCo JVM+Android déjà approuvée (scripts d’instrumentation et de fusion F04 retrouvés). Ne pas réutiliser ses anciens compteurs. Après mesure combinée fraîche, examiner `AudiobookLibraryScreen` (CC 14, CRAP JVM 210), `MusicScreen` (CC 12, 156), `rememberAudiobookLibrary` / `AudiobookBookCard` (CC 10, 110), `applyMusic` (CC 9, 90), `BookReadingView` / `MusicSessionControls.update` (CC 8, 72) et `AudiobookPlayerScreen` / `SuiteWheelPicker` (CC 7, 56). Au seuil 6, les CC > 6 ne peuvent pas passer par la couverture seule. Si ces violations nécessitent une décomposition de la navigation ou du propriétaire de session, faire approuver cette séparation ciblée sous Architect, sans changer le service/lecteur unique. Les entrées historiques hors F05 telles que `MusicDocument.readAndroidAddedAt` (CRAP JVM 90) restent attribuées au périmètre antérieur, et n’ont pas été réécrites. Pas de PASS global ni de QA indépendante.
