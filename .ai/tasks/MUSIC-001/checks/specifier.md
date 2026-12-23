# MUSIC-001 — Validation de la spécification

Depuis la racine du dépôt, sur la version finale du fichier :

```sh
t=.ai/tasks/MUSIC-001
for f in "$t"/features/*.feature; do
  n=${f##*/}; n=${n%.feature}
  parse-gherkin "$f" "$t/acceptance/$n.json"
  check-gherkin-dry "$t/acceptance/$n.json" "$t/acceptance/$n-dry-report.json"
done
```

Les deux commandes ont terminé avec le code 0 pour chacun des quatre fichiers : onze scénarios, dix-huit cas après expansion. Les cinq alertes consultatives restantes ont été revues : état de la racine peuplée ou vide (F01), ordre de file avant ou après déplacement (F02), préconditions de lecture distinctes du résultat aléatoire et début de B avec assertions de file différentes (F03). Aucune alerte en F04. Le paramètre `fichier` de F01 change la sélection et les assertions de son ou d’image. Aucun contrôle du code source ni essai sur appareil exécuté.
