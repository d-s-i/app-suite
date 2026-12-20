# QA Report — PERSISTENCE-001

## Status

**PASS — 14 cas sur 14 sur AOSP API 35, avec les exceptions de préparation approuvées pour S09–S12.** Publication non autorisée. Après autorisation, le candidat debug a été installé sur un AOSP API 35 neuf, dédié et hors ligne (`persistence-public-qa`). Un redémarrage a été déclenché depuis le menu Android visible. Le téléphone et `android-dev` n’ont pas été modifiés.

## QA scenarios

Les 14 cas sont classés sur observations publiques. Pour S12, la non-modification des fichiers est confirmée en plus par comparaison d’empreintes sur la fixture jetable. `result.json` enregistre le verdict et son périmètre.

| ID | Scenario | Result | Evidence |
|---|---|---|---|
| S01 | Persistance après fermeture via Récents | **PASS** | [Preuves S01](evidence/s01/) : Dentist, 15 février 2028, 09:00–10:00, Checkup après relance depuis le lanceur. |
| S04 | Persistance d’une modification et d’une suppression | **PASS** | [Preuves S04](evidence/s04/) : Keep apparaît une fois avec Updated ; Remove reste absent après relance. |
| S02 | Série et exception après redémarrage | **PASS** | [Captures XML et journaux](evidence/s02/). Avant et après : une occurrence par jour, Course les 15, 17 et 18 février 2028, Custom le 16 ; toutes affichées en journée entière, tous les jours. |
| S03 | Mise à niveau en place | **PASS sur le couple debug archivé** | [Preuves S03](evidence/s03/) : code 2 → 3, même signature et même date de première installation ; Picnic reste le 15 février 2028 en journée entière, sans import ni connexion. |
| S05 | Aller-retour sur une autre installation | **PASS** | [Source](evidence/s05-source/) et [destination](evidence/s05-destination/) : Dentist à 09:00 avec Checkup le 15 février 2028, Course quotidien et occurrence Custom le 16 ; import manuel hors ligne sur une installation neuve. |
| S06 | Remplacement et restauration | **PASS** | [Preuves S06](evidence/s06/) : avertissement, copie accessible dans Downloads, remplacement sans fusion, restauration de Existing avec sa description et retrait de Imported. |
| S07 | Annulation de l’import | **PASS** | [Preuves S07](evidence/s07/) : deux exports créés dans Downloads ; annulation au dialogue et maintien de Existing avec Original details, sans Imported. |
| S08 | Refus de fichiers invalides et tronqués | **PASS, deux cas** | [Preuves S08](evidence/s08/) : erreur visible dans les deux cas, aucune action de remplacement ou de récupération, seul Existing reste affiché avec Original details. |
| S09 | Échec de sauvegarde, brouillon conservé, nouvelle tentative | **PASS** | [Erreur et brouillon](evidence/storage/save-full.xml), [nouvelle tentative](evidence/storage/retry-success.xml), [Original après abandon et relance](evidence/storage/discard-original-reopened.xml). |
| S10 | Avertissement à l’abandon d’un brouillon non sauvegardé | **PASS** | [Retour système](evidence/storage/back-warning.xml), [Revised toujours éditable](evidence/storage/continue-editing.xml), [Original après relance](evidence/storage/discard-original-reopened.xml). |
| S11 | Échec de suppression et nouvelle tentative | **PASS** | [Erreur et détails intacts](evidence/storage/delete-full.xml), [absence après nouvel essai](evidence/storage/delete-retry.xml) et [après relance](evidence/storage/delete-closed-reopened.xml). |
| S12 | Données locales illisibles | **PASS sur panne provoquée approuvée** | [Événement avant panne](evidence/s12/saved-before-fault.xml), [erreur au lancement](evidence/s12/launch-with-unreadable-data.xml), [empreintes et journal](evidence/s12/run.log). |
| S13 | Conservation des réglages de rappel | **PASS** | [Après relance](evidence/s13-source/after-relaunch.xml), [après import sur une seconde installation](evidence/s13-destination/after-import.xml), [journal](evidence/s13/run.log). |

