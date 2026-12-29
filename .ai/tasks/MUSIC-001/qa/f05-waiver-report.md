# QA Report — MUSIC-001-F05, reprise sans contrôles audibles

## Statut : FAIL — S19 après ajout d’un chapitre

Même APK debug `2474f7753677e9819df2b0b9ca40be8dc749a36f5dd92c1dbda6833c72905293`, sur `monorepo-001-test` hors ligne. L’audibilité et les repères parlés sont écartés avec l’accord du propriétaire, sans être déclarés vérifiés.

## Scénarios QA

| ID | Résultat | Preuve publique |
|---|---|---|
| S13 | PASS | [Premier scan](evidence/f05-waiver/s13.log) : Atlas et Solo seuls ; Départ puis Traversée, sans Racine ni Bonus. |
| S15 | PASS | [Ajout du prologue](evidence/f05-waiver/s15.log) : prologue en tête, Traversée conservé ; le compteur passe de 0:59 à 1:29, correspondant aux 30 s ajoutées avant ce chapitre. Contrôle oral écarté. |
| S19 | FAIL | [Premier essai](evidence/f05-waiver/s19-s20.log) et [reproduction](evidence/f05-waiver/s19-repro.log) : sélectionner Départ laisse Traversée actif après l’ajout du prologue au catalogue d’un livre déjà chargé. |
| S20 | PASS | [Après redémarrage](evidence/f05-waiver/s19-control-s20.log) : Départ à 0:30, puis Traversée à 1:10, en pause ; le prologue de 30 s fait partie de la timeline. |

S14, S16 et S18 restent PASS sur le même APK, selon le [rapport précédent](f05-current-build-report.md). S17, S21–S25 hors S20 ne sont pas déclarés réussis par cette reprise : observations incomplètes ou préparations restantes. La reprise visuelle de S24 sur le même APK est déjà documentée.

## Échecs

| ID | Attendu | Observé | Classification | Reproduit |
|---|---|---|---|---|
| S19 | Sélectionner Départ dans le sélecteur ferme ce dernier, affiche Départ et garde la pause. | Après S15, Atlas est en pause dans Traversée et affiche les quatre chapitres. Ouvrir Chapitres, toucher `01 - Départ · 00:00:40` : le sélecteur se ferme mais le lecteur reste sur Traversée. | Défaut produit. La revue du code montre que `BookReadingView` envoie l’index du catalogue affiché et que `selectBookChapter` le résout dans le livre actif ; les deux listes peuvent diverger après le scan. | Oui, deux fois ; après redémarrage Android, [le même choix fonctionne](evidence/f05-waiver/s19-control-s20.log). |
| S23, profil 1× (acceptation automatisée) | Le test exécute la mesure à 1×. | Exception `The current thread must have a looper!` dans le préchargement Compose, sans assertion de progression en échec. | Échec d’exécution automatisée, distinct du défaut public S19. | Non, [le profil seul](evidence/f05-waiver/retry.log) passe sur les mêmes APK. |

## Changements

- Réutilisation des fixtures QA parlées et de `scripts/public-view.mjs` sur l’AVD dédié ; le titre embarqué du prologue de cette copie a été aligné sur `00 - Prologue`. Aucun code, test, script ou paramètre permanent modifié. Fixtures de la séance supprimées avant la régression.
- `ANDROID_SERIAL=emulator-5562 ./gradlew --offline --max-workers=1 -Dorg.gradle.jvmargs=-Xmx1536m :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05` dans le shell Android : JVM/lint/build réussis ; [acceptation 28/29](evidence/f05-waiver/regression.xml), puis relance isolée **1/1**, sans annuler l’échec en suite. Parseur et [contrôle Gherkin](evidence/f05-waiver/gherkin-dry.json) exécutés. CRAP/DRY Cleaner restent ceux du même code ; aucun mutant lancé.
- AVD dédié arrêté ; `android-dev` [restauré avec Calendar](evidence/f05-waiver/restore.log), sans installation ni fixture.

## Points restants et décisions humaines

Corriger la sélection de chapitre quand le catalogue et le lecteur ont des listes différentes. Il faut prendre en charge aussi le choix d’un chapitre ajouté en cours de session, pas simplement remapper l’index d’un chapitre déjà chargé. Aucune décision produit nécessaire : la sélection doit respecter le chapitre visible. Les parcours publics non classés restent ouverts ; aucune autorisation de publication déduite.
