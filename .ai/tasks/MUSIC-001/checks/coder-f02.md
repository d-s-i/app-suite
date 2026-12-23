# MUSIC-001-F02 — File manuelle

Implémentation : menu `…` dans la bibliothèque, ajout en fin de file, écran de file et déplacement tactile par poignée. Les entrées ont leur propre identité, même pour deux ajouts du même titre. L’édition de file ne pilote pas ExoPlayer. L’enchaînement automatique relève de F03.

`nix develop .#android --command ./gradlew --offline --max-workers=1 :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS, 6 tests unitaires dont 2 pour la file, et génération/compilation de 13 cas Android (12 F01, 1 F02) via `parse-gherkin` et le générateur existant. Le scénario approuvé n’a pas changé.

`ANDROID_SERIAL=<AVD dédié> ./gradlew --offline --max-workers=1 :music:acceptanceTest` : non lancé. L’AVD `monorepo-001-test`, démarré seul et en lecture seule après l’arrêt de `android-dev`, a été arrêté par la garde au démarrage (0 KiB de swap libre, seuil 921600 KiB). Aucun verdict S06 ni nouvelle régression F01 sur cet APK. F03 et F04 non commencées ; QA indépendante non exécutée.

`android start` a rouvert `android-dev` ; nom vérifié sur `emulator-5554`. Installation en place du debug APK réussie, Calendar lancé, 21 fichiers préservés dans `Music/`.

L’utilisateur valide la version actuelle pour le moment après avoir constaté l’absence de page de lecture dédiée (prévue en F04). Ce retour ne constitue pas un résultat du scénario S06.

## Reprise de l’acceptation

`ANDROID_SERIAL=emulator-5580 ./gradlew --offline --max-workers=1 :music:acceptanceTest` : PASS sur `monorepo-001-test` (AOSP API 35, hors ligne). [Rapport XML](coder-f02-acceptance.xml) : 13/13, dont S06 et les 12 cas de régression F01, zéro échec ni cas ignoré. Aucun changement de code ni du Gherkin lors de cette reprise. L’AVD de test a été arrêté, `android-dev` rouvert avec Calendar au premier plan ; l’APK Music déjà livré est resté installé et 21 fichiers sont toujours présents. F02 terminée en développement, F03 non commencée. QA indépendante non exécutée.
