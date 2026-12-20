# Rappels visibles dans l’éditeur

Le bloc sous la répétition et avant la description affiche une cloche, `Add reminder` et les délais sélectionnés. Le bouton ouvre le sélecteur existant ; aucun rappel ajouté par défaut, aucun changement de stockage ou de livraison. Les tests F01 vérifient aussi le résumé ; le test d’accès S04 utilise le nouveau libellé.

`testDebugUnitTest`, `lintDebug`, `assembleDebug` et `assembleDebugAndroidTest` : succès. Le test d’acceptation sur l’AVD distinct a été interrompu avant exécution pour préserver la machine (swap saturé). APK debug installé en place et Calendar lancé sur `android-dev` (`emulator-5554`). Pas de publication.

## Approbation du design par le propriétaire

Le propriétaire a validé le sélecteur inspiré de Proton Calendar : écran plein format, retour et `Done` en haut, indicateurs ronds et libellés `… before`. La sélection multiple reste inchangée. Le build debug a été installé en place et Calendar ouvert sur `android-dev` (`emulator-5554`). Build, lint et tests JVM réussis ; cette validation du design ne remplace ni l’acceptation Android ni la recette GrapheneOS.
