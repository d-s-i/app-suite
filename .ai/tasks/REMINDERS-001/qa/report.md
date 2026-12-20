# QA Report — REMINDERS-001

## Statut

**PASS — recette publique AOSP API 35 clôturée sur le périmètre révisé approuvé le 3 décembre 2026 : 18 cas selon les critères d’origine, 2 selon les critères révisés.** Ce verdict ne couvre ni l’absence physique de son et de vibration (S05), ni le rejeu public à deux rappels sur un même événement (S11).

## Scénarios QA

| ID | Scénario | Résultat | Preuve |
|---|---|---|---|
| QA-REMINDERS-001-S01 | Choix multiples, conservation, retrait | PASS | [Journal](evidence/S01.log) et XML `S01-*` |
| QA-REMINDERS-001-S02 | Choix de série et titre propre à une occurrence | PASS | [Journal](evidence/S02.log) et XML `S02-*` |

| QA-REMINDERS-001-S03 / 1 h | Rappel hors ligne en arrière-plan | PASS | [Relevé horodaté du volet](evidence/S03-1h-shade.log), [volet final](evidence/S03-1h-final.xml) |

S03 : Dentist, 15 avril 2028 à 12:00 UTC, un rappel d’une heure. Préparation via Date et heure et accès aux notifications/alarmes dans les réglages Android publics. Apk debug SHA-256 `07551cdab77c2e849178a0b2e905825c3d3a1d7a12c929c57082ea33e20b3a5e`. Sauvegarde avant 10:56, accueil puis volet des notifications ; inspection via `adb -s emulator-5582 exec-out uiautomator dump /dev/tty` horodatée par `adb -s emulator-5582 shell date +%T`, environ toutes les trois secondes. Aucun Dentist aux relevés de 10:56:03 à 10:59:57 ; un seul de 11:00 à 11:01:03. Horloge continue pendant l’observation. Événement supprimé via Calendar ([preuve](evidence/S03-1h-cleanup.xml)), AVD en lecture seule arrêté.

### Six autres variantes S03

Rejeu via `ANDROID_SERIAL=emulator-5582 node .ai/tasks/REMINDERS-001/qa/scripts/s03.mjs <4h|1d|3d|1w|2w|1m>` sur AOSP API 35 hors ligne, UTC, avec les deux accès accordés dans les réglages publics. Chaque variante a montré une seule notification dans le volet près de l’échéance et jusqu’à la fin de la fenêtre. La première capture positive, dans les six cas, est bornée entre **T−1 s et T+2 s** ; elle ne permet pas de trancher le critère « jamais avant T ». Les anciens messages `PASS` du script sont donc supplantés par ce contrôle des traces ; **pas de verdict par variante**. Le script détecte désormais ce chevauchement et ne retourne pas PASS sur cette preuve seule. Il reste à l’exécuter avec un moyen d’observation public plus précis (vidéo horodatée à synchroniser avec l’horloge du téléphone).

Traces : `evidence/S03-{4h,1d,3d,1w,2w,1m}-shade.log`, avec choix, brouillons et volet capturés ; les six événements ont été supprimés dans Calendar. Pendant la mise au point, deux essais du volet n’avaient pas de précondition valide. La capture du 3 j montrait un rappel Dentist avant l’ouverture de la fenêtre, mais le rappel du replay précédent n’avait pas été vérifié comme effacé. Le replay 3 j a été repris sur un AVD propre ; la procédure de nettoyage appelle désormais `Clear all` et vérifie l’absence du rappel dans le volet. Aucun écart produit établi.

### Rejeu avec vidéo horodatée — S03 7/7 PASS

Les six variantes ont été rejouées avec `QA_TIMING_VIDEO=/tmp/remqa-videos` et `screenrecord --bugreport` sur le volet public. La revue des images horodatées complète les relevés d’accessibilité : un volet sans rappel encore visible après l’échéance, puis la carte Dentist avec date et heure attendues, et une seule carte jusqu’à la fin de la fenêtre. Aucune avance observée. Le verdict est établi par revue de la vidéo et du journal ; le script seul conserve son résultat indéterminé lorsque son échantillon chevauche la borne.

| Variante | Première carte visible (UTC) | Vidéo |
|---|---|---|
| 4 h | 08:00:00.503 | [4 h](evidence/S03-4h-timed.mp4) |
| 1 j | 12:00:00.483 | [1 j](evidence/S03-1d-timed.mp4) |
| 3 j | 12:00:00.482 | [3 j](evidence/S03-3d-timed.mp4) |
| 1 sem. | 12:00:01.515 | [1 sem.](evidence/S03-1w-timed.mp4) |
| 2 sem. | 12:00:00.517 | [2 sem.](evidence/S03-2w-timed.mp4) |
| 1 mois (30 j) | 12:00:00.564, le 16 mars | [1 mois](evidence/S03-1m-timed.mp4) |

