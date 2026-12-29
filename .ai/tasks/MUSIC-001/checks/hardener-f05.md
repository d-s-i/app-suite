# Hardener Report — MUSIC-001-F05

## Status

**BLOCKED — l’acceptation S23 reste intermittente sur l’AVD.** La mutation ciblée passe. La validation globale nécessite une campagne stable sous le contrat approuvé de 60 s ±2 s ; décider d’investiguer la lecture à travers les transitions ou de vérifier le même contrat sur un appareil dédié plus représentatif. Aucun assouplissement appliqué.

## Diagnostic S23 sans campagne concurrente

`MusicSteps.kt` ajoute des relevés horodatés de la position réelle du livre et de la position publiée par Flow, juste avant et après la lecture de l’affichage. La durée, les assertions et la tolérance sont inchangées. Aucun changement de production. [Build](hardener-f05-timing-build.log), [S23 ciblé : 2/2](hardener-f05-timing-target.log), [suite F05 : 29/29](hardener-f05-timing-full.log) sur l’AVD dédié hors ligne, arrêté ensuite. `android-dev` est resté arrêté.

| Vitesse | Cible | Affichage en suite | Position réelle | Position publiée | Buffering aux transitions |
|---|---:|---:|---:|---:|---:|
| 1,75× | 105 s | 103 s | 104,293 s | 103,275 s | 66 + 50 ms |
| 2× | 120 s | 118 s | 119,073 s | 118,552 s | 28 + 45 ms |

Ces [traces](hardener-f05-timing-full-trace.log) distinguent le retard de progression réelle, le retard de publication et la troncature à la seconde dans l’affichage. L’écart d’affichage atteint la borne basse mais ne la dépasse pas. Les échecs précédents ne sont pas reproduits : cette exécution n’en établit pas la cause et aucun correctif de production n’a été appliqué.

## Baseline

- JVM — PASS (49 tests Flow) ; lint et build debug — PASS. [Baseline](hardener-f05-baseline.log).
- Acceptation — FAIL : 28/29 sur `monorepo-001-test` hors ligne. À 1,75×, S23 observe 100 s pour 105 s attendues. Le premier essai ciblé direct ne trouvait plus l’instrumentation après le nettoyage Gradle ; [après réinstallation sur l’AVD de test](hardener-f05-s23-installed-retry.log), le cas passe seul. Le test JVM utilisé par le mutateur est indépendant de l’AVD et sa baseline passe.
- Après modification : [nouvelle suite F05](hardener-f05-final-verification.log) à 28/29, cette fois à 2× (117 s pour 120 s attendues). [Détail](hardener-f05-final-verification.xml). La cause n’est pas établie ; aucun test chronométré n’a été modifié. JVM, lint et build également vérifiés par la [commande de régression](hardener-f05-crap.log). L’AVD de test a été arrêté ; `android-dev` est resté arrêté.

## Source mutation

- `mutate --verbose --mutate-all --use-existing-coverage --test-command '<commande ci-dessous>' --max-workers 1 --lines 140,145,148,149,150,151 apps/music-app/src/main/java/app/local/music/AudiobookRules.kt` ; relance avec `--since-last-run` au lieu de `--mutate-all`. Périmètre : cible de reprise, saut temporel, navigation par chapitre. Le routeur n’offre pas de site sur la sélection de source dans le scan ; aucun résultat de mutation revendiqué pour lui, le service ou l’app entière.
- Tests : `./gradlew --offline --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m :music:testDebugUnitTest --tests app.local.music.AudiobookRulesTest` dans `nix develop .#android`. Dans les overlays du mutateur uniquement, matérialisation des deux fichiers Gradle liés (`settings.gradle.kts` et `apps/music-app/build.gradle.kts`) et contrôle du chemin du fichier muté. Couverture réutilisée du rapport JaCoCo combiné Cleaner sur la production inchangée.
- Snapshot : `.metrics/mutate/app.local.music.AudiobookRulesKt.edn` ; [initial](hardener-f05-initial.edn), [final](hardener-f05-final.edn). Un worker, quota CPU 100 %, 3 Gio, sans swap dans le scope.
- [Initial](hardener-f05-initial.log) : 11 sélectionnés, 9 tués, 2 survivants, 0 timeout (81,8 %, sortie 3). [Final différentiel](hardener-f05-final-mutation.log) : **11/11 tués**, 0 survivant ni timeout, **100 % sur la sélection** (sortie 0). Le mutateur a rejoué 3 mutations et conservé 8 résultats. 70 des 81 sites inventoriés dans le fichier ne faisaient pas partie de cette sélection.

## Surviving mutants

| Location | Mutation | Classification | Action |
|---|---|---|---|
| `AudiobookRules.kt:150` | `>=` → `>` | Cas manquant : index 0 valide | Test précédent/suivant depuis le premier chapitre ; tué |
| `AudiobookRules.kt:150` | `0` → `1` | Même frontière, mutant distinct | Mêmes assertions ; tué |

## Changes made

- `AudiobookRulesTest.kt` : deux assertions sur la navigation depuis le premier chapitre. Aucun changement de production, scénario, tolérance ni exception acceptée.
- Tests de propriétés et mutation Gherkin non configurés. [CRAP](hardener-f05-crap.edn) : nouvelle exécution JVM fusionnée avec les compteurs Android de la révision de production identique, 287 fonctions, maximum 6. [DRY](hardener-f05-dry.log) sans candidat ; [UML](hardener-f05-uml.log) actualisé. Ces preuves ne remplacent pas le résultat d’acceptation.
