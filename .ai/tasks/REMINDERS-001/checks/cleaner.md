# Cleaner — REMINDERS-001

**PASS : métriques conformes et passe Gradle Android complète réussie.** F01–F03 et le Gherkin gardent leurs états antérieurs. Aucun changement de contrat, de permissions, de format, de libellé ou de comportement voulu.

## Nettoyage

- `AndroidReminders.kt` et `ReminderDelivery.kt` : distinguent la décision pure (file, échéance due, contenu du lot) de l’enregistrement, de l’annulation et de la publication Android. Les limites de la file et le traitement des alarmes différées sont conservés.
- `CalendarApp.kt`, `EventEditor.kt`, `ReminderChoices.kt` : isolent l’effet de replanification, la barre du sélecteur, les choix et l’avertissement d’accès. `LocalEvents.kt` sépare les étapes de migration et l’écriture d’une exception de leur orchestration transactionnelle.
- `ReminderDeliveryTest.kt` couvre la capacité avec alarmes différées, la recharge périodique, les échéances invalides/précoces, et l’activation du rafraîchissement. Le test du générateur couvre le routage F02. `EventSteps.kt` cherche `Add reminder` dans le nœud étiqueté ou ses descendants Compose ; le libellé exact et les autres assertions restent requis.

## Résultats

| Vérification | Résultat |
|---|---|
| `:calendar:testDebugUnitTest`, `:calendar:lintDebug`, `:calendar:assembleDebug`, `:calendar:assembleDebugAndroidTest --offline` | PASS, 158 JVM ; 13 tests générateur via `:calendar:coverage`. |
| `crap './gradlew :calendar:coverage --rerun-tasks --offline' apps/calendar-app/src/main shared/design/src/main apps/calendar-app/tools/generate-acceptance.mjs --threshold 6` | PASS (0). 446 fonctions, max 6, aucune inconnue. Baseline max 90 ; `schedule` 90→6, `ReminderChoices` 72→6. Couverture JVM uniquement ; les zéros Android/UI ne représentent pas l’acceptation. |
| `dryer` (mêmes chemins) | 0. Trois paires historiques de migrations SQLite versionnées conservées : elles ne représentent pas une règle à mutualiser. |
| `mutate --scan` (mêmes chemins) | 0. Maximum 85 sites (`LocalEvents.kt`) ; aucun mutant exécuté. |
| `uml`, `uml-quality` | Diagramme et overlay rafraîchis ; pas de nouveau résultat de mutation. |
| Android AOSP hors ligne | Baseline Gradle interrompue au démarrage par la garde mémoire. Une exécution ciblée après refactorisation a montré deux échecs F01 sur le même sélecteur Compose ; après correction du sélecteur, F01 **2/2**. F02 **8 réussis** (S03, S05), **2 ignorés** (S04 à préparer séparément) ; aucun changement de production entre ces exécutions. F03 et régression complète non rejouées sur ces sources (swap proche de l’épuisement lors du dernier essai). |

APK installé en place et Calendar lancé sur `android-dev` (`emulator-5554`). AVD de test arrêté. Aucune publication.

## Reprise de la vérification Android — 2026-12-01

Nouvel AVD AOSP API 35 jetable, démarré seul pour les tests avec 1 Gio de RAM invité. Le swap de l’hôte est tombé à **0 Mio libres** pendant le démarrage. L’émulateur de test a été arrêté puis ses fichiers temporaires supprimés, avant installation ou lancement de tests. `android-dev` est resté connecté et n’a pas été modifié. [Trace](f03-device-evidence/cleaner-resume-memory.log).

**Non exécutés dans cette reprise** : S04 notifications, S04 alarmes exactes, F03 (dont S11 par arrêt complet et démarrage à froid), et régression Android complète. Aucun nouveau résultat PASS, FAIL ou SKIPPED de l’instrumentation. Aucun changement de code ni d’assertion ; les résultats CRAP et DRY précédents restent applicables. Cleaner reste `blocked` pour l’environnement, sans publication.

## Nouvel essai avec l’émulateur propriétaire arrêté — 2026-12-01

Avant lancement : 9 378 Mio de RAM disponible et 1 157 Mio de swap libre. Un seul AVD AOSP API 35 jetable (1 Gio de RAM invité) a été démarré. Le swap est à nouveau passé sous la limite de sécurité de 250 000 Kio ; la garde a interrompu le démarrage avant l’installation des APK et arrêté l’AVD. Celui-ci a été supprimé ; il restait 14 Mio de swap libre après l’arrêt. [Trace](f03-device-evidence/cleaner-resume-memory-retry.log).

**Non exécutés dans cet essai** : les deux variantes S04, F03 (y compris S11 à froid) et la régression Android complète. Aucun résultat de test nouveau et aucun changement de code. CRAP et DRY restent validés. Ni `android-dev` ni le téléphone n’ont été touchés. Cleaner reste `blocked`.

## Reprise avec swap interdit pour l’émulateur

