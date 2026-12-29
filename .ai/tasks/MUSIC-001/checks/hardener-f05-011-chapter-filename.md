# Hardener Report — MUSIC-001-F05 / noms de chapitres

## Status — PASS sur le périmètre ciblé

Le mini-lecteur et la notification sont désormais vérifiés avec un titre intégré différent. Le seul mutant canonique pertinent généré a été tué par assertion. Cela ne démontre pas par mutation le retour exact à la priorité du titre intégré : l’outil ne génère pas cette substitution.

## Baseline

- **Unit tests — PASS** : `:music:testDebugUnitTest --rerun` ; lint et assemblage debug réussis.
- **Acceptance** : baseline ciblée 3/3 avant puis après ajout du test. La [suite configurée](hardener-f05-011-chapter-filename-evidence/final.xml) termine à **28/29**. S15 échoue en préparation, avant lecture ou rescan, car `choose-audiobooks-folder` disparaît avant le clic Compose. Le cas réussit [seul dans la collecte](hardener-f05-011-chapter-filename-evidence/F05-1-retry-3.log), sans modification. Ce n’est pas un passage unique à 29/29 ; la cause du comportement intermittent n’est pas établie. S23 inchangé.
- **Build — PASS** : `./gradlew --offline --max-workers=1 :music:assembleDebug :music:assembleDebugAndroidTest`, et `ANDROID_SERIAL=emulator-5562 ./gradlew --offline --max-workers=1 :music:testDebugUnitTest --rerun :music:lintDebug :music:assembleDebug :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05` dans `nix develop .#android`. L’échec global de cette dernière commande est celui de S15, pas un échec de compilation ou de lint.

## Source mutation

- `mutate --verbose --mutate-all --use-existing-coverage --max-workers 1 --lines 487 --test-command '<adaptateur Android> label <source>' apps/music-app/src/main/java/app/local/music/MusicPlaybackService.kt`. L’adaptateur assemble les APK debug et lance S13, S14 et le nouveau test via AndroidJUnitRunner. Un worker de mutation, un worker Gradle, un seul AVD actif. Pas de mode différentiel. Les sorties agrégées incluent trois anciens mutants conservés à la ligne 219 ; ils ne sont pas crédités à cette passe. [Journal et copie du snapshot `.metrics/mutate/`](hardener-f05-011-chapter-filename-evidence/).
- **Sélection courante : 1/1 tué, 0 survivant, 0 non compilable, 0 timeout.** `MusicPlaybackService.kt:487`, `== → !=` : le test lit « Auteur inconnu » dans la notification au lieu de « 01 - Livre » ([assertion](hardener-f05-011-chapter-filename-evidence/label-run.SMGxpC)). Aucun mutant du getter ou de ses accès dans le lecteur/le mini-lecteur n’a été généré sur les lignes examinées. Aucune mutation manuelle ni score global revendiqué.
- **CRAP frais — PASS** : [299 fonctions, maximum 6, aucun dépassement](hardener-f05-011-chapter-filename-evidence/crap.edn). `crap "./gradlew --offline --max-workers=1 -I <merge-lots.gradle> :music:testDebugUnitTest --rerun :music:coverage --rerun" apps/music-app/src/main/java shared/design/src/main/java/app/suite/design/SuiteWheelPicker.kt --threshold 6` : compteurs JVM frais et 78 tests Android distincts sur 36 lots valides, sans exclusion de sources. Les lots échoués (`AndroidAddedDateTest`, F03 S10, F05 S16) sont écartés intégralement, puis leurs cas réussissent séparément, voir [journal](hardener-f05-011-chapter-filename-evidence/coverage-lots.log). Pas de revendication de 78/78 en une seule invocation. `dryer` sans candidat et `uml-quality` actualisé. Mutation Gherkin et tests de propriétés non configurés.

## Surviving mutants

Aucun parmi les mutants exécutés dans cette passe. Le retour exact à l’ancien comportement n’a pas été généré par `mutate` ; il reste vérifié par les assertions sur des fixtures à métadonnées divergentes, et non attribué au score.

## Changes made

- `AudiobookLibraryPlaybackTest.kt` et `MusicSteps.kt` : un MP3 nommé `01 - Livre.mp3` mais marqué « 01 - Première piste » doit afficher « 01 - Livre » dans le mini-lecteur et dans le texte de la notification ; le titre de la notification reste « Solo ». Les tests du lecteur et du dialogue restent inchangés.
- Aucune modification du produit. SHA-256 du diff de production identique avant et après. `git diff --check` OK.
- Instrumentation uniquement sur `monorepo-001-test` hors ligne, ensuite arrêté. [`android-dev` (`emulator-5554`) remis sur Calendar](hardener-f05-011-chapter-filename-evidence/restore.log), sans installation ni fixture. Aucun commit, push ni publication.
- **Suite : QA indépendante complète** sur un seul APK corrigé. Vérifier les quatre surfaces avec un titre intégré qui diffère, et garder séparé l’échec intermittent d’accès au dossier. QA non exécutée ici.
