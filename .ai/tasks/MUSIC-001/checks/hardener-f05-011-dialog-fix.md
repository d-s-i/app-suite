# Hardener Report — MUSIC-001-F05 / dialogue Chapitres

## Status

**PASS — Hardener clôturé.** Après l’arrêt du premier passage de couverture, la collecte par lots a fourni des compteurs frais pour les 77 tests Android prévus. CRAP combiné : **299 fonctions, maximum 6, aucune au-dessus du seuil**. La campagne de mutation reste à 4/7, avec trois survivants classés.

## Baseline

- **Unit tests — PASS** : 50 tests Flow relancés ; les tâches JVM Audiobook et Calendar sont à jour, pas forcées.
- **Acceptance — PASS** : S21 paysage non muté avant et après ajout des assertions (1/1 chaque fois), puis [29/29 sur F05 configuré](hardener-f05-011-dialog-evidence/final.xml), sans modification de S23. [Régressions du sélecteur](hardener-f05-011-dialog-evidence/consumers.log) : Audiobook 6/6, Calendar 2/2. Les preuves antérieures de la suite étendue restent à 75/77 puis 2/2 en relance ciblée, pas 77/77 en un passage.
- **Build et lint — PASS** : [Gradle debug, compilation des APK de tests et lint Flow](hardener-f05-011-dialog-evidence/final.log). Commande principale : `ANDROID_SERIAL=emulator-5562 ./gradlew --offline --max-workers=1 :music:testDebugUnitTest --rerun :audiobook:testDebugUnitTest :calendar:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05`, dans `nix develop .#android`. L’AVD de test `monorepo-001-test` hors ligne était seul actif. Il est arrêté ; aucune instrumentation ou installation sur `android-dev` ni sur le téléphone.

## Source mutation

- `mutate --verbose --mutate-all --no-coverage --max-workers 1 --lines 150,155,163 --test-command '<adaptateur> dialog shared/design/src/main/java/app/suite/design/SuiteWheelPicker.kt' shared/design/src/main/java/app/suite/design/SuiteWheelPicker.kt` ; [rapport complet, sortie 3](hardener-f05-011-dialog-evidence/mutation.log). Le scanner ne reconnaissait pas les lignes du module partagé comme couvertes ; utilisation de `--no-coverage` limitée à ces trois lignes, pas de score global. L’adaptateur construit `:music:assembleDebug :music:assembleDebugAndroidTest`, installe les APK actuels sur l’AVD dédié et lance `app.local.music.acceptance.MUSIC001F05AcceptanceTest#MUSIC001S21_row6` via AndroidJUnitRunner. Deux baselines internes (racine et worker) vertes. Un seul worker mutation et Gradle, AVD 1024 Mio, JVM Gradle 1024 Mio pour les builds mutants.
- Snapshot : `.metrics/mutate/app.suite.design.SuiteWheelPickerKt.edn` ; [copie et journaux par variante](hardener-f05-011-dialog-evidence/). Différentiel : **non**. Les mutations historiques du geste Vitesse ne sont pas incluses.
- **7 variants compilables : 4 tués par assertion, 3 survivants, 0 non compilable, 0 timeout. Score brut ciblé : 57,1 %.** Ligne 150, `+ → -` et `/ → *` : sélection centrée incorrecte détectée. Ligne 163, `- → +` : sélection incorrecte détectée ; `/ → *` : le choix demandé n’est plus affiché. Les journaux d’assertions correspondants sont `dialog-run.vU75iy`, `dialog-run.GT68As`, `dialog-run.Qi7Czm` et `dialog-run.Mr2NpF`.
- **Tentative initiale CRAP (historique)** : le passage Android opt-in JaCoCo a échoué avant F05 ([journal](hardener-f05-011-dialog-evidence/full.log)). `AndroidAddedDateTest` puis F04 S12 ligne 5 échouent, et le processus AndroidJUnitRunner plante sur S12 ligne 6 (`SnapshotStateObserver` multithread) ; pas de compteur valide à fusionner avec `:music:coverage`. Pas de score calculé à partir de ce passage. [DRY](hardener-f05-011-dialog-evidence/dry.log) : aucun candidat. Overlay non rafraîchi pour cette passe ; mutation Gherkin et propriétés non configurées.

## Clôture de la mesure CRAP

