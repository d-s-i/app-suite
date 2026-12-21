# QA Report — AUDIOBOOK-001

## Status

**PASS — 26/26 expanded public QA cases on the identified normal debug APK, offline AOSP API 35.**

## QA scenarios

| ID | Scenario | Result | Evidence |
|---|---|---|---|
| AUDIOBOOK-001-S01 | Import MP3 metadata | PASS | [Library](evidence/s01-imported.png): one Atlas, Alice Martin, 02:00:00 and fixture cover. |
| AUDIOBOOK-001-S02 | Import M4A without metadata | PASS | [Library](evidence/s02-imported.png): one Voyage.m4a, Auteur inconnu and generic cover. |
| AUDIOBOOK-001-S03 | Import ordered folder tracks | PASS | [Library](evidence/s03-imported.png) and [chapter list](evidence/s03-chapters.xml): one Récit with generic cover and exactly 01.mp3, 02.m4a, 03.mp3 in order. |
| AUDIOBOOK-001-S04 | Unavailable file preserves progress | PASS | [After gestures](evidence/s04-audio-after.png), [output measurement](evidence/s04-audio-oracle.txt), [restore](evidence/s04-audio-restored.xml). |
| AUDIOBOOK-001-S05 | Play, pause, resume | PASS | Stable pause, advancing elapsed, fixed total and captured 430 Hz on play/resume ([log](evidence/s05-run.txt)). |
| AUDIOBOOK-001-S06 | ±15 seconds paused | PASS | [Forward](evidence/s06-forward.xml) and [rewind](evidence/s06-rewind.xml): 01:15 then 01:00, total unchanged. |
| AUDIOBOOK-001-S07 | Folder chapters | PASS | [Log](evidence/s07-run.txt): labels and 345/395/345 Hz. |
| AUDIOBOOK-001-S08 | Chapterless book | PASS | [Log](evidence/s08-run.txt): 710 Hz with no chapter controls. |
| AUDIOBOOK-001-S09 | Embedded chapters | PASS | [Log](evidence/s09-run.txt): Middle/End/Middle and 560/670/560 Hz. |
| AUDIOBOOK-001-S10 (0.25×) | Playback speed | PASS | [Log](evidence/s10-0.25-resume.txt): +15 s in 59.986 s, continuous PCM output. |
| AUDIOBOOK-001-S10 (0.5×) | Playback speed | PASS | [Log](evidence/s10-0.5-resume.txt): +30 s in 59.940 s, continuous PCM output. |
| AUDIOBOOK-001-S11 | Independent saved progress | PASS | [Atlas](evidence/s11-atlas-reopened.xml) at 01:00 and [Voyage](evidence/s11-voyage-reopened.xml) at 02:00 after reopening, before pressing Play. |
| AUDIOBOOK-001-S10 (0.75×–2×) | Playback speed, six remaining rows | PASS | [0.75×](evidence/s10-0.75-final.txt), [1×](evidence/s10-1-final.txt), [1.25×](evidence/s10-1.25-final.txt), [1.5×](evidence/s10-1.5-final.txt), [1.75×](evidence/s10-1.75-final.txt), [2× retry](evidence/s10-2-retry-final.txt). Continuous output and rate within ±2 seconds. |
| AUDIOBOOK-001-S12 | Real guest restart | PASS | [Power menu](evidence/s12-power-menu.xml), [changed boot ID and audio](evidence/s12-s14-audio.txt), [restored 01:00 / 1.5×](evidence/s12-restored.xml), [resumed](evidence/s12-playing.xml). |
| AUDIOBOOK-001-S13 | Background media controls | PASS | [Shade](evidence/s13-shade.xml), [stable pause](evidence/s13-held-2.xml), [resume](evidence/s13-resumed.xml), [audio capture](evidence/s12-s14-audio.txt). |
| AUDIOBOOK-001-S14 | Lock-screen controls | PASS | [Keyguard](evidence/s14-keyguard.txt), [pause](evidence/s14-paused.xml), [resume](evidence/s14-resumed.xml), [stable position after lock-screen pause](evidence/s14-held-2.xml), [audio capture](evidence/s12-s14-audio.txt). |
| AUDIOBOOK-001-S15 | Skip captions before play | PASS | [Rewind](evidence/s15-rewind.xml); 00:00:00 → 00:00:30 → 00:00:15, no output bytes added. |
| AUDIOBOOK-001-S16 | Paused timeline | PASS | [End](evidence/s16-end.xml); midpoint, reopen and both endpoints passed with no output bytes added. |
| AUDIOBOOK-001-S17 | Seek across tracks while playing | PASS | [Retry](evidence/s17-retry.txt): 255/395/255 Hz, third then first track, continued playback. |
| AUDIOBOOK-001-S18 | Inline speed wheel at 320 dp | PASS | [Initial layout](evidence/s18-initial.png), [swipe up](evidence/s18-up.xml), [vertical wheel](evidence/s18-wheel.xml), [0.75× selected](evidence/s18-selected.xml), [swipe down](evidence/s18-down-retry.xml). |
| AUDIOBOOK-001-S19 | Identify Audiobooks in the launcher | PASS | [Drawer](evidence/s19-drawer.png) shows `Audiobooks` and the white open-book icon. Tapping the entry opened [Bibliothèque](evidence/s19-library.png). |

