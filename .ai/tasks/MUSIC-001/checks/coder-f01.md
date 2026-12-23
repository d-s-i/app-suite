# MUSIC-001-F01 — Développement et vérification

## Diagnostic initial (historique)

`MUSCI-001` a été compris comme `MUSIC-001`, seule tâche correspondante et approuvée. F01 est la seule tranche examinée. Aucun code ni test ajouté ; aucun APK installé.

- `parse-gherkin` sur `features/local-playback.feature` vers un fichier temporaire : succès, cinq scénarios et douze cas. Aucune exécution d’acceptation Android.
- `nix develop .#android` : JDK 17 disponible ; `adb devices -l` ne listait aucun appareil connecté ; `emulator -list-avds` listait notamment `monorepo-001-test`. Aucun émulateur démarré.
- Chaîne de réutilisation identifiée : `parse-gherkin` → générateur Kotlin existant de Calendar (également utilisé par Audiobook) → instrumentation et step handlers propres à Music. Pas encore d’adaptateur Music.
- L’autorisation de Media3 1.11.0 documentée pour Audiobook ne couvre pas son ajout à Music. Inspection de l’AAR local avec `javap -p -c` : le détecteur Ogg teste FLAC, Vorbis et Opus sur le premier paquet ; voir aussi [le ticket amont #2876](https://github.com/androidx/media/issues/2876) sur le cas Theora suivi de Vorbis. Ce n’est pas un échec d’un essai Music sur appareil. Après autorisation, valider le chemin audio de la vraie fixture OGV Theora/Vorbis avant de valider la tranche, sans changer l’exigence ni lui substituer un fichier audio renommé.

## Après autorisation de Media3 pour Music

- Nouveau module `apps/music-app` (`:music`) : accès en lecture au dossier `Music/` via le sélecteur système, liste de ses fichiers directs, transport lecture/pause/reprise Media3, vidéo désactivée. Pour l’OGV, les pages de la piste Vorbis sont extraites sans modifier le fichier source. Aucun autre comportement F02–F04 commencé.
- `./gradlew --offline --max-workers=1 :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest :calendar:testAcceptanceGenerator` dans `nix develop .#android` : succès, 4 tests JVM, 13 tests du générateur, lint, APK debug et APK d’instrumentation. Génération de 12 cas F01 via le parseur et le générateur déjà utilisés par les autres apps ; des step handlers Music pilotent le sélecteur et l’UI et observent la sortie du décodeur. `ffprobe` a confirmé que la fixture OGV contient Theora (vidéo) et Vorbis (audio) ; l’extraction de cette fixture passe sur JVM.
- L’AVD de test `monorepo-001-test` a été arrêté durant son démarrage par la garde mémoire : 691080 KiB de swap libre, sous le seuil de 921600 KiB. Aucun des 12 tests Android n’a été exécuté ; le pipeline a compilé mais n’est pas validé sur appareil. Pas de tentative sur l’émulateur propriétaire avec le swap restant, ni de livraison APK. Reprendre sur l’AVD de test quand la marge est rétablie ; en cas de succès, livrer ensuite l’APK debug sur l’AVD propriétaire selon les instructions. F01 n’est pas terminée.

## Livraison debug ultérieure

Après démarrage de l’émulateur propriétaire, `adb emu avd name` a confirmé `android-dev` sur `emulator-5554`. Le debug APK `apps/music-app/build/outputs/apk/debug/music-debug.apk` a été installé avec `adb install -r` (Success). L’entrée de lancement `app.local.music/.MainActivity` a été résolue et son lancement a réussi. Calendar a ensuite été rouvert. Aucune donnée effacée, aucun scénario Android exécuté ; le blocage de l’acceptation F01 reste inchangé.

## Nouvelle tentative sur l’AVD de test

`android stop` a fermé `android-dev` sans effacer ses données. `monorepo-001-test` a été démarré seul, en lecture seule et sans snapshot. La garde l’a arrêté avant la fin du démarrage : 478396 KiB de swap libre pour un minimum de 921600 KiB. La préparation ADB n’a pas pu continuer et `:music:acceptanceTest` n’a pas démarré. Aucun résultat de scénario et aucun changement de code dans cette tentative. L’émulateur propriétaire a été rouvert avec `android start` et Calendar a été lancé. Le package Music est toujours installé et 21 fichiers restent à la racine de `Music/`.

## Retour utilisateur

L’utilisateur confirme que les morceaux sont visibles sur `android-dev` et approuve la démo (« ok je valide »). Ce retour ne remplace pas l’exécution des 12 cas d’acceptation Android et ne vaut pas report explicite de ces tests.

## Tentative avec accélération graphique matérielle

`android stop` a fermé l’AVD propriétaire, puis `monorepo-001-test` a été démarré seul, en lecture seule et sans snapshot, avec `-gpu host`. Le démarrage Android a abouti, mais la garde a arrêté l’AVD pendant la préparation ADB (444008 KiB de swap libre pour un minimum de 921600 KiB), avant l’installation des APK et avant l’instrumentation. Aucun cas d’acceptation exécuté, aucun changement de code. `android start` a restauré `android-dev` ; Calendar a été lancé, le package Music reste installé et les 21 fichiers de la racine `Music/` sont toujours présents.

## Acceptation Android réussie

Nouvelle tentative sur `monorepo-001-test`, AOSP API 35 hors ligne, avec accélération matérielle et garde mémoire maintenue. Le premier lancement de l’instrumentation a détecté des erreurs de préparation de l’adaptateur (arguments du shell et transfert des fixtures) ; après correction, S01–S02 passaient et les autres cas révélaient un accès à ExoPlayer hors fil principal après l’IO. `MainActivity.kt` exécute désormais explicitement ces opérations sur `Dispatchers.Main.immediate`. `MusicSteps.kt` prépare les fixtures sans redirection interprétée par le shell et vérifie leur transfert octet pour octet. Spécification et assertions comportementales préservées.

- `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS (4 tests unitaires).
- `ANDROID_SERIAL=<AVD dédié> ./gradlew --offline --max-workers=1 :music:acceptanceTest` : 12/12, zéro échec ni cas ignoré ; [XML](coder-f01-acceptance.xml). Pas de QA indépendante ni de mesure acoustique sur haut-parleur.
- AVD dédié arrêté. `android start` a rouvert `android-dev` (`emulator-5554` vérifié). APK final installé en place avec `adb install -r` (Success), Calendar lancé et laissé ouvert ; 21 fichiers toujours présents.
- F01 terminée en développement. F02 n’a pas commencé.
