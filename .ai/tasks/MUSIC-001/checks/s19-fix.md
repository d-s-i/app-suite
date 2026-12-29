# MUSIC-001-F05 — Sélection de chapitre après un scan

`MainActivity.kt` résout le rang dans la liste effectivement affichée. `MusicPlaybackService.kt` reçoit le livre affiché et l’identifiant du fichier, vérifie la sélection et adopte la liste actualisée lors du choix, même si le fichier était déjà chargé. Le scan ne redémarre pas la lecture. Le choix conserve lecture/pause.

Deux tests Android (`MusicSteps.kt`, `AudiobookLibraryPlaybackTest.kt`) ajoutent le prologue à un livre chargé sans recréer l’activité ni le service. Ils vérifient un chapitre dont le rang a changé et un fichier absent de l’ancienne liste. [Validation ciblée : 2/2](s19-fix-target.log). [Tests JVM, lint et builds debug](s19-fix-build.log) : PASS. [Régression F05 et tests du lecteur](s19-fix-full.log) : 33/34 sur `monorepo-001-test` hors ligne. S16 profil « Terminés » a expiré en attendant DocumentsUI, avant l’assertion produit ; [relance isolée](s19-fix-s16-retry.log) : PASS sur le même build. Les deux nouveaux cas et les huit profils S23 passent dans la suite.

[Livraison](s19-fix-delivery.log) : APK debug installé en place sur `android-dev` (`emulator-5554`) ; Flow lancé puis Calendar remis au premier plan. Pas de publication. Les preuves des autres scénarios QA publics restent historiques.

## Revalidation indépendante et qualité

[Parcours public](../qa/evidence/f05-s19-fixed/public.log) sur l’APK livré, sur `monorepo-001-test` hors ligne : ajout de Prologue alors qu’Atlas est chargé, sans redémarrage. **Départ** est sélectionné à 0:30 en pause ; **Prologue** est sélectionné ensuite en lecture, sans mise en pause. Le défaut S19 n’est pas reproduit. Aucun contrôle audible revendiqué.

[Build, JVM et lint](s19-reverify-build.log) : PASS. [Campagne Android complète](s19-reverify-full.log) : **75/76**. L’unique échec concerne l’injection d’un toucher dans `MusicMediaSessionTest` (onglet Musique absent de l’arbre fusionné) ; [relance ciblée](s19-reverify-retry.log) **2/2**, sans annuler l’échec en suite. S19 et les nouveaux tests de sélection après scan passent en suite.

[CRAP JVM + Android frais](s19-reverify-crap.edn) : **293 fonctions mesurées, maximum 6, aucune au-dessus de 6**, avec les compteurs de la campagne à 75/76. DRY sans candidat, scan sans mutants (160 sites dans le service), couche qualité UML actualisée. Aucun code modifié dans cette revalidation. AVD de test arrêté ; `android-dev` [restauré avec Calendar](s19-reverify-restore.log), sans nouvelle installation. La QA publique globale reste incomplète.
