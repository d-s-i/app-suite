# Cleaner Report — MUSIC-001-F05 / recherche S22

## Status — PASS

Le CRAP canonique JVM + Android mesure **299 fonctions, maximum 6, aucun dépassement**, sur toute la production Flow et `SuiteWheelPicker.kt`. `dryer` ne signale aucun candidat. Aucun mutant exécuté.

## Next Step

QA indépendante sur un seul APK corrigé : S22, toucher de la barre après avoir lancé la lecture sans quitter l’écran ; S21, vérifier le chapitre effectivement retenu après Select sur les deux profils paysage. Aucun changement de frontière nécessitant une nouvelle revue Architect.

## Changes made

Rapport, preuves et suivi uniquement. Aucun changement de production ou de tests par Cleaner. La revue confirme que le gestionnaire tactile invoque la commande courante et que `BookReadingView.seek` vérifie le livre actif au moment du geste. Le correctif ne change pas le tri, la représentation de la reprise ni le calcul des sauts ±15 s.

## Vérification

- Acceptation configurée post-correctif déjà exécutée sur les mêmes sources : [28/29](s22-live-seek-f05-full.xml), puis [S20 réussi seul](s22-live-seek-f05-retry.xml). S20 échoue initialement en préparation du dossier, avant les actions du scénario (`choose-audiobooks-folder` absent au clic). Ce n’est pas un passage unique à 29/29. [S22 et test de transition : 2/2](s22-live-seek-green.xml). Pas de nouvelle suite d’acceptation séparée ; les compteurs frais incluent les 29 cas F05, S23 inchangé.
- Build de couverture avec l’adaptateur Gradle JaCoCo existant (`:music:assembleDebug :music:assembleDebugAndroidTest`, avec opt-in Android) et Audiobook debug installé sur l’AVD de test pour S01. `adb -s emulator-5562 shell am instrument -w -r -e coverage true -e coverageFile <fichier.ec> -e musicVerifiedAvd monorepo-001-test -e class <liste> app.local.music.test/androidx.test.runner.AndroidJUnitRunner`, [liste des lots](cleaner-f05-011-s22-evidence/batches.tsv). **79 cas distincts sur 30 lots valides**, pas une seule invocation ; registre attendu et observé identiques. Les lots initialement échoués sont intégralement écartés. [Journal et relances](cleaner-f05-011-s22-evidence/run.log).
- `crap "./gradlew --offline --max-workers=1 -I <merge-lots.gradle> :music:testDebugUnitTest --rerun :music:coverage --rerun" apps/music-app/src/main/java shared/design/src/main/java/app/suite/design/SuiteWheelPicker.kt --threshold 6` : sortie **0**, [rapport](cleaner-f05-011-s22-evidence/crap.edn). JVM frais et [30 fichiers Android frais](cleaner-f05-011-s22-evidence/counters.sha), sans exclusion ni compteur incomplet. Scores `BookReadingView.seek` **2**, `AudiobookTimeline` **4**, `timelineGestures` **5**. Lint/build déjà réussis dans la régression post-correctif.
- `dryer` et `mutate --scan` sur les mêmes sources. [DRY](cleaner-f05-011-s22-evidence/dry.log) : aucun candidat. [Scan](cleaner-f05-011-s22-evidence/scan.log) : `MainActivity.kt` 54 sites, `AudiobookPlayerScreen.kt` 48, maximum historique 160 sur le service non modifié. `uml-quality` actualisé ; aucun résultat de mutation nouveau.
- `nix develop .#android` et wrapper du dépôt. Tests uniquement sur l’AVD hors ligne `monorepo-001-test`, désormais arrêté. [`android-dev` (`emulator-5554`) remis sur Calendar](cleaner-f05-011-s22-evidence/restore.log), sans réinstallation ni fixture.

## Remaining issues

- `AndroidAddedDateTest` (élément absent) et `MusicMediaSessionTest` (nœud `flow-tab-music` absent de l’arbre fusionné) ont échoué dans leurs lots initiaux, puis tous leurs cas passent lors des relances isolées sur le même build. Les journaux d’échec et de relance sont conservés ; la cause de ces intermittences n’est pas établie.
- Aucun outil manquant, pas de régression CRAP/DRY détectée. S22 reste à valider indépendamment sur le candidat ; Hardener peut cibler l’acheminement du saut avant et après démarrage. Aucun commit, push ni publication.
