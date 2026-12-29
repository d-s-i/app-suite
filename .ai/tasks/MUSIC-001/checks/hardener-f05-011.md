# Hardener Report — MUSIC-001-F05 / Flow 0.1.11

## Status

**PASS — 10/10 mutants compilables tués par assertion, aucun survivant ni timeout comptabilisé.** Un onzième variant est non compilable et hors du score. Les 20 mutants de 0.1.10 ne sont pas inclus.

## Baseline

- **JVM — PASS** : 50 tests Flow ; lint et assemblage debug passent. `./gradlew --offline --max-workers=1 :music:testDebugUnitTest --rerun :music:lintDebug :music:assembleDebug`.
- **Acceptance** : la [baseline initiale](hardener-f05-011-baseline-fail.xml) a fait **28/29**, S19 pause en échec avant la sélection, en attendant la fenêtre DocumentsUI. La [relance ciblée non mutée](hardener-f05-011-chapters-baseline.log) passe 4/4, dont les deux cas S19. Les baselines ciblées Vitesse et mini-lecteur passent 1/1 et 2/2. La [suite configurée finale](hardener-f05-011-final-accept.xml) passe **29/29** sur les sources originales : `ANDROID_SERIAL=emulator-5562 ./gradlew --offline --max-workers=1 :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05`. S23 inchangé (60 secondes réelles, ±2 s).
- La campagne instrumentée de couverture a fait **76/77** : S01 exigeait Audiobook, absent de l'AVD lors de ce passage. [S01 rejoué seul](hardener-f05-011-s01.log) avec l’APK debug Audiobook installé uniquement sur l’AVD de test : **1/1**, sans changement de code ni de test. Il ne s'agit pas d'un passage unique à 77/77.

## Source mutation

- Commande : `mutate --verbose --mutate-all --max-workers 1 --lines <lignes> --test-command '<adaptateur> <groupe> <source>' <source>`, dans `nix develop .#android`. L'adaptateur construit `:music:assembleDebug :music:assembleDebugAndroidTest`, installe les APK sur `monorepo-001-test` hors ligne uniquement et lance les classes sélectionnées via `adb shell am instrument`. Gradle limité à un worker, un seul AVD ; relance après OOM avec 1 GiB pour l’AVD et le compilateur Kotlin dans le processus Gradle. Les tentatives interrompues ne contribuent pas au score.
- [Chapitres](hardener-f05-011-chapters-final.log) : `AudiobookPlayerScreen.kt`, lignes 39, 53, 56, 58, 62, 63, couverture existante du code inchangé. S18, S19 en pause/lecture, S21 profil paysage. Relance différentielle `--since-last-run --lines 62` pour le survivant initial.
- [Vitesse](hardener-f05-011-speed-final.log) : `SuiteWheelPicker.kt`, lignes 71, 72 ; `--no-coverage` sur ces deux lignes uniquement, que le scanner jugeait non couvertes malgré les compteurs d’instructions JaCoCo. Test `speedSwipeChangesNarrationWithoutOpeningThePickerOrStartingPlayback`.
- [Mini-lecteur](hardener-f05-011-mini-final.log) : `MainActivity.kt`, lignes 118 et 142, couverture existante ; S17 et `libraryPlaybackStaysOnTheListAndResumesWithoutLosingTheDetailAction`. Ligne 118 rejouée après ajout de l’assertion sur le mini-lecteur Musique.
- Snapshot : `.metrics/mutate/`, avec [copies et preuves par variante](hardener-f05-011-device/). L’outil appelle « KILLED » tout test non nul, y compris les échecs de compilation ; le bilan ci-dessous reclasse ces cas à partir des journaux.

| Emplacement | Mutation | Résultat et observation |
|---|---|---|
| `AudiobookPlayerScreen.kt:39` | `false → true` | Tué : dialogue présent avant ouverture volontaire. |
| `AudiobookPlayerScreen.kt:53` | `true → false` | Tué : bouton non affiché dans le profil paysage. |
| `AudiobookPlayerScreen.kt:56` | `true → false` | Tué : toucher le bouton ne montre pas les chapitres. |
| `AudiobookPlayerScreen.kt:58` | `&& → \|\|` | Tué : dialogue présent sans ouverture volontaire. |
| `AudiobookPlayerScreen.kt:62` | `false → true` | Survivant initial, puis tué : Annuler doit fermer le dialogue, sans changer de chapitre. |
| `AudiobookPlayerScreen.kt:63` | `false → true` | Tué : la liste doit se fermer après sélection. |
| `SuiteWheelPicker.kt:71` | `/ → *` | Tué : la vitesse appliquée reste à 1× après balayage. |
| `SuiteWheelPicker.kt:72` | `!= → ==` | Tué : même assertion directe sur la vitesse appliquée. |
| `SuiteWheelPicker.kt:72` | `0 → 1` | Tué : même assertion directe sur la vitesse appliquée. |
| `MainActivity.kt:118` | `== → !=` | Tué par assertion : le mini-lecteur Musique manque pendant la lecture de A. |
| `MainActivity.kt:142` | `!= → ==` | **Non compilable** : Kotlin infère `Nothing?` pour l’invocation du slot. Pas compté comme tué. |

## Surviving mutants

Aucun survivant final ni mutant équivalent déclaré. **Score ciblé : 100 % des variants compilables (10/10)**, pas un score global Flow. Les délais de l’assertion Vitesse et du test S17 dans les premières passes ont été remplacés ou complétés par des assertions directes et les mutants concernés rejoués. Aucun échec ADB, OOM ou timeout n'est crédité comme une détection.

## Changes made

- `apps/music-app/src/androidTest/java/app/local/music/acceptance/MusicSteps.kt` : vérifie la fermeture sans changement de chapitre après Annuler, l’augmentation effective de vitesse et la présence du mini-lecteur Musique avant le parcours de conservation de la file. Les attentes F05 sont inchangées.
- Aucun changement de production par Hardener : SHA-256 des fichiers Kotlin de production Flow et design identiques au départ et à la fin ; `git diff --check` passe. Pas de mutation Gherkin ni de tests de propriétés configurés.
- Régressions : [CRAP frais JVM + Android](hardener-f05-011-crap-merged.edn), **299 fonctions, maximum 6**, aucune au-dessus. Fusion des deux captures Android issues du passage de 77 essais et de la relance S01 (`:music:coverage` + données JVM rafraîchies) ; `dryer` sans candidat et `uml-quality` actualisé. Aucune exclusion de sources.
- `monorepo-001-test` arrêté ; `android-dev` (`emulator-5554`) remis sur Calendar sans installation ni fixture. Aucun commit, push ni publication.
- **À vérifier en QA indépendante** : Chapitres visible sans défiler et interaction au toucher (y compris Annuler et sélection en pause/lecture), Vitesse au balayage, retour Musique avec file et reprise du livre. Ne pas assimiler cette campagne instrumentée à une vérification d’audibilité ou de redémarrage réel. QA non exécutée ici.
