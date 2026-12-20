# QA Report — CAL-001

## Status

**PASS — 49/49 cas sur le périmètre AOSP approuvé.** Le propriétaire a approuvé l’émulateur AOSP jetable et la session Proton 2.34.2 sans compte. GrapheneOS reste hors verdict.

## QA scenarios

| ID | Scénario | Résultat | Preuve |
|---|---|---|---|
| F01 / S01 | Première ouverture hors ligne, Mois et 42 dates | PASS | [Capture](evidence/f01/S01.png), [XML](evidence/f01/S01.xml) |
| F01 / S03 | Limites de mois, année et février bissextile ou non | PASS, 4/4 | [Captures et journal](evidence/f01/) |
| F01 / S04 | Ouverture de Jour depuis trois dates, dont deux hors mois | PASS, 3/3 | [Captures et journal](evidence/f01/) |
| F01 / S02 | Géométrie et typographie de référence | PASS | [Géométrie](evidence/f01/S02-geometry.json) · [Comparaison des glyphes](evidence/f01/font-reference.log). |
| F01 / S05 | Titres de mois et colonnes lundi–dimanche en anglais (États-Unis) et français (France) | PASS, 4/4 | [Journal](evidence/f01/S05-verified.log) et captures `S05-{en-rUS,fr-rFR}-{2028-02,2027-12}.{png,xml}`. |
| F02 / S06–S08, S10, S17, S22 | Vues horaires, défilement, sélection, formats 12/24 h et séparateurs | PASS, 11 cas | [Rejeu](evidence/f01/timed-basics.log), [12 h](evidence/f01/S10-12h.xml) et [mesures](evidence/f01/timed-geometry.log). |
| F02 / S21 | Position initiale de Jour, une heure avant midi | PASS | [Capture](evidence/f01/S21-initial.png), [mesures](evidence/f01/clock-geometry.log) : 165 px entre le haut de la grille et midi à 440 dpi. |
| F02 / S23 (échelle 1,0) | 23 libellés par vue et format, tous sur une ligne et non rognés | PASS, 4/4 | [Planche des 92 libellés](evidence/f01/S23-default-labels.png) · [Journal](evidence/f01/font-default.log) |
| F02 / S23 (échelle 1,8, remplacement approuvé de 1,6) | 23 libellés par vue et format, tous sur une ligne et non rognés | PASS, 4/4 | [Planche des 92 libellés](evidence/f01/S23-enlarged-labels.png) · [Journal](evidence/f01/font-enlarged.log) |
| F02 / S19–S20 | Métriques des libellés | PASS, 3/3 | [Positions et marges](evidence/f01/S19-S20-geometry.log) · [Comparaison des glyphes et avances](evidence/f01/font-reference.log). |
| F03 / S11–S12, S14, S16, S18 | Pages horaires, Aujourd’hui, sélection Mois et Retour | PASS, 11 cas | [Journal du rejeu](evidence/f01/navigation.log) et captures S11/S12/S14/S16/S18. |
| F03 / S15 | Ligne et point de midi dans la colonne du 15 février | PASS, 2/2 | [Jour](evidence/f01/S15-Day.png) · [Semaine](evidence/f01/S15-Week.png) · [Horloge](evidence/f01/clock-minutes.log) · [Mesures](evidence/f01/clock-geometry.log). |

S09 et S13 sont retirés par décision approuvée, hors des 49 cas. La revue de la procédure et du Gherkin ne remplace pas leur exécution publique.

## Failures

| ID | Expected | Observed | Classification | Reproduced |
|---|---|---|---|---|
| F01 / précontrôle | Fuseau UTC, format 24 h, date testable | Première navigation Settings incomplète | Préparation du pilote ; corrigée avant observation | Le rejeu complet de S01, S03 et S04 a réussi |

## Changes made

- Scripts QA : `qa/scripts/f01-fixture.sh` et `qa/scripts/f01.mjs`, utilisant les sélecteurs GUI existants. `ANDROID_SERIAL=emulator-5582 bash .ai/tasks/CAL-001/qa/scripts/f01-fixture.sh` avec SDK Nix sur le PATH, unité bornée à 5 min : **exit 0 en 4 min 1 s**. [Journal complet](evidence/f01/run.log). AVD AOSP API 35 neuf, hors ligne, en-US, UTC, 24 h ; horloge réglée via Android Settings au 15 février 2028 à midi avant le premier lancement de Calendar.
- `ANDROID_SERIAL=emulator-5582 bash .ai/tasks/CAL-001/qa/scripts/f01-fixture.sh locale` : **exit 0 en 2 min 24 s**, unité limitée à 4 min. Le pilote a vérifié les deux mois en anglais, appliqué le français (France) dans Android Settings en retirant l’anglais sur la seule instance jetable, puis vérifié les deux mois en français. Les essais précédents n’avaient pas appliqué le français comme langue principale ; l’affichage anglais dans ces conditions n’est pas un échec produit. L’instance a été arrêtée et supprimée.
- Même commande avec `navigation` (limite 6 min, 5 min 45 s, exit 0), `timed-basics` (limite 5 min, 2 min 50 s, exit 0) et `12h` (limite 3 min, 1 min 48 s, [exit 0](evidence/f01/S10-12h.log)) : replays publics sur des AVD neufs arrêtés et supprimés en fin d’unité. `node .ai/tasks/CAL-001/qa/scripts/timed-geometry.mjs` (exit 0) confirme sur les captures de Jour et Semaine l’espacement de 165 px à 440 dpi (60 dp), l’alignement des séparateurs et le contour du jour avant/après défilement.
- Session de référence : `QA_PROTON_APK=<APK épinglé>` avec la même commande. Hachage vérifié, APK installé, notification refusée, et [écran public hors ligne](evidence/f01/proton-reference-offline.png) capturé : « Create an account » ou « Sign in ». Aucun compte ni transfert ; pas de capture de grille Proton à comparer.
- Produit, tests de développement et configuration : aucun changement.
- Rapport, résultat, suivi et preuves de régression ajoutés ou mis à jour.
- `parse-gherkin` puis `check-gherkin-dry` sur les trois `.feature` : codes 0 ; [25 avis](evidence/regression/) (7 Mois, 8 vues horaires, 10 navigation), pas des résultats de recette.
- `ANDROID_SERIAL=emulator-5582 ./gradlew --no-daemon --max-workers=1 -Dorg.gradle.jvmargs=-Xmx640m :calendar:acceptanceTest -Pandroid.testInstrumentationRunnerArguments.class=app.local.calendar.acceptance.CAL001F01AcceptanceTest,app.local.calendar.acceptance.CAL001F02AcceptanceTest,app.local.calendar.acceptance.CAL001F03AcceptanceTest :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:lintDebug :calendar:assembleDebug --offline` (SDK/AAPT2 Nix) : **49 réussites, 0 échec, 0 ignoré** sur l’AVD de développement AOSP API 35. Générateur : 13 succès ; lint terminé, JVM et APK debug à jour. [Sortie complète](evidence/regression/gradle.log) · [XML](evidence/regression/acceptance.xml). APK SHA-256 `07551cdab77c2e849178a0b2e905825c3d3a1d7a12c929c57082ea33e20b3a5e`.
- CRAP/DRY source non relancés dans cette passe ; les validations transverses documentées chez REMINDERS-001 restent distinctes de la recette CAL-001. Pas de mutation ni nouvelle vérification d’APK signé. L’AVD de régression borné est arrêté. Aucun appareil propriétaire touché, aucune publication.