### Refus et restauration d’accès — S04 2/2 PASS

Rejeu via `ANDROID_SERIAL=emulator-5582 QA_TIMING_VIDEO=/tmp/remqa-s04-videos node .ai/tasks/REMINDERS-001/qa/scripts/s03.mjs <deny-notifications|deny-exact-alarms>`. Chaque variante a démarré sur un AVD AOSP API 35 hors ligne propre, UTC, avec les deux accès accordés et Dentist le 15 avril 2028 à 12:00. Après retrait d’un seul accès dans Android, le rappel d’une heure restait sélectionné, le message nommait l’accès manquant, et le lien ouvrait la bonne page Android. L’accès a été rétabli via ce lien, sans modifier ni enregistrer l’événement. Les vidéos horodatées montrent une seule carte arrivée après 11:00 ; les relevés du volet la montrent seule jusqu’à 11:01:05.

| Variante | Première carte visible (UTC) | Preuve |
|---|---|---|
| Notifications refusées | 11:00:00.668 | [Vidéo](evidence/S04-deny-notifications-timed.mp4), [relevé](evidence/S04-deny-notifications-shade.log) |
| Alarmes exactes refusées | 11:00:00.651 | [Vidéo](evidence/S04-deny-exact-alarms-timed.mp4), [relevé](evidence/S04-deny-exact-alarms-shade.log) |

Le premier nettoyage de la variante notifications n’a pas supprimé l’événement via l’UI : la réouverture normale a conservé l’éditeur au premier plan et le script cherchait la carte dans le mois. La notification a été effacée et l’instance jetable en lecture seule arrêtée, ce qui a éliminé les données de l’essai. Le rejeu alarmes exactes a été interrompu une première fois par la garde RAM avant l’échéance ; le rejeu intégral sur un AVD propre a réussi, suppression via Calendar comprise. Pour le nettoyage, le script rouvre désormais le mois après fermeture de la fenêtre d’observation. Aucun écart produit observé.

### Passage à l’heure d’été — S06 PASS

Rejeu via `ANDROID_SERIAL=emulator-5582 QA_TIMING_VIDEO=/tmp/remqa-s06-videos node .ai/tasks/REMINDERS-001/qa/scripts/s03.mjs spring`. AOSP hors ligne, Europe/Paris : Dentist est enregistré le 26 mars 2028 à 12 h, avec un rappel d’un jour. Le 25 mars, la [vidéo du volet](evidence/S06-spring-timed.mp4) montre une seule notification à **11:00:00.651** heure locale. Après la première fenêtre et l’effacement de cette notification, le réglage public Date et heure avance de **11:01:20 à 11:55:00** heure locale, sans modifier l’événement. Aucun second rappel dans le volet, de 11:55 jusqu’à après 12:01. [Journal horodaté](evidence/S06-spring-shade.log) et [nettoyage](evidence/S06-spring-cleanup.xml).

Le protocole consigne l’accord de l’opérateur : sauts vers l’avant uniquement entre les fenêtres de S06, S07 et S09, jamais pendant une observation ; pour S11, démarrage peu avant le rappel futur après un arrêt traversant le rappel manqué, puis observation continue sans changement d’horloge après déverrouillage.

### Événement journée entière et changement de fuseau — S07 PASS

Commande : `ANDROID_SERIAL=emulator-5582 QA_TIMING_VIDEO=/tmp/remqa-s07-videos node .ai/tasks/REMINDERS-001/qa/scripts/s03.mjs all-day-zone`. Sur AOSP API 35 hors ligne, Trip a été enregistré en journée entière du 15 au 16 avril 2028 avec un rappel d’une heure. Le fuseau est passé d’UTC à Europe/Paris via les réglages Android publics avant les deux cibles, sans rouvrir ni modifier l’événement. Une seule carte Trip est visible à **08:00:00.585 le 15 avril, heure de Paris**. Aucun rappel à l’ancienne cible de 10 h le même jour, ni à 08 h le lendemain, jusqu’après la fin de chaque fenêtre de 60 s. Les sauts autorisés ont été effectués entre les fenêtres, vers l’avant uniquement ; le passage de minuit a été laissé se produire naturellement pour ne pas dépasser la cible du lendemain. Trip a été supprimé via Calendar. [Vidéo](evidence/S07-all-day-zone-timed.mp4) · [Journal horodaté des trois fenêtres et des sauts](evidence/S07-all-day-zone-shade.log) · [Nettoyage](evidence/S07-all-day-zone-cleanup.xml).