## Failures

Aucun écart produit constaté sur S01, S02 ou S04. Pour S01, la première lecture du détail attendait le format 24 h alors qu’Android affichait `9:00 AM – 10:00 AM` ; le sélecteur vérifie désormais la même plage dans les deux formats. Le premier geste de fermeture n’a pas retiré la carte de Récents ; corrigé puis vérifié avant et après le geste. S01 a repris depuis le détail déjà sauvegardé, sans nouvelle création. S04 a été vérifié d’un seul tenant. Corrigé côté script : localisation du champ titre et route de redémarrage par les Réglages rapides. Après le redémarrage, une alerte système Quickstep a consommé une étape de navigation ; la vérification a repris sur le même appareil et les mêmes données, sans second redémarrage. Le script avait confirmé le changement d’identifiant de démarrage avant cette reprise. La série synthétique a été supprimée via Calendar et l’émulateur arrêté. Captures PNG et traces complètes : `/tmp/persistence-public.x79l9n/`.

Les vérifications hôte suivantes ne constituent pas une QA fonctionnelle :

- `parse-gherkin` et `check-gherkin-dry` ont abouti pour les trois features (17 signalements DRY consultatifs, 8/3/6). Le générateur Gradle a également abouti.
- `./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance :calendar:lintDebug :calendar:assembleDebug --offline` a réussi avec l’override AAPT2 Nix. Tâche JVM à jour, 12 tests du générateur exécutés et réussis, build debug et lint OK. Pas de nouvelle exécution de `:calendar:acceptanceTest` : elle installe des APK sur une fixture dédiée et aucune n’était connectée ni autorisée pour cette passe.
- `aapt dump badging`, `apksigner verify --print-certs` et `aapt dump xmltree` : candidat debug `app.local.calendar`, version code 2, certificat SHA-256 `24324e7bff5dd16cb5548385e58829fa9c9486bbd2446e39574953b1e76da89a`, APK SHA-256 `6efa52a470f11a537516875e5854d52f55e53bbce1634a40e8d41f4d3334f095`. Manifest embarqué : `allowBackup=false`, `fullBackupContent=false`, référence aux règles d’extraction, aucun `uses-permission` déclaré. Les sections cloud et transfert excluent chacune `root`, `file`, `database`, `sharedpref` et `external` pour `.`. Ce contrôle statique ne couvre ni un nouvel APK release ni le comportement de l’OS.
- Les résultats CRAP/DRY du Hardener restent ceux du dernier code inchangé ; ni réexécutés ni utilisés comme preuve QA. Sorties de précontrôle : `/tmp/persistence-qa.P7F71l/`.

## Changes made

- Extension de `scripts/transfer.mjs` : `ANDROID_SERIAL=emulator-5582 QA_EVIDENCE=/tmp/persistence-public.x79l9n/s08 node .ai/tasks/PERSISTENCE-001/qa/scripts/transfer.mjs s08` — exit 0. Le SDK Android a transféré uniquement les fichiers synthétiques via Downloads partagé : texte ordinaire (43 octets) et copie tronquée d’un export Calendar (166 → 165 octets). Import et observations via le sélecteur Android et Calendar, aucune lecture ou écriture dans les données privées. Les événements et les trois fichiers ont été supprimés par l’interface ; AVD arrêté. `node --check` et `git diff --check` réussis. Captures PNG dans le répertoire d’évidence de la commande, journal et XML clés dans `evidence/s08/`.

- `scripts/transfer.mjs` : `ANDROID_SERIAL=<serial> node .ai/tasks/PERSISTENCE-001/qa/scripts/transfer.mjs s06` (ou `s07`), Calendar au premier plan sur la même installation dédiée hors ligne. S06 exécuté d’un seul tenant ; S07 repris avec `QA_TRANSFER_PREPARED=1` après correction du sélecteur DocumentsUI (l’identifiant du champ nom est partagé avec les libellés de fichiers ; cibler le champ éditable). Aucune divergence produit observée. `node --check` a réussi. Vérifications et nettoyage via l’interface ; les six fichiers synthétiques ont été supprimés dans Downloads et l’AVD arrêté. Captures PNG et journaux complets : `/tmp/persistence-public.x79l9n/s06/`, `/tmp/persistence-public.x79l9n/s07-run4/`.

