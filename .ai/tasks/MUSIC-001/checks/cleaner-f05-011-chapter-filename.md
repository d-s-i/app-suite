# Cleaner Report — MUSIC-001-F05 / noms de chapitres

## Status — PASS

**CRAP JVM + Android : 299 fonctions mesurées, maximum 6, aucun dépassement.** L’acceptation F05 configurée passe **29/29 en un passage**, après le correctif des libellés, sur `monorepo-001-test` hors ligne. Cette passe est distincte du précédent passage à 26/29 et de sa relance ciblée à 3/3.

## Next Step

Revue Architect ciblée sur la frontière de présentation et Hardener sur les assertions de priorité du nom de fichier, puis QA indépendante sur un seul APK corrigé. Aucune de ces phases n’a été lancée ici.

## Changes made

Documentation et suivi uniquement. Inspection du correctif : `BookTrackRecord.chapterLabel` est utilisé pour le chapitre courant, le dialogue, le mini-lecteur et les métadonnées de notification. Le tri, les identifiants de reprise et le transport ne sont pas modifiés par le correctif. Le chemin musique continue de lire `Track.title`. Aucun changement supplémentaire de code ou de test par Cleaner.

## Vérification

- **JVM Flow** : `:music:testDebugUnitTest --rerun` réussi dans la mesure JaCoCo. **Lint et acceptation** : `ANDROID_SERIAL=emulator-5562 ./gradlew --offline --max-workers=1 :music:lintDebug :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05` — [29/29](cleaner-f05-011-chapter-filename-evidence/acceptance.xml). Aucun nouvel échec DocumentsUI ; S23 inchangé.
- **Android + couverture** : build debug avec l’init script JaCoCo existant (`:music:assembleDebug :music:assembleDebugAndroidTest`) et APK Audiobook requis pour S01 sur l’AVD de test ; lots via `adb shell am instrument -w -r -e coverage true -e coverageFile <fichier.ec> -e musicVerifiedAvd monorepo-001-test -e class <liste> app.local.music.test/androidx.test.runner.AndroidJUnitRunner`. [77 cas distincts sur 27 lots valides](cleaner-f05-011-chapter-filename-evidence/observed.txt), pas une invocation unique. L’échec initial `AndroidAddedDateTest` (`NoSuchElementException` lors de la recherche d’un élément) est [conservé](cleaner-f05-011-chapter-filename-evidence/AndroidAddedDateTest.log) ; [relance réussie](cleaner-f05-011-chapter-filename-evidence/AndroidAddedDateTest-retry-1.log). Aucun compteur du lot échoué fusionné.
- **CRAP** : `crap "./gradlew --offline --max-workers=1 -I <merge-lots.gradle> :music:testDebugUnitTest --rerun :music:coverage --rerun" apps/music-app/src/main/java shared/design/src/main/java/app/suite/design/SuiteWheelPicker.kt --threshold 6` — sortie 0. [Rapport par fonction](cleaner-f05-011-chapter-filename-evidence/crap.edn) et [journal de la fusion](cleaner-f05-011-chapter-filename-evidence/crap.log). JVM régénéré et [27 fichiers Android frais](cleaner-f05-011-chapter-filename-evidence/counters.sha) ; aucun ancien compteur ou filtre de source ajouté. La propriété calculée `chapterLabel` n’est pas une fonction nommée dans le rapport canonique ; JaCoCo relève 4/4 instructions et complexité 1/1 pour `getChapterLabel`. Aucun score canonique revendiqué pour l’accesseur lui-même.
- **DRY / sites** : `dryer` (aucun candidat) et `mutate --scan` sur les mêmes chemins ; zéro mutant exécuté. Maximum 160 sites dans `MusicPlaybackService.kt`, inchangé par rapport à la passe précédente. Le fixe ne change qu’un accès au libellé dans ce service ; aucun découpage justifié par cette passe. `SuiteWheelPicker.kt` : 42 sites. `uml-quality` actualisé ; les anciens scores de mutation ne couvrent pas la nouvelle règle de nommage.
- Commandes Gradle et ADB dans `nix develop .#android`, un seul AVD actif à la fois. AVD de test arrêté. `android-dev` (`emulator-5554`) remis sur Calendar, sans réinstallation ni fixture.

## Remaining issues

- **Architect** : vérifier que la propriété de présentation reste interne à Flow ; aucune nouvelle dépendance ni changement de frontière identifié.
- **Hardener** : protéger la priorité du nom de fichier face à des métadonnées différentes. Les tests de nommage existent pour le lecteur ; à compléter selon besoin pour mini-lecteur et notification.
- **Tests / outillage** : aucun échec non reproduit en succès à l’issue des lots de cette passe, aucun outil manquant. Le passage étendu et sa relance restent distincts.
- **QA** : l’affichage du mini-lecteur et de la notification a été vérifié dans le code, pas rejoué indépendamment. Aucun commit, push ni publication.
