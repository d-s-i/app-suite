# MUSIC-001-F04 — Comparaison directe avec Spotify Android

Spotify 9.2.10.3040, installé par Google Play, connecté sur Waydroid ; affichage portrait de référence à 540 × 960 px / 240 dpi. Streaming indisponible sur ce compte : Spotify affiche « Your current location doesn't match your profile ». Le profil n’a pas été modifié. Le parcours officiellement prévu pour quatre MP3 locaux synthétiques fonctionne.

| Action | Spotify Android observé | Music après révision |
| --- | --- | --- |
| Toucher une piste locale | Lecture immédiate, reste dans la liste ; mini-lecteur avec progression | Même enchaînement, vérifié manuellement sur Waydroid |
| Toucher le mini-lecteur | Lecteur dédié, visuel carré, titre, ligne de progression, transport centré, file en bas à droite | Même parcours et ordre des éléments, palette/composants d’`app-suite` |
| Ouvrir la file depuis le lecteur | Panneau inférieur arrondi, lecteur assombri derrière, morceau courant et ses commandes séparés des titres à venir | Overlay et hiérarchie observés sur Waydroid ; le comportement reste celui de la file manuelle Music |
| Menu `…` et réorganisation | L’action d’ajout en file a été observée et exécutée ; la comparaison du déplacement n’est pas concluante (le titre a changé pendant le geste) | Ajout et poignées existants ; le menu `…` demeure compact plutôt que le panneau Spotify ; le glisser-déposer et les gestes d’expansion/repli ne sont pas déclarés équivalents |

Modifications dans `MainActivity.kt`, `NowPlayingView.kt`, `QueueView.kt` et `MusicSteps.kt` ; le pas d’acceptation vérifie désormais le démarrage effectif au toucher, sans modifier le Gherkin ni changer la politique d’enchaînement. Aucun ajout du streaming, minuteur, partage, diffusion ou playlists.

- `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS (suite JVM, lint, APK et compilation des 18 cas instrumentés).
- APK debug mis à jour sur Waydroid ; vérification manuelle de l’ouverture de Music, du démarrage à la sélection, du mini-lecteur, du lecteur et du panneau de file. Pas de passage de la suite instrumentée sur Waydroid.
- Nouvelle régression AOSP non exécutée : environ 335 Mio de swap libre, sous la garde de 900 Mio. `android-dev` non démarré ni mis à jour pour cette révision. Ancien résultat 18/18 conservé comme historique de la version précédente.
- Restent : comparaison déterministe des gestes sur une file stable, régression AOSP, livraison à `android-dev`, QA indépendante. Le rendu ou les fonctions non approuvées de Spotify ne sont pas des obligations d’acceptation.

## Deuxième passe — panneaux et gestes

- `MusicPanel.kt` est partagé par les panneaux de Music : le menu `…` monte du bas avec la vignette du morceau et seulement les deux actions de file existantes. La file s’agrandit en glissant sa poignée vers le haut, se replie puis se ferme en glissant vers le bas. Le mini-lecteur reste au pied de la bibliothèque. Aucun asset Spotify ni nouvelle fonction de lecture.
- `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS, 12 tests JVM et APK des 18 cas instrumentés compilé. Les pas de test vérifient également le panneau d’actions et les gestes de la poignée, sans modifier le Gherkin.
- Nouvelle version installée sur Waydroid ; vérification manuelle du panneau `…`, de l’ajout de deux titres et de l’ouverture, l’expansion, le repli et la fermeture du panneau de file. Pas de nouvelle comparaison du glisser-déposer titre par titre dans Spotify, ni de parité pixel à pixel établie.
- Pas de régression AOSP ni de livraison à `android-dev` pour cette passe : environ 164 Mio de swap libre, sous la garde. Aucun essai QA indépendant.

## Troisième passe — parcours local

