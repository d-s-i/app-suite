# Cleaner Report — CAL-001

## Status

**PASS** — Nettoyage complet après le refactor de `eventRelativeDate`. Le périmètre complet CRAP/DRY/scan et les vérifications configurées passent.

## Changements

- **Fichier modifié** : `apps/calendar-app/src/main/java/app/local/calendar/EventDraft.kt` — Ajout de deux fonctions internes :
  - `daysUntil(date, today: LocalDate): Long` — différence en jours calendaires.
  - `relativeEventDateLabel(date, today, locale): String` — libellé relatif (Aujourd'hui, Demain, Hier, Dans X jours, ou date complète).
- **Fichier nettoyé** : `apps/calendar-app/src/main/java/app/local/calendar/AndroidReminders.kt` — La fonction privée `eventRelativeDate` a été supprimée ; l'appel dans `notify` utilise la fonction extraite avec `LocalDate.now` adapté.
- **Tests ajoutés** à `apps/calendar-app/src/test/java/app/local/calendar/EventDraftTest.kt` : 4 tests JVM couvrant les deux fonctions extraites.

## Résultats

| Vérification | Résultat |
|---|---|
| Tests JVM (`:calendar:testDebugUnitTest`) | **164 tests, 0 échec** |
| Générateur (`:calendar:testAcceptanceGenerator`) | **PASS** |
| Lint (`:calendar:lintDebug`) | **PASS** |
| Build debug | **PASS** |
| Build release signé + `testReleaseArtifact` (3/3) | **PASS** |
| **CRAP** — `448 fonctions mesurées, max 6, zéro inconnue, zéro dépassement` | **exit 0** |
| – `relativeEventDateLabel` — CC 6, couv. 100 %, CRAP 6.0 | dans le seuil |
| – `daysUntil` — CC 1, couv. 100 %, CRAP 1.0 | dans le seuil |
| DRY — 3 paires historiques dans `LocalEvents.kt` (inchangées) | **exit 0** |
| `mutate --scan` — aucun fichier > 100 sites | **exit 0** |

## Commandes reproduisibles

```sh
nix develop "$HOME/nixos-config#android" --command bash -c '
  ./gradlew --no-daemon --max-workers=1 -Dorg.gradle.jvmargs=-Xmx640m \
    :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:lintDebug :calendar:assembleDebug --offline
  crap "./gradlew --no-daemon --max-workers=1 :calendar:coverage --rerun-tasks --offline" \
    apps/calendar-app/src/main shared/design/src/main apps/calendar-app/tools/generate-acceptance.mjs --threshold 6
  dryer apps/calendar-app/src/main shared/design/src/main apps/calendar-app/tools/generate-acceptance.mjs
  mutate --scan apps/calendar-app/src/main shared/design/src/main apps/calendar-app/tools/generate-acceptance.mjs
  ./gradlew --no-daemon --max-workers=1 -Dorg.gradle.jvmargs=-Xmx640m \
    :calendar:assembleRelease :calendar:testReleaseArtifact :calendar:lintDebug --offline
'
```

## Suivi

- `versionCode` et `versionName` inchangés (3 / 0.1.2)
- Données, clé de signature, identité d’app : intacts
- Aucune publication, push ou commit
