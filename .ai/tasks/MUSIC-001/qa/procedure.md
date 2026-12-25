# MUSIC-001 — QA externe proposée

## Environnement et verdicts communs

Les onze essais nécessitent une version installable de l’app Music, qui n’existe pas encore dans le dépôt. Après livraison, utiliser un émulateur AOSP dédié hors ligne, sans Play Services et avec sortie audio audible sur l’hôte. Ne pas utiliser l’émulateur ni le téléphone du propriétaire. S01 nécessite aussi un APK Audiobook installable. Aucun essai n’a été exécuté.

Préparer les fichiers suivants avec du contenu original ou libre d’utilisation, sans DRM. Pour chaque ligne des scénarios paramétrés, utiliser une phrase audible distincte qui identifie le fichier ; pour les vidéos, utiliser un carton animé distinct et visible pendant cette phrase. Vérifier les fichiers avec un lecteur de référence indépendant (son et image selon le cas) avant le test. Les combinaisons ci-dessous décrivent les fixtures, pas une promesse de compatibilité universelle.

| Fichier | Contenu |
| --- | --- |
| `Racine.mp3`, `Album.mp3`, `Externe.mp3` | MP3 valides, identifiables individuellement |
| `Piste-MP3.mp3` | MP3, avec repères parlés croissants pour S05 |
| `Piste-M4A.m4a` | AAC-LC dans M4A |
| `Piste-FLAC.flac` | FLAC |
| `Piste-Vorbis.ogg` | Vorbis dans Ogg |
| `Piste-Opus.opus` | Opus dans Ogg |
| `Piste-WAV.wav` | PCM dans WAV |
| `Piste-AAC.mp4` | AAC-LC dans MP4, sans piste vidéo |
| `Clip-MP4.mp4` | MP4 avec vidéo H.264 et son AAC-LC |
| `Clip-Ogg.ogv` | Ogg avec vidéo Theora et son Vorbis |

Installer l’APK sur l’appareil dédié par la procédure de livraison habituelle. Placer et retirer les fixtures par l’interface publique de gestion des fichiers. Désactiver les connexions réseau via les réglages Android et vérifier que la sortie audio fonctionne et qu’aucun autre lecteur ne joue. Configurer les éventuelles autorisations nécessaires par les écrans Android publics. Réinitialiser entre essais uniquement l’environnement de test dédié si nécessaire, sans toucher aux données du propriétaire. Relever version d’Android, identité de l’APK, fichiers et observations. Après chaque essai, arrêter la lecture si nécessaire et retirer uniquement les fixtures de l’essai ; restaurer les réglages dédiés après la campagne.

Consigner un verdict par scénario et par ligne d’Examples : **PASS** si toutes les observations sont vérifiées ; **FAIL** si une observation est contredite avec un environnement valide ; **ENVIRONMENT_ERROR** si un prérequis, une fixture contrôlée ou l’observation requise fait défaut durant la tentative ; **NOT_RUN** si non tenté. Avec un fichier validé, des autorisations disponibles et un appareil fonctionnel, une absence de morceau attendu ou de commande indispensable est un FAIL, pas une erreur d’environnement.

# QA-MUSIC-001-S01 — Périmètre de la liste hors ligne

## Purpose
Vérifier AC-MUSIC-01, `MUSIC-001-F01` / `MUSIC-001-S01`.
## Preconditions
Environnement commun ; Music et Audiobook installées et autorisées à coexister sur l’appareil de test.
## Initial state
Appareil hors ligne, aucune lecture en cours ; `Music/Racine.mp3`, `Music/Album/Album.mp3` et `Download/Externe.mp3` sont les seules fixtures.
## Actions
1. Ouvrir la liste des applications Android et repérer Music et Audiobook.
2. Ouvrir Music depuis son entrée et afficher la liste de morceaux. Parcourir la liste jusqu’à la fin.
## Expected observations
- Deux entrées distinctes ; celle de Music permet d’ouvrir sa liste sans passer par Audiobook.
- Le titre `Racine` est proposé sans extension ; ni `Album` ni `Externe` ne le sont.
## Failure conditions
Une seule entrée remplace les deux apps, la liste Music ne s’ouvre pas hors ligne, la piste racine manque ou l’une des deux pistes hors périmètre est proposée.
## Cleanup
Appliquer le nettoyage commun aux trois fichiers.

