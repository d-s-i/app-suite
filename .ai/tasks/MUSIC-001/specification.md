# MUSIC-001 — Spécification approuvée

## Exigences confirmées

- Application Android de musique distincte d’Audiobook ; lecture de fichiers locaux uniquement.
- Parcourir les morceaux placés directement dans `Music/`. Ne pas inclure les morceaux des sous-dossiers ni ceux situés ailleurs.
- Performance de la bibliothèque (correctif approuvé) : avec une autorisation de lecture valide, afficher l’index privé existant sans attendre le scan. Vérifier la racine en arrière-plan et ne relire que les métadonnées des fichiers nouveaux, modifiés ou dont la version ne peut être vérifiée. Après un inventaire réussi, retirer les fichiers absents. Une erreur d’inventaire n’est pas assimilée à un dossier vide ; si l’autorisation est révoquée, ne pas afficher l’index. L’index ne contient aucune copie de l’audio et ne change ni les permissions demandées, ni les règles de lecture.
- Option B : MP3, M4A (AAC), FLAC, Ogg Vorbis, Opus, WAV et MP4 audio seul ; pour les vidéos MP4 et OGV, lire le son sans afficher la vidéo.

- File manuelle uniquement : ajout depuis `…`, priorité sur l’enchaînement automatique et réorganisation par glisser-déposer. Elle ne contient pas les choix automatiques de la bibliothèque.
- Quand la file se termine, reprendre l’ordre de la bibliothèque là où il a été quitté, ou choisir dans la bibliothèque en aléatoire. L’aléatoire ne mélange pas la file manuelle.
- Le bouton Répéter active ou désactive uniquement la répétition du morceau en cours, sans chiffre « 1 ». Quand la répétition est active, un titre ajouté reste en attente. Quand elle est désactivée, l’enchaînement reprend normalement ; la file manuelle ne boucle pas.
- Lecteur et file : disposition issue des références Spotify mobile décrites dans `task.md`, uniquement pour les fonctions demandées. Comparer côte à côte l’organisation des écrans avec Spotify Android, sans exiger une copie de la marque, du style ou des pixels. Pour les rôles équivalents, Music réutilise les composants de présentation déjà employés par Calendar et Audiobook. Cette contrainte de réalisation n’est pas vérifiable par la seule interface publique : S11 vérifie le rendu observable, pas la provenance des composants.
- Responsivité sur téléphone (révision F04) : préserver la lisibilité et l’accès aux actions de la bibliothèque, du mini-lecteur, du lecteur plein écran, de la file et des panneaux d’action dans la matrice représentative de S12 : 320, 360, 412 et 480 dp en portrait, 640×320 et 800×360 dp en paysage, avec tailles de texte 100 %, 130 % et 150 %. Aucun contrôle visible ne doit chevaucher un autre ou être coupé par le bord ; le contenu peut défiler et les noms de pistes longs peuvent être ellipsés. Conserver les regroupements visuels : commandes de bibliothèque près de l’en-tête, pochette/titre/lecture dans le mini-lecteur avec la progression juste dessous, ordre visuel pochette puis titre/progression/transports dans le lecteur, morceau courant distinct des titres à venir dans la file.

- Réorganisation du lecteur plein écran approuvée : « Liste de lecture » remplace le chemin dans l’en-tête. Le titre et, si présent, l’artiste sont centrés sous la pochette. Sous la progression, la rangée de transport affiche Répéter, Précédent, Lecture-Pause, Suivant et Aléatoire, dans cet ordre. Le bouton File d’attente reste à droite sur sa propre rangée. Le titre reste centré quand il tient et défile horizontalement sinon. Les espacements entre la pochette, les informations et les commandes augmentent avec la hauteur disponible ; le lecteur reste défilable sur les écrans courts. Aucune playlist enregistrée n’est ajoutée.
- En-tête de bibliothèque : sous « Musiques », afficher à gauche le nombre de morceaux et leur durée totale et à droite l’accès à la file d’attente. Cet accès remplace les contrôles Lecture/Pause et Aléatoire de l’en-tête ; les rangées, le mini-lecteur et le lecteur conservent leurs actions. Le bouton de tri est immédiatement à gauche de la file : Titre A–Z (par défaut), Titre Z–A, Artiste ou date d’ajout croissante/décroissante. Le tri utilise la date d’ajout à MediaStore pour les fichiers du dossier Music/ déjà autorisé, sans permission supplémentaire. Les dates inconnues restent en fin de liste dans les deux sens ; ni la date de modification ni la date de découverte par Flow ne les remplacent. Le choix reste mémorisé après fermeture. Le tri de la bibliothèque ne réordonne pas la file manuelle.
- Qualité visuelle responsive : une même interface s’adapte à l’espace disponible sans réglage propre à chaque modèle. Spotify Android sert de référence pour la hiérarchie, les proportions et les espacements. En portrait, la revue visuelle examine notamment les marges, la hauteur du mini-lecteur et l’espace entre le visuel, le titre et les commandes. En paysage, les éléments liés restent visuellement regroupés sans imposer la disposition portrait. Cette revue complète les assertions de S12, sans exiger une copie pixel à pixel ni fixer de seuil d’espacement arbitraire.

