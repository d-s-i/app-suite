# Architect — REMINDERS-001

**PASS.** Aucun changement de structure nécessaire. Après correction de la préparation du test PERSISTENCE-001-S10, la régression Gradle complète a réussi sur AOSP. Les essais interrompus ou en échec sont conservés ci-dessous pour l’historique.

## Entrées

Demande et contrat approuvés, critères AC-REMINDERS-01 à 11, Gherkin F01–F03 et procédure QA ; sources, tests JVM et d’acceptation, configuration des trois modules et manifeste Calendar ; rapports Coder F01–F03, approbation du sélecteur, rapport Cleaner et XML de sa régression ; `.ai/architecture.md`, rapports CRAP/DRY et couverture JVM existants.

## Constats

| Priorité | Emplacement | Constat et décision |
|---|---|---|
| Conforme | `settings.gradle.kts` et dépendances des modules | `:calendar → :design ← :audiobook`, sans dépendance inverse. Contrôles de thème et d’icônes partagés, aucune règle des rappels dans les consommateurs voisins. |
| Conforme | `ReminderDelivery.kt` / `AndroidReminders.kt` | Calcul par événements, instant et zone explicites, sans Android, SQLite ni IO ; l’adaptateur conserve l’état technique, sérialise la planification et vérifie l’échéance contre les événements enregistrés avant publication. Récepteurs non exportés ; APK sans permission Internet. |
| À surveiller | `LocalEvents`, `CalendarBackup`, `ReminderDelay` | Le masque stable est partagé par deux formats versionnés ; les bits existants ne doivent pas être réaffectés. SQLite possède les choix sur la série, pas le volet de notification ni le format de document. L’état dérivé des alarmes n’est pas transféré. |
| À surveiller | `AndroidReminders`, `ReminderDelivery` | File plafonnée à 256 cibles, échéance de recharge et travail de réception asynchrone sous verrou. Les tests nominaux ne mesurent ni la densité extrême ni les délais selon l’OS. Pas de nouveau port ou module sans besoin démontré. |

## Changements

Documentation et suivi uniquement. Aucun changement de module, dépendance, contrat, encapsulation ou assertion. Pas de framework de propriétés ni de commande de contrôle d’architecture configurés ; aucun ajout. Les invariants sensibles (déduplication, fenêtres, rappels reportés, capacité et aller-retour du format) ont déjà des tests déterministes ; préférer ces vérifications aux tests génératifs sans besoin identifié.

## Vérification

- `:calendar:testDebugUnitTest`, `:calendar:testAcceptanceGenerator`, `:calendar:lintDebug`, `:calendar:assembleDebug` : PASS ; bilan JVM à jour (158 cas), 13 tests générateur exécutés.
- `:calendar:acceptanceTest --offline` sur AOSP API 35 hors ligne : **FAIL PERSISTENCE-001-S10** (`FailureSteps.kt:121`, expiration Compose après 5 000 ms à l’étape Back), puis arrêt mémoire (2 253 Mio de RAM disponible, zéro swap pour l’émulateur) ; aucun XML complet de cette passe. Journal : `/tmp/rem-architect.log`.
- Reprise avec AndroidJUnitRunner et AVD jetable propre : **3/4**, F01 2/2 et livraison réelle 1/1 ; même timeout S10 reproduit ([trace](f03-device-evidence/architect-focused.log)). Des difficultés Back ont déjà été documentées sur PERSISTENCE ; cette occurrence ne permet pas de trancher entre comportement et orchestration du test. Aucun test modifié, aucun appareil propriétaire touché, AVD arrêté.
- Tests de propriétés et contrôle d’architecture automatisé : non configurés. Revue statique du graphe, du manifeste et des imports réalisée.

## CRAP / DRY

Rapports Cleaner consultés (446 fonctions, max 6 ; migrations versionnées conservées). Aucune invalidation ni relance requise par cette revue documentaire.

## Diagnostic ciblé de S10

Les traces du premier échec montrent une transition IME suivie d’une expiration après l’envoi de Retour. La mise au point forcée sur le bouton Save n’a pas été acceptée par Compose en mode tactile. Un second essai a supprimé explicitement le focus du champ de description et vérifié la perte du focus avant l’envoi de la touche système : le même délai a expiré. Le focus du champ ne suffit donc pas à expliquer l’échec. La variante utilisant l’action système `GLOBAL_ACTION_BACK` a compilé, mais n’a pas été lancée sur appareil faute de marge RAM. Les variantes expérimentales ont toutes été retirées ; la source du test et ses assertions sont inchangées. Journaux : `/tmp/rem-arch-s10-r1.log`, `/tmp/rem-arch-s10b-r1.log` et `/tmp/rem-arch-s10-build3.log`. Aucun nouvel essai de régression complète.

## Cause observée de S10

La trace temporaire de `dispatchKeyEvent` et du callback de l’éditeur montre que, lors de l’échec, l’activité reçoit uniquement `ACTION_UP` pour Retour, sans `ACTION_DOWN`, juste après la transition du clavier. Le callback de l’éditeur ne s’exécute pas. Dans le même environnement, avec 350 ms de stabilisation après la disparition du clavier, l’activité reçoit les deux événements, le callback s’exécute avec `failedWrite=true` et S10 réussit trois fois de suite. [Trace comparative](f03-device-evidence/architect-s10-input-trace.log). Le correctif est limité à la préparation du test (`FailureSteps.kt`) ; la touche système et les assertions restent identiques. Les traces temporaires ont été retirées du code de production. Une régression complète du test corrigé reste nécessaire ; aucune invalidation des mesures de production CRAP/DRY.

## Suite

Le 2 décembre, la version finale sans traces de production a passé les **7 vérifications ciblées** : PERSISTENCE-F03 (4/4, dont S10), REMINDERS-F01 (2/2) et livraison réelle (1/1). [Trace](f03-device-evidence/architect-final-targeted.log). La commande Gradle a exécuté les 158 tests JVM et les 13 du générateur, lint et compilation debug, puis la garde RAM l’a arrêtée après compilation du test et avant instrumentation (2 218 Mio disponibles ; `/tmp/rem-arch-final.log`). Une tentative directe sans Gradle a enregistré **95 réussites et aucun échec** avant interruption mémoire (2 034 Mio disponibles ; `/tmp/rem-arch-proof.log`). Pas d’XML final. Les AVD jetables ont été arrêtés et aucun appareil propriétaire modifié.

**Passe finale — 2 décembre, 04:25 UTC.** `ANDROID_SERIAL=emulator-5582 ./gradlew --no-daemon --max-workers=1 '-Dorg.gradle.jvmargs=-Xmx640m -Dfile.encoding=UTF-8' :calendar:acceptanceTest --offline` a terminé avec le code 0 en 13 min 50 s. [XML](f03-device-evidence/architect-final-gradle.xml) : **222 réussis, 10 ignorés, 0 échec sur 232**. S10 a réussi. Sept cas REMINDERS ignorés par défaut ont déjà réussi selon leurs modalités séparées chez Cleaner ; les trois exclusions PERSISTENCE restent inchangées. Émulateur jetable hors ligne arrêté, zéro swap pour l’émulateur. Aucun appareil propriétaire touché, aucun déploiement ni publication.

Architect terminé. CRAP/DRY non invalidés (seul le pilotage d’un test Android a changé). Suite : Hardener ; veille profonde, limites de plateforme, QA indépendante et GrapheneOS restent à vérifier. Aucune décision produit requise ici.