S19 used the normal debug APK identified in `result.json`, installed in place on the dedicated offline `monorepo-001-test` AVD. Only public Home, drawer and app interactions were used; no instrumentation, test provider or app-private data access. Returned to Home and stopped the test emulator; `android-dev` was not modified. To replay on a guarded, booted device with the candidate installed: `nix develop .#android -c env ANDROID_SERIAL=<dedicated-serial> node .ai/tasks/AUDIOBOOK-001/qa/scripts/s19.mjs`, then inspect the captured icon visually.

**S04 — observations partielles, sans verdict :** import de Voyage.m4a dans une bibliothèque vide ; position réglée à 00:01:00 avec quatre sauts de +15 s sans démarrer la lecture. Déplacement réel via Files → `Move to…` de `Download/AudiobookQA` vers `Récit`. Le livre est resté dans la bibliothèque sous « Fichier introuvable », sans commande de lecture ; un appui puis un glissement sur la barre n'ont pas changé 00:01:00. Le fichier a été remis à son emplacement via Files et le bouton Lire est réapparu à 00:01:00. [Fichier déplacé](evidence/s04-moved.png) · [Bibliothèque](evidence/s04-library.png) · [Après les gestes](evidence/s04-after-gestures.png). `node .ai/tasks/AUDIOBOOK-001/qa/scripts/s04-observations.mjs` vérifie les captures XML. L'écoute et la séquence réelle lecture/pause restent à vérifier avec la sortie audio activée ; pas de défaut reproduit. L’AVD de test a été nettoyé et arrêté ; `android-dev` a été redémarré et Calendar est au premier plan.

**Reprise audio (16:12 UTC) :** l’arrêt temporaire autorisé d’`android-dev` n’a pas libéré assez de swap : 1 314 692 KiB libres pour un minimum inchangé de 1 500 000 KiB. L’AVD de test n’a pas démarré. Un préflight audio côté hôte a capturé une tonalité connue via une sortie PipeWire isolée (pic −17,2 dBFS), sans capturer de son Android ; la capture depuis l’AVD reste à valider. La sortie temporaire a été supprimée et `android-dev` redémarré avec Calendar au premier plan. Aucun changement de code ni nouveau verdict.

**Reprise avec `android-dev` éteint (17:16 UTC) :** PipeWire n’a pas été initialisé par l’émulateur ; l’essai séparé avec la sortie WAV QEMU a démarré et les fichiers ont été copiés. Le garde-fou a arrêté l’AVD de test pendant la préparation de la bibliothèque à 871 980 KiB de swap libre (seuil en exécution : 921 600 KiB). Le WAV ne contient qu’un en-tête : aucune preuve audio. Les fichiers de test éventuellement restés dans Download seront nettoyés à la prochaine session. Les deux émulateurs sont éteints à la demande du propriétaire. [Journal](evidence/s04-audio-retry.txt).

