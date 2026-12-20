# Vérification de la spécification REMINDERS-001

Pour chacun des trois fichiers `configuration`, `delivery`, `lifecycle`, `parse-gherkin features/<nom>.feature acceptance/<nom>.json` et `check-gherkin-dry acceptance/<nom>.json acceptance/<nom>-dry-report.json` ont réussi après la dernière modification. Le contrôle Node de traçabilité a vérifié 11 identifiants de scénario uniques, chacun relié à sa feature, à un critère et à une procédure QA ; 20 cas développés ; chaque colonne Examples est utilisée, et chaque paramètre est fourni.

23 signalements consultatifs relus : 1 configuration (ajout et retrait distincts), 1 livraison (préparation avec description pour la confidentialité, distincte du choix paramétré), 21 cycle de vie (fenêtres ou dates différentes, présence et absence, règles initiales différentes). L’attendu commun de S10 et S11 a été normalisé. Les vérifications distinctes sont conservées ; aucune absence de signalement n’est revendiquée.

Les dates de la transition Europe/Paris ont été contrôlées avec `date` : 2028-03-26 12:00 UTC+02 et 2028-03-25 11:00 UTC+01 sont distants de 24 h. Les exemples UTC utilisent des durées fixes, dont 30 jours pour « 1 mois ».

`git diff --check` : OK. Aucun code, test exécutable ou appareil modifié ; aucune notification, régression Android ou QA publique exécutée. La spécification finale reste à approuver par l’utilisateur.
