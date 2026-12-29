# Cleaner Report — MUSIC-001-F05 / dialogue Chapitres

## Status — REVISE

Le seuil CRAP est atteint sur tout le périmètre et F05 configuré passe, mais la régression Android étendue n’est pas verte : deux assertions de rendu du focus échouent à nouveau sur le build normal. La cause n’est pas établie.

## Next Step

Isoler le rendu du focus sur `monorepo-001-test` et comparer les mêmes tests et conditions sur l’APK d’avant le correctif. Ne pas assouplir les assertions. Revalider ensuite le dialogue partagé avec Architect et Hardener, puis reprendre la QA indépendante ; ne pas publier sur cette base.

## Changes made

Documentation et suivi uniquement. Aucune modification du produit ou des tests par Cleaner. Pas de doublon à retirer ni de refactorisation nécessaire au seuil CRAP.

## Vérification

- **JVM :** tests Flow, Audiobook et Calendar relancés (`:music:testDebugUnitTest --rerun :audiobook:testDebugUnitTest --rerun :calendar:testDebugUnitTest --rerun`) et lint Flow réussis. L’[exécution Gradle initiale](cleaner-f05-011-dialog-baseline.log) échoue ensuite sur S16 ligne 3, à l’attente de DocumentsUI. S16 passe en relance ciblée ; la [relance configurée](cleaner-f05-011-dialog-configured-retry.xml) de `ANDROID_SERIAL=emulator-5562 ./gradlew --offline --max-workers=1 :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05` passe **29/29**, S23 inchangé. S21 vérifie l’accès à Chapitres sans défilement, l’accès au dernier chapitre, l’affichage des deux actions et la fermeture par Cancel. Les sélections dans la liste sont exercées en S18/S19 ; le bouton Select n’a pas été activé séparément sur chacun des sept profils.
- **Sélecteur partagé :** [6/6 Audiobook et 2/2 Calendar](cleaner-f05-011-dialog-consumers.log), avec `PlayerLayoutTest` et les deux tests existants de sélection inline/popup d’`EventEditorLayoutTest`.
- **Couverture :** `:music:assembleDebug :music:assembleDebugAndroidTest` avec l’init script JaCoCo d’opt-in existant ; `adb -s emulator-5562 shell am instrument -w -r -e coverage true -e coverageFile /data/data/app.local.music/cleaner-dialog.ec -e musicVerifiedAvd monorepo-001-test app.local.music.test/androidx.test.runner.AndroidJUnitRunner` donne [74/77](cleaner-f05-011-dialog-full.log). Le fichier `.ec` frais a été extrait avec `run-as`. La mesure ne transforme pas les trois échecs en succès.
- **CRAP :** `crap "./gradlew --offline --max-workers=1 -I <merge.gradle> :music:testDebugUnitTest --rerun :music:coverage --rerun" apps/music-app/src/main/java shared/design/src/main/java/app/suite/design/SuiteWheelPicker.kt --threshold 6` sort à **0**, avec compteurs JVM + Android frais, sans exclusion : [299 fonctions, maximum 6, aucune au-dessus](cleaner-f05-011-dialog-crap.edn). `SuiteChoicePopup` : **2**, couverture **100 %**.
- **DRY / scan :** `dryer` et `mutate --scan` sur les mêmes chemins. [Aucun candidat](cleaner-f05-011-dialog-dry.log) ; [42 sites dans le sélecteur](cleaner-f05-011-dialog-scan.log), maximum historique 160 dans le service non modifié. Aucun mutant exécuté. Diagramme `uml` régénéré et `uml-quality` actualisé ; les résultats historiques de mutation ne sont pas revalidés pour le dialogue modifié.
- Toutes les commandes Android et Gradle ont tourné dans `nix develop .#android`, avec vérification du nom, de l’unicité et du mode hors ligne de l’AVD. AVD de test arrêté. [`android-dev` (`emulator-5554`)](cleaner-f05-011-dialog-restore.log) redémarré sur Calendar, sans réinstallation ni fixture.

## Remaining issues

- **Tests :** `AndroidAddedDateTest` et S16 ligne 3 passent en [relance ciblée](cleaner-f05-011-dialog-retry.log). Les deux tests `TransportFeedbackTest` échouent sur la présence du trait rouge de focus, lignes 50 et 83 : échec dans la suite instrumentée, en relance ciblée, puis sur [le build normal](cleaner-f05-011-dialog-feedback-normal.xml). Le code de focus n’a pas changé dans le correctif et les tests n’exercent pas Chapitres ; cela ne suffit pas à affirmer une cause environnementale. Aucun test affaibli.
- **Architect :** aucune décomposition nécessaire pour le seuil ; vérifier la borne de hauteur du dialogue partagé et le maintien de la responsabilité du déclencheur côté Flow.
- **Hardener :** couvrir la marge et la hauteur disponible pour la liste, la visibilité des actions et le centrage des extrémités ; aucun nouveau score de mutation.
- **Outillage :** aucun manque identifié. QA indépendante non rejouée. Aucun commit, push ni publication.