### Modification, retrait et suppression — S08 3/3 PASS

Commande, depuis la racine : `ANDROID_SERIAL=emulator-5582 QA_TIMING_VIDEO=/tmp/remqa-s08-videos node .ai/tasks/REMINDERS-001/qa/scripts/s03.mjs <move|remove|delete>` (une variante par exécution). AOSP API 35 hors ligne, UTC, accès accordés dans Android. Pour chaque variante, un nouveau Dentist est enregistré le 15 avril 2028 à 12:00 UTC avec un rappel d’une heure, puis modifié avant 11:00 par l’UI. Aucun saut d’horloge pendant les observations, y compris les dix minutes entre les cibles du déplacement.

| ID | Scénario | Résultat | Preuve |
|---|---|---|---|
| S08/move | Déplacement à 12:10 ; rien de 11:00 à 11:01 ; une seule carte visible à 11:10:00.467 UTC | PASS | [Vidéo](evidence/S08-move-timed.mp4), [relevé](evidence/S08-move-shade.log) |
| S08/remove | Aucun délai sélectionné à la réouverture ; aucune carte jusqu’après 11:01 | PASS | [Choix](evidence/S08-remove-changed-choices.xml), [relevé](evidence/S08-remove-shade.log) |
| S08/delete | Dentist absent après confirmation ; aucune carte jusqu’après 11:01 | PASS | [Calendrier](evidence/S08-delete-changed.xml), [relevé](evidence/S08-delete-shade.log) |

Le relevé du déplacement chevauche la borne à la première capture positive (11:09:59–11:10:02) : le script a refusé de trancher sur cette seule capture. La vidéo montre encore le volet sans Dentist à 11:10:00.051 et la carte à 11:10:00.467. Verdict établi par revue de la vidéo et du relevé. Les deux autres variantes ont retourné 0. [Sortie complète](evidence/remqa-s08.log). Le rappel affiché a été effacé et les événements restants supprimés via Calendar.

## Échecs et incidents

| ID | Attendu | Observé | Classification | Reproduit |
|---|---|---|---|---|
| CAL-001-S16 (régression instrumentée) | Month est actif après Back depuis Day | Aucun nœud `view-Month` trouvé dans la première passe complète | Échec de régression intermittent ; cause non établie, aucun échec public REMINDERS associé | Non : le test isolé et la seconde passe complète ont réussi sans changement de code |

Aucun écart produit observé sur F01. Au premier essai S01 les assertions de comportement avaient réussi, mais le nettoyage cherchait `Delete` au lieu du bouton visible `Confirm delete`. Le sélecteur du script a été corrigé et S01 a été rejoué intégralement, nettoyage compris. Les assertions sont inchangées.

## Changements et vérification