- Sur `monorepo-001-test` hors ligne, l’adaptateur existant a construit les APK avec l’opt-in JaCoCo et lancé `adb -s emulator-5562 shell am instrument -w -r -e coverage true -e coverageFile <fichier.ec> -e musicVerifiedAvd monorepo-001-test -e class <cas> app.local.music.test/androidx.test.runner.AndroidJUnitRunner`. [27 lots prévus](hardener-f05-011-dialog-coverage/batches.tsv) ; les cas F04 sont isolés, dont [S12 profil 6, PASS seul](hardener-f05-011-dialog-coverage/MUSIC001S12_row6.log). Aucun scénario d’acceptation séparé ni mutant rejoué.
- Les tentatives précédentes sont conservées : [lecture de la liste de lots interrompue](hardener-f05-011-dialog-coverage/first-incomplete.log), puis [collisions avec des fixtures résiduelles](hardener-f05-011-dialog-coverage/fixture-collision.log). Les fixtures identifiées ont été déplacées hors des dossiers parcourus sur l’AVD de test ; aucun compteur de ces tentatives n’a été fusionné.
- [Résultats par lot](hardener-f05-011-dialog-coverage/clean.log) : le lot F03 a échoué sur S09 avec une erreur interne Compose. Tout son fichier de couverture a été écarté ; les quatre cas F03 ont réussi séparément. La vérification finale du registre (`diff -u` après tri `LC_ALL=C` des deux fichiers) confirme les 77 identifiants attendus, une fois chacun. **77/77 sur l’ensemble des lots acceptés**, pas sur une invocation unique ni au premier passage.
- [30 fichiers `.ec` frais](hardener-f05-011-dialog-coverage/counters.sha) fusionnés avec les compteurs JVM régénérés via `crap "./gradlew --offline --max-workers=1 -I <merge-lots.gradle> :music:testDebugUnitTest --rerun :music:coverage --rerun" apps/music-app/src/main/java shared/design/src/main/java/app/suite/design/SuiteWheelPicker.kt --threshold 6`. Le journal Gradle liste les entrées fusionnées. [Sortie 0, 299 fonctions, maximum 6, zéro dépassement](hardener-f05-011-dialog-coverage/crap.edn). `SuiteChoicePopup` : 2, couverture 100 %. Pas d’exclusion de sources, de réutilisation de compteurs anciens, ni de changement du produit ou des assertions. `uml-quality` actualisé.
- AVD de test arrêté. [`android-dev` (`emulator-5554`) remis sur Calendar](hardener-f05-011-dialog-coverage/restore.log), sans installation ni fixture. Prochaine étape : QA indépendante, non lancée ici.

## Surviving mutants

| Location | Mutation | Classification | Action |
|---|---|---|---|
| `SuiteWheelPicker.kt:155` | `- → +` | Survit : le scénario 640 × 320 valide toujours la visibilité, les clics et le centrage, malgré la borne de hauteur plus permissive. Équivalence non démontrée hors de cette configuration. | Ne pas créditer de détection de la marge explicite ; étendre la validation aux tailles et fenêtres où la borne modifie l’accessibilité. |
| `SuiteWheelPicker.kt:155` | `0 → 1` | Équivalent dans les profils approuvés : leur hauteur moins 32 dp est déjà supérieure à 1 dp. | Classé, sans assertion artificielle sur une fenêtre de moins de 33 dp. |
| `SuiteWheelPicker.kt:163` | `0 → 1` | Le plancher de padding n’est pas atteint par la liste du profil testé ; équivalence globale non démontrée pour une liste aussi basse qu’une ligne ou moins. | Classé hors des conditions exercées ; conserver le garde, pas de détection revendiquée. |

## Changes made

- `apps/music-app/src/androidTest/java/app/local/music/acceptance/MusicSteps.kt` : S21 en paysage 640 × 320 vérifie après Cancel la position initiale, centre et confirme le dernier puis le premier choix et vérifie leur position, la fermeture du dialogue et la conservation de la pause. La sélection pendant la lecture reste couverte par S19. Les assertions existantes n’ont pas été retirées. La campagne n’applique pas de mutation du callback Cancel ou Select lui-même.
- Aucune modification du produit ; SHA-256 du diff de production identique avant et après la campagne. `git diff --check` réussi. Aucun commit, push ni publication.
- **Suite** : QA indépendante. Pour la QA indépendante : vérifier les deux boutons et les choix extrêmes sur petits profils, y compris Select en pause puis en lecture et Cancel sans changement de piste. QA non exécutée ici.