# QA-MUSIC-001-S02 — Racine vide

## Purpose
Vérifier AC-MUSIC-02, `MUSIC-001-F01` / `MUSIC-001-S02`.
## Preconditions
Environnement commun ; sortie audio vérifiée.
## Initial state
`Music/` ne contient aucun fichier directement à sa racine ; seul `Music/Album/Album.mp3` est présent. Music n’est pas en cours de lecture.
## Actions
1. Ouvrir Music puis afficher la liste de morceaux.
2. Inspecter la liste et écouter la sortie audio.
## Expected observations
Aucun morceau proposé et aucun son joué par Music.
## Failure conditions
Un morceau est proposé, un son est joué par Music ou sa liste n’est pas accessible.
## Cleanup
Appliquer le nettoyage commun à `Album.mp3`.

# QA-MUSIC-001-S03 — Lecture des sept fichiers audio

## Purpose
Vérifier AC-MUSIC-03, `MUSIC-001-F01` / `MUSIC-001-S03` ; répéter pour les sept lignes d’Examples.
## Preconditions
Environnement commun ; fixture audio et phrase distinctive contrôlées.
## Initial state
Appareil hors ligne, pas de lecture en cours ; les sept fixtures audio sont à la racine de `Music/`.
## Actions
1. Dans la liste, sélectionner le fichier de la ligne examinée et lancer la lecture si elle n’a pas démarré à la sélection.
2. Écouter l’extrait d’identification et noter la phrase entendue. Arrêter la lecture avant la ligne suivante.
## Expected observations
La phrase du fichier sélectionné est audible, et non celle d’un autre fichier.
## Failure conditions
Le fichier est absent ou impossible à sélectionner, reste muet ou produit le son d’un autre fichier.
## Cleanup
Appliquer le nettoyage commun aux sept fichiers après la dernière ligne.

# QA-MUSIC-001-S04 — Son des vidéos MP4 et OGV

## Purpose
Vérifier AC-MUSIC-04, `MUSIC-001-F01` / `MUSIC-001-S04` ; répéter pour les deux lignes d’Examples.
## Preconditions
Environnement commun ; vérifier à l’avance dans le lecteur de référence la phrase et le carton animé de chaque fixture. La capacité du lecteur de référence à afficher la vidéo est une condition de contrôle de la fixture, pas une condition d’affichage dans Music.
## Initial state
Appareil hors ligne, pas de lecture en cours ; les deux clips sont dans `Music/`.
## Actions
1. Dans Music, sélectionner le clip de la ligne examinée et lancer la lecture si elle n’a pas démarré à la sélection.
2. Écouter la phrase et observer l’écran à partir du lancement jusqu’à la fin du clip. Arrêter la lecture avant la ligne suivante si nécessaire.
## Expected observations
La phrase du clip est audible ; aucun carton animé ni aucune image issue de sa piste vidéo ne sont affichés.
## Failure conditions
Le clip est absent ou impossible à sélectionner, sa phrase n’est pas audible, une autre phrase joue ou une image de sa piste vidéo s’affiche.
## Cleanup
Appliquer le nettoyage commun aux deux clips après la dernière ligne.

# QA-MUSIC-001-S05 — Pause et reprise du même morceau

## Purpose
Vérifier AC-MUSIC-05, `MUSIC-001-F01` / `MUSIC-001-S05`.
## Preconditions
Environnement commun ; `Piste-MP3.mp3` contient des repères parlés numérotés séparés par un son continu. Dans le lecteur de référence, repérer un intervalle entre deux numéros, éloigné du début et de la fin, et confirmer que le deuxième numéro est facilement identifiable. Espacer les repères suffisamment pour déclencher la pause entre les deux.
## Initial state
`Piste-MP3.mp3` est dans `Music/` ; aucune lecture en cours.
## Actions
1. Sélectionner le morceau et lancer la lecture si nécessaire.
2. Après le premier numéro de l’intervalle choisi, pendant le son continu et avant le numéro suivant, actionner Pause. Rester en pause plus longtemps que l’intervalle entier de la fixture (ce délai sert à détecter une avance cachée, pas de seuil produit).
3. Vérifier que le son s’est arrêté, puis actionner Reprendre. Écouter jusqu’au premier numéro complet entendu après la reprise.
## Expected observations
Le son s’arrête pendant la pause. La reprise fait entendre la suite du son continu et le prochain repère attendu, sans redémarrage ni saut.
## Failure conditions
Le son continue pendant la pause, la reprise ne produit aucun son, repart au début ou saute le repère suivant. Si l’opérateur a manqué la fenêtre de pause de la fixture, recommencer sans scorer cet essai invalide.
## Cleanup
Appliquer le nettoyage commun à `Piste-MP3.mp3`.

