# MUSIC-001 — Architect : état d’écran et accès SAF

**PASS** pour la revue ciblée approuvée. Entrées : spécification F01–F04, AC-MUSIC-01–11, Gherkin et procédure QA, rapports Coder et `cleaner-library.md`, code et tests actuels.

| Gravité | Zone | Constat et action |
| --- | --- | --- |
| Moyenne | `MainActivity.kt` | La composition détenait la disponibilité, les commandes et l’état des panneaux. `MusicScreenState.kt` encapsule ces données et la priorité de Retour ; il délègue la politique à `MusicTransport`, sans appeler Media3 ni le sélecteur. L’activité garde les effets, l’horloge et l’application des commandes. |
| Moyenne | `MusicLibraryAccess.kt` | Le résultat du sélecteur SAF (annulé, refusé, accepté après obtention du droit) est traité séparément du chargement asynchrone du dossier accepté. Ordre des effets et règles d’accès inchangés. |
| Info | Graphe Gradle | Music, Calendar et Audiobook restent des applications indépendantes consommant `:design`. Pas de dépendance inverse, module, permission ou API publique ajoutés. |

`MusicScreenStateTest.kt` vérifie que Retour depuis la file conserve le lecteur sous-jacent, puis permet de revenir à la bibliothèque. C’est un exemple déterministe de navigation ; pas de framework de propriétés ni de commande de contrôle architectural dédiée pour cette passe. Gherkin et procédure QA inchangés.

- `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS, 23 tests JVM.
- `:music:acceptanceTest` sur `monorepo-001-test` AOSP API 35 hors ligne : [18/18](architect-state-acceptance.xml), aucun ignoré.
- AVD d’acceptation arrêté ; APK installé en place sur `android-dev` (`emulator-5554` vérifié), Calendar lancé, 21 fichiers préservés.

Les rapports CRAP et DRY du Cleaner sont périmés pour la nouvelle source : les refaire sous Cleaner. Pas de nouvelle mesure CRAP/DRY sous Architect. Pas de couverture instrumentée Android activée, ni de QA indépendante ni de publication.
