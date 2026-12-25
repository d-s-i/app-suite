# QA MUSIC-001 — BLOCKED, campagne partielle

## Observations

- **S01 PASS** : sur `monorepo-001-test` hors ligne, le lanceur montre deux entrées distinctes, Audiobooks et Music. Après avoir déplacé les fixtures depuis Downloads avec Files (`Racine.mp3` dans Music, `Album.mp3` dans Music/Album, `Externe.mp3` laissé dans Downloads), Music n’affiche que `Racine.mp3`. Voir [lanceur](evidence/s01-music-launcher.xml) et [bibliothèque](evidence/s01-library.xml).
- **S02, portée à clarifier** : supprimer `Racine.mp3` dans Files (`Music` → appui long → Delete → OK), constater que `Album.mp3` reste dans `Album`, puis revenir à Music via le lanceur. La liste montre toujours `Racine.mp3` ([retour](evidence/s02-library.xml)), contrairement à l’observation attendue pour une racine sans morceau. Android App info → Force stop → OK → Open affiche [« Aucun morceau »](evidence/s02-cold-library.xml). Le parcours chaud n’a été observé qu’une fois ; le contrôle sonore de S02 n’est pas terminé. La procédure dit « Ouvrir Music puis afficher la liste », sans préciser si un processus déjà ouvert doit rafraîchir la liste. Ne pas traiter le redémarrage comme une validation de la reprise.
- **S03–S11 non classés** : campagne inachevée. Les 16 fixtures originales ont été générées et décodées par FFmpeg ; cela ne vérifie ni l’audibilité sur l’hôte, ni l’intégralité de la prévalidation dans un lecteur de référence. Aucun comparatif Spotify en direct effectué. Pas de `NOT_RUN` approuvé ni de `ENVIRONMENT_ERROR` attribué.

## Exécution et preuves

- `.feature` vérifiés via `parse-gherkin` et `check-gherkin-dry` ; pas de modification des contrats. L’acceptation développeur S02 couvre une ouverture avec fixtures déjà en place, pas le retour à une liste précédemment chargée après suppression.
- `ANDROID_SERIAL=emulator-5580 ./gradlew --offline --max-workers=1 :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:acceptanceTest` dans `nix develop .#android` : première régression perturbée par une ouverture de Files pendant l’instrumentation ; S09 expire ([log](evidence/regression-first.log)). Relance sans interaction : [25/25 Android](evidence/regression-retry.log), JVM, build et lint OK. CRAP et DRY : résultats [Cleaner](../checks/cleaner-approved.md) sur code inchangé, non relancés en QA.
- Préparation : `ESPEAK=/chemin/espeak-ng bash .ai/tasks/MUSIC-001/qa/scripts/prepare-media.sh /chemin/vide` ([prévalidation](evidence/media-preflight.log)). Actions et captures : `ANDROID_SERIAL=emulator-5580 MUSIC_QA_EVIDENCE=/chemin/preuves node .ai/tasks/MUSIC-001/qa/scripts/public-view.mjs tap s01-choose 'Choisir Music/'` dans le shell Android ; actions `view`, `tap`, `hold`, `assert`. Cet assistant d’interaction ne constitue pas un exécuteur complet de scénarios.
- Aucun fichier produit, test de développement ou configuration modifié. Fixtures limitées à l’AVD de test en lecture seule, arrêté après l’essai. APK de QA : SHA-256 dans [result.json](result.json).

## Décision

Le propriétaire a confirmé que la bibliothèque doit se rafraîchir au retour de Files. La correction relance le chargement du dossier lorsque l’activité reprend. Le retour après suppression de `Racine.mp3` montre maintenant [« Aucun morceau »](evidence/s02-fixed-after.xml), sans arrêt forcé, alors qu’`Album.mp3` reste dans le sous-dossier. Le nouveau test vérifie ce rafraîchissement sans recréer l’activité. [26/26 tests Android](evidence/refresh-regression.xml), 25 tests JVM, lint et build réussis. APK normal installé en place sur `android-dev` (`emulator-5554`), Calendar ouvert, 21 fichiers préservés.