- `scripts/relaunch.mjs` : `ANDROID_SERIAL=<serial> node .ai/tasks/PERSISTENCE-001/qa/scripts/relaunch.mjs s01` (ou `s04`) sur la fixture dédiée avec Calendar au premier plan. La reprise S01 a utilisé `QA_S01_SAVED=1` depuis le détail de Dentist déjà sauvegardé. `node --check` et les exécutions S01/S04 ont réussi. Les occurrences synthétiques ont été supprimées par l’interface et la fixture arrêtée ; captures PNG dans `/tmp/persistence-public.x79l9n/s01-final/` et `/tmp/persistence-public.x79l9n/s04/`.

- Script QA : `scripts/s02.mjs` utilise les sélecteurs publics d’EVENTS-001. Depuis Mois, février 2028, sur la fixture approuvée : `ANDROID_SERIAL=<serial> QA_REBOOT_APPROVED=1 node .ai/tasks/PERSISTENCE-001/qa/scripts/s02.mjs`. La vérification a été achevée en deux phases documentées dans les journaux : `QA_S02_PREPARED=1` depuis Jour le 15 février (série déjà saisie), puis `QA_S02_AFTER_REBOOT=1` pour reprendre uniquement les observations après le redémarrage. La dernière version du script a passé `node --check` et sa reprise post-redémarrage ; elle n’a pas été relancée d’un seul tenant, ce qui aurait exigé un nouveau redémarrage.
- Produit, tests, spécifications, configuration Android et signatures : inchangés. Rapport et suivi uniquement.

## Dernier précontrôle S03 — 2026-12-01

`scripts/upgrade-preflight.mjs OLD_APK NEW_APK` exécute `aapt dump badging` et `apksigner verify --print-certs` sans contacter d’appareil. Sur le couple debug archivé : même identifiant `app.local.calendar`, même certificat, version code 2 → 3. Le contrôle négatif avec le même APK des deux côtés a bien été refusé (exit 4). Le code 3 archivé est un build de test antérieur, pas le candidat debug courant, et ne constitue pas un contrôle release. Journal et empreintes dans `/tmp/persistence-qa-resume.LDrsCF/`. Aucun nouvel essai public ou installation dans cette passe.

La commande hôte `./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance :calendar:lintDebug :calendar:assembleDebug --offline` a réussi (JVM à jour, 12 tests générateur exécutés). Les trois features ont passé `parse-gherkin` et `check-gherkin-dry` ; syntaxe Node et `git diff --check` OK. Sans appareil connecté et sans autorisation pour une nouvelle installation de régression, l’acceptation Android n’a pas été relancée.

## Exécution publique S03 — 2026-12-01

Avec l’autorisation explicite, sur l’AOSP neuf hors ligne `persistence-upgrade-qa` (`emulator-5582`) : installation `adb install` du code 2 archivé, création et vérification de Picnic via `relaunch.mjs s03-before`, puis mise à niveau `adb install -r` du code 3 archivé, ouverture de Calendar et vérification via `relaunch.mjs s03-after`. Les journaux dans `evidence/s03/` attestent les deux succès d’installation et la date de première installation inchangée. Aucun effacement ni désinstallation. Picnic supprimé via Calendar après vérification ; émulateur arrêté. Captures PNG : `/tmp/persistence-qa-s03.4xAmCa/`. Ce test indépendant ne couvre ni l’APK candidat actuel ni un APK release. Seul le script QA a changé ; pas de nouvelle régression Gradle dans cette passe.

## Préparation publique S05 — 2026-12-01

