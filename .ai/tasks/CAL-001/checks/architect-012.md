# Architect Report — CAL-001

## Status

**PASS** — Revue ponctuelle après le refactor `eventRelativeDate` ; aucune modification de structure requise.

## Entrées examinées

- **Spécification / critères d'acceptation** : inchangés pour ce changement pontuel.
- **Rapport coder** : icône `ic_calendar_monochrome` + libellé relatif, versionCode 3 / 0.1.2.
- **Rapport cleaner** : `checks/cleaner-012.md` — extraction dans `EventDraft.kt`.
- **Documentation d'architecture** : `.ai/architecture.md`.
- **Rapports qualité** : CRAP complet (448 fonctions, max 6), DRY (3 paires historiques), scan 0 > 100.

## Constats

| Sévérité | Emplacement | Constat | Action |
|---|---|---|---|
| Aucune | `EventDraft.kt` | Couche de date pure JVM : aucun import `android.*` ni `androidx.*` | Aucune |
| Aucune | `AndroidReminders.kt` | Point d'adaptation unique dans `notify` : il fournit `LocalDate.now`, `locale` et la date, et appelle la fonction pure | Aucune |
| Aucune | Graphe de modules | `AndroidReminders` (même module app) → `EventDraft` (JVM) : direction correcte, dépendance existante | Aucune |

- « Aujourd'hui » / « Demain » / « Hier » / « Dans X jours » / date complète : **choix de présentation purs**, calculés au moment de l'affichage, non stockés, non envoyés à l'OS.
- La couche de date ne contient aucun import Android (vérifié par recherche `^import android`/`^import androidx`).
- L'appel dans `notify` reste le seul point d'adaptation entre le contexte Android et la logique pure.
- Les règles produit (masques de rappels, planification, livraison) restent dans `ReminderDelay`/`ReminderDelivery`, intactes.

## Vérifications

- **Tests unitaires** — PASS (`:calendar:testDebugUnitTest`, 164 succès).
- **Générateur** — PASS (`:calendar:testAcceptanceGenerator`).
- **Lint / build debug** — PASS (build release + `testReleaseArtifact` rejoués chez cleaner, inchangés).
- **Propriétés** : pas de propriété pertinente nouvelle ; les cas limites JVM sont couverts par les tests existants et les nouveaux (2–7 jours, repli, passé).
- **Checks d'architecture** : aucun règle stable supplémentaire à ajouter pour ce changement.

## Statut CRAP / DRY

- Rapports du cleaner consultés (pas rejoués ; aucune modification structurelle de ma part).
- Rien de CRAP/DRY invalidé.
- **Cleaner doit relancer** : non.

## Risques restants

- Aucun risque architectural nouveau.

## Décisions humaines requises

- Aucune.

## Commandes exécutées

```sh
nix develop "$HOME/nixos-config#android" --command bash -c '
  ./gradlew --no-daemon --max-workers=1 -Dorg.gradle.jvmargs=-Xmx640m \
    :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:lintDebug :calendar:assembleDebug --offline
'
```

Aucune publication, aucun push, aucun commit, aucun changement d'identité ni de données.