### Reprise QA — 2026-12-23

- **S02** : [« Aucun morceau »](evidence/s02-resume-empty.xml) avec la fixture dans `Music/Album`, onglet ouvert sur l’AVD dédié hors ligne. [Capture audio WAV du backend de l’émulateur](evidence/s02-audio-preflight.log) : le lecteur indépendant de Files produit un signal (crête 410/32768), puis la fenêtre de 2,74 s pendant l’observation Music ne contient que des zéros. Cela complète l’observation du silence côté émulateur, pas la prévalidation de la sortie audible en direct sur l’hôte. Le serveur Pulse n’a pas pu être initialisé même avec socket explicite ; ALSA est non supporté dans ce build ([diagnostics](evidence/resume-audio-backends.log)). Pas de verdict final pour S02, ni de `ENVIRONMENT_ERROR` attribué alors que la prévalidation commune reste incomplète.
- S03–S11 : pas de verdict. Les formats ont été préparés, mais la lecture audible sur l’hôte et le comparatif Spotify en direct ne sont pas vérifiés. Ne pas substituer les tests de développement à ces observations.
- Régression : un essai interrompu pendant S11 et un essai avec collision des fixtures S01/S02 ont été conservés dans `evidence/resume-regression-*.log`. Après retrait des seuls fichiers de QA du test dédié, [26/26 Android](evidence/resume-regression-clean.log), 25 JVM, lint et build. [26/26 sur build instrumenté opt-in](evidence/resume-coverage-android.log), [CRAP combiné](evidence/resume-crap.log) : 108 fonctions, maximum 6, sortie 0 ; [DRY](evidence/resume-dry.log) : aucun candidat. Aucun changement de code ni de test lors de cette reprise.
- APK normal reconstruit après l’instrumentation. AVD de test arrêté. APK propriétaire inchangé, Calendar au premier plan sur `emulator-5554`, 21 fichiers préservés.

Suite : rétablir et prévalider la sortie audible de l’AVD sur l’hôte, ou obtenir une décision explicite sur une autre méthode d’observation sonore ; poursuivre les scénarios publics et la comparaison Spotify. Pas de verdict global PASS.

## Reprise QA sur le build final — 2026-12-24 UTC

**BLOCKED — campagne indépendante incomplète.** APK debug SHA-256 `601b8cdb69ab085bd3c15b9869dce11c30d894a721cc37b6f6a22d6732bf9a97`. AVD `monorepo-001-test` / `emulator-5580`, Android 15, avion actif, Wi-Fi désactivé, sans Play Services ni Play Store ; [configuration](evidence/final-device-preflight.log).

| ID | Travail effectué | Résultat indépendant |
|---|---|---|
| S01–S02 | Lancement public sur le build final et [capture de la bibliothèque vide](evidence/final-library-smoke.xml), sans les fixtures du scénario. | Non classé sur ce build. Le PASS S01 historique appartient à un autre APK. |
| S03–S10 | Nouvelle tentative de sortie audio avec le socket Pulse de PipeWire explicitement configuré ; [QEMU ne parvient toujours pas à initialiser son backend `pa`](evidence/final-audio-preflight.log). | Prévalidation incomplète ; aucun verdict par scénario. |
| S11 | Parcours Spotify et Music sur le build final non exécuté dans cette reprise. | Non classé. |
| S12 | [Préparation du premier profil portrait](evidence/final-profile-preflight.log), interrompue avant les parcours avec les fixtures et les captures par profil. Réglages du test restaurés. | Non classé. La matrice automatisée de développement est distincte. |

