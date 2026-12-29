# Flow — Onglets des lecteurs et commandes audio dans la carte média

Statut : périmètre et scénarios validés par le propriétaire. Les onglets et l’alignement sont déjà présents dans le debug local ; les commandes externes ne sont pas encore implémentées. Voir les [scénarios Gherkin F06 (S26–S34)](features/player-tabs-and-media-card.feature). **Surface confirmée par le propriétaire** : la carte média de Flow dans le volet de notifications/réglages rapides d’Android. Aucun widget d’écran d’accueil. L’écran verrouillé n’est pas un critère bloquant tant que sa prise en charge n’est pas confirmée.

## Lecteurs dans Flow

- Les onglets **Musique** et **Livres**, avec leurs icônes et libellés, restent visibles sous les deux lecteurs. L’onglet sélectionné indique la section affichée, pas la source qui joue.
- Toucher un onglet ferme le lecteur et affiche la bibliothèque correspondante, sans lancer ni mettre en pause un contenu, sans changer de chapitre et sans vider la file musicale. Le mini-lecteur de la source active reste utilisable.
- **Musique conserve sa disposition de Flow 0.1.12 et sert de référence.** À taille de fenêtre suffisante, **Lecture/Pause** dans Livres est centré à la hauteur du bouton dans Musique, au-dessus des onglets. Sur écran court, notamment en paysage, la priorité est que **Lecture/Pause** et **Chapitres** restent visibles dans le lecteur de livres sans devoir défiler. L’alignement exact entre les deux lecteurs n’est pas exigé dans ce cas. **Chapitres** reste à gauche de Lecture/Pause et **Vitesse** garde son réglage dans le lecteur.
- Régression à éviter : le bouton musical Lucide **Arrêter après ce morceau**, opposé à la file d’attente, reste propre à Musique. Il arrête la lecture à la fin du morceau sans enchaîner ni répéter, ne vide pas la file et ne devient pas une commande du livre.

## Carte média du volet Android

- Quand la session Flow contient un **livre actif**, en lecture ou en pause, la carte média Android propose **Reculer de 15 secondes**, **Lecture/Pause**, **Avancer de 15 secondes** et **Vitesse**. Les deux sauts portent le nombre 15 et ne sont pas confondus avec Précédent/Suivant (chapitres). La position des boutons et la nécessité de déplier la carte dépendent d’Android.
- Un saut déplace la position de **15 secondes sur le livre entier**, traverse une frontière de chapitre si nécessaire et est borné au début et à la fin du livre. Il ne lance pas un autre livre. Un saut ordinaire conserve l’état lecture/pause ; à la fin du livre, Flow applique sa règle d’arrêt existante. Le chapitre affiché et la position de reprise sont mis à jour comme depuis le lecteur.
- **Vitesse — cycle confirmé :** chaque appui sur la carte fait passer au palier suivant, sans ouvrir Flow : 0,25× → 0,5× → 0,75× → 1× → 1,25× → 1,5× → 1,75× → 2×. À 2×, l’appui suivant revient directement à 0,25×, le palier le plus lent. La valeur active est identifiable depuis la surface prise en charge. Le réglage s’applique sans retour au début ni démarrage d’un livre en pause. Le lecteur et la carte partagent la valeur existante, qui reste mémorisée comme après un changement dans Flow. Si la carte du téléphone ne permet pas de rendre l’action et sa valeur utilisables, documenter la limite avant de proposer une autre interaction ; ne pas substituer un widget d’accueil sans accord.
- Sur un **morceau**, la carte conserve les commandes musicales Précédent/Suivant et Lecture/Pause ; les sauts de livre et Vitesse ne s’affichent pas. Une ancienne commande de livre n’agit pas sur un morceau. Ouvrir un lecteur de livre sans lancer la lecture ne remplace pas la musique dans la carte : la carte suit la **source active**, pas l’écran ouvert.
- Aucun nouveau moteur, service ou catalogue. Réutiliser la session, les sauts et les vitesses existants ; fonctionnement hors ligne et données existantes préservées.

## Critères d’acceptation

| Cas | Résultat observable |
|---|---|
| Onglets dans les lecteurs | Ouvrir chaque lecteur et toucher l’autre onglet : les deux onglets restent visibles, la bibliothèque change et la lecture en cours n’est pas interrompue. Vérifier aussi un lecteur ouvert en pause sans lecture automatique. |
| Géométrie | Sur un même profil haut, vérifier que Musique conserve sa disposition de Flow 0.1.12, puis comparer les centres de Lecture/Pause dans Musique et Livres. Sur les deux profils paysage F05, vérifier onglets, Lecture/Pause et Chapitres accessibles sans chevauchement ni défilement obligatoire dans le lecteur de livres. |
| Sauts depuis Android | Avec un livre actif en pause et un premier chapitre de 40 s, partir de 00:35 : +15 donne 00:50 dans le deuxième chapitre, −15 revient à 00:35 dans le premier. Rejouer en lecture et vérifier que le transport ne bascule pas en pause ; contrôler également les deux bornes du livre. |
| Vitesse depuis Android | Tester les huit valeurs et le retour 2× → 0,25×, en lecture et au moins un changement en pause. Rouvrir Flow et vérifier la valeur ainsi que la reprise, puis contrôler la mémorisation comme dans F05. |
| Changement de source | Passer livre → musique → livre : commandes Android adaptées à chaque source, file musicale et reprise du livre conservées ; une commande de livre périmée ne déplace pas la musique. |

Vérifier sur l’AVD de test dédié et hors ligne par l’interface publique Android, Flow à l’arrière-plan. Relever les commandes réellement affichées, carte réduite puis dépliée si disponible. La présence ou la disposition dans une interface spécifique au téléphone du propriétaire ne se déduit pas de l’AVD. Ne pas installer de fixtures sur le téléphone. Aucun code, commit, push ni publication dans cette passe de spécification.