## Hypothèses et limites soumises à approbation

- Une liste sans résultat lorsque la racine est vide, même si un sous-dossier contient des morceaux. Aucun texte imposé.
- Lecture, pause et reprise. La lecture en arrière-plan est approuvée : un morceau en cours continue quand l’utilisateur change d’application ou verrouille l’écran. Les commandes de lecture sont accessibles dans la notification multimédia et sur l’écran verrouillé. Un arrêt forcé met fin à la lecture. Aucune playlist nommée ni politique de tirage (distribution, historique ou exclusion du titre courant) imposée.
- La persistance de la file manuelle après fermeture de l’app n’est pas spécifiée.
- Les exemples QA couvrent des fichiers valides représentatifs. Ils ne promettent pas tous les codecs, profils ou variantes possibles d’un même conteneur. Le comportement pour les fichiers endommagés ou les codecs hors périmètre n’est pas spécifié ici.
- La matrice finie de S12 représente des dimensions de téléphones usuelles ; elle ne permet pas de revendiquer une vérification sur chaque modèle/OEM. Les résultats d’écran attendus s’appliquent aux profils exacts listés.

## Critères d’acceptation et traçabilité

Quatre tranches : F01 lecture locale, F02 file manuelle, F03 enchaînement et répétition, F04 disposition des deux écrans. Toutes sont vérifiées par l’interface publique Android. Les contrôles de pause et reprise mettent en œuvre le périmètre proposé dans `task.md`.

| Source | Critère | Scénario | Procédure |
| --- | --- | --- | --- |
| App distincte ; parcours local à la racine, sans sous-dossiers | AC-MUSIC-01 : les deux entrées Android sont distinctes ; hors ligne, le morceau à la racine apparaît, ceux dans le sous-dossier et hors de `Music/` n’apparaissent pas. | MUSIC-001-S01 | QA-MUSIC-001-S01 |
| Même règle de périmètre, racine vide | AC-MUSIC-02 : aucun morceau proposé ni joué quand le seul morceau est dans un sous-dossier. | MUSIC-001-S02 | QA-MUSIC-001-S02 |
| Option B, formats audio ; fichiers locaux uniquement | AC-MUSIC-03 : chacun des sept types audio confirmés est sélectionnable et produit son propre son hors ligne. | MUSIC-001-S03 | QA-MUSIC-001-S03 |
| Option B, pistes audio de vidéos locales | AC-MUSIC-04 : chaque vidéo MP4 ou OGV avec piste audio proposée en exemple est sélectionnable et son audio est audible hors ligne, sans image de la piste vidéo. | MUSIC-001-S04 | QA-MUSIC-001-S04 |
| Écouter un morceau ; contrôles proposés dans `task.md` | AC-MUSIC-05 : la pause interrompt le son ; la reprise continue le même morceau au point de pause. | MUSIC-001-S05 | QA-MUSIC-001-S05 |
| File manuelle et glisser-déposer | AC-MUSIC-06 : seuls les ajouts explicites apparaissent, dans l’ordre choisi, sans interrompre A. | MUSIC-001-S06 | QA-MUSIC-001-S06 |
| File prioritaire en ordre normal | AC-MUSIC-07 : jouer D puis C, puis reprendre la bibliothèque avec B après A. | MUSIC-001-S07 | QA-MUSIC-001-S07 |
| File prioritaire en aléatoire | AC-MUSIC-08 : jouer D puis C sans les mélanger, puis continuer en aléatoire sans peupler la file. | MUSIC-001-S08 | QA-MUSIC-001-S08 |
| Désactiver la répétition du morceau | AC-MUSIC-09 : après activation et désactivation de Répéter, B puis C sont joués et la file se vide. | MUSIC-001-S09 | QA-MUSIC-001-S09 |
| Répéter la chanson et garder B | AC-MUSIC-10 : A recommence malgré B en attente ; B reste prioritaire à la fin de A après retour à Jouer le titre suivant. | MUSIC-001-S10 | QA-MUSIC-001-S10 |
| Référence Spotify, fonctions demandées seulement | AC-MUSIC-11 : structure lecteur et file conforme aux positions décrites, sans commandes hors périmètre. Aléatoire et Répéter restent hors de la file d’attente, par décision de l’utilisateur. | MUSIC-001-S11 | QA-MUSIC-001-S11 |
| Présentation responsive sur téléphones Android | AC-MUSIC-12 : pour chaque profil téléphone de S12, les commandes de bibliothèque, mini-lecteur, panneau d’actions, lecteur et file restent accessibles sans chevauchement ni découpe. Les commandes de bibliothèque restent près de l’en-tête ; pochette, titre et Lecture/Pause sont regroupés dans le mini-lecteur avec la progression juste dessous ; lecteur et file gardent leurs regroupements visuels distincts. Les listes défilent si nécessaire et les noms longs peuvent être ellipsés. | MUSIC-001-S12 | QA-MUSIC-001-S12 |