- Sur Spotify Android 9.2.10.3040 dans Waydroid, l’appui sur le mini-lecteur ouvre le lecteur et un glissement vers le bas sur le visuel ramène à la liste ; un glissement vers le haut depuis le mini-lecteur n’a pas ouvert le lecteur. L’ajout à la file affiche une confirmation avec un accès direct à la file.
- `NowPlayingView.kt`, `PlaybackModeControls.kt` et `MainActivity.kt` reproduisent le retour par glissement, placent aléatoire et répétition de part et d’autre de Lecture/Pause, et affichent « Ajouté à la file d’attente » avec « Ouvrir ». Seules les commandes du périmètre Music sont exposées. `MusicSteps.kt` couvre la confirmation, l’accès direct et le retour, sans modifier le Gherkin.
- `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS, suite JVM et compilation instrumentée. Installation en place sur Waydroid, puis observation du menu `…`, de la confirmation, des commandes du lecteur et du retour à la liste par glissement.
- AOSP et `android-dev` non relancés (64 Mio de swap libre, sous la garde de 900 Mio). Aucun verdict instrumenté sur cette révision, ni parité visuelle intégrale ni QA indépendante.

## Quatrième passe — commandes visuelles

Spotify Android sur Waydroid : contrôles par icônes dans le lecteur ; appuyer sur Répéter change son état directement, sans menu. La file présente des tuiles avec icône et libellé court. Les actions du menu `…` et le lien de la confirmation d’ajout restent textuels dans Spotify.

Music : accès à la file et commandes de mode par icônes dans la bibliothèque et le lecteur ; tuiles Aléatoire et Répéter dans la file. Le bouton Répéter parcourt les trois modes existants, avec indicateur `1` pour la chanson en cours. Les libellés complets restent accessibles aux lecteurs d’écran. L’ajout, la politique de file manuelle et les fonctions approuvées sont inchangés. `MusicSteps.kt` vérifie les descriptions accessibles, le cycle et l’absence de longs libellés affichés dans la file.

- `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS ; APK debug installé sur Waydroid. Vérification manuelle des icônes de la bibliothèque, du cycle des trois modes et des tuiles dans la file. Palette, pictogrammes et fichiers locaux restent propres à Music.
- Préparation AOSP non lancée : 117 Mio de swap libre, sous la garde. Pas de nouvelle livraison `android-dev` ni de QA indépendante. Le glisser-déposer différentiel exhaustif reste à terminer.

## Cinquième passe — aléatoire et transport

Spotify Android, local, mêmes fichiers Waydroid : l’aléatoire s’active avec des flèches croisées colorées et un point, sans changer le morceau courant ni lancer la lecture si elle est en pause. L’appui sur Suivant depuis une piste en pause a démarré la piste suivante ; Précédent près du début est revenu au titre antérieur ; après environ quatre secondes, il a repris le titre courant depuis zéro. Le seuil exact de Spotify n’a pas été mesuré.

`PlaybackModeControls.kt` et `ic_music_shuffle.xml` ajoutent les flèches croisées et l’indicateur de mode actif, sans reprendre de ressource Spotify. `NowPlayingView.kt`, `MainActivity.kt` et `PlaybackOrder.kt` câblent les commandes Précédent/Suivant : priorité à la file en avançant normalement, reprise de l’historique en revenant, seuil Music de trois secondes pour recommencer le titre, et Suivant explicite sort de la répétition du morceau sans désactiver son mode. L’aléatoire ne mélange pas la file manuelle et n’enchaîne pas de nouveau le titre courant lorsqu’une autre piste est disponible. Pas de Smart Shuffle ni de recommandations.

`:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS, 14 tests JVM dont deux nouveaux et instrumentation compilée. APK installé sur Waydroid ; observation du changement A → B → A et du point d’aléatoire actif sans changer immédiatement de titre. Passage AOSP et installation `android-dev` non tentés : environ 152 Mio de swap libre. Le test différentiel n’est pas exhaustif (notamment réordonnancement complet et seuil exact de Précédent) et n’est pas la QA indépendante.

## Sixième passe — survol souris

Sur Waydroid portrait, survol réel à la souris des commandes du lecteur Spotify : pas de rectangle de survol peint autour des icônes observées. Dans Music avant correction, le fond changeait notamment de `[30,29,38]` à `[39,38,47]` pour Aléatoire, de `[29,28,38]` à `[38,37,47]` pour Répéter et de `[28,27,36]` à `[37,36,45]` pour la file. Après installation, les trois échantillons restent inchangés au survol ; contrôle Lecture/Pause effectué aussi. Pas de parité complète du retour à l’appui ni de tous les éléments d’interface établie.

`MusicIconButton.kt` conserve le bouton partagé et sa cible, ajoute le pointeur main, filtre la peinture de survol et garde un retour à l’appui et au focus clavier. Le raccordement couvre les icônes de navigation, de transport, du mini-lecteur et de la file. Aucun changement de comportement de lecture ni du module partagé.

`:music:testDebugUnitTest :music:assembleDebug :music:assembleDebugAndroidTest` et `:music:lintDebug` : PASS après relance isolée ; premier build groupé interrompu par timeout au lint. APK debug installé sur Waydroid. AOSP et `android-dev` non lancés, 135 Mio de swap libre. QA indépendante non exécutée.

## Icônes Précédent / Suivant

Les flèches courbes ont été remplacées dans `PlaybackModeControls.kt` par un pictogramme de transport dessiné pour Music (`ic_music_next_track.xml`), triangle plein et barre verticale, reflété pour Précédent. Aucun changement de comportement ni de cible tactile. `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug` : PASS. APK installé sur Waydroid et les deux icônes observées dans le lecteur. AOSP et `android-dev` non lancés (145 Mio de swap libre).

## Retrait des modes dans la file

À la demande de l’utilisateur, Aléatoire et Répéter ont été retirés de la file d’attente seulement. S11 et la procédure correspondante ont été révisés, sans changement d’identifiant. `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` et `check-gherkin-dry` sur S11 : PASS. APK installé sur Waydroid ; panneau sans les deux commandes observé. AOSP et `android-dev` non lancés (149 Mio de swap libre).

## Réordonnancement différentiel sur file stable

Sur Spotify Android 9.2.10.3040 dans Waydroid, essai avec les mêmes morceaux locaux : A en pause, B et C ajoutés manuellement, C glissé et déposé avant B depuis la poignée de droite. Le geste déplace la rangée surlignée, puis l’ordre C, B apparaît ; A reste en pause. Le contrôle ultérieur d’un geste inverse a permis une capture pendant le déplacement. Dans Music, seule la ligne saisie suivait le doigt, sans prévisualiser la place libérée avant le dépôt. `QueueView.kt` et `QueueDrag.kt` déplacent maintenant les lignes voisines pendant le geste et ne modifient la file qu’au dépôt ; `QueueDragTest.kt` couvre les seuils et les bornes. Aucun nouveau contrôle ni changement de politique de lecture.

APK installé en place sur Waydroid. Même essai avec A en pause : avant = B, C ; pendant = C surligné et B repoussé ; après = C, B ; A inchangé et en pause. `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS, 16 tests JVM dont deux nouveaux et instrumentation compilée. AVD AOSP et `android-dev` non démarrés : swap sous le seuil. QA indépendante et comparaison exhaustive non déclarées terminées. Les modes retirés de la file à la demande de l’utilisateur, l’absence de commandes Spotify hors périmètre et la palette d’`app-suite` restent des différences voulues.

## Animations comparées sur Waydroid

Échantillons successifs à environ 85–120 ms : Spotify fait apparaître le lecteur en fondu et remonte le panneau de file sur un lecteur qui s’assombrit. La capture vidéo a échoué à configurer l’encodeur AVC de Waydroid ; les échantillons ne permettent pas de mesurer les durées et courbes exactes. Music applique désormais un fondu au lecteur, un glissement vertical et un fondu du fond aux panneaux, anime l’expansion de la file et le déplacement des lignes voisines. `MainActivity.kt`, `MusicPanel.kt` et `QueueView.kt` ; aucun changement de lecture ni nouvelle dépendance.

`:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS. APK installé sur Waydroid ; captures intermédiaires vérifiées pour le fondu d’ouverture du lecteur et la montée de la file sur fond assombri. Pas de parité image par image établie. Régression AOSP et installation sur `android-dev` non tentées (41 Mio de swap libre), QA indépendante non exécutée.

## Fond assombri et illustration de secours

Mesure reproductible sur les captures portrait Waydroid : rapport des sommes RGB après et avant l’ouverture de la file, dans la zone supérieure x=40–504, y=49–111. Spotify : 29,8 % ; Music avant : 45,2 % ; Music après : 29,8 %. Le résultat concerne cette zone et cet état, pas une égalité des couleurs ou une mesure photométrique. `MusicPanel.kt` ajuste l’opacité du fond noir ; `NowPlayingView.kt` remplace le carré blanc par un disque neutre dessiné dans la palette app-suite, et `QueueView.kt` ainsi que le mini-lecteur préservent les deux tons de l’icône audio partagée au lieu de l’aplatir. Aucune ressource Spotify importée.

`:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS. APK installé sur Waydroid, rendu du lecteur et de la file contrôlés par capture. Pas de nouvelle exécution AOSP ni de livraison à `android-dev` (89 Mio de swap libre) ; la parité exhaustive des interactions et la QA indépendante ne sont pas établies.

## Fonds, accès à la file et progression

Comparaison portrait à 540 × 960 sur Waydroid. Au bord haut du lecteur (x=8, y=63), Spotify : RGB `[95,95,95]` ; Music avant : `[41,39,51]` ; Music après : `[86,86,93]`. Le dégradé de bibliothèque est maintenant pleine largeur et se fond dans le fond de liste, et la file utilise une surface plus claire que le fond. Dans Spotify, le bouton d’accès à la file ne dessine pas de plaque au repos : même RGB à gauche et à droite du bouton (x=455 et 510, y=840). Music conserve ce fond transparent et utilise un pictogramme de file original distinct du menu hamburger. Autre écart corrigé : la progression présente une ligne arrondie et un repère rond, sans ajouter de recherche temporelle interactive.

`:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS. APK installé sur Waydroid ; captures bibliothèque, lecteur et file vérifiées. Palette app-suite préservée. Pas d’exécution AOSP ni de livraison `android-dev` (103 Mio de swap libre) ; aucune parité intégrale ou QA indépendante déclarée.

## Géométrie du lecteur et visuels

Comparaison portrait 540 × 960 sur Waydroid. Le carré de Spotify mesure environ 362 px et commence à y=115 ; dans Music il mesurait environ 462 px et commençait à y=138. Dernière capture Music : environ 365 px, y=114. Le disque et ses anneaux sont dessinés par Music dans la palette app-suite ; le mini-lecteur reprend le disque en miniature. Titre renforcé, marges du lecteur et hauteur du bouton de file réajustées. Le contrôle de développement vérifie la proportion et le centrage du carré plutôt qu’une hauteur supérieure à la moitié de l’écran, que ne présentait pas la référence. Les différences de métadonnées et les détails d’animation ne sont pas déclarés clos.

- `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS, 16 tests JVM ; rendu vérifié sur Waydroid.
- Premier essai AOSP interrompu par la garde swap pendant la préparation. Après déconnexion de l’ADB Waydroid, `:music:acceptanceTest` sur `monorepo-001-test` AOSP API 35 hors ligne : [18/18 PASS](coder-f04-geometry-acceptance.xml), aucun échec ni cas ignoré.
- AVD de test arrêté. APK installé en place sur `android-dev` vérifié (`emulator-5554`) ; Calendar lancé, 21 fichiers préservés. Waydroid arrêté pendant la régression. Pas de QA indépendante ni de parité pixel à pixel revendiquée.