## Préparation commune pour S06–S11

Préparer quatre MP3 locaux valides dans `Music/`. Chaque morceau contient un identifiant parlé distinct et un repère de début et de fin. Dans le lecteur de référence, confirmer l’identification de chaque morceau et choisir des durées permettant les manipulations sans atteindre involontairement la fin. Les lettres A, B, C et D désignent les positions relevées dans la liste de la bibliothèque, pas un tri alphabétique imposé. Démarrer chaque essai sans lecture et avec la file manuelle vide ; préparer la file uniquement via `…` dans la bibliothèque. Vérifier visuellement les états de mode et de file avant d’observer les transitions. Entre essais, laisser finir ou recréer un état vide sur l’environnement dédié, puis appliquer le nettoyage commun sans toucher aux données personnelles.

# QA-MUSIC-001-S06 — Ajouter et déplacer des titres

## Purpose
AC-MUSIC-06 ; `MUSIC-001-F02` / `MUSIC-001-S06`.
## Preconditions
Préparation commune S06–S11 ; écran tactile utilisable.
## Initial state
A joue ; la file est vide.
## Actions
1. Dans `…` à côté de B, choisir Ajouter à la file d’attente ; répéter pour C.
2. Ouvrir la file et vérifier l’ordre. Faire glisser C devant B, puis relâcher.
## Expected observations
B puis C apparaissent, puis C puis B ; D n’apparaît jamais dans la partie à venir et A continue de jouer.
## Failure conditions
Ajout absent, titre ajouté automatiquement, ordre incorrect, déplacement sans effet ou interruption de A par ces actions.
## Cleanup
Nettoyage commun S06–S11.

# QA-MUSIC-001-S07 — Priorité à la file et reprise ordonnée

## Purpose
AC-MUSIC-07 ; `MUSIC-001-F03` / `MUSIC-001-S07`.
## Preconditions
Préparation commune S06–S11 ; vérifier l’ordre A, B, C, D dans la bibliothèque.
## Initial state
A lancé depuis la bibliothèque ; Jouer le titre suivant, aléatoire désactivé ; file D, C.
## Actions
1. Pour préparer la file, ajouter C puis D et déplacer D devant C.
2. Laisser finir A, D et C sans action de changement de morceau. Relever le premier identifiant de chaque morceau et consulter la file au démarrage de B.
## Expected observations
Après A, le son correspond successivement à D, C, puis B. La file est vide au démarrage de B.
## Failure conditions
Ordre audible différent ou présence d’un titre en attente lorsque B commence.
## Cleanup
Nettoyage commun S06–S11.

# QA-MUSIC-001-S08 — Priorité de la file en aléatoire

## Purpose
AC-MUSIC-08 ; `MUSIC-001-F03` / `MUSIC-001-S08`.
## Preconditions
Préparation commune S06–S11 ; les quatre pistes sont éligibles ; pour cet essai seulement, appeler A le dernier titre affiché et attribuer les autres lettres aux autres titres.
## Initial state
A joue ; Jouer le titre suivant et Aléatoire actifs ; file D, C.
## Actions
1. Relever les fichiers joués à la fin de A, puis de D et de C, sans changer de mode.
2. Pendant le titre qui suit C, contrôler le mode affiché et la partie à venir de la file.
## Expected observations
D puis C jouent dans cet ordre. Ensuite, un titre de la bibliothèque joue, Aléatoire est toujours actif et la file reste vide. Ce contrôle vérifie la priorité et la reprise de lecture, pas la qualité statistique du tirage.
## Failure conditions
D et C sont sautés ou réordonnés ; l’aléatoire se désactive ; aucun morceau de la bibliothèque ne suit ; un titre est ajouté automatiquement à la file.
## Cleanup
Nettoyage commun S06–S11.

# QA-MUSIC-001-S09 — Désactiver la répétition du morceau