## Questions et approbations

Spécification initiale approuvée le 22 décembre 2026 ; révision responsive F04 et plan QA approuvés par le propriétaire le 23 décembre 2026. S11 conserve la comparaison directe Spotify en portrait ; S12 couvre sept profils téléphone représentatifs. Aucun essai de cette révision n’est encore exécuté. Le Hardener est exclu par décision séparée. S11 reste le contrôle de référence en portrait ; sa géométrie n’est pas imposée en paysage par S12.

## Reprise F05 — Livres audio dans Flow

Cette section s’ajoute à la spécification F01–F04 sans remplacer leurs contrats ni leur historique. À l’ouverture de Flow, la bibliothèque Musique reste l’écran initial actuel. Une navigation inférieure à deux onglets, Musique et Livres, permet de passer entre les bibliothèques. Chaque libellé est placé sous son icône ; l’onglet Livres ouvre la bibliothèque Livres audio. Le propriétaire a choisi de repartir de zéro : aucun catalogue, progression ou réglage d’Audiobook n’est migré. L’app Audiobook indépendante et ses données ne sont pas supprimées.

### Exigences confirmées

- Flow lit les livres locaux depuis le dossier autorisé `Audiobooks/`. Chaque sous-dossier direct contenant au moins un MP3 ou M4A est un livre ; les fichiers directs à la racine et les sous-dossiers imbriqués ne sont pas des livres ni des chapitres.
- Les fichiers audio directs de chaque sous-dossier sont les chapitres, en ordre alphabétique de nom sans tenir compte de la casse. Un dossier avec un seul fichier reste un livre à un chapitre.
- L’onglet Livres audio détecte les nouveautés à son ouverture. Il réutilise l’approche d’index incrémental de Musique : ne pas relire les éléments inchangés ; reconnaître les nouveaux chapitres d’un livre existant et conserver sa reprise dans le même fichier, au même instant, même si son rang change.
- Une seule lecture audio est active à la fois. Le passage à un livre interrompt Musique sans effacer sa file manuelle. Flow conserve la progression du livre et la reprend au retour. Aucune migration depuis l’application Audiobook.
- La bibliothèque propose les vues Pas commencés, En cours et Terminés, déterminées par la progression : **Pas commencé** si la lecture n’a jamais été lancée et que la position est au début ; **En cours** dès que la lecture a été lancée ou qu’une position après le début est enregistrée, même sans lecture ; **Terminé** quand la lecture a été lancée et que la position atteint la fin du dernier chapitre. Un déplacement à la fin avant toute lecture laisse le livre **En cours**. Aucun marquage manuel n’est ajouté en F05.
- Révision demandée : toucher la rangée d’un livre ouvre directement le lecteur, comme dans Audiobooks, sans démarrer la lecture. Le bouton de lecture rapide reste distinct et ne quitte pas la bibliothèque. La liste s’ouvre depuis le lecteur ; choisir un chapitre ferme la liste et conserve l’état lecture/pause. Précédent/suivant en pause va au début du chapitre adjacent sans relancer le son.
- Le lecteur conserve les contrôles d’Audiobook : sauts ±15 secondes, recherche sur la durée totale du livre à travers les chapitres, et vitesses 0,25×, 0,5×, 0,75×, 1×, 1,25×, 1,5×, 1,75× et 2×. Après 60 secondes réelles, la progression suit la vitesse choisie à ±2 secondes. Progression et vitesse restent enregistrées après fermeture de Flow et redémarrage du téléphone.
- La bibliothèque conserve ses filtres et adopte la présentation de l’onglet Musique de Flow, avec ses propres couleurs et ressources. Le lecteur reprend l’organisation d’Audiobooks. Aucun visuel ou asset Audible ou Spotify n’est repris.

### Critères d’acceptation et traçabilité F05

