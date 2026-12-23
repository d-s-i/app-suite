# MUSIC-001 — Architect : glisser-déposer et chargement Media3

**PASS pour le périmètre approuvé**, sans changement produit. Entrées : spécification F02/F04 et lecture locale F01, rapport `cleaner-post-architect.md`, code de composition et tests existants.

- `QueueDrag.kt` : géométrie, identité, déplacement et calcul du dépôt dans un état sans Compose. `QueueView.kt` collecte les gestes, anime et transmet seulement le dépôt confirmé. Un test JVM vérifie le déplacement pour la bonne identité, une file modifiée et la disparition de l’entrée.
- `MusicSourceLoader.kt` : préparation des sources et durée de vie du fichier Ogg temporaire séparées de `MainActivity.kt`. L’effet de la piste sélectionnée reste responsable de l’annulation ; l’IO est hors fil principal et le contrôle de Media3 et la notification de disponibilité restent sur le fil principal. Pas de changement de module, de dépendance ni d’API publique.

`./gradlew --offline --max-workers=1 :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : PASS, 22 tests JVM. `:music:acceptanceTest` sur `monorepo-001-test` AOSP API 35 hors ligne : [18/18](architect-drag-source-acceptance.xml), aucun ignoré. AVD de test arrêté. APK installé en place sur `android-dev` (`emulator-5554`), Calendar laissé ouvert, 21 fichiers préservés.

Les rapports CRAP et DRY antérieurs sont périmés pour la nouvelle source : relancer Cleaner. Aucun score recalculé par Architect, aucun passage en QA indépendante. La couverture instrumentée Android reste une décision distincte.