**S04 final (17:28 UTC) :** sur `monorepo-001-test` hors ligne, l’APK normal a été utilisé avec `QEMU_AUDIO_DRV=wav`. Depuis une bibliothèque vide, Voyage.m4a a été importé, lu et mis en pause ; la barre a ensuite servi à régler la position à 00:01:00. Le contrôle positif contient la tonalité de 710 Hz émise par la lecture. Après déplacement via Files → Move to… vers `Récit`, le livre restait visible avec « Fichier introuvable ». La réouverture, l’appui et le glissement sur la barre n’ont ni déclenché de lecture (aucun échantillon PCM ajouté durant la fenêtre mesurée) ni changé la position. Fichier remis en place via Files : Lire est revenu à 00:01:00. Bibliothèque de test réinitialisée via Settings, fichiers QA retirés, AVD dédié arrêté ; `android-dev` laissé éteint. Aucun code de production modifié.

## Failures

No observed product failure. The first S19 run hit the QA script's screenshot buffer limit before the assertion; the corrected capture and complete public rerun passed.

## Changes made

- `scripts/paused-player.mjs` reuses the visible Settings/picker route and asserts F02 public controls, positions, and QEMU WAV capture. Invoke with device `ANDROID_SERIAL`, scenario ID, and `QA_EMULATOR_WAV` when applicable. S15/S16 use `QA_AUDIO_CONTROL_VERIFIED=yes` only after a same-session positive capture (430 Hz, >99% spectral fraction in two complete seconds here). QA scripts syntax-checked; no product change. JVM/build/development acceptance were not rerun in this follow-up; prior evidence remains separate.

- `scripts/s19.mjs` and public screenshot/XML evidence; `scripts/prepare-media.sh` generates independent, original audio fixtures. Host `ffprobe` confirms Atlas metadata, attached cover, three chapters and 7200 seconds, Voyage at 300 seconds, and all four Récit audio fixtures at 65 seconds. [Probe output](evidence/fixture-probe.txt). Fixtures were staged in shared Download storage and selected through the visible Android picker. `scripts/f01.mjs` verifies the empty library after an approved reset scoped to Audiobooks in Android Settings. Run it in the Android shell with `ANDROID_SERIAL` identifying the dedicated AVD and argument `s01`, `s02`, or `s03`, then inspect the captured covers. Audio-dependent checks remain pending.
- No production, acceptance test or configuration changes. 30 JVM tests, lint, normal debug build, acceptance generation, and canonical Gherkin parser/advisory checks passed. Latest existing development acceptance evidence is 38/38; no fresh instrumentation was run in this QA pass. CRAP/DRY remain stale after the earlier recovery fix; no QA quality verdict claimed.

**Latest follow-up:** `:audiobook:testDebugUnitTest :audiobook:lintDebug :audiobook:assembleDebug :audiobook:assembleDebugAndroidTest :audiobook:generateAcceptance` succeeded using the locked Android shell (30 JVM tests up to date; [build log](evidence/qa-resume-build.txt)). Canonical Gherkin parser/advisory checks and script syntax checks passed. [Fresh DRY](evidence/qa-resume-dry.txt): no duplicate candidates on the agreed scope. No fresh full Android development acceptance or combined CRAP run; the earlier reports do not substitute for them.

## Remaining issues

Prior resource interruptions were resolved. No public scenario remains pending in the tested AOSP scope.

## Human decisions required

With owner approval, temporarily stopped `android-dev`, ran the guarded dedicated QA session, reset only Audiobooks through visible Settings, and removed the staged fixtures and reset the test library at the end. Stopped the test AVD and restarted `android-dev` with Calendar focused, without clearing data or installing an APK there.

## Final verification and cleanup

Public UI checks used the candidate hash in `result.json`. An overlapping setup action interfered with the first 2× run’s cleanup; the isolated retry passed. S18’s initial downward gesture started outside the hit target; the in-target retry passed. Memory guards interrupted an additional S14 check and the first cleanup boot; the next guarded run verified stable pause and restored the original lock setting, reset the dedicated test library via Settings and removed staged files. Display size/density overrides were restored. Both emulators are off.

Fresh [Android development regression](evidence/qa-final-android.txt) passed 38/38 on the coverage build; [combined CRAP](evidence/qa-final-crap.txt) exited 0 (106 functions, max 6.0), and [DRY](evidence/qa-final-dry.txt) exited 0. JVM suite 30/30, builds and lint passed. No product files changed. The restored normal debug build has a different APK SHA-256 (`33322a70e2e9948036d7f0f1502cc96cfa2f65812e8a36141a3c48b48bd3f6b0`); the QA verdict identifies the actual candidate, not that rebuilt artifact, a release APK, or GrapheneOS. No publication. Release signing and Proton licensing review remain open.
