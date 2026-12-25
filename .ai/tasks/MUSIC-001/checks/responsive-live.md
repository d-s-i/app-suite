# MUSIC-001 F04 — comparaison en direct sur Waydroid

Spotify Android 9.2.10.3040 et Music debug ont été observés dans la même fenêtre à 540 × 960 px / 240 dpi (360 × 640 dp, portrait, thème sombre). Music à gauche, Spotify à droite. Les pistes de démonstration étaient déjà présentes. Pas de QA indépendante ni de publication.

| Surface | Preuve et constat |
|---|---|
| Bibliothèque et mini-lecteur | [Comparaison](responsive-live/library.png). Bouton principal de même diamètre, palette et navigation distinctes. Les rangées de la bibliothèque et la position du mini-lecteur ne sont pas strictement identiques. |
| Lecteur | [Comparaison](responsive-live/player.png). Même piste en pause. Diamètre de Lecture/Pause : environ 78 px dans les deux captures. Le centre est encore plus bas dans Music (~725 px contre ~696 px) sur ce profil ; ne pas généraliser à partir du profil compact précédent. |
| Menu d’un morceau | [Comparaison](responsive-live/actions.png). Même structure de vignette et métadonnées, séparateur et actions de file ; les actions supplémentaires de Spotify ne sont pas ajoutées. |
| Confirmation | [Comparaison](responsive-live/notice.png), référence Spotify archivée. Le bandeau conserve fond blanc et « Ouvrir » vert ; le fin contour le distingue du fond clair. |
| File depuis le lecteur | [Comparaison](responsive-live/queue.png). Bords supérieurs vers y=372 (Music) et y=374 (Spotify). Rangées de 64 dp, vignettes de 48 dp, titre/artiste et disque de lecture courant de 32 dp visuels sur une cible de 48 dp. Sur faible hauteur, le panneau reste en plein écran. Libellé de la section et accès Retour conservés ; la géométrie des rangées et du bouton ne coïncide pas exactement. |
| Glisser-déposer | [Après dépôt](responsive-live/queue-after-drop.png). Dans les deux apps, la seconde des deux pistes en attente est remontée sans changer le titre courant en pause. L’ordre Spotify a été rétabli. Cette observation ne mesure pas l’animation intermédiaire, le focus ni toutes les interactions. |

`nix develop .#android --command ./gradlew --offline --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : BUILD SUCCESSFUL, 29 tests JVM. Installation debug en place sur `android-dev` (`emulator-5554` vérifié), Calendar au premier plan et 21 fichiers préservés. Suite Android et sept profils responsive non relancés : 164 Mio de swap libre, sous la garde de lancement de l’AVD. Ne pas annoncer une parité intégrale.
