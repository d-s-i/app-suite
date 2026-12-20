# REMINDERS-001 — Rappels locaux d’avance

**Décisions produit confirmées.** L’utilisateur a confirmé le réglage pour toute la série, l’horloge et le fuseau, la fenêtre et le comportement dégradé, et l’absence de rattrapage. Révision confirmée : la limite de 60 secondes ne s’applique pas si Android retarde les rappels en veille profonde ; la visibilité sur l’écran verrouillé est régie par les réglages Android. Les permissions proposées restent à approuver séparément.

## Contrat

- Un événement neuf n’a aucun rappel par défaut. On choisit sans doublon parmi 1 h, 4 h, 1 j, 3 j, 1 sem., 2 sem. et 1 mois (30 jours, pas un mois civil). Pour une série, les réglages sont communs à toute la série, même depuis une exception. Modifier les rappels ne modifie pas les titres ni le périmètre des modifications des autres champs. Un déplacement d’occurrence change son heure de rappel, une annulation la retire.
- Les délais sont des durées écoulées : 24 h par jour. Pour un événement horaire on part de l’instant de début selon EVENTS-001 ; changer de fuseau d’affichage ne change pas cet instant. Pour un événement en journée entière on part de 09:00 le premier jour de l’occurrence dans le fuseau courant du téléphone. Un événement de plusieurs jours n’ajoute pas de rappel à chaque date couverte.
- Quand le téléphone est allumé, déverrouillé au moins une fois depuis le démarrage et que les accès Android requis sont accordés, la notification arrive dans la fenêtre inclusive `[heure cible, heure cible + 60 secondes]`, sans doublon et sans connexion ni Play services. La borne supérieure de 60 secondes ne s’applique pas si Android diffère effectivement la livraison en veille profonde. Cela ne permet ni livraison anticipée ni doublon et ne change pas la règle de non-rattrapage : un rappel déjà planifié et retardé par l’OS est distinct d’une cible passée que Calendar devrait replanifier. Quand la livraison n’est pas disponible, conserver les choix et permettre d’ouvrir les réglages Android depuis l’information en clair. Pas de livraison approximative silencieuse.
- Pas de rattrapage des cibles déjà passées à la création, à la modification ou après indisponibilité. Reprendre les cibles futures après redémarrage sans devoir ouvrir Calendar et retirer les cibles obsolètes après modification ou suppression.
- **La visibilité sur l’écran verrouillé suit les réglages Android.** Calendar n’ajoute ni réglage dédié ni exigence de PIN. Masquer les notifications sur l’écran verrouillé dans Android ne désactive pas la livraison des rappels : ils restent disponibles dans le volet après déverrouillage. Le volet affiche le titre, la date et l’heure de l’occurrence horaire, jamais la description. Son et vibration selon les réglages Android.

## Traçabilité

Les préfixes `REMINDERS-001-` (scénarios) et `QA-REMINDERS-001-` (procédures) s’appliquent aux identifiants courts ci-dessous.

| Critère | Exigence | Feature | Gherkin / QA |
|---|---|---|---|
| AC-REMINDERS-01 | Choix multiples, liste exacte, aucun par défaut, retrait d’un choix | F01 `configuration` | S01 / QA-S01 |
| AC-REMINDERS-02 | Modification des rappels pour toute la série, sans effacer les exceptions | F01 | S02 / QA-S02 |
| AC-REMINDERS-03 | Sept délais livrés hors ligne en arrière-plan dans la fenêtre convenue | F02 `delivery` | S03 / QA-S03 |
| AC-REMINDERS-04 | Accès absent : choix conservés, réglages accessibles, reprise des cibles futures | F02 | S04 / QA-S04 |
| AC-REMINDERS-05 | Visibilité et silence selon Android ; masquer sur l’écran verrouillé ne supprime pas le rappel du volet | F02 | S05 / QA-S05 |
| AC-REMINDERS-06 | Durée écoulée fixe malgré une transition horaire | F03 `lifecycle` | S06 / QA-S06 |
| AC-REMINDERS-07 | Journée entière : premier jour uniquement, ancre 09:00 dans le fuseau courant | F03 | S07 / QA-S07 |
| AC-REMINDERS-08 | Aucun rappel obsolète après déplacement, retrait ou suppression | F03 | S08 / QA-S08 |
| AC-REMINDERS-09 | Déplacement et annulation individuels sans déplacer les autres rappels | F03 | S09 / QA-S09 |
| AC-REMINDERS-10 | Aucun rattrapage lors d’un enregistrement | F03 | S10 / QA-S10 |
| AC-REMINDERS-11 | Redémarrage : pas de rattrapage, prochaine cible livrée sans ouverture de l’app | F03 | S11 / QA-S11 |

## Dépendances et limites

- La vérification réouverture et export/import des réglages reste rattachée à PERSISTENCE-001-S13 et QA-PERSISTENCE-001-S13. Elle ne prouve pas la livraison.
- Hypothèses de QA : utiliser des événements synthétiques et un appareil dédié dont l’horloge, les accès et le mode de confidentialité sont contrôlables. Les restrictions d’OS et les résultats sur GrapheneOS devront être vérifiés ; la validation syntaxique ne prouve pas qu’un appareil donné respecte la fenêtre.
- Hors périmètre : notifications distantes, alarmes indépendantes des événements, réécriture de la récurrence, synchronisation et choix du mécanisme Android. Aucun nouveau choix de bibliothèque, permission particulière ou schéma n’est approuvé par ce document.
- Questions produit ouvertes : aucune pour ce périmètre. Revue du Gherkin et de la procédure QA requise avant de coder.