- `qa/scripts/s01.mjs [S01|S02]` réutilise l’adaptateur GUI existant. Depuis la racine : `ANDROID_SERIAL=<serial-AVD-jetable> node .ai/tasks/REMINDERS-001/qa/scripts/s01.mjs S01` ; même commande avec `S02`. `adb` doit être sur le PATH et Calendar ouvert sur son mois courant avec la fixture propre. Les actions produit passent par l’UI visible. Les choix sont lus dans l’arbre d’accessibilité et sauvegardés comme preuves.
- AOSP API 35 jetable, hors ligne, sans Play services, affichage anglais, fuseau Europe/Paris pour F01. APK debug installé avant la reconstruction Gradle, SHA-256 `b459cf2223b571aaefcfcca673c04e0bb17443866437e9a6be4e70677f6cba06` (relevé au début de la reconstruction). Le build de régression a une empreinte distincte ; pas de modification de sources produit entre les essais. Aucun test de production ou d’acceptation, Gherkin ni configuration de projet modifié.
- `ANDROID_SERIAL=emulator-5582 ./gradlew --no-daemon --max-workers=1 '-Dorg.gradle.jvmargs=-Xmx640m -Dfile.encoding=UTF-8' :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:lintDebug :calendar:assembleDebug :calendar:acceptanceTest --offline` (environnement SDK Nix) : succès. 160 tests JVM à jour, 13 tests générateur, lint et build OK ; [XML Android](evidence/regression.xml) : 222 réussis, 10 ignorés, 0 échec. Sept skips REMINDERS ont des résultats de développement séparés, trois concernent PERSISTENCE. Les prérequis techniques de cette régression ne font pas partie des replays publics. CRAP/DRY du Hardener inchangés, non rejoués (aucune source produit modifiée).
- Nouvelle passe S08 : `parse-gherkin` puis `check-gherkin-dry` sur les trois fichiers approuvés : codes 0, 23 avis (1 + 1 + 21). La commande Gradle de vérification JVM, générateur, lint Calendar/Design et build debug offline a retourné 0 ([sortie](evidence/remqa-s08-build.log)). CRAP (seuil 6, couverture recalculée) et DRY : codes 0 ([CRAP](evidence/remqa-s08-crap.log), [DRY](evidence/remqa-s08-dry.log)). La reconstruction de couverture a bien réexécuté les 160 tests JVM et 13 tests générateur. Aucune mutation lancée.
- `ANDROID_SERIAL=emulator-5582 ./gradlew --no-daemon --max-workers=1 '-Dorg.gradle.jvmargs=-Xmx640m -Dfile.encoding=UTF-8' :calendar:acceptanceTest --offline` : première passe **221 réussis, 10 ignorés, 1 échec** ([journal](evidence/S08-regression.log), [XML](evidence/S08-regression.xml)). Rejeu isolé avec `-Pandroid.testInstrumentationRunnerArguments.class='app.local.calendar.acceptance.CAL001F03AcceptanceTest#CAL001S16_row1'` : **1 réussite** ([journal](evidence/S08-regression-retry.log), [XML](evidence/S08-regression-retry.xml)). Même commande complète, sans filtre : **222 réussis, 10 ignorés, 0 échec** ([journal](evidence/S08-regression-repeat.log), [XML](evidence/S08-regression-repeat.xml)).
- Changements limités à `qa/scripts/s03.mjs`, preuves et suivi ; aucun fichier produit, test de développement ou configuration modifié. AVD jetable arrêté, aucune publication ni livraison au propriétaire. `android-dev` et le téléphone n’ont pas été touchés.

### Rappel échu lors de la sauvegarde — S10 PASS

`ANDROID_SERIAL=emulator-5582 QA_TIMING_VIDEO=/tmp/remqa-elapsed-video node .ai/tasks/REMINDERS-001/qa/scripts/s03.mjs --batch elapsed` via `remqa-elapsed.service`. AOSP API 35 jetable, hors ligne, UTC. Le premier précontrôle s’est arrêté avant création : le pilote réglait 10:55 au lieu de 09:55. [Sortie](evidence/S10-first-setup.log). Après correction du pilote, le volet était vide avant sauvegarde, les deux choix étaient cochés, et Dentist a été enregistré à 10:00:00 UTC. Les lectures du volet restent vides avant la cible, puis une seule carte est présente jusqu’à 11:01:04 sans saut d’horloge. La première lecture positive chevauche la borne ; la vidéo tranche : pas de carte à 11:00:00.467, puis une à **11:00:00.501 UTC**. [Journal](evidence/S10-elapsed-shade.log) · [Vidéo](evidence/S10-elapsed-timed.mp4) · [Sortie du script](evidence/S10-elapsed-run.log) · [Nettoyage](evidence/S10-elapsed-cleanup.xml). Pas de nouvelle régression Gradle : aucune entrée de la dernière passe n’a changé.

### Écran verrouillé — S05 PASS sur le critère révisé

`ANDROID_SERIAL=emulator-5582 node .ai/tasks/REMINDERS-001/qa/scripts/s03.mjs locked`, dans l’unité transitoire `remqa-s05-run` (AVD et pilote dans la même unité, limite 14 min). Durée : 7 min 40 s, aucun swap émulateur. Le verrouillage Android « Swipe » et le canal « Silent / No sound or vibration » ont été réglés via l’UI. Aucun rappel visible sur l’écran verrouillé de 10:55:53 à 11:01:04 UTC. Après déverrouillage, une seule notification Calendar dans la section Silent : « Dentist », « Saturday 15 April 2028 · 12:00 », sans « Checkup ». Notification effacée, événement supprimé, AVD en lecture seule arrêté ; aucun réglage de la fixture n’a persisté.

[Relevé horodaté](evidence/S05-locked-shade.log) · [Canal](evidence/S05-locked-silent.xml) · [Volet après déverrouillage](evidence/S05-locked-shade-preflight.xml) · [Nettoyage](evidence/S05-locked-cleanup.xml) · [Sortie du pilote](evidence/S05-bounded-run.log). Le pilote audio PulseAudio n’a pas démarré et aucun WAV n’a été produit ([trace](evidence/S05-audio-preflight.log)). Le réglage silencieux est observé, pas l’absence effective de son et de vibration. Le critère révisé approuvé retient les observations visuelles et le réglage Silent ; il ne valide pas les sorties physiques. Le pilote de QA réveille l’écran pendant l’observation sans déverrouiller, et conserve la capture si le verrouillage cesse d’être observable.

