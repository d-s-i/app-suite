# MUSIC-001 F04 — comparaison visuelle partielle

Captures Music de l’APK debug révisé sur `android-dev` (320 × 640 dp, thème clair, morceaux de démonstration déjà présents). Les images côte à côte montrent Music à gauche et une capture Spotify Android antérieure à droite, ramenées à la même hauteur mais de largeurs différentes. Elles ne constituent ni un test en direct, ni une vérification pixel à pixel.

| Surface | Preuve et constat |
|---|---|
| Bibliothèque, rangées et mini-lecteur | [Captures](responsive-comparison/library.png). Le bouton principal reste dominant et la vignette du mini-lecteur reste à gauche avec la progression en bas. La barre d’onglets Spotify n’existe pas dans Music : elle change la position relative du mini-lecteur par rapport au bord inférieur. La capture Spotify est prise pendant un bandeau, contrairement à celle de Music. |
| Lecteur plein écran | [Captures](responsive-comparison/player.png). Pochette haute, titre et artiste existant sous la pochette, progression puis commandes. Le centre de Lecture/Pause est vers 75,5 % de la hauteur utile (vers 70,6 % avant), contre environ 77,3 % sur la capture de référence. La mesure concerne ce profil et cet état, pas tous les téléphones. |
| Options du titre | [Captures](responsive-comparison/actions.png). Vignette, titre et artiste existant, séparateur et actions de file. Les options Spotify hors périmètre ne sont pas ajoutées ; le nombre d’actions et la hauteur totale diffèrent. |
| Confirmation | [Captures](responsive-comparison/notice.png). Texte et action à droite au-dessus du mini-lecteur. Le contour du bandeau blanc se distingue moins sur le fond clair de Music ; aucune validation en thème sombre à taille égale. |
| File | [Captures](responsive-comparison/queue.png). Morceau courant séparé des morceaux à venir, poignées à droite. Des écarts restent visibles : métadonnées et densité des rangées, bouton de lecture courant, titre et hauteur du panneau. La capture de Music est ouverte depuis la bibliothèque et celle de Spotify depuis le lecteur ; à rejouer dans le même état avant de conclure sur le placement du panneau. |

`nix develop .#android --command ./gradlew --offline --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : succès, 29 tests JVM. APK debug installé sur `android-dev` (`emulator-5554`), Calendar rouvert, 21 fichiers préservés. Aucun APK publié.

Le contrôle des animations, gestes, appui/focus, tailles et orientations reste à exécuter. Waydroid est sur Spotify et ADB indique `unauthorized` avec demande d’autorisation visible. Le swap libre était de 219 Mio lors du contrôle, sous le seuil de lancement sûr de l’AVD de test ; aucune régression Android finale tentée sur cet état. Pas de verdict QA global.