## Remaining issues

- Le rejeu `font-enlarged` à 1,8 (3 min 44 s, exit 0) et la revue des captures valident les quatre lignes agrandies. Deux essais préalables ont corrigé le sélecteur d’en-tête à grand texte et la recherche du réglage 24 h sous le pli ; aucun échec produit confirmé. À 1,0 et 440 dpi, `ANDROID_SERIAL=emulator-5582 bash .ai/tasks/CAL-001/qa/scripts/f01-fixture.sh font-default` a capturé les 23 heures pour chaque combinaison Jour/Semaine et 12/24 h (3 min 14 s, exit 0). La revue des pixels confirme que les 92 libellés sont complets et tiennent sur une ligne à cette échelle. Pour S15 et S21 : `ANDROID_SERIAL=emulator-5582 bash .ai/tasks/CAL-001/qa/scripts/f01-fixture.sh clock` (2 min 7 s, exit 0), puis `node .ai/tasks/CAL-001/qa/scripts/clock-geometry.mjs` (exit 0). Le précontrôle `font-probe` a testé les niveaux d’agrandissement publics : 1,0 → 1,15 → 1,3 → 1,5 → 1,8 → 2,0. Aucune valeur 1,6 ; l’opérateur a ensuite approuvé 1,8 pour les seules lignes publiques agrandies. Ne pas transformer les preuves MONOREPO ou l’acceptation instrumentée en verdicts publics CAL-001.
- Le propriétaire a approuvé les dimensions du code source officiel épinglé (commit `113b3df2a64cc2d95443ac962216e93f3710a2ca`) à la place des captures Proton, sans revendication de parité visuelle. `node .ai/tasks/CAL-001/qa/scripts/month-geometry.mjs` mesure sur la capture publique S01 à 440 dpi : en-tête 66 px (24 dp), séparateurs 2,71–2,76 px (1 dp), contour du jour 57,82 × 55 px (21 × 20 dp) et trait 2,75 px. Les chiffres des mois voisins sont atténués, et seul le 15 porte la couleur d’accent dans la grille. L’ajustement de l’arc du coin donne un rayon de 13,8 px (référence : 13,75 px, soit 5 dp). Cet audit géométrique est complété par la comparaison typographique ci-dessous.
- `node .ai/tasks/CAL-001/qa/scripts/timed-typography-geometry.mjs` : [audit des captures publiques](evidence/f01/S19-S20-geometry.log) réussi. Le jour et la date sont centrés sur la colonne de gauche, sans bande supplémentaire ; les libellés de 13 h sont centrés sur leurs lignes en 12 h et 24 h. La colonne passe de 140 à 153 px et conserve 28 px de marge de chaque côté des boîtes de libellé à 440 dpi. Les mesures typographiques sont établies séparément ci-dessous.
- `node .ai/tasks/CAL-001/qa/scripts/font-reference.mjs <chemin-vers-le-Roboto-Medium.ttf-épinglé>` — exit 0. Le script vérifie le SHA-256 de la police avant de comparer les glyphes des captures publiques aux rasters de référence à 33 px (12 sp) et à 44 px (16 sp), à l’échelle 1,0 et à 440 dpi. Les 42 dates sont centrées et leurs lignes de base sont à 50 px du haut des cellules (18 dp arrondis). En Jour, les tailles vérifiées pour le jour, la date et les heures sont respectivement 12, 16 et 12 sp ; les avances maximales de référence avec les marges donnent les largeurs de colonne observées de 140 px (24 h) et 153 px (12 h). [Sortie complète](evidence/f01/font-reference.log). Cette comparaison n’est pas une preuve de parité avec l’APK Proton. Aucun nouvel AVD ni test instrumenté lancé pour cette dernière revue.

## Human decisions required

Aucune décision restante pour la clôture AOSP. GrapheneOS, la parité visuelle Proton et la publication restent hors du verdict.
