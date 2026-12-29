# Flow — Position préparée dans Livres → Tous

Test ciblé sur `monorepo-001-test` hors ligne, APK candidat post-S22 SHA-256 `e454de4a223e990c781d311511a088c7b0679a3cd8ca8556fe8769da5c50db01`. [Journal et commandes](evidence/f05-tous-progress/run.log).

- Livre neuf : ouvrir Atlas sans jouer, toucher la barre à mi-parcours, retourner dans **Tous**. La ligne affiche **Pas commencé** et aucune barre. Rouvrir sans lecture : **01:15 sur 02:30**, en pause. [Liste](evidence/f05-tous-progress/seek-list.png) · [lecteur](evidence/f05-tous-progress/seek-reopen.png).
- Même livre après lecture et pause : à **01:19**, la ligne affiche **En cours** avec une barre et le lecteur rouvre à la même position. [Liste](evidence/f05-tous-progress/started-list.png) · [lecteur](evidence/f05-tous-progress/started-reopen.png).

Le déplacement avant lecture enregistre une position sans modifier `started`. Le statut **Pas commencé** avant la première lecture est conforme à la spécification actuelle ; la ligne n’affiche la barre que pour **En cours**. Le symptôme visuel signalé est donc reproductible, mais cette séquence ne démontre ni une perte de progression après écoute ni l’origine de la position de Julien Shift sur le téléphone. Aucun changement de produit pendant cette première passe.

## Correctif après clarification du propriétaire

Une position enregistrée après le début compte désormais comme **En cours**, même avant Lecture. Le statut tient compte des positions déjà enregistrées, sans migration. Un déplacement à la fin avant toute lecture ne marque pas le livre Terminé.

Le test de non-régression échoue sur l’ancienne règle, puis passe avec la suite JVM. Lint et assemblage debug passent. Sur l’APK corrigé `e56eb4fd9ad33de4053cd17292f1b22e886852ea9108c2fc85a0f5fadaa9b8de`, le parcours ciblé vérifie **En cours**, **Reprendre**, le filtre **En cours**, la barre et la réouverture au même temps sans lecture automatique. [Journal](evidence/f05-tous-progress/fixed/fixed-retry.log) · [Liste](evidence/f05-tous-progress/fixed/seek-list.png). Fixture retirée, AVD de test arrêté. APK debug installé en place sur `android-dev` (`emulator-5554`), Calendar au premier plan. La QA complète post-S22 portait sur l’APK précédent ; elle ne vaut pas pour ce nouveau candidat. Rien n’a été publié.