`ANDROID_SERIAL=emulator-5582 QA_EVIDENCE=/tmp/persistence-public.x79l9n/s05-source node .ai/tasks/PERSISTENCE-001/qa/scripts/transfer.mjs s05-source` — exit 0 pour la **source uniquement**. `persistence-public-qa` a conservé son installation debug existante : aucun nouvel APK installé. Création et vérification via Calendar ; export via le sélecteur Android. Le transfert SDK depuis Downloads partagé a copié `qa-s05-source-source.calbackup` (402 octets) vers `/tmp/persistence-public.x79l9n/s05-source.calbackup`. Empreinte et XML clés dans `evidence/s05-source/`. La source a été arrêtée avec le fichier et les événements de test conservés jusqu’à finition de S05. Aucun deuxième appareil démarré ni import exécuté. `node --check` et `git diff --check` réussis. Aucune nouvelle régression Gradle : seuls le script et les preuves QA ont changé.

## Exécution publique S05 — destination

Après autorisation, le même APK debug (`6efa52a470f11a537516875e5854d52f55e53bbce1634a40e8d41f4d3334f095`) a été installé sur le second AVD AOSP neuf hors ligne `persistence-destination-qa` (`emulator-5584`). Transfert SDK du fichier synthétique de 402 octets vers Downloads partagé. `ANDROID_SERIAL=emulator-5584 QA_EVIDENCE=/tmp/persistence-destination.IwMonY/s05-final node .ai/tasks/PERSISTENCE-001/qa/scripts/transfer.mjs s05-destination` — exit 0. Le premier essai s'est arrêté sur le dossier Récents du sélecteur avant toute sélection ; le script ouvre désormais Downloads si le fichier n'est pas visible. Import via Calendar avec copie de récupération et confirmation, sans compte ni synchronisation. Deux événements attendus le 15 février, et une seule occurrence Custom à la place de Course le 16. Nettoyage des événements et fichiers synthétiques via Calendar et Files sur les deux AVD ; les deux sont arrêtés. `node --check` et `git diff --check` réussis. Aucun changement produit, ni modification de `android-dev` ou du téléphone. Pas de nouvelle régression Gradle dans cette passe.

## Vérifications hôte avant clôture — 2026-12-01

Couverture fraîche (`:calendar:coverage --rerun-tasks --offline`) via la suite Nix reconstruite : **148 tests JVM, 12 tests générateur**, CRAP **395 fonctions, zéro inconnue, max 6**, DRY exit 0. `:calendar:lintDebug :calendar:assembleDebug :calendar:generateAcceptance --offline`, `parse-gherkin` et `check-gherkin-dry` sur les trois fichiers, `node --check` sur les scripts QA et `git diff --check` ont réussi. Sorties : `/tmp/persistence-qa-close.OnYvdz/`. Ces résultats hôte ne remplacent ni les scénarios publics ni la régression Android instrumentée. Aucun appareil connecté ou modifié dans cette passe ; aucune nouvelle exécution Android ni vérification d'un APK release.

## S09–S11 — revue des preuves après approbation de la préparation

Après autorisation, essai sur `persistence-storage-qa`, AOSP API 35 hors ligne, avec le candidat debug. L’émulateur a imposé un volume invité de 6 Gio malgré la demande de 2 Gio. L’allocation de fichiers synthétiques non initialisés dans Downloads (`fallocate`) a consommé de vrais blocs dans le système de fichiers invité sans écrire leur contenu sur l’hôte. `df -k /data` a montré 0 bloc disponible, et une nouvelle allocation a renvoyé `No space left on device`. Aucun accès aux données privées de Calendar. L’AVD n’occupait que 553 Mio sur l’hôte avant suppression.

- **S09** : erreur de sauvegarde visible, Revised reste dans l’éditeur. Après avoir libéré l’espace dans Files, le nouvel essai a sauvegardé Revised. Dans un second essai, après abandon du brouillon puis fermeture de Calendar dans Récents et réouverture, Original était toujours enregistré.
- **S10** : bouton Retour système, avertissement visible, Continue editing conserve Revised. L’abandon explicite et la réouverture laissent Original intact.
- **S11** : erreur de suppression visible, Original reste dans les détails. Après libération d’espace dans Files, la suppression a réussi et l’absence d’Existing a été confirmée après fermeture et réouverture de Calendar.

