# MUSIC-001-F05 — Observation Audible Android et matrice des chapitres

## Ce qui a été vérifié

Sur Waydroid, Audible (`com.audible.application`) a été installé depuis Google Play. L’utilisateur a indiqué que son compte est sur Audible.fr. Après confirmation, la marketplace a été changée de Audible.com à Audible.fr depuis les réglages publics de l’app, sans déconnexion ni action d’achat. La bibliothèque française s’est alors chargée et affichait des titres. Cela confirme que la bibliothèque auparavant vide venait du mauvais marketplace, pas d’une suppression de livres. Version affichée dans le profil avant le changement : Audible 26.51.02 (2090265102). Aucun abonnement, achat ou import de fichier local n’a été effectué.

**Observations réalisées :** compte connecté sur Audible.fr, bibliothèque accessible. Le livre complet s’affiche dans la bibliothèque avec un bouton Lecture, progression et menu. Le lecteur a repris une progression synchronisée (message « Picking up where you left off from another app or device ») à Chapitre 6, 34:35 ; la fiche de bibliothèque et le lecteur plein écran sont deux surfaces distinctes, avec un mini-lecteur persistant.

Dans le lecteur, l’icône de chapitres ouvre un panneau superposé à deux onglets : « Chapters » et « Up next ». Chaque ligne affiche le nom du chapitre et sa durée ; le chapitre courant est marqué. « Up next » vide affiche « Nothing up next » et un accès à la bibliothèque. **Sélection d’un chapitre, état en pause :** toucher Chapitre 7 le met en évidence dans la liste ; après Retour Android, le lecteur est sur Chapitre 7 au début et en lecture. La liste ne se ferme pas automatiquement lors du choix ; Retour la ferme. **Sélection, état en lecture :** même résultat observé : Chapitre 7 sélectionné, lecture active à 00:13 après fermeture du panneau. Donc, dans cette version d’Audible testée, choisir un chapitre démarre/maintient la lecture, que le livre soit en pause ou en lecture.

**Boutons précédent/suivant, état en pause :** Suivant depuis Chapitre 7 va au début de Chapitre 8 et reste en pause. Précédent depuis le début de Chapitre 8 va au début du Chapitre 7 et reste en pause. Précédent depuis le milieu de Chapitre 6 (34:33) va au début de Chapitre 5, reste en pause ; il ne redémarre donc pas simplement le chapitre en cours dans cet état observé. La liste contient au moins 14 chapitres ; les bornes du premier/dernier et le comportement en lecture automatique à la fin n’ont pas été testés.

La bibliothèque Audible propose des filtres « Not Started », « In Progress », « Finished », en plus des filtres de disponibilité. Un écran de filtres distinct regroupe Progress, Status, Availability et autres. Un titre déjà commencé a disparu sous Not Started seul, puis réapparu avec In Progress ; Finished seul ne le montre pas pour ce titre. Le filtre Finished a retourné 4 titres. La bibliothèque affiche actuellement 15 titres au total ; leurs noms ne sont pas consignés ici afin de ne pas recopier le contenu personnel du compte. Neuf titres de bibliothèque sur 15 ont été ouverts dans le lecteur ; chacun affichait une liste de chapitres. Les six autres restent à examiner. Il existe aussi une action « Mark as finished » dans le menu du livre, mais le propriétaire a choisi des statuts Flow calculés automatiquement, sans marquage manuel. Les filtres multi-sélection de la référence ne deviennent pas un comportement Flow implicite.

La page « Title details » observée montre couverture, bouton Preview, titre, description, type et durée ; aucune liste de chapitres n’était visible. La liste Chapters a été observée dans le lecteur. Flow doit néanmoins afficher les chapitres sur sa fiche de livre, explicitement demandé par le propriétaire ; le comportement au toucher depuis cette fiche est à confirmer.

**Limites et perturbations :** Waydroid rend l’écran vide/noir après certains défilements ou changements ; un arrêt forcé via Réglages puis relance publique a rétabli l’affichage sans effacer les données. Neuf titres sur 15 ont été ouverts et chacun a une liste de chapitres ; les six autres restent à tester. L’utilisateur a explicitement autorisé les essais. L’ouverture peut actualiser le statut/progression. Les titres initialement marqués Terminés ont été rouverts pendant l’essai ; les statuts ont été rétablis par l’action publique « Mark as finished » quand possible, mais les positions antérieures ne sont pas garanties. L’écran de bibliothèque est maintenant partiellement rendu noir lors du défilement, ce qui empêche d’atteindre les six autres de manière fiable. Un téléchargement d’un livre de la bibliothèque (330 Mo) a démarré lors d’une inspection précédente ; il n’a pas été supprimé. La progression Audible a été déplacée pendant les essais ; aucune prétention de préservation de la position initiale au-delà du premier relevé. Aucun achat ni abonnement. Les fichiers locaux de Flow ne sont pas déclarés importables dans Audible.

## Matrice d’observation Audible — tous les parcours ci-dessous sont NOT_RUN

