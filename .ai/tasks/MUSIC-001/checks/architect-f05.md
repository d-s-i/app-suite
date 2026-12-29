# MUSIC-001-F05 — séparation navigation et commandes média

Périmètre approuvé par le propriétaire : séparer l’état de navigation de son rendu et le routage des commandes média de la coordination Android. Aucun nouveau module, lecteur, service, format de stockage ni changement de scénario.

- `FlowNavigationState` possède l’onglet, le filtre et la sélection locale. `MainActivity` garde la composition, le cycle de vie et la coordination avec le service. La demande du lecteur actif reste prioritaire sur la sélection locale, comme auparavant.
- `MediaCommandRouter` répartit les quatre opérations selon la source active. `MusicSessionControls` traduit les callbacks Android et émet les mêmes actions de notification ; le service applique toujours les effets dans le même ordre, sur le même lecteur. Une action inconnue reste sans effet de transport.
- Trois tests JVM couvrent les transitions de navigation, la priorité du lecteur actif et les quatre actions sur les deux sources.

[Build et lint](architect-f05-build.log) : 47 tests JVM Music. [Acceptation de développement](architect-f05-android.log) : 32/32 sur `monorepo-001-test` vérifié, hors ligne. [Build debug non instrumenté](architect-f05-debug.log) et [livraison locale](architect-f05-delivery.log) : mise à jour en place sur `android-dev` (`emulator-5554`), Flow lancé avec succès, Calendar au premier plan. Ni QA indépendante ni publication.

La [mesure Cleaner sur le nouveau code](cleaner-f05-post-architect-crap.log) reste hors seuil : **24/264 > 6, max 42**, sélecteur partagé inclus. `MusicScreen` 12 → 10, `MusicPlaybackService.control` 12 → 6 ; `FlowNavigationState.readerBook` 2, `MediaCommandRouter.dispatch` 2 et `MediaCommandTarget.dispatch` 5. Les tests JVM du routage ne remplacent pas la vérification des commandes Android réelles (`navigateBookChapter` : 42, couverture 0 % sur cette campagne). DRY sans candidat, scan sans exécution de mutants (152 sites dans le service), couche qualité UML rafraîchie. Cleaner reste bloqué ; aucun changement de statut des features.
