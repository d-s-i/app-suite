# REMINDERS-001 — Public Android QA

Use a dedicated offline device without Play services or personal data. Record device, OS, build, locale, time zone, clock, notification and scheduling access. Use only Calendar, Android Settings, the lock screen, and the notification shade. Use synthetic data; restore settings and remove synthetic events and notifications. Obtain operator approval for changing the clock, time zone or restarting. For timing cases, set the fixture clock in advance, with enough time to save/modify and observe at least one minute before the target; let it run normally through every asserted window. For multi-window cases keep the same run and do not jump over windows. For S06, S07 and S09 only, the operator approved moving the disposable fixture clock forward between completed observation windows through Android Settings. Record the clock immediately before and after each jump, keep the same saved event and app installation, and resume observation at least one minute before the next target. Never change the clock during an observation window. For S11, keep the device off across the first target and start shortly before the second; observe continuously from unlock without changing the clock. Record timestamps to the second, for example with continuous video and a synchronized clock. Check delivery in the shade, not merely a banner or sound. For 60-second checks, use a fixture where Android is not deferring alarm delivery due to deep sleep (for example, keep the test device charging), including during S05. From a valid setup, a missing, early, late, duplicate or wrong notification is FAIL. A documented Android deep-sleep delay is outside the 60-second timing oracle; a delayed OS alarm does not justify a duplicate or an app-initiated catch-up. An unavailable fixture or inability to observe reliably is ENVIRONMENT_ERROR; record the reason. NOT_RUN is not PASS. AOSP and GrapheneOS results are recorded separately.

## Exécution groupée et régression

- Préparer **un seul** AVD jetable hors ligne et lui réserver le créneau. Lancer les variantes compatibles en une commande, en journalisant la sortie. Le script revérifie les préconditions de chaque variante et s’arrête au premier résultat non nul pour éviter de contaminer le scénario suivant. Si seul un échantillon à la borne est ambigu, examiner la vidéo avant de décider s’il faut rejouer : ne pas relancer par défaut. Ne pas lancer deux observateurs sur le même AVD.
- Exemple, sur un AVD déjà démarré, vérifié et configuré en UTC, accès accordés et `adb` sur le `PATH` (depuis la racine du dépôt) :

  ```sh
  systemd-run --user --unit=reminders-public-qa --working-directory="$PWD" \
    --setenv=PATH="$PATH" --setenv=ANDROID_SERIAL=emulator-5582 \
    --setenv=QA_TIMING_VIDEO=/tmp/reminders-public-qa-video \
    "$(command -v node)" .ai/tasks/REMINDERS-001/qa/scripts/s03.mjs --batch remove delete move elapsed
  journalctl --user -u reminders-public-qa --no-pager
  ```

  N’inclure que les variantes restant à vérifier ; `elapsed` correspond à S10. Lancer les variantes partageant la même configuration ensemble. Lire le journal une fois à la fin ou sur erreur, pas à intervalles de quelques secondes. L’unité pilote le replay, pas le cycle de vie de l’AVD : arrêter ce dernier après collecte des preuves. S05, S09 et S11 ne sont pas inclus dans ce batch.
- Réutiliser la dernière régression documentée de ce cycle si les sources, les tests, leurs fixtures et la configuration de build concernés n’ont pas changé. Une modification de script de recette appelle une vérification du script, pas deux passes Gradle Android. Si la régression doit être rejouée, le faire une fois après les replays, sauf diagnostic d’un échec ou changement d’une entrée de régression. Tracer ce qui a été rejoué et ce qui a été réutilisé.
- Cette organisation réduit le temps d’intervention, pas les fenêtres du contrat. Pour S10, observer depuis la sauvegarde à 10:00 jusqu’après 11:01 sans saut ; pour S11, conserver l’arrêt réel et l’observation après déverrouillage.

## Périmètre AOSP révisé — approuvé le 3 décembre 2026

Pour cette clôture, S05 retient les observations visuelles et la sélection du canal Android Silent, sans mesure physique de son ou de vibration. S11 retient le démarrage à froid réellement observé avec deux événements distincts, à cinq minutes d’intervalle entre leurs rappels, sans saut d’horloge et sans ouvrir Calendar après le redémarrage avant la fin de l’observation. Les pilotes `locked` et `restart-quick-{missed,future,observe}` capturent les preuves ; une revue des captures et du nettoyage est nécessaire avant verdict. Ne pas assimiler ce PASS de périmètre à un PASS du Gherkin original de S05 ou S11. Les critères originaux ci-dessous restent conservés pour traçabilité.

## QA-REMINDERS-001-S01 — Multiple choices (REMINDERS-001-F01 / REMINDERS-001-S01)

