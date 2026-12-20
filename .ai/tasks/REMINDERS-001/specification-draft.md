# REMINDERS-001 — Décisions produit avant spécification

Statut : brouillon, en attente de décisions. Ce document n’est ni une spécification approuvée ni une autorisation d’implémenter.

## Confirmé

- Plusieurs rappels d’avance par événement ; choix : 1 h, 4 h, 1 j, 3 j, 1 sem., 2 sem. et 1 mois. « 1 mois » signifie 30 jours et non un mois civil. L’interprétation des jours lors d’un changement d’heure reste à décider.
- Notifications locales, hors ligne et sans Google Play services ; ni compte, synchronisation ou agenda Android partagé.
- La récurrence des événements reste régie par EVENTS-001, pas par un mode indépendant de répétition des notifications.
- La persistance des choix se vérifie en coordination avec PERSISTENCE-001-S13. Elle ne prouve pas la livraison d’une notification.

## Décisions bloquantes — propositions à valider

1. **Réglages et portée.** Aucun rappel par défaut ; chaque délai est sélectionnable une seule fois. Pour une série, les occurrences héritent des choix ; modifier les rappels suit les périmètres existants (« cette occurrence », « celle-ci et les suivantes », « toute la série »). Une occurrence annulée ne notifie pas. Confirmer cette portée ou limiter les réglages à la série entière.
2. **Heure et fuseau.** Pour un événement horaire, soustraire des durées fixes à son instant de début (1 jour = 24 h, 1 semaine = 168 h, 30 jours = 720 h). Cela peut décaler l’heure locale d’un rappel d’une heure autour d’un changement d’heure. Pour un événement en journée entière, proposition : prendre **09:00 le premier jour dans le fuseau courant du téléphone** comme point de référence, puis soustraire le délai choisi. Confirmer ou choisir une heure ou une règle civile différente.
3. **Précision et accès indisponible.** Proposition : sur un téléphone allumé et déverrouillé au moins une fois depuis le démarrage, avec les accès requis et les notifications autorisées, rappel pas avant l’heure cible et au plus une minute après, même si Calendar n’est pas à l’écran. Si l’accès nécessaire manque ou est retiré, garder les choix, signaler que la livraison n’est pas disponible et permettre de rejoindre les réglages Android ; pas de promesse de livraison approximative silencieuse. Confirmer la fenêtre et le comportement dégradé.
4. **Rappels manqués.** Proposition : ne pas rattraper les rappels dont l’heure cible est déjà passée lors d’une création, d’une modification ou d’un retour après indisponibilité ; pas de rafale après redémarrage. Reprendre les prochains rappels sans doublons. Confirmer ou fixer une règle de rattrapage.
5. **Notification et confidentialité.** Proposition : titre et date/heure de l’occurrence, pas de description ; sur écran verrouillé, texte générique sans détails de l’événement. Son et vibration selon les réglages Android, sans son propre à l’application. Confirmer ou préciser les informations et le comportement souhaités.

## Découpage proposé (pas encore enregistré comme features)

| Tranche | Futurs critères, scénarios et QA publique |
|---|---|
| Configuration des rappels | Vérifier les choix et leur portée dans l’éditeur ; reprendre PERSISTENCE-001-S13 pour réouverture et export/import. |
| Livraison hors ligne | Observer une notification dans le volet Android, sa fenêtre temporelle, son contenu et la réaction aux accès refusés. |
| Changements et reprise | Contrôler modification, suppression, annulation et exceptions, changement d’heure/fuseau, redémarrage et non-duplication. |

## Vérification et limites

L’observation QA passera par l’interface Calendar, les réglages et le volet de notifications Android, sur un appareil dédié hors ligne ; les effets de blocage OEM à vérifier seront distingués de l’environnement de développement. Aucun mécanisme Android, stockage ou permission particulière n’est choisi ici. Pas de Gherkin ni de procédure QA définitive tant que les règles ci-dessus ne sont pas tranchées ; pas de nouveau scénario ni de validation parser à ce stade.
