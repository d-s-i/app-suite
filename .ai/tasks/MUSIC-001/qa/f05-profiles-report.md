# QA Report — MUSIC-001-F05, profils publics

## Statut : BLOCKED — campagne publique non terminée

APK debug SHA-256 `1c0902269a413ce9404eedcfd6df1643af38c2ab20358909e0df266165057ab0`, vérifié sur l’AVD hors ligne `monorepo-001-test`. Audibilité et repères oraux dispensés par le propriétaire ; autres critères inchangés.

## Scénarios QA

| ID | Résultat | Preuves |
|---|---|---|
| S21 | PASS | [Matrice publique](evidence/f05-profiles/matrix-overview.png), [configurations et opérations](evidence/f05-profiles/matrix.log), [fin de matrice](evidence/f05-profiles/matrix-tail.log) et [commandes en lecture du profil 800×360 à 130 %](evidence/f05-profiles/p7b-full-playing.png). Les sept profils ont été capturés et examinés : bibliothèque avec couverture, titre, auteur et statut ; lecteur et commandes accessibles, si nécessaire après défilement ; dernier chapitre obtenu par défilement dans chaque sélecteur. |

S19, S22, S24 (repère oral dispensé) et S25 conservent leurs résultats publics sur ce même APK. S17 reste partiel ; la mesure publique S23 n’a pas été effectuée dans cette reprise. Aucun verdict inventé pour les scénarios incomplets.

## Échecs et reprise

Le premier prévol a retrouvé une autorisation Audiobooks inutilisable dans l’état réutilisé de l’AVD. Une tentative de préparer un utilisateur de test éphémère n’a pas permis de déposer les fixtures dans son stockage partagé. Retour à l’utilisateur de test initial, nettoyage et rétablissement du fonctionnement normal d’ADB ; après la régression, la sélection publique du dossier a rétabli l’accès. Aucun verdict produit n’a été attribué sur l’état initial non valide. La capture groupée a été interrompue ; les profils ont été repris séparément. Le dernier profil paysage a nécessité un défilement supplémentaire du lecteur pour capturer la rangée de commandes en entier.

## Changements et vérification

- `scripts/f05-profiles.sh` automatise les configurations, les actions publiques et les captures ; la lecture visuelle reste manuelle. Commande dans le shell Android : `ANDROID_SERIAL=emulator-5562 MUSIC_QA_EVIDENCE="$PWD/.ai/tasks/MUSIC-001/qa/evidence/f05-profiles" bash .ai/tasks/MUSIC-001/qa/scripts/f05-profiles.sh [numéros des profils]`. Préparer Atlas avec une couverture et un dernier chapitre identifiable, puis ouvrir et autoriser la bibliothèque. Le script restaure les réglages d’affichage qu’il a relevés.
- Aucun changement de production, de tests existants ni de critères. Parseur et [contrôle Gherkin](evidence/f05-profiles/gherkin-dry.json) exécutés. JVM, lint, build et [29/29 cas d’acceptation F05](evidence/f05-profiles/regression.xml) réussis via la commande Gradle du projet, en mode hors ligne. CRAP/DRY Cleaner inchangés ; aucun mutant lancé.
- [Nettoyage](evidence/f05-profiles/final-cleanup.log) : fixtures retirées, affichage restauré et AVD de test arrêté. Aucune installation sur `android-dev` ; la tentative de le redémarrer a expiré pendant la préparation de son environnement Nix.

## Suite et décisions humaines

Compléter S17 et mesurer S23 par l’interface publique, sans changer sa tolérance. Pas de nouvelle décision audio à prendre. Pas de QA globale PASS ni de publication.
