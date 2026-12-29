# Cleaner Report — diagnostic du focus, MUSIC-001-F05

## Status — REVISE

Diagnostic A/B terminé : **les deux assertions échouent aux mêmes lignes avant et après le correctif de hauteur**, deux fois par build. Le correctif n’est pas nécessaire pour reproduire l’échec ; sa cause reste inconnue. Ce résultat ne prouve pas une défaillance de l’émulateur ni du produit.

## Next Step

Isoler la réception de `FocusInteraction.Focus`, l’invalidation du dessin et la capture des pixels. Conserver les assertions tant que la cause n’est pas établie.

## Vérification

| Test | Avant, reconstruit (1 et 4) | Actuel (2 et 3) |
|---|---|---|
| `rectangularControlDoesNotPaintHoverButKeepsFocus` | Échec 2/2, ligne 50 | Échec 2/2, ligne 50 |
| `pressShrinksTheControlAndFocusDrawsAnIndependentRing` | Échec 2/2, ligne 83 | Échec 2/2, ligne 83 |

APK debug historique identifié dans le rapport QA par `1f2bdc09e52c646e71b16ba9daef5acabee947d35553fa925243fb0f7605900c`, mais binaire non retrouvé. La référence A reconstruit **uniquement la différence de hauteur** : même arbre courant, sauf `SuiteWheelPicker.kt` issu de `cf403c0`, avec `SuiteChoicePopup` rendu public et sa KDoc ajoutée comme avant le correctif. Un init script Gradle temporaire substitue ce fichier à la compilation et vérifie que la source courante est exclue de cette compilation uniquement. Voir le [diff de reconstruction](cleaner-f05-011-focus-evidence/delta.patch) et le [build](cleaner-f05-011-focus-evidence/old-build.log). Ce n’est ni le binaire historique ni la release 0.1.10.

| APK | SHA-256 |
|---|---|
| Avant, reconstruit | `8bc14234cd4899008908c480884c7f5037a09abea2bee5aede77a7d821844d60` |
| Actuel, APK normal issu de la passe Architect | `77b062c012b99132e797cb6e53a84a3a145b55c987e946a635a5dd728a054a7d` |
| APK de test unique, sorti du même arbre courant | `2c06f2e8e68e9366c8dc451aa16d1341bfdb6982f296af26008df67457b2e0d7` |

Exécution dans `nix develop .#android`. Construction A : `./gradlew --offline --max-workers=1 -Dorg.gradle.jvmargs=-Xmx1024m -Pkotlin.compiler.execution.strategy=in-process -Pkotlin.incremental=false -I <old.gradle> :music:assembleDebug`. Pour chaque passage : `adb -s emulator-5562 install -r <apk>` puis `adb -s emulator-5562 shell pm clear app.local.music` (uniquement sur l’AVD jetable) et `adb -s emulator-5562 shell am instrument -w -r -e class app.local.music.TransportFeedbackTest app.local.music.test/androidx.test.runner.AndroidJUnitRunner`. APK de test installé une seule fois. [Commandes et journaux A–B–B–A](cleaner-f05-011-focus-evidence/run.log), avec les quatre sorties brutes dans le même dossier.

Même instance de `monorepo-001-test`, Android 15 (build `AE3A.240806.019`), hors ligne, `swiftshader_indirect`, 320 × 640 px, densité 160, texte à 100 %, mêmes réglages de rotation, données Flow réinitialisées avant chaque exécution sur cet AVD uniquement. Les deux tests atteignent bien les assertions sur le trait rouge de focus ; pas d’échec d’installation, de compilation ou de lancement.

## Changes made

Produit et assertions inchangés ; diff des sources app/design identique avant et après. Seulement rapport, preuves et suivi. Build debug courant régénéré sans init script de substitution. AVD de test arrêté ; `android-dev` (`emulator-5554`) remis sur Calendar sans réinstallation ni modification des données. F05, CRAP et DRY non relancés pour ce diagnostic ; les résultats précédents restent distincts.

## Trace de suivi — cause de l’échec des assertions

Sur `monorepo-001-test`, les traces temporaires montrent, pour les deux formes, la réception de `FocusInteraction.Focus`, le dessin du trait de 1 px et la capture après ce dessin. Sur le fond bleu, les pixels du trait ont environ `R=0,49–0,50` et `B=0,50–0,51` : le trait rouge est visible sous forme d’un mélange dû à l’anticrénelage. Le prédicat strict `red > .5f && blue < .5f` rejette ces pixels. [Trace des événements, du dessin et des pixels](cleaner-f05-011-focus-evidence/focus-pixels.log). Les traces ont été retirées et les APK debug ont été reconstruits à partir des sources d’origine. Aucune assertion permanente modifiée. Prochaine vérification : remplacer le seuil par une comparaison du trait avec le fond à son emplacement attendu, en conservant les contrôles d’absence au survol et après perte du focus.

## Vérification de la correction du test

`TransportFeedbackTest.kt` compare la capture au fond sans focus aux deux croisements attendus du contour. Les contrôles d’appui, d’absence de changement au survol et de retour à l’image initiale après perte du focus sont conservés. Aucun changement de production. Relance ciblée via `:music:acceptanceTest -Pandroid.testInstrumentationRunnerArguments.class=app.local.music.TransportFeedbackTest` sur `monorepo-001-test` hors ligne : [2/2 réussis](cleaner-f05-011-focus-evidence/focus-assertions-final.xml). La suite étendue et la QA indépendante n’ont pas été rejouées.

## Suite Android étendue après correction du test

`am instrument -w -r -e musicVerifiedAvd monorepo-001-test app.local.music.test/androidx.test.runner.AndroidJUnitRunner` sur le build debug normal donne [75/77](cleaner-f05-011-focus-evidence/post-focus-full.log). Les deux tests de focus passent dans la suite complète, ainsi que F05. Les échecs restants sont `AndroidAddedDateTest` (aucun élément trouvé) et F04 `MUSIC001S12_row1` (exception d’observation Compose pendant l’inspection de l’arbre sémantique). [Les deux passent en relance ciblée](cleaner-f05-011-focus-evidence/post-focus-retry.log) sur le même build après redémarrage de l’AVD. Cela clôt le point focus, pas un passage unique à 77/77. L’AVD de test est arrêté ; `android-dev` (`emulator-5554`) est remis sur Calendar, sans réinstallation.

## Remaining issues (diagnostic initial)

- Deux tests Android de rendu du focus restent en échec. Pas de différence reproductible entre les deux builds comparés.
- Aucun problème d’architecture ni manque d’outillage identifié par cette comparaison. Aucun mutant, QA indépendante, commit, push ni publication.