`parse-gherkin` et `check-gherkin-dry` exécutés sur les quatre features. `ANDROID_SERIAL=emulator-5580 ./gradlew --offline --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:acceptanceTest` : [BUILD SUCCESSFUL](evidence/final-debug-regression.log), [34/34 Android](evidence/final-debug-regression.xml), dont les sept profils S12. CRAP/DRY : derniers rapports [Cleaner](../checks/cleaner-f04.md) sur code produit inchangé ; non recalculés dans cette reprise. Aucun contrôle release exécuté. Aucun changement de code, test, script QA ou configuration système. AVD de test arrêté. `android-dev` restauré, Calendar au premier plan et 21 fichiers préservés.

Suite : compléter le parcours public S12 et la comparaison S11 ; résoudre la prévalidation sonore ou faire approuver explicitement une autre méthode d’observation. Aucun résultat `ENVIRONMENT_ERROR` ou `NOT_RUN` utilisé pour masquer une préparation incomplète.

### Reprise S11 — 2026-12-25 UTC

Dans Waydroid Android 13, Spotify → Bibliothèque → Fichiers locaux → « Aube sur la ville » (Music Demo) → mini-lecteur → pause : [lecteur Spotify en direct](evidence/s11-spotify-live-reader.png), fenêtre portrait 585 × 1040 px. Music a affiché [le même titre](evidence/s11-music-waydroid-unmatched-reader.png), mais le [contrôle d’identité APK](evidence/s11-waydroid-apk-check.log) a établi que `waydroid app install` n’a pas remplacé le binaire installé, y compris après relance et nouvelle tentative. Les certificats SHA-256 sont identiques ; la cause du non-remplacement n’est pas identifiée. Aucun défaut de disposition n’est attribué au build final à partir de cette capture. La file avec deux ajouts et le comparatif du bon APK restent à exécuter. S11 reste non classé (préparation incomplète), sans modification du code ni de l’AVD propriétaire.

Nouvelle tentative via l’installateur Android : APK cible transféré dans les téléchargements de Waydroid par une connexion locale limitée au conteneur. L’ouverture depuis Téléchargements affiche le [refus Android d’installer depuis la source Browser](evidence/s11-waydroid-installer-permission.png). Aucun réglage de sécurité modifié ; serveur local arrêté. Le SHA-256 du binaire installé reste inchangé. Après accord du propriétaire, autorisation Browser activée temporairement, puis mise à jour en place par l’installateur Android. L’[empreinte du binaire installé](evidence/s11-waydroid-final-apk-check.log) correspond au build QA et l’[autorisation est de nouveau désactivée](evidence/s11-waydroid-browser-permission-restored.png).

Comparatif du lecteur sur le même titre local en pause, à la même taille de fenêtre portrait (585 × 1040 px) : [Music final](evidence/s11-music-final-reader.png) et [Spotify](evidence/s11-spotify-live-reader.png). Centres affichés approximatifs dans le recadrage : Lecture/Pause y=754 dans les deux cas, accès file y≈861–862. La pochette est à environ y=78–79 et les commandes extérieures occupent des positions similaires. À ce stade, la file avec deux ajouts n’avait pas encore été vérifiée.

Comparatif de la file ensuite exécuté dans la même fenêtre. Spotify Android `9.2.10.3040` (`149705504`) et APK final Music vérifié. Dans chaque bibliothèque, ajout de « Brume légère » puis « Café de minuit » par `…`, ouverture de la file depuis le lecteur, reprise brève du titre local « Aube sur la ville » et capture avant la transition. [File Music](evidence/s11-music-final-queue.png) et [file Spotify](evidence/s11-spotify-live-queue.png) : morceau courant séparé au-dessus des deux ajouts, ordre conservé et poignées à droite dans les deux apps. Le panneau Music commence environ 30 px plus haut dans ce recadrage ; ses titres à venir restent à des hauteurs proches. Music ne présente pas les contrôles hors périmètre (notamment Aléatoire, Répéter et Timer dans la file). Les deux ajouts manuels ont été retirés de Spotify sans retirer les entrées automatiques ([preuve](evidence/s11-spotify-queue-restored.png)). Lectures remises en pause.