L’AVD jetable tourne dans une unité utilisateur temporaire `MemorySwapMax=0` : aucune modification du swap de l’hôte. Le plafond de 3 Gio a arrêté le premier essai au démarrage ; à 5 Gio, l’AVD a démarré et `MemorySwapCurrent=0` a été vérifié. **S04 : 2/2 réussis** dans deux exécutions préparées séparément ([notifications](f03-device-evidence/cleaner-noswap-s04-notifications.log), [alarmes exactes](f03-device-evidence/cleaner-noswap-s04-exact-alarms.log)). F03 lancé sur le même AVD : S06 réussi, autres cas en cours au dernier relevé. La vérification S11 à froid, la régression et la suppression de l’AVD sont enchaînées par un processus temporaire sous garde RAM et délais maximaux ; leurs résultats ne sont pas encore vérifiés. Aucun changement de code ni action sur l’AVD propriétaire.

## Résultats de la reprise

- **S04 : 2/2 réussis** après préparation séparée de chaque refus. **F03 : 8/8 réussis** — sept scénarios Kotlin en ciblé, plus S11 hors instrumentation. S11 : arrêt complet avant la première alarme, démarrage à froid après l’échéance, aucune ouverture de Calendar ni notification de rattrapage, un seul rappel futur dans la fenêtre. L’horloge de test avance entre les fenêtres, pas pendant l’arrêt ni dans la fenêtre de livraison. [Trace S11](f03-device-evidence/cleaner-noswap-s11.log).
- **Régression : 229 réussis et 3 ignorés en cumul**, sur 232 identifiants distincts, en lots AndroidJUnitRunner et exécutions ciblées, S11 hors instrumentation compris. Les trois ignorés sont les exclusions PERSISTENCE habituelles. [Inventaire par test](f03-device-evidence/cleaner-regression-inventory.tsv). La commande Gradle en un seul passage reste **non validée** : un essai a été arrêté par la garde RAM ; une autre configuration a également échoué à la précondition Wi-Fi (`wifi_on=2` au lieu de `0`), avant contrôle du produit. Les lots suivants sur le fixture AOSP habituel n’ont pas reproduit cette erreur. Les lots interrompus par la garde restent tracés, sans résultat attribué aux cas interrompus ; l’inventaire reprend uniquement les résultats terminaux ou les vérifications ciblées.
- Aucun code ni assertion modifiés ; CRAP et DRY restent valides. Émulateurs de test arrêtés ; ni `android-dev` ni le téléphone modifiés. Aucune publication.

## Précontrôle de la passe Gradle unique — 2026-12-01

Pas de nouveau lancement : 6 372 868 Kio de RAM disponible et 156 Kio de swap libre, sans appareil Android connecté. Cette marge ne permet pas de réserver le plafond de 5 Gio de l’unité émulateur sans swap, la réserve de sécurité de 2 400 000 Kio et la mémoire de Gradle. Les tentatives précédentes ont déjà déclenché cette garde. Aucun test ni AVD lancé dans cette reprise, donc aucun nouveau XML ; les 229 réussites et 3 exclusions en lots restent documentées. Aucun changement de code ni de configuration hôte.

## Nouvelle tentative Gradle en une passe — 2026-12-01

L’AVD de test en lecture seule a démarré dans une unité sans swap, avec 1 Gio invité et deux cœurs. Gradle a été lancé hors ligne avec un seul worker et un tas plafonné à 640 Mio. La garde a interrompu la commande pendant la configuration du projet : 1 247 Mio de RAM disponible et 0 Mio de swap libre au relevé d’arrêt. Aucun test n’a commencé et aucun XML n’a été produit. L’unité et l’émulateur de test ont été arrêtés. Journal : `/tmp/remverify-one-pass.log`. Aucun changement de code ni de configuration hôte, aucun appareil propriétaire touché.

## Passe Gradle du 2 décembre

L’AVD jetable AOSP en lecture seule a démarré hors ligne, Wi-Fi désactivé et sans Play services. `:calendar:acceptanceTest --offline` a démarré les 232 cas ; le dernier relevé Gradle affiche **110 terminés, 0 échec, 0 ignoré** avant l’arrêt par la garde mémoire (2 327 Mio de RAM disponible, sous le seuil de 2 400 000 Kio). L’émulateur n’a utilisé aucun swap et a été arrêté. Aucun XML final n’a été produit. Journal : `/tmp/remverify-dec2.log`. Cette interruption d’environnement n’invalide pas le bilan en lots et ne clôture pas Cleaner. Aucun changement de code ni appareil propriétaire touché.

## Suite

Le 2 décembre à 02:39 UTC, `ANDROID_SERIAL=emulator-5582 ./gradlew --no-daemon --max-workers=1 '-Dorg.gradle.jvmargs=-Xmx640m -Dfile.encoding=UTF-8' :calendar:acceptanceTest --offline` a terminé en une passe (code 0). [Rapport XML](f03-device-evidence/cleaner-final-gradle.xml) : **222 réussis, 10 ignorés, 0 échec sur 232**. Les trois exclusions PERSISTENCE habituelles (S02, S03 et S13) et les sept cas REMINDERS nécessitant une préparation séparée (deux S04, S06, S07, déplacement S08, S09, S11) expliquent les dix ignorés. Les sept cas REMINDERS ont réussi séparément (S11 hors instrumentation) : bilan cumulé **229 réussis, 3 ignorés**. L’AVD jetable hors ligne en lecture seule a utilisé 0 octet de swap et a été arrêté. Aucun code ni appareil propriétaire modifié ; aucune publication.

Cleaner clôturé. Prochaine étape : revue Architect. QA indépendante et GrapheneOS restent séparés.