Pour chaque ligne, repartir de l’état indiqué. Relever l’écran de départ et d’arrivée, les actions disponibles, le chapitre avant/après, la position affichée (dans le chapitre et/ou le livre), le bouton lecture/pause, et si le son démarre, continue ou reste arrêté. Revenir au livre après l’action lorsque la ligne le prévoit ; relever séparément la position effectivement reprise. Si une entrée n’existe pas dans la version testée, noter son absence au lieu d’inférer un résultat. Les identifiants `REF-CH` suivent la comparaison ; ce ne sont pas des scénarios Gherkin.

| ID | État initial et action à observer |
| --- | --- |
| REF-CH-01 | Livre jamais lu : ouvrir la page de détails et chercher une liste de chapitres. Observé : aucune liste visible dans la page consultée. |
| REF-CH-02 | Livre commencé : chercher un accès aux chapitres depuis sa page de détails. Observé : aucun accès visible ; liste disponible depuis le lecteur. |
| REF-CH-03 | Lecteur en pause : ouvrir la liste et choisir un chapitre différent. Observé : la sélection démarre la lecture ; le panneau reste ouvert jusqu’au Retour Android. |
| REF-CH-04 | Lecteur en lecture : ouvrir la liste et choisir un chapitre différent. Observé : la lecture continue au chapitre choisi ; le panneau reste ouvert jusqu’au Retour Android. |
| REF-CH-05 | Choisir le chapitre courant, en lecture puis en pause ; résultat non observé. |
| REF-CH-06 | Ouvrir puis fermer la liste sans choisir, en lecture et en pause. « Up next » vide observé séparément : message « Nothing up next » avec accès à la bibliothèque. |
| REF-CH-07 | En pause, précédent/suivant et précédent depuis le milieu. Observé : saut au début du chapitre adjacent ; reste en pause. |
| REF-CH-08 | Au premier chapitre puis au dernier : essayer respectivement Précédent et Suivant ; NOT_RUN. |
| REF-CH-09 | Chercher via la barre autour d’une frontière, en lecture et en pause ; NOT_RUN. |
| REF-CH-10 | Laisser finir un chapitre intermédiaire puis le dernier ; contrôler l’enchaînement, la fin et le comportement de la prochaine ouverture. |
| REF-CH-11 | Si le titre est téléchargé, refaire REF-CH-03 et REF-CH-04 hors ligne ; comparer à l’observation en ligne. |
| REF-CH-12 | Avec un second livre accessible : pendant la lecture du premier, ouvrir la fiche du second puis choisir un chapitre ; revenir au premier. Séparer l’effet de l’ouverture de la fiche de celui de la sélection. |

## Fichiers à préparer pour la future QA Flow — distincts du titre Audible

Les chemins sont relatifs au stockage partagé Android. Utiliser de la voix originale, sans DRM, avec annonce du nom du fichier dès le début et repères parlés croissants pour distinguer le fichier et sa position. Vérifier les durées sur un lecteur indépendant. Les durées ci-dessous sont celles des fixtures proposées, pas des contraintes du produit. Aucun fichier audio n’a été créé ou ajouté à Audible.

| Chemin | Durée | Usage |
| --- | --- | --- |
| `Audiobooks/Atlas/01 - Départ.mp3` | 40 s | Premier chapitre, retour en arrière et franchissement de frontière. |
| `Audiobooks/Atlas/02 - Traversée.m4a` | 50 s | Chapitre intermédiaire, reprise et choix direct. |
| `Audiobooks/Atlas/03 - Arrivée.mp3` | 60 s | Dernier chapitre et fin du livre. |
| `Audiobooks/Atlas/00 - Prologue.mp3` | 30 s | À déposer après avoir enregistré une position dans `02 - Traversée.m4a` ; le chapitre change de rang, le fichier et sa position de reprise doivent rester les mêmes. |
| `Audiobooks/Balise/01 - Solo.m4a` | 35 s | Nouveau livre à fichier unique, à déposer après le premier scan pour vérifier sa découverte sans ajout manuel. |
| `Audiobooks/Racine.mp3` | 20 s | Fichier à la racine, ignoré. |
| `Audiobooks/Atlas/Annexes/99 - Bonus.mp3` | 20 s | Fichier imbriqué, ignoré. |
| `Music/A - Morceau.mp3` | 90 s | Morceau en cours avant le passage au livre. |
| `Music/B - File.mp3` | 90 s | Morceau ajouté à la file avant le passage au livre. |

**État de la campagne :** REF-CH-03, REF-CH-04, REF-CH-06 (Up next vide) et REF-CH-07 sont observés comme indiqué. REF-CH-01/02 constatent l’absence de liste de chapitres sur la page Audible consultée. Neuf titres testés sur les 15 visibles ont des chapitres ; les six autres ne sont pas classés et leur vérification reste bloquée par le rendu de la bibliothèque dans Waydroid. REF-CH-05, REF-CH-08 à REF-CH-12 restent NOT_RUN. Le rendu Waydroid vide/noir a interrompu certains chemins ; ne pas étendre ces résultats à tous les appareils ou versions Audible.

La référence Audible ne décide pas des règles de fichiers locaux ni du passage Musique → Livres audio : ces règles relèvent de la demande Flow. La fiche Flow doit néanmoins montrer les chapitres, contrairement à la page Audible observée. La spécification doit préciser l’action d’un tap sur un chapitre dans cette nouvelle fiche. Les observations ne constituent pas encore une approbation de cette règle.
