# Hardener Report — REMINDERS-001

## Statut

**PASS pour le périmètre ciblé : calcul des rappels et encodage des délais.** Le seul mutant survivant est équivalent ; le score brut reste 95 %. Ce n’est pas un score de mutation de l’application entière.

## Baseline

- JVM, lint et build debug — **PASS**, 158 tests JVM avant renforcement.
- `ANDROID_SERIAL=emulator-5582 ./gradlew :calendar:acceptanceTest --offline` (1 worker, tas 640 Mio, Nix AAPT2) — **PASS**, 222 réussis, 10 ignorés, 0 échec. [XML](f03-device-evidence/hardener-baseline-gradle.xml). Les sept vérifications REMINDERS préparées séparément et les trois exclusions PERSISTENCE sont documentées chez Cleaner. L’émulateur AOSP hors ligne a été arrêté ; aucun appareil propriétaire modifié.

## Mutation source

`mutate --verbose --mutate-all --use-existing-coverage --test-command '<commande ci-dessous>' --max-workers 1 apps/calendar-app/src/main/java/app/local/calendar/ReminderDelivery.kt apps/calendar-app/src/main/java/app/local/calendar/ReminderDelay.kt`. Relance différentielle (oui) sans `--mutate-all`, avec `--coverage-command './gradlew :calendar:coverage --rerun-tasks --offline'`.

Commande de chaque essai : `./gradlew '-Dorg.gradle.jvmargs=-Xmx768m -Dfile.encoding=UTF-8' -Dorg.gradle.workers.max=1 :calendar:testDebugUnitTest --tests '*ReminderDeliveryTest' --tests '*CalendarBackupTest' --offline` (Nix AAPT2). Préparation identique à la campagne PERSISTENCE : matérialiser `settings.gradle.kts` et `apps/calendar-app/build.gradle.kts` uniquement s’ils sont des liens dans le worker géré par `mutate`, afin que Gradle compile le fichier muté. Un worker, campagnes non concurrentes. Snapshots `.metrics/mutate/app.local.calendar.Reminder{Delivery,Delay}Kt.edn` lus intégralement et conservés. Logs : `/tmp/rem-hardener-mut.log`, `/tmp/rem-hardener-final-mut.log`.

| Campagne | Sites | Tués | Survivants | Timeouts | Score brut |
|---|---:|---:|---:|---:|---:|
| Initiale | 20 | 17 | 3 | 0 | 85 % |
| Finale (snapshot différentiel consolidé) | 20 | 19 | 1 | 0 | 95 % |

Le code de sortie 3 signale le survivant enregistré, pas une campagne incomplète. Aucun site non couvert dans ces deux fichiers. Les adaptateurs Android, la base SQLite, l’UI et le codec de sauvegarde hors masque ne sont pas inclus dans ce score ; ils relèvent des autres tests de la baseline.

## Survivants

| Ligne | Mutation | Classement | Action |
|---|---|---|---|
| `ReminderDelay.kt:9` | `0 → 1` | Assertion manquante : ajoute un rappel d’une heure à une sélection qui ne le contient pas | Tests du masque zéro et d’une sélection sans `OneHour` ; tué. |
| `ReminderDelivery.kt:68` | `<= → <` | Cas limite manquant : perd une alarme déjà enregistrée à l’instant exact de l’échéance | Test de conservation à l’égalité et d’absence de rattrapage si non enregistrée ; tué. |
| `ReminderDelivery.kt:53` | `< → <=` | Équivalent | L’échéance de recharge est ajoutée dans les deux cas. Le mutant ne peut introduire qu’un second exemplaire de la dernière valeur triée ; la limite de taille ne change pas l’ensemble retenu après déduplication. Conservé et justifié. |

## Changements et vérification finale

`ReminderDeliveryTest.kt` : deux tests JVM ajoutés ; aucun code de production, test Android, Gherkin ni assertion existante modifié. Suite JVM finale **160 réussis**, générateur **13 réussis**, lint et build debug **PASS**. Acceptation Android exécutée en baseline ; pas de nouvelle passe pour des tests JVM seuls. Propriétés et mutation Gherkin : non configurées. CRAP frais **446 entrées, max 6**, DRY **PASS** (candidats historiques inchangés), overlay UML rafraîchi. Rien publié. Suite : QA indépendante et GrapheneOS.