## Page Fichiers locaux

Comparaison avec les captures Spotify Android précédemment relevées sur Waydroid : titre de collection, durée, commandes juste avant la liste, puis vignettes avec titre et artiste. Music présente désormais cette organisation. Lecture/Pause de la bibliothèque démarre au premier titre (ou un titre aléatoire si activé), ou pilote le morceau courant. La file, Répéter et la navigation locale restent propres à Music. Les métadonnées sont lues hors ligne ; un fichier sans titre conserve son nom, un artiste absent ne produit pas de ligne fictive. Aucune nouvelle dépendance.

- `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS, 16 JVM. L’accès ADB à Waydroid était non autorisé durant cette passe : comparaison sur captures Spotify existantes, pas de nouveau différentiel interactif dans Spotify.
- `:music:acceptanceTest` : premier lancement bloqué par un transport ADB Waydroid hors ligne ; relance ensuite interrompue au timeout. Après retrait des seules quatre fixtures restantes sur l’AVD dédié vérifié, relance du même APK et de toute l’instrumentation par `adb shell am instrument -w` : [18/18 PASS](coder-f04-local-library-acceptance.log), zéro échec. Pas d’essai QA indépendant.
- AVD dédié arrêté ; APK installé en place sur `android-dev` (`emulator-5554`), Calendar laissé ouvert et 21 fichiers préservés. Pas de parité intégrale déclarée.

## Coins des vignettes dans Fichiers locaux

Contrôle différentiel sur captures : Spotify Android (Waydroid, 240 dpi) montre une vignette de 72 px avec un arrondi d’environ 6 px ; Music avant correction (`android-dev`, 160 dpi) affiche 44 px et un angle plein. `QueueView.kt` applique à la bibliothèque uniquement 48 dp et un rayon de 4 dp. Après installation, sur `android-dev` à 160 dpi, la vignette occupe 48 px et son coin laisse voir le fond, conformément aux proportions de la référence. Pictogramme, palette et vignettes des autres écrans inchangés.

`:music:testDebugUnitTest :music:lintDebug :music:assembleDebug` : PASS. APK debug installé en place sur `android-dev` vérifié (`emulator-5554`), captures avant/après, Calendar rouvert, 21 fichiers préservés. Suite AOSP et QA indépendante non rejouées pour cet ajustement visuel.

## États visuels de la ligne Fichiers locaux

Spotify Android : les captures de référence montrent une ligne inactive sans indicateur, un titre courant en couleur avec des barres pendant la lecture et des points en pause. Le contrôle par souris de la liste de référence n’a pas produit de fond de sélection persistant ; le retour exact pendant l’appui n’a pas été confirmé séparément. `QueueView.kt`, `MainActivity.kt` et `LibraryPlaybackIndicator.kt` suppriment la peinture générique de la ligne au clic/survol, préservent un contour de focus clavier et affichent les indicateurs correspondant à la lecture et à la pause.

`:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS. APK installé en place sur `android-dev` (`emulator-5554`), avec captures Music sans sélection, en lecture et en pause ; Calendar rouvert et 21 fichiers préservés. Ni régression instrumentée pour cette révision, ni comparaison exhaustive des états des autres composants, ni QA indépendante.

## Revue des états de Fichiers locaux

| État | Spotify Android | Music, dernier APK | Conclusion |
| --- | --- | --- | --- |
| Ligne non sélectionnée | Titre neutre, aucun indicateur, pas de fond de sélection | Même règle, vérifiée en capture | Comparé |
| Lecture | Titre accentué, petites barres à gauche et mini-lecteur actif | Même organisation, vérifiée sur `android-dev` | Comparé ; cadence exacte des barres non mesurée |
| Pause | Titre accentué, trois points et mini-lecteur en pause | Même organisation, vérifiée sur `android-dev` | Comparé |
| Survol souris | Pas de fond persistant sur la ligne dans les captures disponibles ; pas de trace d’entrée souris pour garantir la cible | Pas d’indication de survol dans le code de la ligne | Pas de test différentiel déterministe sur cette révision |
| Appui maintenu / relâchement | Les captures tentées ne garantissent pas que le pointeur a atteint la ligne pendant l’appui | Pas de fond d’appui générique ; lecture déclenchée par le clic | Non vérifié côté Spotify |
| Focus clavier | Non isolé dans Spotify | Contour prévu, non contrôlé en capture | Non comparé |