## Purpose
AC-MUSIC-09 ; `MUSIC-001-F03` / `MUSIC-001-S09`.
## Preconditions
Préparation commune S06–S11.
## Initial state
A joue ; la file contient B puis C.
## Actions
1. Avant la fin de A, activer puis désactiver Répéter avec le même bouton.
2. Laisser jouer les deux transitions suivantes et vérifier la file quand C joue.
## Expected observations
Après A : B, puis C. La file est vide quand C joue.
## Failure conditions
Le deuxième appui ne désactive pas la répétition, l’ordre diffère ou la file ne se vide pas.
## Cleanup
Appliquer le nettoyage commun S06–S11.

# QA-MUSIC-001-S10 — Répéter A malgré B en attente

## Purpose
AC-MUSIC-10 ; `MUSIC-001-F03` / `MUSIC-001-S10`.
## Preconditions
Préparation commune S06–S11 ; le repère du début de A est identifiable.
## Initial state
A joue en mode Répéter la même chanson ; la file est vide.
## Actions
1. Ajouter B à la file via `…`. Laisser A atteindre sa fin, relever le prochain repère de début et vérifier la présence de B dans la file.
2. Sélectionner Jouer le titre suivant avant la fin de A ; observer la prochaine transition puis la file.
## Expected observations
A redémarre du début ; B reste en attente. Après le changement de mode, la prochaine fin de A déclenche B et retire B des titres à venir.
## Failure conditions
B interrompt la répétition ou disparaît de la file pendant celle-ci ; A ne redémarre pas ; B n’est pas joué ou reste en attente après la transition attendue.
## Cleanup
Nettoyage commun S06–S11.

# QA-MUSIC-001-S11 — Disposition du lecteur et de la file

## Purpose
AC-MUSIC-11 ; `MUSIC-001-F04` / `MUSIC-001-S11`.
## Preconditions
Préparation commune S06–S11 ; Android en portrait. Sur un environnement de référence distinct de l’AOSP hors ligne, disposer de Spotify Android à jour par son canal officiel avec un compte qui donne accès au lecteur et à la file. Ne pas utiliser un compte ou appareil personnel sans autorisation. Noter la version de Spotify, la date et les conditions d’affichage. Les captures déjà référencées dans `task.md` servent de référence figée pour les positions attendues ; la comparaison avec Spotify en direct complète ce contrôle.
## Initial state
A joue ; B et C sont en attente.
## Actions
1. Dans Spotify, lancer un morceau, ajouter deux titres à la file, puis afficher en portrait le lecteur et la file. Relever ou capturer leur organisation, sans données personnelles.
2. Dans Music, ouvrir En cours de lecture ; relever l’en-tête « Liste de lecture », le visuel carré, le titre centré sous la pochette, la progression, puis la rangée de transport et l’accès à la file en dessous. Ouvrir la file et relever la position de A, de B puis C, des poignées et vérifier que les commandes Aléatoire et Répéter ne sont pas proposées dans la file.
3. Comparer les deux interfaces côte à côte sur ces éléments, sans comparer les pixels, la palette, la typographie, les icônes ou les fonctions supplémentaires de Spotify. Consigner les différences de disposition et inspecter Music pour les commandes hors périmètre listées dans le scénario.
## Expected observations
Dans le lecteur : en-tête « Liste de lecture » ; visuel carré au-dessus du titre centré et de la progression. Rangée de transport : Répéter / Précédent / Lecture-Pause / Suivant / Aléatoire. La file reste en dessous à droite. Avec un titre long, vérifier le défilement horizontal du titre sans déplacer les commandes. Vérifier que les sections restent espacées en portrait et accessibles par défilement sur un écran court. Dans la file : A séparé au-dessus de B puis C, poignée à droite de chaque morceau à venir, pas de commandes Aléatoire ni Répéter dans la file (écart voulu par rapport à Spotify). Aucun contrôle de minuteur, paroles, recommandations, partage, diffusion ou playlist sauvegardée.
## Failure conditions
Élément requis absent ou mal placé dans Music au regard des positions de S11, ordre incorrect ou commande exclue présente : FAIL. Si l’essai est tenté mais que Spotify ou sa file est inaccessible, une vérification sur captures reste possible mais le comparatif complet est ENVIRONMENT_ERROR. Si la disposition de Spotify a changé, documenter l’écart avec la référence figée ; ne pas changer les attentes de Music pendant l’essai ni considérer la nouvelle disposition comme un défaut de Music.
## Cleanup
Nettoyage commun S06–S11. Retirer les ajouts de test de la file Spotify sur l’environnement de référence.

