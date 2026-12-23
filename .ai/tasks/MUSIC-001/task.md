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

## Questions ouvertes

Aucune question bloquante pour la spécification. Le périmètre d’exécution QA reste à confirmer séparément.