- **Purpose/preconditions:** verify choice count and persistence in the editor on a compatible build. **Initial state:** no synthetic Dentist; choose a future date.
- **Actions:** open +; inspect defaults and available choices. Select 1 hour and 1 day, save Dentist, reopen its editor. Remove 1 hour, save and reopen.
- **Expected:** no choice initially; exactly the seven specified choices; both selected once on first reopening, only 1 day on second. A different list or any lost or duplicate choice is FAIL.
- **Cleanup:** delete Dentist. Restart and manual file round-trip are separately covered by QA-PERSISTENCE-001-S13.

## QA-REMINDERS-001-S02 — Entire series (REMINDERS-001-F01 / REMINDERS-001-S02)

- **Purpose/preconditions:** verify reminder settings are shared without changing occurrence-specific event data. **Initial state:** a daily Course starting on a future date with 1 hour selected; change only the second title to Custom using the existing occurrence edit.
- **Actions:** from Custom, edit reminder choices to 4 hours and 1 week and save for the series. Inspect Course and Custom again. If the editor offers event edit scopes, check that reminder editing cannot save a change for just this occurrence or future occurrences alone.
- **Expected:** both occurrences show only 4 hours and 1 week; titles remain Course and Custom. A local or future-only reminder change, lost title exception, or differing settings is FAIL.
- **Cleanup:** delete the entire Course series.

## QA-REMINDERS-001-S03 — All seven delays (REMINDERS-001-F02 / REMINDERS-001-S03)

- **Purpose/preconditions:** check offline background delivery for each Gherkin Examples row independently. Device unlocked since startup, all access granted, zone UTC, no notification filters obscuring observation. **Initial state:** clock before the row’s target, no Dentist or residual reminders.
- **Actions:** create Dentist starting April 15, 2028 at 12:00 UTC with only the row’s delay. Leave Calendar with Home. Observe the shade before and through the row’s delivery window.
- **Expected:** exactly one Dentist notification in `[target, target + 60 seconds]`, with none before; other behavior is FAIL from valid setup. Use the row’s exact date and time, including March 16 for 1 month.
- **Cleanup:** dismiss the notification and delete Dentist after each row.

## QA-REMINDERS-001-S04 — Missing Android access (REMINDERS-001-F02 / REMINDERS-001-S04)

- **Purpose/preconditions:** verify retained selections and restored delivery. Run both Examples rows independently, with the other access available. **Initial state:** Dentist starts April 15, 2028 at 12:00 UTC with 1 hour selected; clock far enough before 11:00 to change Settings.
- **Actions:** deny notifications or remove the access required for reliable timing using Android Settings, as applicable. Return to Dentist’s reminder settings. Use Calendar’s settings link, grant the missing access before 11:00, return to Calendar without editing, and leave the app. Observe the reminder window.
- **Expected:** choice stays selected; notice says delivery is unavailable while access is missing; the link opens relevant Android settings. Same reminder arrives once, not before 11:00 and by 11:01 inclusive. Lost settings, misleading availability, missing route or wrong delivery is FAIL. If the OS cannot provide the requested access-state fixture, record ENVIRONMENT_ERROR rather than treating a row as verified.
- **Cleanup:** delete Dentist, clear notification, restore access settings.

## QA-REMINDERS-001-S05 — Android lock-screen visibility settings (REMINDERS-001-F02 / REMINDERS-001-S05)

- **Purpose/preconditions:** verify that hiding notifications on the lock screen does not disable delivery. Set Android to hide notifications on the lock screen while keeping Calendar notifications permitted in the shade. **Initial state:** grant access, unlock once, set zone UTC, create Dentist for April 15, 2028 at 12:00 with description Checkup and 1 hour selected.
- **Actions:** lock the phone before 11:00; inspect lock screen through 11:01. Unlock after the window and inspect the notification shade.
- **Expected:** no Calendar reminder entry, generic or otherwise, on the lock screen. After unlocking the reminder shows Dentist and April 15 at 12:00, not Checkup. Any visible lock-screen reminder or missing/unexpected unlocked content is FAIL. Set Android reminders to silent without vibration before the run; any sound or vibration from the Calendar reminder is FAIL.
- **Cleanup:** clear the notifications and restore settings; delete Dentist.

## QA-REMINDERS-001-S06 — Spring clock change (REMINDERS-001-F03 / REMINDERS-001-S06)

- **Purpose/preconditions:** verify elapsed, not calendar-day, subtraction; set Europe/Paris and grant required access. **Initial state:** March 25, 2028 before 11:00 local; Dentist starts March 26 at 12:00 local with 1 day selected.
- **Actions:** leave Calendar; monitor both 11:00–11:01 and 12:00–12:01 local time on March 25.
- **Expected:** one reminder not before 11:00 and by 11:01, no reminder in the 12:00 window. Missing, early, late or second notification is FAIL.
- **Cleanup:** delete synthetic event, dismiss its notification and restore time/zone.

