# MUSIC-001-F05 — Accueil Livres, comparaison ciblée

Surface : Flow → Livres, comparée à Audible Android → Library → Audiobooks (pas à l’accueil commercial Audible). Référence : [observations déjà relevées sur Audible 26.51.02](specifier-f05-audible.md). Waydroid est resté arrêté ; il ne s’agit pas d’un nouvel essai côte à côte.

| Élément | Audible observé | Flow avant → après |
| --- | --- | --- |
| Filtres de progression | Pastilles visibles ; on peut revenir à la liste sans filtre | Trois commandes texte → quatre pastilles défilantes, dont « Tous », avec sélection visible et accessible. Flow conserve un filtre de progression à la fois. |
| Compteur et liste vide | Compteur et action pour changer les filtres | Pas de compteur et message générique → compteur des résultats, messages distincts (scan, dossier non choisi, bibliothèque vide, filtre sans résultat), action « Afficher tous les livres ». |
| Rangées | Pochette à gauche, titre/auteur et progression lisibles dans une liste | Grandes cartes et double accès à la fiche → rangées séparées, durée totale pour un livre neuf, temps restant/barre pour un livre en cours et statut terminé. La rangée ouvre toujours la fiche Flow. |
| Autres actions | Bouton de lecture directe, tri et options sur la rangée | Écarts non traités dans cette passe. Pas de fonctions Audible liées au catalogue, aux achats ou aux téléchargements ajoutées. |

Vérifié par ADB sur `android-dev` sans ajouter de fichiers : le build précédent affichait trois filtres et aucun livre. Le nouveau build affiche « Tous » et `0 livres` ; En cours affiche un résultat filtré vide ; « Afficher tous les livres » rétablit l’état vide non filtré. APK debug installé en place, Calendar remis au premier plan. Pas d’essai sur une bibliothèque remplie, pas de test responsive Android frais et pas de comparaison live Audible. L’acceptance S16 vérifie aussi le retour à « Tous », mais n’a pas été exécutée sur l’AVD dédié.

`nix develop .#android --command ./gradlew --offline --max-workers=1 :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS. Aucun asset Audible repris ; le lecteur et la fiche n’ont pas changé.

## Suivi — lecture directe et en-tête

Le nom de dossier en haut à droite a été supprimé. L’action lecture/pause de la rangée réutilise le service Flow sans ouvrir le lecteur plein écran ; toucher le titre ou la pochette ouvre toujours la fiche. Le tri, le menu d’actions et le panneau de chapitres ne sont pas modifiés dans cette passe.

Même commande Gradle : PASS. APK debug installé en place sur `android-dev` identifié (`emulator-5554`). Le contrôle de l’interface confirme l’en-tête « Livres audio » sans libellé de dossier. Calendar est de nouveau au premier plan. Bibliothèque vide, aucune fixture injectée sur cet AVD : la lecture directe n’a pas été vérifiée sur Android. Le test de développement `AudiobookLibraryPlaybackTest` compilait ; aucun test de lecture sur `android-dev`.

## Vérification ciblée sur `monorepo-001-test`

Waydroid et `android-dev` ont été fermés sans effacement. Sur l’AVD AOSP dédié hors ligne, l’essai sur une bibliothèque remplie a validé lecture directe, pause, reprise et ouverture séparée de la fiche. Les tests générés S13, S16 (3 statuts) et S25 ont aussi réussi : **6 réussites sur 7** au total ([journal](coder-f05-library-instrumentation.log)). S14 a échoué à l’assertion immédiate de visibilité de Nouveau après un scan asynchrone ; une exécution antérieure avait atteint sa fiche. Les corrections concernent le harnais de tests (chemins de fixtures, lectures Media3 sur le thread principal, attente de la rangée). La dernière correction S14 compile, mais le second démarrage de l’AVD a fait tomber le swap à 22 Mio ; AVD arrêté avant de rejouer. Pas de PASS pour S14 ni pour l’acceptance F05 complète.

## Harmonisation du survol Musique / Livres

Dans `AudiobookScreens.kt`, les boutons d’icônes de Livres réutilisent `MusicIconButton`. Rangées, onglets, filtres et sélecteurs adoptent le pointeur main et le même traitement des interactions : pas de fond au survol, retour à l’appui et contour au focus clavier. Le sélecteur Chapitres reste sans glissement direct. `TransportFeedbackTest.kt` couvre également le survol et le focus du retour rectangulaire.

Tests JVM, lint, builds debug et compilation des tests Android Flow réussis. APK installé en place sur `monorepo-001-test` (`emulator-5562`) et onglet Livres rouvert avec Atlas et Solo sur le bureau 7. Le test instrumenté de survol compile, mais n’a pas été exécuté ; pas de nouveau passage F05. `android-dev` inchangé faute de marge de swap pour un second AVD.

## Sélecteur de chapitres

Chapitres réutilise `SuiteWheelPicker` (même boîte de dialogue que la vitesse), dans le mode sans ajustement direct. Sur Atlas, ADB a vérifié qu’un glissement sur la commande ne change ni le chapitre ni l’écran, et qu’un toucher ouvre la boîte de dialogue avec les chapitres et leurs durées. APK debug installé sur `monorepo-001-test` ; émulateur interactif laissé ouvert. Tests JVM et builds debug des trois consommateurs Flow, Audiobooks et Calendar, lint Flow et compilation des tests Android Flow réussis. Pas de nouveau passage de la suite F05 ni d’installation sur `android-dev` (marge de swap insuffisante pour un second AVD).

## Alignement visuel du lecteur

Après le retour utilisateur sur le décalage, le lecteur Flow reprend les repères de disposition de `apps/audiobook-app/src/main/java/app/local/audiobook/PlayerScreen.kt` : couverture encadrée dans une zone ajustable, chapitre intégré à la commande Chapitres, transport centré avec les deux sauts de part et d’autre et la vitesse à droite. L’accueil Livres est inchangé ; les petits écrans gardent un défilement de secours. Le test de géométrie S21 vérifie l’axe et l’ordre des commandes (compilé, non exécuté dans cette passe).

Tests JVM, lint, APK debug et APK de tests compilés avec succès. APK installé en place sur `monorepo-001-test` (`emulator-5562`), écran Atlas laissé ouvert. Contrôle via les limites UI Android : Lecture/Pause centré à 539,5 px pour un écran de 1080 px ; les commandes ne se chevauchent pas sur ce profil. Pas de parité pixel à pixel ni de suite Android complète revendiquée. `android-dev` n’a pas été modifié dans cette passe afin de conserver l’émulateur de démo actif sans en lancer un second.
