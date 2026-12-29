# Architect Report — MUSIC-001-F05 / dialogue Chapitres

## Statut — REVISE

La frontière de présentation est adaptée ; aucune correction structurelle requise. Deux tests Android de rendu du focus restent en échec sur le candidat normal, hors F05. La vérification globale ne peut pas être déclarée PASS.

## Entrées

[Demande](../task.md), [spécification et AC-MUSIC-21](../specification.md), [Gherkin](../features/audiobooks-in-flow.feature), [procédure QA](../qa/f05-procedure.md), [défaut observé avant correction](../qa/f05-011-report.md), [preuves du correctif](../qa/evidence/f05-011-dialog-fix/), [Coder](coder-f05-validation.md), [Cleaner après correction](cleaner-f05-011-dialog-fix.md), [Hardener historique](hardener-f05-011.md) et [architecture](../../../architecture.md). Revue des sources et tests courants, des consommateurs et des configurations Gradle.

## Constats

| Sévérité | Emplacement | Constat | Action |
|---|---|---|---|
| Conforme | `SuiteChoicePopup` dans `:design` | L’adaptation de la hauteur reste dans le dialogue partagé. Le titre et les actions sont mesurés avant la liste, qui utilise l’espace restant, plafonné à 240 dp. Le retrait des extrémités est calculé à partir de la hauteur de la liste et de celle d’une ligne. Aucune API de lecture ni de stockage n’est introduite. | Conserver cette responsabilité dans `:design`. |
| Conforme | `AudiobookPlayerScreen`, `BookReadingView` | Flow reste propriétaire du déclencheur au toucher, de l’ouverture, du chapitre et du lien rang → identité de piste. Le dialogue renvoie un choix et ne pilote ni lecture ni persistance. | Conserver le lecteur, le service et la session uniques. |
| Conforme | Graphe Gradle résolu | `:music`, `:audiobook` et `:calendar` dépendent chacun de `:design` ; aucune dépendance inverse ou entre apps. | Aucun changement de graphe. |
| Ouvert | `TransportFeedbackTest.kt:50,83` | Le trait rouge attendu n’est pas observé dans les deux tests ciblés sur APK normal. Ils montent des contrôles de test isolés, sans ouvrir de dialogue Chapitres. La relation causale avec le correctif ou le moteur de rendu n’est pas démontrée. | Comparer avec le binaire antérieur dans les mêmes conditions avant d’attribuer la cause. |

## Changements

Documentation et suivi uniquement. Aucun changement de code, d’API, d’encapsulation ou de tests. Pas de nouveau test de propriétés ni de règle d’architecture : la validation pertinente porte sur les dimensions et interactions existantes ; aucune commande dédiée n’est configurée.

## Vérification

- **PASS — JVM, compilation, build et lint** : `:music:testDebugUnitTest --rerun :audiobook:testDebugUnitTest --rerun :calendar:testDebugUnitTest --rerun :music:lintDebug` et assemblages debug, dans la [campagne Gradle](architect-f05-011-dialog-f05.log).
- **PASS — acceptance F05** : `ANDROID_SERIAL=emulator-5562 ./gradlew --offline --max-workers=1 :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05` — [29/29](architect-f05-011-dialog-f05.xml). [Régressions partagées](architect-f05-011-dialog-consumers.log) : Audiobook 6/6, Calendar 2/2.
- **FAIL — rendu du focus** : `:music:acceptanceTest -Pandroid.testInstrumentationRunnerArguments.class=app.local.music.TransportFeedbackTest` — [0/2](architect-f05-011-dialog-focus.xml). Pas de comparaison sur APK antérieur exécutée.
- **PASS — graphe** : [quatre `dependencies --configuration debugRuntimeClasspath`](architect-f05-011-dialog-runtime.log). Commandes de propriétés et d’architecture dédiées : non configurées.
- Tests Android uniquement sur `monorepo-001-test` hors ligne, ensuite arrêté. [`android-dev` (`emulator-5554`) restauré sur Calendar](architect-f05-011-dialog-restore.log), sans réinstallation.

## CRAP / DRY

[Rapports Cleaner après correctif](cleaner-f05-011-dialog-fix.md) consultés : 299 fonctions, maximum 6, aucun candidat DRY. Aucun changement de production : rapports non invalidés, non relancés. Le verdict Cleaner REVISE n’est pas levé.

## Risques et décisions

Aucune décision d’architecture requise. Diagnostic du focus à compléter avant de clôturer ; pour Hardener, vérifier la hauteur disponible et la capacité à centrer/puis valider les choix extrêmes. QA indépendante et publication non lancées. Aucun commit ni push.
