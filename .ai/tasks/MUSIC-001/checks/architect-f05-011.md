# Architect Report — MUSIC-001-F05 / Flow 0.1.11

## Statut — PASS

Aucune modification de code requise. Les deux lecteurs de Flow partagent la présentation, pas un nouveau service ni un nouveau propriétaire de l’état de lecture.

## Entrées

[Demande](../task.md) et validation du propriétaire dans la conversation (alignement sur Musique, mini-lecteur commun, accès direct à Chapitres), [AC-MUSIC-13 à 25](../specification.md), [Gherkin](../features/audiobooks-in-flow.feature) et [procédure QA](../qa/f05-procedure.md). La liste reste défilable à l’intérieur du dialogue comme prévu en S21 ; son bouton ne nécessite pas de faire défiler le lecteur. Revue des sources et tests courants, des manifestes et du graphe Gradle, de la [validation Coder F05](coder-f05-validation.md) et des [tests ciblés de la révision UX](music-book-chapters-android.log), du [rapport Cleaner 0.1.11](cleaner-f05-011.md), de ses [mesures CRAP](cleaner-f05-011-crap-final.edn) et [DRY](cleaner-f05-011-dry-final.edn) et de l’[architecture](../../../architecture.md).

## Constats

| Sévérité | Emplacement | Constat | Action |
|---|---|---|---|
| Conforme | `PlaybackScreenLayout`, `MiniPlayer`, `FlowShell` | Le partage reste interne à Flow ; les écrans fournissent les contenus, l’art et les actions, sans partager les transitions de navigation ou la file. | Conserver ce périmètre. |
| Conforme | `SuiteChoicePopup`, `SuiteWheelPicker` | L’API publique supplémentaire est une surface de présentation avec un usage concret. Flow possède le déclencheur et l’ouverture de Chapitres ; Vitesse et les autres consommateurs utilisent le contrôle ajustable existant. Le popup ne reçoit que des libellés, un rang et des callbacks. | Conserver cette séparation ; pas de modèle de chapitre ou de persistance dans `:design`. |
| Conforme | `BookReadingView`, `MusicPlaybackService`, `MediaCommandRouter`, `MusicSessionControls` | Le rang est traduit en identifiant de fichier à partir de la liste affichée. Flow conserve un lecteur, un service et une session ; le service applique les commandes. Les règles JVM et le stockage/SAF restent app-locaux. | Garder les frontières et la reprise par identifiant. |
| Conforme | Graphe Gradle `debugRuntimeClasspath` | Les trois apps consomment `:design` ; aucune dépendance entre apps ni de `:design` vers une app. | Pas de changement de module ou de dépendance. |

## Changements

Documentation dans `.ai/architecture.md` et suivi de tâche. Aucun changement de code, d’encapsulation ou de dépendance. Pas de nouveau test de propriétés ni de règle d’architecture : les responsabilités vérifiées sont déjà contraintes par les modules et les cas UI existants ; aucune commande dédiée n’est configurée.

## Vérification

- **PASS — JVM** : `:music:testDebugUnitTest :audiobook:testDebugUnitTest :calendar:testDebugUnitTest` ; Gradle a validé les résultats à jour (50, 33 et 164 tests ; pas de réexécution forcée).
- **PASS — acceptance** : `ANDROID_SERIAL=emulator-5562 ./gradlew --offline --max-workers=1 :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05` dans `nix develop .#android` ; [29/29](architect-f05-011-acceptance.xml). Régressions du sélecteur : [6/6 Audiobook](architect-f05-011-audiobook.log) et [2/2 Calendar](architect-f05-011-calendar.log), sur le même AVD hors ligne `monorepo-001-test`.
- **PASS — builds** : assemblages debug de `:design`, `:music`, `:audiobook`, `:calendar`, APK de tests des consommateurs et `:music:lintDebug` dans la [campagne Gradle](architect-f05-011-gradle.log).
- **PASS — revue du graphe** : [quatre `dependencies --configuration debugRuntimeClasspath`](architect-f05-011-runtime-dependencies.log). **Non applicables** : commandes dédiées d’architecture et de propriétés (non configurées).
- AVD de test arrêté ; [`android-dev` (`emulator-5554`) restauré avec Calendar](architect-f05-011-restore.log), sans réinstallation ni fixture sur cet AVD.

## CRAP / DRY

Cleaner : 299 fonctions mesurées, maximum 6, aucun doublon candidat. Résultats consultés mais non relancés. Aucun changement de source ne les invalide ; pas de nouvelle passe Cleaner requise pour cette revue.

## Risques et décisions

Hardener puis QA indépendante restent à faire pour ce candidat. L’acceptance de développement ne couvre ni l’audibilité ni le redémarrage réel du téléphone. Aucune décision architecturale de l’utilisateur requise ; pas de commit, push ni publication.