### Occurrences récurrentes — S09 PASS

`ANDROID_SERIAL=emulator-5582 QA_TIMING_VIDEO=/tmp/remqa-s09-bounded-video node .ai/tasks/REMINDERS-001/qa/scripts/s03.mjs occurrences` dans `remqa-s09-bounded` (pilote et AVD jetable dans une même unité limitée à 45 min). Le précontrôle a d’abord détecté une ancienne série synthétique `Course` : suppression par l’UI sur l’AVD jetable. Le premier rejeu s’est arrêté après la fenêtre obsolète, faute de sélecteur pour la minute `5` du cadran Android ; le pilote accepte désormais `5` ou `05`. Aucun verdict ne provient de ces essais incomplets.

Rejeu complet sur la même série : aucun rappel à l’ancienne cible du 15 avril ni pour le 16 avril annulé. Une seule carte le 15 avril à **11:10:00.515 UTC** et une seule le 17 avril à **11:00:00.535 UTC**. Les vidéos horodatées tranchent le chevauchement de borne signalé par le script. Sauts uniquement entre fenêtres, documentés dans le journal ; série supprimée et émulateur arrêté. [Journal horodaté](evidence/S09-occurrences-shade.log) · [Vidéo du 15](evidence/S09-occurrences-bounded.mp4) · [Vidéo du 17](evidence/S09-occurrences-april17-bounded.mp4) · [Sortie du pilote](evidence/S09-bounded-run.log) · [Nettoyage](evidence/S09-occurrences-cleanup.xml).

### Redémarrage — S11 : précontrôle horloge non satisfait

Sur l’AVD jetable en lecture seule et sans snapshot, la date réglée via Android Settings était le **15 avril 2028** avant l’arrêt complet. Au démarrage à froid, avec un nouvel identifiant de boot et sans ouvrir Calendar, l’horloge est revenue au **3 décembre 2026**, date de l’hôte. L’essai distinct avec `-qemu -rtc base=2028-04-15T07:50:00,clock=host` a également démarré à la date de l’hôte. [Précontrôle](evidence/S11-clock-preflight.log) · [Option RTC](evidence/S11-rtc-option.log). Le scénario produit n’a pas été lancé ; aucun verdict attribué. Les deux unités bornées ont laissé l’AVD arrêté. Aucun nouvel appareil dédié n’était connecté pour le contrôle physique S05.

**Rejeu avec date adaptée, approuvé le 3 décembre :** événement enregistré le 4 décembre 2026 à 12:00 UTC, avec les rappels de 08:00 et 11:00. L’AVD jetable inscriptible a été arrêté le 3 décembre à 16:45:42 UTC. La reprise prévue le 4 à 10:54 UTC a été annulée avant exécution : l’ordinateur sera éteint. [Préparation et arrêt](evidence/S11-stage.log). Aucun verdict.

**Contrôle ciblé immédiat (distinct de S11) :** deux événements synthétiques, rappels à 16:55 et 17:00 UTC. Arrêt complet à 16:52:54, démarrage à froid à 16:55:03, identifiant de boot différent. Sans ouvrir Calendar, aucun rattrapage observé et une seule carte pour le rappel futur après 17:00 et jusqu’à 17:01:04. La vidéo confirme que le volet était encore vide juste après l’échéance. Le sélecteur de nettoyage n’a pas trouvé « Clear all » ; l’AVD jetable a néanmoins été arrêté et supprimé. Ce contrôle confirme le comportement à deux événements, pas le scénario approuvé des deux rappels sur un même événement. [Sortie](evidence/S11-quick-run.log) · [Relevé](evidence/S11-restart-quick-observe-shade.log) · [Vidéo](evidence/S11-restart-quick-observe.mp4).

**S11 : PASS sur le critère révisé.** Le propriétaire a accepté la preuve du redémarrage avec deux événements distincts. Le code de sortie 4 concernait le nettoyage après la fenêtre, pas une assertion de livraison. L’instance et ses données ont été supprimées.

## Limites de couverture

- Absence physique de son et de vibration, rejeu public du redémarrage avec deux rappels sur le même événement, GrapheneOS et report en sommeil profond non vérifiés.

## Décisions humaines requises

Le propriétaire a approuvé les deux critères de clôture AOSP le 3 décembre 2026. Aucune nouvelle exécution ni régression pour cette revue des preuves. La publication reste une décision distincte, non autorisée ici.