# QA-MUSIC-001-S12 — Présentation responsive sur téléphone

## Purpose
AC-MUSIC-12 ; `MUSIC-001-F04` / `MUSIC-001-S12`. Exécuter chaque ligne d’Examples séparément. La comparaison Spotify reste un contrôle S11 distinct.

## Preconditions
Utiliser l’AVD AOSP dédié hors ligne. Pour chaque ligne, configurer le profil de téléphone aux dimensions logiques largeur × hauteur indiquées, avant déduction des barres système, puis régler l’orientation et l’échelle de texte correspondantes. Relever les valeurs effectives avant de lancer Music. Ne pas modifier le téléphone ou l’émulateur du propriétaire. La reproduction des sept profils doit être prévalidée avant la campagne ; une valeur proche ne remplace pas un profil prévu.

## Initial state
La bibliothèque contient A, B, C et un morceau D au nom assez long pour dépasser la largeur disponible, ainsi qu’assez de pistes pour faire défiler la liste jusqu’à une dernière piste identifiable. A joue, B puis C sont en attente ; D n’est pas dans la file et est accessible depuis la liste. Les morceaux permettent de terminer les manipulations sans transition involontaire ; sinon recommencer l’essai depuis l’état initial.

## Actions
1. Dans « Musiques », vérifier que la ligne sous le titre affiche le nombre de morceaux et leur durée totale à gauche et l’accès à la file à droite, sans commande Aléatoire ni Lecture/Pause dans l’en-tête. Faire défiler jusqu’à la dernière piste puis revenir à D. Observer le mini-lecteur, son titre, son accès au lecteur et son bouton Lecture/Pause.
2. Ouvrir les options de D. Relever les actions « Ajouter à la file d’attente » et « Ouvrir la file d’attente ». Ajouter D ; relever le bandeau et son bouton « Ouvrir » dès l’apparition.
3. Ouvrir « En cours de lecture » depuis le mini-lecteur. Relever le visuel, le titre, la progression, les commandes de transport (y compris les modes) et l’accès à la file. Faire défiler si nécessaire.
4. Ouvrir la file depuis le lecteur. Relever le morceau courant, les rangées B, C, D dans cet ordre et leurs poignées. Faire défiler si nécessaire pour atteindre la dernière rangée, puis revenir au lecteur.
5. Consigner les observations et captures par profil. Pour la revue visuelle, examiner les marges, la hauteur du mini-lecteur et les espaces entre le visuel, le titre et les commandes. En portrait, utiliser comme repère les captures Spotify de S11 à dimensions comparables lorsqu’elles sont disponibles ; sinon noter la limite de comparaison. En paysage, vérifier le regroupement des éléments liés sans imposer leur position en portrait. Distinguer l’espace utile (lisibilité, toucher, barres système ou fin de liste) d’un vide qui sépare inutilement des éléments liés. Soumettre les écarts visuels à revue, séparément des assertions de géométrie de S12.

## Expected observations
Les commandes mentionnées sont atteignables et leurs zones tactiles ne se superposent pas. Une fois amenés dans la zone visible, les contrôles ne sont pas coupés par les bords ni masqués par les barres système. La dernière piste de la bibliothèque et la dernière rangée de la file sont atteignables sans que le mini-lecteur ou un autre panneau bloque l’accès. Le bandeau et « Ouvrir » sont visibles au-dessus du mini-lecteur pendant la confirmation. Un nom de piste peut être ellipsé ; cela ne justifie pas la découpe d’une commande. Les positions exactes de S11 ne sont pas requises en paysage.

## Failure conditions
FAIL si, sur un profil vérifié, une commande manque, se superpose à une autre, reste coupée ou inaccessible après défilement, si la dernière piste ne peut pas être atteinte, ou si le bandeau masque son action. Ne pas noter FAIL si le profil n’a pas pu être préparé ou si l’état de lecture a changé pendant les manipulations ; documenter le prérequis manquant ou reprendre l’essai. S12 ne vérifie pas l’audibilité sur l’hôte : il exige l’état de lecture observable dans l’interface.

## Cleanup
Arrêter la lecture, retirer les seules fixtures de cet essai, restaurer dimensions, orientation et échelle du texte du test dédié. Repartir de l’état initial pour le profil suivant.
