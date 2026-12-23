# MUSIC-001 — Écouter de la musique dans une application

- **Demande originale :** « jaimerais faire une app pour lire de la musique »
- **Objectif compris :** permettre à une personne de choisir un morceau et de l’écouter dans l’application.
- **Utilisateur concerné :** la personne qui souhaite écouter sa musique.
- **Périmètre confirmé :** application Android distincte d’Audiobook, limitée à la lecture de fichiers musicaux déjà présents sur l’appareil.
- **Parcours confirmé :** parcourir dans l’app les morceaux placés directement dans le dossier local `Music/` et y choisir un morceau. Les sous-dossiers sont exclus.
- **Périmètre de lecture proposé :** lancer la lecture, la mettre en pause et la reprendre.
- **Formats confirmés (option B) :** MP3, M4A (AAC), FLAC, Ogg Vorbis, Opus, WAV et MP4 audio seul, plus le son des vidéos MP4 et OGV sans afficher leur image.
- **File manuelle confirmée :** seuls les titres ajoutés via le menu `…` figurent dans la file et peuvent être réordonnés par glisser-déposer. La file n’est jamais remplie automatiquement. Ses titres passent en priorité à la fin du morceau en cours, dans l’ordre de la file.
- **Enchaînement confirmé :** quand la file manuelle est vide, le mode normal reprend le parcours de la bibliothèque là où il a été interrompu ; le mode aléatoire choisit un morceau dans la bibliothèque. Ni l’un ni l’autre n’ajoute de titres à la file manuelle.
- **Trois modes confirmés :** Jouer le titre suivant ; Répéter la file d’attente manuelle ; Répéter la même chanson. La répétition de la file ne désigne pas la bibliothèque. En mode « Répéter la même chanson », A recommence même si B attend ; B n’est pas retiré de la file.
- **Direction visuelle confirmée :** reprendre fidèlement les écrans « En cours de lecture » et « File d’attente » de Spotify mobile, en n’affichant que les fonctions demandées. [Capture de la file montrée à l’utilisateur](https://www.androidauthority.com/wp-content/uploads/2024/11/Spotify-new-queue-design-624w-864h.jpg) ; [capture publique du lecteur Android en lecture locale](https://ca.v-cdn.net/6038735/uploads/attachments/messages/7549495/attachments/2/798537241_1425192516169206_8775109091590776396_n.jpg) ([source](https://community.spotify.com/forum/en/discussion/7549495/local-file-covers-disappeared-in-app)). Le lecteur observé place un grand visuel carré au-dessus du titre et de la progression, Lecture/Pause au centre de la rangée de commandes et l’accès à la file en bas à droite. La file observée distingue le morceau en cours des titres à venir, avec poignées de déplacement à droite. Références publiques, sans vérification directe de la toute dernière version de Spotify. Gramophone n’est plus la référence pour ces deux écrans. La disposition de référence ne change pas les règles du dépôt sur le thème, les contrôles partagés et les assets.
- **Hors périmètre :** streaming, autres sources en ligne et fonctions Spotify non demandées (minuteur, recommandations, paroles, partage, etc.). Seule la file active est demandée ; pas de playlists nommées et enregistrées.
- **Contraintes confirmées :** initialisation dans le dépôt `app-suite`, sans changement du code. Les règles du dépôt pour les apps Android indépendantes s’appliquent. Pour cette version, réutiliser les composants de présentation existants de Calendar et Audiobook pour les rôles équivalents, par le design partagé d’`app-suite` ; Spotify n’est la référence que pour l’organisation des écrans.
- **Tranches prévues :** F01 lecture locale ; F02 file manuelle ; F03 enchaînement et répétition ; F04 disposition du lecteur et de la file.
- **Hardener prévu :** non, décision confirmée par l’utilisateur.
- **Spécification :** [périmètre complet](specification.md) approuvé par l’utilisateur le 22 décembre 2026.
- **Plan QA :** en attente ; comparaison directe avec Spotify demandée pour l’organisation des écrans (S11). Les dix autres essais de la [procédure](qa/procedure.md) restent proposés. Aucun report approuvé.

## Reprise demandée — F04 responsive (2026-12-23)

- **Demande :** « fait une tache qui va rendre lapp responsive sur tous les appareils stp pour avoir un affichage propre partout » ; l’utilisateur a ensuite demandé de rouvrir MUSIC-001 et d’adapter F04 plutôt que créer une nouvelle tâche.
- **Objectif confirmé :** obtenir une interface Music inspirée de Spotify Android qui s’adapte à l’espace disponible sur les différents téléphones du propriétaire, sans refaire ni régler la mise en page pour chaque modèle. La qualité visuelle compte autant que l’absence de débordement : conserver des groupes visuels cohérents et éviter les grands vides entre des éléments liés. La référence concerne l’organisation et les proportions, sans reprendre la marque ni ajouter de fonctions Spotify.
- **Périmètre confirmé :** bibliothèque, en-tête et contrôles, rangées, mini-lecteur, lecteur plein écran, file et panneaux/confirmation ; téléphones uniquement, en portrait et paysage, avec texte à 100 %, 130 % et 150 %. Tablettes et pliables exclus de cette reprise. Les sept profils représentatifs sont listés dans S12 ; ils ne constituent pas une vérification de chaque modèle.
- **Hors périmètre pour cette reprise :** changement des règles de lecture, file ou modes. La lecture en arrière-plan évoquée auparavant n’est pas incluse sans décision et spécification séparées.
- **Contrainte :** préserver les scénarios et résultats F01–F03 et leur historique ; réviser F04 dans la même tâche. Le mini-lecteur possède déjà un calcul de taille borné selon la largeur disponible, qui doit être inclus à la revue plutôt que traité comme preuve de responsivité globale.
- **Limites de la révision :** le défilement et l’ellipse des noms de pistes sont permis ; aucun contrôle ne doit être coupé, superposé ou inaccessible. La taille tactile des composants reste régie par les conventions de design du dépôt, sans nouveau seuil dans S12.
- **Hardener prévu : non**, confirmé par l’utilisateur pour cette reprise.
- **Approbation :** le propriétaire a validé le plan F04 et ses huit essais QA (S11 en portrait et les sept profils S12) le 23 décembre 2026. Aucun essai n’est encore exécuté pour cette révision. Prochaine étape : Coder.

## Questions ouvertes

Aucune question bloquante pour la spécification responsive. Le plan QA de la reprise F04 est approuvé ; son exécution reste à faire.
