# MUSIC-001 F04 — comparaison visuelle live approfondie (partielle)

**Date :** 2026-12-23. **Verdict :** observations visuelles de développement, pas une QA indépendante ni un PASS complet S11/S12.

## Méthode et limites

- Comparaison directe dans la même instance Waydroid et la même fenêtre téléphone, en portrait. Viewport déjà documenté pour cette instance : 540 × 960 px à 240 dpi (360 × 640 dp). Pas de changement d’orientation ou d’échelle du texte durant cette passe.
- Music debug local construit depuis les sources de travail et installé en place avec `waydroid app install`; aucune commande ADB n’a été nécessaire pour les interactions visibles. Spotify a été ouvert sur ses fichiers locaux.
- Les captures recadrées gardent uniquement le viewport téléphone. Même morceau (`Café de minuit`, `Music Demo`) et pause pour le lecteur et la file. Les menus portent tous deux sur `Aube sur la ville`. Spotify a une piste locale supplémentaire (`Dernier métro`) absente de la liste Music affichée : les listes d’attente ont donc un nombre de lignes comparable, mais pas le même morceau à venir.
- Les mesures ci-dessous sont approximatives, relevées sur les captures 585 × 1040 px du viewport rendu. Elles servent à localiser les écarts, pas à imposer une parité pixel à pixel.

## Observations

| Surface | Constat observé |
|---|---|
| Bibliothèque | Spotify organise une collection (« Your Library »), avec filtre, tri, grille/liste et navigation basse ; Music est une bibliothèque de pistes avec durée, Aléatoire et Lecture. Les structures globales ne sont donc pas équivalentes. Sur les lignes locales communes, vignettes, titre/artiste et action `…` sont lisibles ; Music affiche trois pistes, Spotify quatre. La piste Spotify supplémentaire est un écart de contenu/fixture, pas une preuve d’un défaut de placement. Voir `responsive-live-recheck/spotify-library-mini.png`, `spotify-current.png` et `music-library-mini.png`. |
| Mini-lecteur | Les deux blocs font environ 90 px de haut et restent au-dessus de la barre système. Music est environ 70 px plus bas sur l’image, car il n’a pas la barre d’onglets Spotify ; l’écart au bas de la navigation propre à chaque app est similaire (environ 20 px). Music affiche vignette, titre, artiste, lecture/pause et progression ; Spotify ajoute la sortie audio et sa barre d’onglets. Ce décalage absolu n’est pas à lui seul un défaut responsive. |
| Lecteur plein écran | Écart principal encore visible. La pochette Music mesure environ 365 × 365 px, contre 437 × 437 px dans Spotify (≈16 % plus petite). Elle commence ≈15 px plus bas, mais se termine ≈55 px plus haut. Le titre/artiste Music commence ≈40 px plus haut ; progression ≈35 px plus haut ; centre Lecture/Pause ≈27 px plus haut ; accès file ≈30 px plus haut. Les rangées de transport ont le même ordre et le bouton principal une taille proche. Le groupement est correct, mais la pochette et le bloc titre/progression/transport restent plus petits et plus hauts que la référence sur ce profil : cela confirme le point à retravailler. Voir `music-reader.png` et `spotify-reader.png`. |
| Menu d’un morceau | Les deux panneaux montrent la piste et son artiste puis des actions de file. Music n’expose que « Ajouter à la file d’attente » et « Ouvrir la file d’attente » ; Spotify ajoute « Add to Liked Songs » et « Add to playlist ». Le panneau Spotify est donc naturellement plus haut. Ne pas traiter la différence de hauteur comme un écart à corriger en ajoutant des actions hors périmètre. Voir `music-track-menu.png` et `spotify-track-menu.png`. |
| File | Les deux panneaux distinguent le morceau courant d’une piste à venir. Le haut du panneau Music est ≈30 px plus haut, mais les titres des panneaux se retrouvent à une hauteur proche. Les lignes Music sont lisibles et ont une poignée de réordonnancement ; le morceau courant est accentué et possède Lecture/Pause. Spotify a un titre/contexte « Playing Local Files », `Edit` et un pied de panneau Shuffle/Répéter/Timer. Ces commandes supplémentaires sont hors périmètre ; la spécification place Aléatoire/Répéter hors de la file Music et ne demande pas le minuteur. Le vide inférieur Music vient en partie de l’absence de ce pied de panneau. Voir `music-queue.png` et `spotify-queue.png`. |

## Vérifications techniques exécutées

- `nix develop .#android --command ./gradlew --offline --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m :music:testDebugUnitTest :music:lintDebug :music:assembleDebug` : `BUILD SUCCESSFUL`. Résultats JVM présents : **30 tests, 0 échec, 0 erreur, 0 ignoré** ; les tâches de test/assemblage étaient `UP-TO-DATE` à cette relance. Les rapports de test sont postérieurs aux sources locales observées.
- Installation de l’APK debug local dans Waydroid par `waydroid app install apps/music-app/build/outputs/apk/debug/music-debug.apk` ; l’app Music s’est ensuite ouverte avec les pistes de démonstration.
- Pas d’acceptation Android S12 sur l’AVD dédié : la swap libre est retombée à environ 5 Mio, sous la garde du projet. Aucun fixture sur `android-dev` et aucun AVD démarré.

## Suite

Le lecteur reste à corriger/mesurer avant de clôturer F04, en particulier la taille de pochette et l’alignement vertical du bloc titre/progression/commandes. Cette passe ne couvre qu’un viewport portrait ; les profils 320/412/480 dp, les deux paysages et les textes 130/150 %, les animations/gestes et la version Spotify fraîchement installée ne sont pas revérifiés ici. F04 et la QA indépendante restent en cours. **Suivi :** la correction du lecteur est documentée séparément dans [`responsive-live-correction.md`](responsive-live-correction.md) ; ce rapport conserve les mesures de l’état antérieur.
