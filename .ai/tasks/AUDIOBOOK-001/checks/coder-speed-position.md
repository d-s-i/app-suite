# AUDIOBOOK-001 — Multiplicateur déplacé près de +15 s

Demande explicite du propriétaire après le premier bouton compact : placer le multiplicateur dans l'espace à côté de l'avance de 15 secondes.

## Implémentation

- `apps/audiobook-app/src/main/java/app/local/audiobook/PlayerScreen.kt` : le bouton `SuiteTextAction` Proton garde uniquement le multiplicateur (`1×`, etc.) et se trouve maintenant **après +15 s et avant Chapitre suivant** sur la ligne de transport à largeur normale. Le bouton Chapitres reste sous la couverture. À moins de 350dp ou avec une échelle de police >1,3, la vitesse se place à droite juste sous la ligne de transport pour conserver les cibles de 48dp et la visibilité des autres commandes. Le panneau des huit choix de vitesse s'ouvre sous les commandes. Aucune action, valeur ou progression n'a été changée.
- `apps/audiobook-app/src/androidTest/java/app/local/audiobook/PlayerLayoutTest.kt` : assertions adaptées à cette position, normal/texte agrandi et livre sans chapitres ; sélection de 2× contrôlée.
- `apps/audiobook-app/src/androidTest/java/app/local/audiobook/acceptance/AudiobookSteps.kt` : les assertions F03 vérifient le multiplicateur exact dans le bouton, ce que les Gherkin existants demandent déjà. Pas de modification des `.feature`, du runner ou de Calendar/:design.

## Vérification et livraison

- `nix develop .#android -c ./gradlew :audiobook:testDebugUnitTest :audiobook:lintDebug :audiobook:assembleDebug :audiobook:compileDebugAndroidTestKotlin --max-workers=1 --console=plain` : **PASS**. La suite JVM (8 méthodes) était UP_TO_DATE ; Kotlin et tests Android compilent, lint/build passent. La nouvelle géométrie et les étapes F03 sont **compilées, mais pas exécutées sur un appareil** pour ce changement.
- Ressources à ce moment : environ **1,8 Gio de swap libre sur 4 Gio** avec le seul `android-dev` actif. Le démarrage de l'AVD de test supplémentaire avait consommé assez de swap dans les passes précédentes pour dépasser le seuil de prudence ; aucun test-AVD ni fixture n'a été lancé sur l'instance du propriétaire. La dernière correction de seeking en fin de livre et les sauts avant Play restent à re-tester sur AVD dédié.
- Livraison du debug uniquement : instance propriétaire découverte `android-dev` / `emulator-5554`; `adb install -r apps/audiobook-app/build/outputs/apk/debug/audiobook-debug.apk` **Success**, Audiobook puis Calendar topResumed. Calendar laissé ouvert, firstInstallTime Audiobook inchangé (`2026-11-25 21:40:02`), aucune donnée/signature effacée. Pas de release/publication.

F02-S05/S06 et la procédure QA attendent toujours le **temps restant**, contrairement au choix confirmé de durée totale : révision du Specifier nécessaire. Les 21 tests de développement historiques ne sont pas un PASS pour le code actuel ; la QA indépendante, l'audio réel, GrapheneOS et les droits des ressources partagées restent distincts.