## QA-REMINDERS-001-S07 — All-day anchor and current zone (REMINDERS-001-F03 / REMINDERS-001-S07)

- **Purpose/preconditions:** verify the first-day 09:00 anchor tracks the device zone; access granted. **Initial state:** UTC, clock before April 15, 2028 at 06:00 UTC; Trip all-day April 15–16 with 1 hour selected.
- **Actions:** change the zone to Europe/Paris before either target. Monitor April 15 at 08:00 Paris time, its former UTC target at 10:00 Paris time, and April 16 at 08:00 Paris time.
- **Expected:** only one Trip notification, on April 15 from 08:00 through 08:01 Paris time, none before. None in the 60-second windows at the former target and on day two. Any other result with valid setup is FAIL.
- **Cleanup:** delete Trip, clear notification and restore time/zone.

## QA-REMINDERS-001-S08 — Edit, remove or delete (REMINDERS-001-F03 / REMINDERS-001-S08)

- **Purpose/preconditions:** verify obsolete targets are disabled. Zone UTC; access granted. **Initial state:** for each Examples row, new Dentist April 15, 2028 at 12:00 with 1 hour selected; clock before 11:00.
- **Actions:** perform the row’s change before 11:00 via the editor or deletion confirmation. Inspect calendar/editor as applicable. Leave Calendar and observe 11:00–11:01 and the new 11:10–11:11 window for the move row.
- **Expected:** nothing at the obsolete target. Move: exactly one notification in the new window and none before it. Remove: list is empty; delete: event is absent. Any stale or incorrect delivery, or disagreement with the row, is FAIL.
- **Cleanup:** delete any remaining Dentist; clear notifications and restore clock.

## QA-REMINDERS-001-S09 — Single moved and cancelled occurrences (REMINDERS-001-F03 / REMINDERS-001-S09)

- **Purpose/preconditions:** verify individual arrival times and cancellation with shared reminder choices. Zone UTC; access granted. **Initial state:** Course daily from April 15, 2028 at 12:00 with 1 hour selected; clock before April 15 at 11:00.
- **Actions:** move only April 15 to 12:10 and cancel only April 16 before their targets. Observe 11:00–11:01 and 11:10–11:11 on April 15, and 11:00–11:01 on April 16 and 17.
- **Expected:** nothing at April 15’s old time or on April 16; one in the April 15 new window and one in the April 17 unchanged window, not before their respective targets. Any missing, stale or duplicate notification is FAIL.
- **Cleanup:** delete the entire series, clear notifications and restore clock.

## QA-REMINDERS-001-S10 — Elapsed choice on save (REMINDERS-001-F03 / REMINDERS-001-S10)

- **Purpose/preconditions:** verify the future target is preserved without catch-up; zone UTC; access granted. **Initial state:** April 15, 2028 at 10:00 UTC with no Dentist or old notifications.
- **Actions:** save Dentist starting the same day at 12:00 with 4 hours and 1 hour selected. Leave Calendar and watch from save through 11:01.
- **Expected:** nothing for the elapsed 08:00 target; one reminder from 11:00 through 11:01 inclusive. Catch-up or missing/early/late/duplicate future reminder is FAIL.
- **Cleanup:** delete Dentist, clear its notification and restore clock.

## QA-REMINDERS-001-S11 — Resume after restart (REMINDERS-001-F03 / REMINDERS-001-S11)

**Operator-approved date substitution (2026-12-03):** use 2026-12-04 on the host-aligned offline disposable AVD instead of 2028-04-15. All UTC times, delays, cold shutdown and observation requirements below remain unchanged. Set `QA_RESTART_DAY=2026-12-04` for `s03.mjs restart-prepare` and `restart-observe`; the latter requires `QA_RESTART_OLD_BOOT` from before shutdown. Do not adjust the guest clock. Keep the same writable disposable AVD data between phases, without snapshots; bound the startup/observation service and do not retry outside the window.

- **Purpose/preconditions:** distinguish pending and elapsed reminders after startup without app launch. Dedicated fixture with approved power off/on and a clock that advances while powered off; zone UTC; access granted. **Initial state:** before April 15, 2028 at 08:00 UTC, save Dentist for 12:00 with both 4 hours and 1 hour selected.
- **Actions:** power off across 08:00. Start and unlock it with enough time before 11:00; do not open Calendar. Observe from unlock through 11:01.
- **Expected:** no catch-up notification; exactly one future reminder from 11:00 through 11:01 inclusive, not before. Catch-up or missing/early/late/duplicate future reminder is FAIL. Inability to maintain clock or restart fixture is ENVIRONMENT_ERROR.
- **Cleanup:** open Calendar only after the observation to delete Dentist; clear notification and restore clock.
