# Cleaner Report — MUSIC-001-F05 / Flow 0.1.11

## Status

**PASS** sur les sources locales : **299 fonctions mesurées, maximum 6, aucune au-dessus de 6**, sur toute la production Flow et `SuiteWheelPicker.kt` (six fonctions). Aucun filtre supplémentaire. Ce verdict ne couvre ni Hardener, ni la QA indépendante, ni la publication.

## Next Step

Revue Architect ciblée sur la mise en page commune et le contrat du sélecteur partagé, puis Hardener et QA sur ce candidat. Aucune autre phase lancée.

## Changes made

- `apps/music-app/src/androidTest/java/app/local/music/acceptance/MusicSteps.kt` : la vérification de la file sélectionne spécifiquement le mini-lecteur **Musique**. Le composant partagé expose désormais la même description sur les deux mini-lecteurs et le test S17 ouvrait le lecteur du livre au lieu de la file musicale. Les assertions sur la file et la reprise sont inchangées.
- `apps/music-app/src/androidTest/java/app/local/music/acceptance/AudiobookLibraryPlaybackTest.kt` et `MusicSteps.kt` : le test du geste Vitesse vérifie le changement de vitesse affichée et appliquée, sans popup ni reprise de la lecture. S18 couvre le balayage sans changement de chapitre ni ouverture de la liste ; S21 couvre l’accès au bouton sans défilement dans les sept profils.
- Aucun changement de production par Cleaner, aucune refactorisation supplémentaire nécessaire. Aucun doublon signalé. L’UX validée et le moteur de lecture unique restent inchangés.

## Vérification

Toutes les commandes Gradle et ADB sont exécutées depuis la racine avec `nix develop .#android --command …`. Appareils vérifiés : un seul AVD à la fois ; instrumentation sur `monorepo-001-test` (`emulator-5562`, mode avion actif, Wi-Fi coupé, sans Play Services ni Play Store).

| Contrôle | Commande / résultat |
|---|---|
| JVM | `./gradlew --offline --max-workers=1 :music:testDebugUnitTest :audiobook:testDebugUnitTest :calendar:testDebugUnitTest` — 50 Flow, 33 Audiobook, 164 Calendar, zéro échec. |
| Acceptance configurée | `ANDROID_SERIAL=emulator-5562 ./gradlew --offline --max-workers=1 :music:lintDebug :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05` — **29/29**, lint OK. [XML](cleaner-f05-011-accept-final.xml). |
| Android + couverture | Build `:music:assembleDebug :music:assembleDebugAndroidTest` avec l’init script JaCoCo existant adapté à cette campagne. `adb -s emulator-5562 shell am instrument -w -r -e coverage true -e coverageFile /data/data/app.local.music/cleaner-011-final.ec -e musicVerifiedAvd monorepo-001-test app.local.music.test/androidx.test.runner.AndroidJUnitRunner` — **77/77**, fichier extrait avec `run-as` : 255 062 octets. [Journal](cleaner-f05-011-full-final.log). |
| CRAP | `crap "./gradlew --offline --max-workers=1 -I <merge.gradle> :music:testDebugUnitTest --rerun :music:coverage --rerun" apps/music-app/src/main/java shared/design/src/main/java/app/suite/design/SuiteWheelPicker.kt --threshold 6` — sortie 0. Fusion des compteurs JVM et Android frais, classes et sources `:design` incluses dans le rapport JaCoCo. [Détail](cleaner-f05-011-crap-final.edn). `PlaybackScreenLayout` et `AudiobookPlayerScreen` : **4** ; `SuiteWheelPicker` : **5,0508** ; `SuiteChoicePopup` : **2**. |
| Consommateurs du picker | `adb … shell am instrument -w -r -e class …` sur `app.local.audiobook.PlayerLayoutTest` (**6/6**) et les méthodes `repeatNumberAndUnitGlideInlineWithoutPopupOrKeyboard` et `tappingEachInlineSelectorOpensAStableScrollableChoicePopup` de `app.local.calendar.acceptance.EventEditorLayoutTest` (**2/2**). |
| DRY et scan | `dryer` et `mutate --scan` sur les mêmes chemins de production que CRAP. Aucun candidat DRY, aucun mutant exécuté. 48 sites dans `AudiobookPlayerScreen.kt`, 45 dans `AudiobookScreens.kt`, 37 dans `NowPlayingView.kt`, 36 dans `SuiteWheelPicker.kt`. Le maximum historique (160, `MusicPlaybackService.kt`) est inchangé ; service hors du changement UI, pas de découpage pour le seul comptage. |
| UML | `uml` : diagramme régénéré, serveur arrêté après génération ; `uml-quality` : overlay actualisé. Les résultats de mutation historiques ne sont pas revalidés. |
| Appareil propriétaire | AVD de test arrêté puis `android start` : `android-dev` (`emulator-5554`) restauré avec Calendar au premier plan. Aucune installation, fixture ou instrumentation sur l’AVD propriétaire pendant cette passe. |

## Remaining issues

- **Architect :** aucun seuil bloquant ni modification du graphe ; confirmer la frontière entre le déclencheur propre à Flow et le popup partagé.
- **Hardener :** cibler le geste Chapitres, l’ajustement direct de Vitesse et la distinction des deux mini-lecteurs lors du retour à la file musicale. Aucun score de mutation revendiqué pour cette révision.
- **Tests :** échec initial S17 (28/29), enregistré dans le [XML](cleaner-f05-011-baseline.xml). La relance à blanc via ADB n’a pas pu démarrer : Gradle avait désinstallé le runner à l’issue du passage connecté. La cause est localisée dans la sélection du contrôle par le test ; le scénario corrigé passe isolément et dans les deux campagnes finales. Une première campagne JaCoCo échouait aussi à exporter vers `files/` et le nouveau test Vitesse y partait d’un état non isolé ; la campagne finale utilise la racine privée de Flow, vérifie un livre actif mis en pause et repart d’un état de fixture connu.
- **Outillage :** aucun manque bloquant. `git diff --check` OK.
- **Risques / limites :** pas de QA indépendante ni de vérification sonore, pas de téléphone ni de publication. Aucun commit/push.
