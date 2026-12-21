# AUDIOBOOK-001 — alignement des commandes du lecteur

`apps/audiobook-app/src/main/java/app/local/audiobook/PlayerScreen.kt` aligne les icônes de saut et le texte du multiplicateur sur l'axe du bouton Lecture/Pause. Les sauts sont disposés symétriquement autour de Lecture/Pause ; les légendes « 15 » restent sous leurs icônes et dans leurs zones tactiles. Le multiplicateur reste sans bordure à droite de +15 s. Aucun comportement audio changé.

`apps/audiobook-app/src/androidTest/java/app/local/audiobook/PlayerLayoutTest.kt` vérifie maintenant le centre des éléments visibles, et pas seulement celui des zones tactiles, ainsi que l'espacement symétrique sur 288dp de largeur utile.

- `nix develop .#android -c ./gradlew :audiobook:testDebugUnitTest :audiobook:lintDebug :audiobook:assembleDebug :audiobook:compileDebugAndroidTestKotlin --max-workers=1 --console=plain` : PASS. Résultats JVM : 8/8. Tests UI compilés mais non exécutés ; pas de second AVD démarré avec 1156 Mio de swap libre.
- APK debug installé en place sur `android-dev` (`emulator-5554`) avec `adb install -r`, succès. Audiobook a démarré ; Calendar a été remis au premier plan. Aucune donnée effacée, aucun test avec données de test sur cet AVD.
