# Architect Report — MUSIC-001-F05

## Statut : PASS

Revue de l’architecture sur les sources après Cleaner. Aucun changement de code ni de dépendance requis.

## Entrées

- [Demande](../task.md), [spécification et critères AC-MUSIC-13 à 25](../specification.md), [Gherkin S13–S25](../features/audiobooks-in-flow.feature) et [procédure QA](../qa/f05-procedure.md). La révision UX approuvée remplace la fiche et le démarrage automatique à la sélection ; elle correspond aux scénarios actuels.
- Graphe Gradle, manifestes, sources et tests JVM/Android de Flow, contrat du sélecteur partagé, [architecture](../../../architecture.md), [Coder](coder-f05-validation.md), [Architect précédent](architect-f05.md), [Cleaner](cleaner-f05.md) et [rapport combiné](cleaner-f05-finalgate-crap.edn).

## Constats

| Sévérité | Emplacement | Constat | Action |
|---|---|---|---|
| Conforme | `settings.gradle.kts` et dépendances des apps | Flow, Audiobook et Calendar dépendent de `:design`, pas les uns des autres. `:design` ne connaît pas les apps ; le sélecteur est de la présentation. | Conserver le graphe. |
| Conforme | `MusicPlaybackService`, `MusicSessionControls`, `MediaCommandRouter` | Un lecteur et une session dans Flow ; le service non exporté applique les effets et conserve la file musicale. Les commandes typées et la politique de transport ne dépendent pas de Media3. | Conserver le propriétaire unique du lecteur et des transitions. |
| Conforme | `AudiobookRules`, `AudiobookLibraryAccess`, `AudiobookCatalog` | Les règles de regroupement, d’ordre et de reprise sont testables hors Android. SAF, décodage des métadonnées et JSON de stockage sont à la périphérie. `flow-audiobooks` reste privé à Flow ; aucune migration depuis Audiobook. | Conserver les frontières. |
| Faible | `MainActivity`, `FlowShell`, `MusicPlaybackService` | L’activité coordonne encore le service concret et le rendu reçoit des modèles locaux. Ce couplage reste interne à Flow ; aucun contrat inter-app ni stockage n’est exposé. | Ne pas introduire de façade sans second consommateur ou besoin de remplacement. |

## Changements

Documentation et suivi uniquement. Pas de nouveau module, de modification d’encapsulation ou d’API, de test de propriétés ou de contrôle d’architecture ajouté. Les invariants d’ordre, de reprise, d’exclusivité et de routage sont vérifiés par les exemples existants ; aucune commande de propriétés ou d’architecture dédiée n’est configurée.

## Vérification

- **PASS** — [JVM Flow (49), lint, build debug non instrumenté et graphe résolu](architect-f05-post-cleaner-build.log) : `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:dependencies --configuration debugRuntimeClasspath`.
- **PASS** — [29/29 cas F05 configurés](architect-f05-post-cleaner-android.log) : `ANDROID_SERIAL=emulator-5562 ./gradlew --offline :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05` dans le shell Android, sur `monorepo-001-test` hors ligne.
- **NON APPLICABLE** — commandes dédiées de propriétés et d’architecture ; revue source et graphe résolu effectuée. Aucun mutant ni QA indépendante exécutés. AVD de test arrêté après vérification ; `android-dev` est resté arrêté, sans nouvelle installation.

## CRAP / DRY

Rapports Cleaner consultés : CRAP combiné ≤ 6 sur 287 fonctions, DRY sans candidat. Non relancés ; aucun changement de production ne les invalide.

## Risques et décisions

S24 en développement recrée l’activité/service : le redémarrage réel, le contrôle du son et la QA indépendante restent à faire. Hardener et publication restent séparés. Aucune décision architecturale de l’utilisateur requise.