[Traces légères](evidence/storage/) : XML publics et journaux de l’OS. Le 3 décembre, le propriétaire a explicitement approuvé le shell pour la seule préparation de cette panne. Les relevés `df` et les erreurs `ENOSPC` attestent la saturation réelle ; les actions Calendar, les observations et la libération d’espace dans Files restent publiques. La revue des assertions et des captures n’a identifié aucun contrôle manquant. `node .ai/tasks/PERSISTENCE-001/qa/scripts/storage-evidence.mjs` — exit 0, [sortie complète](evidence/storage/evidence-review.log). Ce script contrôle les traces retenues, pas un rejeu Android. Aucun écart produit observé. L’AVD, le remplissage et l’intégralité de son répertoire temporaire (dont les captures et le script d’essai) ont été supprimés ; seules les petites preuves du rapport sont conservées. Téléphone et `android-dev` intacts.

## Reprise S13 — 3 décembre 2026

`ANDROID_SERIAL=emulator-5582 bash .ai/tasks/PERSISTENCE-001/qa/scripts/s13-fixture.sh` (SDK Nix sur le PATH, unité bornée à 5 min, 3 min 31 s effectives, exit 0). Deux AVD AOSP API 35 neufs, hors ligne et lancés successivement. Créer Dentist et sélectionner 1 h et 1 j ; retirer Calendar de Récents puis le relancer. Vérifier exactement ces deux choix. Export via DocumentsUI, transfert de l’export synthétique de 136 octets via Downloads, import via DocumentsUI sur une seconde installation vide, copie de récupération et confirmation. Vérifier de nouveau exactement les deux choix. Les deux événements ont été supprimés par Calendar ; les fichiers synthétiques ont disparu avec les deux instances jetables. Aucun accès aux données privées.

Le premier geste dans Récents n’a pas retiré la carte ; le second démarrage a capturé l’UI trop tôt. Le geste et le délai de lancement ont été corrigés puis le rejeu intégral a réussi. Pas d’écart produit. [Premier essai](evidence/s13/first-attempt.log) · [Sortie complète](evidence/s13/run.log). Seuls des scripts QA et le suivi ont changé.

`parse-gherkin` et `check-gherkin-dry` ont été rejoués pour les trois features ; `node --check`, `bash -n` et `git diff --check` : succès. Régression de développement pertinente du même candidat réutilisée sans relance : [acceptation F01](../checks/coder-s13.xml) 3 réussites, 2 ignorés, 0 échec ; JVM, générateur, lint et build debug documentés dans le [journal Gradle](../checks/coder-s13-gradle.log). Le nouveau test S13 de développement ne remplace pas ce rejeu public. CRAP et DRY historiques non réexécutés, code produit inchangé pendant cette passe.

## Remaining issues

[Résultats](result.json) : 14 cas réussis sur le périmètre approuvé. Pour S12, `ANDROID_SERIAL=emulator-5582 bash .ai/tasks/PERSISTENCE-001/qa/scripts/s12-fixture.sh` a tourné dans une unité bornée à 3 min (57 s, code 0). Après création de l’événement synthétique via Calendar, seuls les 16 octets d’en-tête ont été remplacés sur l’AVD jetable. Au lancement normal : erreur de lecture, ni grille ni action de création. Base et journal ont conservé les mêmes SHA-256 avant et après le lancement ; l’AVD a été arrêté et supprimé. Aucune panne naturelle ou mise à niveau signée incompatible n’a été reproduite.

Aucun changement de code produit, de test de développement ou de configuration. Régressions documentées réutilisées. GrapheneOS et publication hors de ce verdict.

## Human decisions required

Le propriétaire a approuvé séparément la panne provoquée pour S12 sur l’AVD jetable. Aucune décision restante pour la clôture AOSP sur ce périmètre. Publication non autorisée.