Nouvelles tentatives de capture graphique limitées à la fenêtre Spotify : elle perd le focus lors de certains gestes ; les captures non attribuables avec certitude à la ligne n’ont pas été retenues comme preuve. Waydroid est connecté à Spotify mais le transport ADB `192.168.240.112:5555` reste `unauthorized`. La fenêtre Spotify est isolée sur l’espace de travail `Spotify-comparaison`. Aucun changement de code, aucun nouvel essai AOSP dans cette passe. Débloquer l’autorisation ADB pour rejouer l’appui directement dans Android et capturer son état pendant le maintien avant de déclarer la matrice complète.

## Mini-lecteur : survol, métadonnées et progression

La comparaison des captures de Spotify en lecture et en pause montre : disque à gauche, titre en gras et artiste sur une deuxième ligne, Lecture/Pause à droite et filet de progression clair sur une piste sous toute la carte. Avant correction, Music affichait le nom de fichier sur une seule ligne et un filet violet sans piste. Le `clickable` de la zone ouvrant le lecteur utilisait toujours l’indication Compose par défaut, contrairement aux icônes de transport déjà traitées.

`NowPlayingView.kt` désactive cette indication pour la zone titre/vignette, garde le pointeur main et un contour de focus clavier, affiche titre et artiste locaux et utilise une piste de progression distincte du segment joué. Le bouton Lecture/Pause reste séparé. Aucun bouton de diffusion ajouté.

- Test de survol réel dans Music mis à jour sur Waydroid : quatre points de fond du mini-lecteur restent à RGB `[41,39,51]` avant et pendant le survol ; le pointeur main est visible. L’état en pause, titre gras, artiste et bouton Lecture ont été vérifiés sur `android-dev`.
- `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug` : PASS. APK installé en place sur `android-dev` (`emulator-5554`), Calendar rouvert, 21 fichiers préservés. APK Waydroid confirmé visuellement par l’apparition du titre et de l’artiste. Une seule fenêtre Waydroid sur l’espace de travail `Waydroid`.
- Référence Spotify issue des captures déjà relevées : la relance de l’app n’a pas donné de nouvelle mesure fiable du survol Spotify. Le focus clavier et l’appui maintenu ne sont pas déclarés comparés exhaustivement. Pas de nouvelle suite AOSP ni de QA indépendante.

## Commandes de Fichiers locaux

Après approbation par l’utilisateur, la bibliothèque conserve seulement Aléatoire et Lecture/Pause au-dessus des pistes, comme dans la capture Spotify. Répéter reste dans le lecteur ; accès à la file depuis le lecteur, le menu d’un titre et la confirmation d’ajout. Les `⋮` sont atténués sans réduire leur cible tactile. `MusicSteps.kt` ouvre désormais le lecteur pour les vérifications de mode et de file ; le Gherkin est inchangé.

`:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS. APK installé en place sur `android-dev` (`emulator-5554`), nouvelle disposition vérifiée par capture ; Calendar rouvert, 21 fichiers préservés. `waydroid app install` a été exécuté, mais la vérification visuelle de cette mise à jour dans Waydroid n’a pas abouti. Suite AOSP et QA indépendante non rejouées.

## Validation utilisateur

Le 23 décembre 2026, l’utilisateur a approuvé la version actuelle (« je valide la version actuelle »), après le renommage du titre de la bibliothèque en « Musiques ». Cette validation ne vaut ni exécution de la régression sur la dernière version ni approbation du périmètre QA, qui reste en attente.