Observations visuelles conformes à l’organisation attendue, sans exiger une copie pixel à pixel. S11 reste formellement non classé : Music a été observé pour ce comparatif dans Waydroid, pas sur l’AOSP dédié avec les quatre fixtures parlées de la préparation commune, et le caractère à jour de la version Spotify par son canal officiel n’a pas été vérifié. Ce n’est ni un échec produit ni un PASS complet.

### S12 — parcours public sur les deux profils compacts

APK debug final SHA-256 `601b8cdb69ab085bd3c15b9869dce11c30d894a721cc37b6f6a22d6732bf9a97`, `monorepo-001-test` (`emulator-5580`), Android 15 hors ligne. Profil effectif 320 × 640 px à 160 dpi, rotation portrait verrouillée ; échelles relevées avant exécution : 1,0 et 1,5. Les 21 fichiers `QA12-*` ont été déposés dans Téléchargements, puis déplacés par l’interface Files vers `Music/`. A est un montage répétant la fixture parlée de QA existante (9 min 20 s), pour éviter un changement involontaire de piste. B, C et D proviennent des fichiers de QA existants ; D a un nom long. L’accès à `Music/` a été accordé par le sélecteur Android. L’état lecture/file a été recréé avant le second profil.

Par profil, `ANDROID_SERIAL=emulator-5580 MUSIC_QA_EVIDENCE=<dir> node .ai/tasks/MUSIC-001/qa/scripts/public-view.mjs <view|tap|assert> <label> [libellé]` et gestes Android sur la liste. Choisir A, ajouter B puis C par leurs menus, défiler jusqu’à `QA12-Z-Final.mp3`, revenir à D, ouvrir ses options, ajouter D, constater son bandeau et « Ouvrir », ouvrir le lecteur depuis le mini-lecteur, ouvrir la file, vérifier A et les rangées B/C/D puis revenir au lecteur. Première remontée de liste à 100 % : le geste partait de l’en-tête fixe et n’a rien fait défiler ; reprise sur les rangées, sans modifier l’app ni le test.

| Exemple S12 | Verdict indépendant | Preuves |
|---|---|---|
| 320 × 640 portrait, 100 % | PASS | [Bibliothèque et mini-lecteur](evidence/s12-compact/compact-playing.png), [fin de liste](evidence/s12-compact/compact-last.png), [actions](evidence/s12-compact/compact-panel.png), [bandeau](evidence/s12-compact/compact-notice.png), [lecteur](evidence/s12-compact/compact-player.png), [file](evidence/s12-compact/compact-queue.png), [retour](evidence/s12-compact/compact-returned.xml). |
| 320 × 640 portrait, 150 % | PASS | [Bibliothèque et mini-lecteur](evidence/s12-compact/compact-large-playing.png), [fin de liste](evidence/s12-compact/large-last.png), [actions](evidence/s12-compact/large-panel.png), [bandeau](evidence/s12-compact/large-notice.png), [lecteur](evidence/s12-compact/large-player.png), [file défilée](evidence/s12-compact/large-queue-scrolled.png), [retour](evidence/s12-compact/large-returned.xml). |

Le panneau à 150 % permet de défiler pour rendre le dernier titre en attente entièrement visible ; son nom est tronqué, pas sa poignée. Les groupes du lecteur sont lisibles sur les deux profils ; la référence live S11 est plus large et ne constitue pas un étalon exact de marges à 320 dp. Les cinq autres exemples n’avaient pas encore été exécutés à ce stade. Le passage automatisé historique 34/34 sur le même build n’a pas été relancé dans cette reprise. Aucun contrôle sonore réalisé ni requis pour S12.

Nettoyage : arrêt de Music, recherche `QA12-` dans Files, suppression des [21 fichiers sélectionnés](evidence/s12-compact/cleanup-confirm.xml), restauration de la taille 1080 × 1920, densité 440, rotation libre et échelle 1,0 de l’AVD. AVD de test arrêté ; `android-dev` (`emulator-5554`) restauré, Calendar au premier plan et 21 morceaux préservés. Aucun changement de code, de test ni de script QA.

