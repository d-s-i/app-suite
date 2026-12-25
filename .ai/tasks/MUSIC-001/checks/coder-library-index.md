# Music — index local persistant

Correctif approuvé : lecture de l’index privé SQLite avant de scanner le dossier autorisé, puis inventaire différentiel hors du thread UI. Les fichiers identifiés par la même entrée, le même nom, la même taille et la même date réutilisent leurs métadonnées ; un fichier incomplet ou dont la lecture a échoué est réévalué. Les entrées disparues sont supprimées après un inventaire réussi, et un inventaire inchangé n’écrit pas en base. L’index est reconstructible, ne contient pas d’audio et ne demande aucune permission supplémentaire. Une actualisation échouée conserve la liste connue, sauf en cas de perte d’autorisation ; la lecture garde l’URI comme identité si les métadonnées changent.

- `nix develop .#android --command ./gradlew --offline --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest` : BUILD SUCCESSFUL, 33 tests JVM sans échec, lint et deux APK debug construits.
- `MusicIndexStoreTest` (persistance à la réouverture et suppression) compilé, non exécuté. Aucun chronométrage sur appareil ni nouvelle suite d’acceptation : 639 Mio de swap libre, sous la garde d’exécution. Aucun AVD lancé, aucun APK installé, aucune fixture injectée. La matrice F04 reste séparément à vérifier.

## Tentative de mesure avant/après

Un APK de mesure temporaire permettait de comparer, sur les mêmes 120 fichiers de test, une relecture complète et l’actualisation avec l’index. Il devait relever le délai entre la création de l’activité et le placement de la première ligne, ainsi que le nombre de lectures de métadonnées et la durée du scan. Sur le seul `monorepo-001-test` hors ligne, l’installation et la préparation des fichiers ont réussi, mais la garde a interrompu la mesure à 627 Mio de swap libre (seuil : 900 Mio), avant tout résultat exploitable. Le nettoyage a supprimé les fixtures de cette tentative, réinstallé l’APK debug normal, puis arrêté l’AVD. Les sondes temporaires ne figurent pas dans les sources. `android-dev` n’a pas été utilisé.

## Mesure avant/après réussie

Après l’arrêt temporaire de Waydroid, benchmark terminé sur `monorepo-001-test` hors ligne. Même APK de mesure, même appareil, 120 fichiers de test inchangés, cinq paires alternées (relecture complète forcée / index préalablement rempli), processus Music arrêté entre chaque ouverture. Les caches système n’ont pas été vidés. Le délai de liste est mesuré depuis `onCreate` jusqu’au placement de la première ligne, pas jusqu’à son affichage physique.

| Mesure | Sans index | Avec index |
| --- | ---: | ---: |
| Délai de la première ligne, médiane | 1 690 ms | 799 ms |
| Durée du scan, médiane | 921 ms | 231 ms |
| Lectures de métadonnées par ouverture | 120 (5/5) | 0 (5/5) |

Délai de liste (ms), sans index : 1752, 1666, 1647, 1690, 1708 ; avec index : 799, 797, 822, 792, 799. Durées de scan (ms), sans index : 943, 921, 923, 915, 921 ; avec index : 240, 226, 214, 234, 231. Les dix journaux bruts sont dans `/tmp/music-index-bench.8m4yGV/`. Les fixtures ont été retirées, l’APK normal réinstallé et l’AVD arrêté. Le lancement d’amorçage a mesuré 1 011 ms pour le premier scan des 120 fichiers et 1 902 ms jusqu’au placement de la première ligne (`prime.log`), un seul essai sur émulateur. Ce benchmark ne chronomètre pas la première indexation sur un téléphone, ne compare pas Musicolet et ne remplace pas l’acceptation Android.

## Acceptation Android sur le build avec index

`:music:acceptanceTest` sur `monorepo-001-test` hors ligne : [33/34 réussis](coder-library-index-acceptance-first.xml), dont les sept profils S12 et S06. Le seul échec est le test de persistance `MusicIndexStoreTest` : le processus de l’app n’a pas pu ouvrir la base dans le stockage privé du package de test. Test corrigé pour créer une base isolée au nom unique dans le contexte cible, toujours supprimée en fin de test. `:music:assembleDebugAndroidTest` : BUILD SUCCESSFUL après correction. La relance a été interrompue au démarrage de l’AVD à 554 Mio de swap libre, avant instrumentation : aucun succès revendiqué pour le test corrigé. AVD arrêté, `android-dev` non utilisé. Comparaison Musicolet non effectuée ; aucun téléphone connecté et Musicolet non trouvé dans Waydroid.

Relance ciblée après correction, avec surveillance de la RAM disponible et de la pression mémoire : [1/1 SQLite réussi](coder-library-index-sqlite.xml) sur `monorepo-001-test` hors ligne. L’index survit à la réouverture et la piste retirée n’est plus indexée. AVD arrêté ensuite, sans action sur `android-dev` ni changement système. La suite complète n’avait pas encore été rejouée à ce stade.

## Régression et livraison finales de développement

Deux relances intermédiaires ont isolé des problèmes de synchronisation des tests : [S08](coder-library-index-acceptance-s08.xml) consultait les positions avant que les quatre pistes soient présentes et [S12 profil 800 × 360 à 150 %](coder-library-index-acceptance-row7.xml) lisait une configuration Android en transition. `MusicSteps.kt` attend désormais les quatre pistes et le profil exact aux étapes concernées, sans retirer d’assertion ni modifier le code produit.

Dernière relance `:music:acceptanceTest` sur `monorepo-001-test` hors ligne : [34/34 réussis](coder-library-index-acceptance-final.xml), zéro échec ni test ignoré, dont les sept profils S12 et la persistance SQLite. AVD de test arrêté. APK debug `apps/music-app/build/outputs/apk/debug/music-debug.apk` installé en place sur `android-dev` vérifié (`emulator-5554`), sans fixture ; 21 fichiers dans `Music/` avant et après. Calendar relancé et confirmé au premier plan. Pas de publication ni de QA indépendante.
