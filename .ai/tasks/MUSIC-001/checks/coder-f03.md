# MUSIC-001-F03 — Enchaînement et répétition

File manuelle prioritaire, reprise à partir du dernier titre choisi dans la bibliothèque, aléatoire limité à la bibliothèque, répétition de la file ou du morceau. `PlaybackOrder.kt` et `ManualQueue.kt` déterminent le titre suivant ; `MainActivity.kt` applique la décision à la fin de la lecture Media3 et `PlaybackModeControls.kt` expose les modes. Aucun changement F04 ni modification du Gherkin approuvé.

- `nix develop .#android --command ./gradlew --offline --max-workers=1 :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS. Dix tests JVM dont quatre pour l’enchaînement ; 17 cas Gherkin générés et compilés via le parseur et le générateur existants (12 F01, 1 F02, 4 F03). Les nouveaux pas instrumentés utilisent le rendu réel, la file et le lecteur ; ils rapprochent la lecture de la fin sans remplacer l’événement de fin Media3.
- `:music:acceptanceTest` : non lancé. L’AVD AOSP dédié a été arrêté par la garde avant la préparation ADB (745068 KiB de swap libre, seuil 921600 KiB). Aucun verdict S07–S10 ni régression F01–F02 sur ce build ; aucune QA indépendante.
- `android-dev` rouvert avec `android start` et vérifié sur `emulator-5554`. Installation en place du debug APK réussie ; Calendar lancé et 21 fichiers préservés.

## Reprise de l’acceptation

`ANDROID_SERIAL=emulator-5580 ./gradlew --offline --max-workers=1 :music:acceptanceTest` : PASS sur `monorepo-001-test` (AOSP API 35 hors ligne), [17/17](coder-f03-acceptance.xml) dont S07–S10 et les 13 cas de régression F01–F02, zéro échec ni cas ignoré. Aucun changement de code ni de Gherkin dans cette reprise. AVD de test arrêté, `android-dev` rouvert avec Calendar au premier plan ; l’APK Music déjà livré est resté installé et les 21 fichiers sont toujours présents. F03 terminée en développement ; F04 n’a pas commencé. QA indépendante non exécutée.

L’utilisateur a confirmé son approbation de F03 (« je valide F03 »). Cette décision est distincte des résultats de QA indépendante.