### S12 — clôture de la matrice publique

**S12 : PASS, 7/7 profils** sur le même APK final et le même AVD hors ligne. Les cinq profils restants ont été rejoués avec les mêmes fixtures et le même parcours public à l’aide de `public-view.mjs` et des entrées tactiles Android. La configuration effective (`wm size`, `wm density`, `wm user-rotation`, `settings get system font_scale`, `am get-config`), les journaux, les captures et les arbres d’accessibilité sont conservés par profil.

| Profil | Résultat | Preuve |
|---|---|---|
| 360 × 800 portrait, 100 % | PASS | [Captures](evidence/s12-matrix/360x800-1.0/review.png) |
| 412 × 915 portrait, 130 % | PASS | [Captures](evidence/s12-matrix/412x915-1.3/review.png) |
| 480 × 960 portrait, 150 % | PASS | [Captures](evidence/s12-matrix/480x960-1.5/review.png) |
| 640 × 320 paysage, 100 % | PASS | [Lecteur défilé](evidence/s12-matrix/640x320-1.0/player-scrolled.png), [fin de file](evidence/s12-matrix/640x320-1.0/queue-scrolled.png) |
| 800 × 360 paysage, 150 % | PASS | [Lecteur défilé](evidence/s12-matrix/800x360-1.5/player-scrolled.png), [fin de file](evidence/s12-matrix/800x360-1.5/queue-scrolled.png) |

En paysage, la bibliothèque, le lecteur et la file ont été défilés dans leur zone de contenu : la dernière piste, les commandes et les poignées redeviennent entièrement accessibles. Le bandeau et « Ouvrir » restent visibles au-dessus du mini-lecteur. Les [premières tentatives 640](evidence/s12-matrix/first-640.log) et [800](evidence/s12-matrix/first-800.log) utilisaient une cible partiellement hors de la liste visible ou un geste mal placé ; les reprises se sont fondées sur les limites visibles de la liste, sans modifier l’application ni les attentes. Ces résultats ne prétendent pas démontrer une parité visuelle Spotify sur chaque profil.

Les 21 fixtures ont été retirées par Files (suppression et vérification des huit derniers fichiers après réouverture), les réglages de l’AVD ont été restaurés et l’AVD de test arrêté. `android-dev` a été restauré avec Calendar au premier plan et 21 titres préservés. Aucun changement de code produit ; la régression automatisée 34/34 du même APK reste celle du passage précédent. QA globale ouverte : S11 formel et scénarios sonores restent à terminer.

### S11 — parcours sur l’AVD dédié et vérification Google Play

Le parcours visuel a été rejoué sur le build final dans `monorepo-001-test` hors ligne à 360 × 640 dp, avec quatre MP3 parlés de QA déplacés par Files vers `Music/`. A joue ; B et C ont été ajoutés dans cet ordre. Les captures du [lecteur](evidence/s11-dedicated-player.png) et de la [file](evidence/s11-dedicated-queue.png) confirment les observations de Waydroid. Dans l’environnement de référence, la [fiche Spotify officielle sur Google Play](evidence/s11-spotify-google-play.png) affiche « Open », sans proposer de mise à jour pour cette installation.

La [prévalidation sonore](evidence/s11-dedicated-audio.log) reste incomplète : QEMU échoue toujours à initialiser son backend PulseAudio. Le parcours visuel S11 est vérifié, mais le verdict formel reste ouvert tant que ce prérequis commun n’est pas résolu ou qu’une autre méthode de vérification sonore n’est pas approuvée. Les quatre fichiers de test ont été supprimés par Files ; réglages restaurés et AVD de test arrêté. `android-dev` restauré avec Calendar au premier plan et 21 titres préservés.

**Retour du propriétaire sur téléphone :** le propriétaire confirme que le son fonctionne dans la version publique `music-v0.1.2` sur son téléphone. Les formats et parcours testés ne sont pas précisés. Ce retour ne valide ni la sortie audio de l’AVD ni les scénarios sonores du nouveau build candidat.
