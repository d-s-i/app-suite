# AUDIOBOOK-001 — Contrôle de vitesse compact (suivi UI, 2026-12-20)

Le propriétaire a demandé de retirer **le mot « Vitesse » du bouton**, sans retirer le choix de vitesse : garder uniquement le multiplicateur courant, un petit bouton sobre dans le langage visuel Proton, et le placer à un emplacement moins encombrant.

## Implémentation ciblée

- `apps/audiobook-app/src/main/java/app/local/audiobook/PlayerScreen.kt` : le bouton conserve le `SuiteTextAction` partagé (adaptateur du vrai `ProtonTextButton`), ne montre que `formatSpeed(speed)` (`1×`, `1,5×`, etc.), utilise un contour discret `SuiteColors.current().Line` / forme Core medium, et partage la rangée de l'accès aux chapitres. Pour un livre sans chapitres, il reste visible, aligné à droite. La rangée dédiée sous les commandes disparaît ; les huit choix de vitesse et les actions en cours sont préservés.
- `apps/audiobook-app/src/androidTest/java/app/local/audiobook/PlayerLayoutTest.kt` : nouvelles assertions de position relative du petit bouton avec Chapitres à échelles de police 1.0/1.6, et test ciblé du choix 2× sans chapitres.
- `apps/audiobook-app/src/androidTest/java/app/local/audiobook/acceptance/AudiobookSteps.kt` : les étapes F03 qui affirment la valeur sélectionnée cherchent le **multiplicateur exact dans le bouton** au lieu d'imposer le texte « Vitesse ». Les Gherkin F03 n'ont pas changé : ils spécifient la vitesse affichée, pas le libellé supprimé.
- Pas de nouvelle dépendance, ressource, permission, Gherkin ou modification de Calendar / `:design`.

## Vérification réellement effectuée

- `nix develop .#android -c ./gradlew :audiobook:testDebugUnitTest :audiobook:lintDebug :audiobook:assembleDebug :audiobook:compileDebugAndroidTestKotlin --max-workers=1 --console=plain` : **PASS** (Kotlin/AndroidTest compilés, lint et APK debug produits ; la tâche JVM déjà PASS était UP_TO_DATE). La nouvelle assertion UI est **compilée mais pas exécutée**.
- L'hôte affichait environ **1,6 Gio de swap libre sur 4 Gio** avec `android-dev` actif. Le démarrage de l'AVD de test supplémentaire avait consommé assez de swap lors des passes précédentes pour franchir le seuil de prudence de l'équipe ; il n'a donc pas été relancé ici. Pas de PASS prétendu pour F03 ni pour le nouveau rendu visuel sur l'AVD.
- Livraison conformément aux instructions : AVD propriétaire découvert `android-dev` / `emulator-5554` ; `adb install -r apps/audiobook-app/build/outputs/apk/debug/audiobook-debug.apk` **Success**, Audiobook topResumed puis Calendar topResumed et laissée ouverte. `app.local.audiobook` firstInstallTime inchangé `2026-11-25 21:40:02`; aucune donnée ni signature effacée. Aucun test destructif ni fixture sur cet AVD.

## Limites et prochain contrôle

Le changement de durée restante → **durée totale** demandé auparavant contredit toujours F02-S05/S06 et la procédure QA existante ; une révision du Specifier est requise et aucun ancien test n'a été affaibli. Le seeking en fin de livre et les sauts avant Play restent sans retest Android après leurs dernières corrections. Dès que les ressources et la spécification sont prêtes, relancer les contrôles sur un AVD AOSP dédié avec la configuration Swipe provisoire requise pour F04, puis restaurer sa configuration initiale. La QA indépendante, l'audio réel, GrapheneOS, les droits Proton et la signature release restent séparés.
