# QA Report — MUSIC-001-F05 / candidat Flow 0.1.11

## Status

**FAIL — S21 : les actions du dialogue Chapitres sont coupées sur le profil 640 × 320 dp, paysage, texte à 100 %.** Défaut reproduit deux fois sur le même APK debug non instrumenté (`1f2bdc09e52c646e71b16ba9daef5acabee947d35553fa925243fb0f7605900c`), via l’interface publique sur `monorepo-001-test` hors ligne. La campagne de ce candidat est partielle et le feu vert QA historique ne s’y applique pas.

## QA scenarios

| ID | Scenario | Result | Evidence |
|---|---|---|---|
| QA-MUSIC-001-S18 | Ouvrir Atlas sans lecture, choisir Traversée et lancer manuellement | PASS | [Choix et lecture](evidence/f05-011/portrait-selection.log). |
| QA-MUSIC-001-S19 | Choisir un chapitre depuis le lecteur en pause puis en lecture | PASS | [La sélection ferme le dialogue et conserve l’état de lecture](evidence/f05-011/portrait-selection.log). Le parcours de rescan S15 n’est pas couvert par cet essai. |
| QA-MUSIC-001-S21 | Commandes accessibles sur les sept profils | FAIL | [Capture 640 × 320](evidence/f05-011/land-dialog.png), [seconde reproduction](evidence/f05-011/land-repeat-dialog.png), [configuration et actions](evidence/f05-011/repro.log). |

S13–S17, S20 et S22–S25 n’ont pas ici de résultat public final sur ce candidat. La matrice S21 n’a pas été menée au bout après le défaut. L’audio n’a pas été évalué. Les 29/29 cas instrumentés de [Hardener](../checks/hardener-f05-011-final-accept.xml) sont une preuve séparée, non rejouée dans cette passe. `:music:testDebugUnitTest --rerun :music:lintDebug :music:assembleDebug` réussit ([journal](evidence/f05-011/build.log)). Pas de nouvelle mesure CRAP/DRY ; aucune source modifiée.

## Failures

| ID | Expected | Observed | Classification | Reproduced |
|---|---|---|---|---|
| S21 | Les commandes ne sont ni coupées ni inaccessibles. Le dialogue de choix expose Annuler et Valider (`Cancel`, `Select`) comme en portrait. | À 640 × 320 dp, `Chapitres` est visible sans défilement et ouvre le dialogue, mais `Cancel` et `Select` ne sont ni visibles ni présents dans l’arbre public. Le bouton système Retour ferme le dialogue ; cela ne rétablit pas les actions. | Défaut produit, mise en page du dialogue partagé. | Oui : fermer, rouvrir, même absence des deux boutons ; capture et arbre d’accessibilité conservés. |

Reproduction : préparer Atlas (Départ 40 s, Traversée 50 s, Arrivée 60 s) avec `prepare-f05-media.sh`, autoriser `Audiobooks/` via le sélecteur Android, régler l’AVD dédié sur `wm size 320x640`, `wm density 160`, `wm user-rotation lock 1`, échelle `1.0`, puis ouvrir Livres → Atlas → Chapitres. `node qa/scripts/public-view.mjs view <étiquette>` (chemin sous `.ai/tasks/MUSIC-001/`) capture les commandes visibles ; `tap <étiquette> Cancel` échoue car le libellé est absent. En portrait, le même contrôle était visible et utilisable ([preuve](evidence/f05-011/portrait.log)).

## Changes made

- Scripts QA : aucun ; helpers publics et génération de fixtures existants réutilisés.
- Produit, tests, configuration du dépôt : inchangés. Rapport, preuves et suivi seulement.
- Les trois pistes de fixture ajoutées ont été retirées. AVD de test et AVD propriétaire arrêtés ; aucune installation ni fixture sur `android-dev` ou le téléphone.

## Remaining issues

Corriger la hauteur du dialogue sans masquer ses actions, puis rejouer les sept profils, les consommateurs du composant partagé et terminer la campagne publique sur le nouvel APK. Ne pas publier ce candidat.

## Human decisions required

Aucune décision produit nécessaire : la correction doit préserver les actions existantes et la navigation au toucher. Aucun commit, push ni publication.