| Source | Critère | Scénario | QA |
| --- | --- | --- | --- |
| Dossier/livre et chapitres locaux confirmés | AC-MUSIC-13 : seuls les sous-dossiers directs non vides forment des livres ; leurs pistes directes MP3/M4A sont les chapitres ordonnés. | MUSIC-001-S13 | QA-MUSIC-001-S13 |
| Détection automatique lors de l’ouverture de Livres audio | AC-MUSIC-14 : un dossier-livre ajouté après le scan apparaît au prochain accès à l’onglet sans ajout manuel. | MUSIC-001-S14 | QA-MUSIC-001-S14 |
| Nouveau chapitre et reprise conservée | AC-MUSIC-15 : un chapitre ajouté apparaît dans l’ordre sans déplacer la progression de la piste existante. | MUSIC-001-S15 | QA-MUSIC-001-S15 |
| Filtres de statut automatiques approuvés | AC-MUSIC-16 : chaque vue ne contient que les livres correspondant au statut calculé. | MUSIC-001-S16 | QA-MUSIC-001-S16 |
| Un lecteur et une file musicale conservée | AC-MUSIC-17 : lecture exclusive, file intacte et reprise du livre conservée au retour. | MUSIC-001-S17 | QA-MUSIC-001-S17 |
| Ouverture directe du lecteur | AC-MUSIC-18 : toucher un livre ouvre le lecteur sans démarrer le son ; choisir un chapitre avant lecture prépare ce chapitre. | MUSIC-001-S18 | QA-MUSIC-001-S18 |
| Sélection de chapitre depuis le lecteur | AC-MUSIC-19 : sélectionner un chapitre conserve l’état lecture/pause et ferme la liste. | MUSIC-001-S19 | QA-MUSIC-001-S19 |
| Navigation chapitre en pause | AC-MUSIC-20 : précédent/suivant va au début du chapitre adjacent sans reprendre la lecture. | MUSIC-001-S20 | QA-MUSIC-001-S20 |
| UX responsive des écrans | AC-MUSIC-21 : sur les sept profils téléphone représentatifs, bibliothèque et lecteur exposent les informations requises ; la liste de chapitres reste atteignable par défilement. | MUSIC-001-S21 | QA-MUSIC-001-S21 |
| Sauts et recherche du livre entier | AC-MUSIC-22 : les sauts ±15 s traversent les frontières de fichiers et la timeline représente le livre complet. | MUSIC-001-S22 | QA-MUSIC-001-S22 |
| Vitesses de narration | AC-MUSIC-23 : les huit choix sont disponibles et la progression sur 60 s suit le multiplicateur à ±2 s. | MUSIC-001-S23 | QA-MUSIC-001-S23 |
| Persistance après fermeture/redémarrage | AC-MUSIC-24 : reprise au même chapitre/instant et vitesse après redémarrage du téléphone. | MUSIC-001-S24 | QA-MUSIC-001-S24 |
| Navigation entre les bibliothèques | AC-MUSIC-25 : deux onglets inférieurs avec les libellés Musique et Livres sous leurs icônes affichent chacun leur bibliothèque et indiquent la section active. | MUSIC-001-S25 | QA-MUSIC-001-S25 |

### Hypothèses et limites

- Les six autres livres Audible non inspectés n’empêchent pas cette spécification : l’utilisateur a jugé l’échantillon observé suffisant. Les neuf titres inspectés avaient une liste de chapitres ; cela ne signifie pas que tout fichier ou dossier possède des chapitres intégrés.
- Le titre du livre vient du nom du dossier ; le nom de chapitre affiché vient du nom du fichier sans extension. Ces libellés, et l’absence de marqueurs de chapitre intégrés dans les MP3/M4A, sont les conventions déterministes F05.
- Une suppression ou un renommage de fichier après scan, un dossier devenu vide, une révocation de permission et les fichiers illisibles ne reçoivent pas de nouveau contrat ici ; le comportement existant d’Audiobook reste la référence tant qu’une décision distincte n’est pas demandée.
- Aucun exact-parity pixel à pixel avec Audible n’est requis. Les états d’accessibilité, l’ordre des commandes et les informations sont vérifiables publiquement ; la revue visuelle reste manuelle.
- La demande de reprendre le parcours de l’app Audiobooks après le toucher remplace la décision historique d’intercaler une fiche et de démarrer la lecture à la sélection d’un chapitre.

La référence de recherche, les limitations d’observation et les fixtures QA sont consignées dans [`checks/specifier-f05-audible.md`](checks/specifier-f05-audible.md). Les résultats de recherche ne sont pas des résultats QA de Flow.
