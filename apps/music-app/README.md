# Music (`:music`)

Flow (`app.local.music`) est une application Android hors ligne avec les bibliothèques Musique et Livres audio dans la même app. Musique parcourt les fichiers pris en charge directement sous `Music/` ; sa file manuelle accepte les ajouts via `…` et le glisser-déposer. La navigation inférieure permet de passer entre Musique et Livres audio. L’onglet Livres audio parcourt les dossiers MP3/M4A directs de `Audiobooks/` après autorisation Android. Flow consomme les contrôles partagés `:design`; Media3 1.11.0 est autorisé. Les vidéos n’affichent aucune surface vidéo ; l’audio Theora/Vorbis OGV est extrait localement.

## Développement et tests

Depuis la racine dans `nix develop .#android` :

```sh
./gradlew --offline :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest
./gradlew :music:generateAcceptance
ANDROID_SERIAL=<dedicated-test-serial> ./gradlew --offline :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05
ANDROID_SERIAL=<dedicated-test-serial> ./gradlew --offline :music:acceptanceTest
```

L’acceptation reprend le parseur Gherkin et le générateur existants. La propriété `musicAcceptanceFeature` accepte F01 à F05 pour un parcours ciblé ; sans propriété, toute la suite s’exécute. Seul `monorepo-001-test`, AOSP dédié hors ligne, accepte les fixtures. L’instrumentation vérifie le décodage et la progression, pas le son physique. Les fixtures synthétiques MP3/M4A F05 restent dans `src/androidTest/assets/F05/`, jamais dans l’APK principal. Le développement de S24 recrée l’activité/service ; le redémarrage réel de l’AVD reste un contrôle public manuel distinct.

## Signature release

L’APK debug `apps/music-app/build/outputs/apk/debug/music-debug.apk` est destiné au développement. La signature release utilise une **clé Music dédiée**, jamais une clé debug ou celle d’une autre application. Par défaut, les éléments privés se trouvent hors du dépôt et du Nix store :

- `~/.local/share/music-signing/music-release.p12`
- `~/.local/share/music-signing/music-release.password`

Le répertoire a les droits `0700`, les deux fichiers `0600`. `MUSIC_SIGNING_DIR` permet d’utiliser un répertoire externe restauré avec les mêmes noms. Ne jamais copier, imprimer, envoyer ou publier ces fichiers ni leur contenu. Une sauvegarde chiffrée hors machine du **répertoire entier** doit être vérifiée avant publication ; elle n’est pas encore vérifiée. Le pin public `release-certificate.sha256` peut être versionné.

```sh
./gradlew :music:assembleRelease
./gradlew :music:testReleaseArtifact
sha256sum apps/music-app/build/outputs/apk/release/music-release.apk
```

Avant une release, examiner les métadonnées et valider l’APK signé (application ID `app.local.music`, version, `debuggable=false`, certificat égal au pin et différent du debug, SHA-256). Le candidat `0.1.10` porte le code 11 ; la version publique précédente `0.1.9` porte le code 10. Cette révision ajoute la bibliothèque Livres audio dans Flow, sans migration depuis l’application Audiobook. Tout remplacement doit conserver l’ID d’application et la clé puis incrémenter `versionCode`.

Une release GitHub ne peut être jointe qu’au `d-s-i/app-suite`, après que l’utilisateur a poussé la révision source revue et confirmé le dépôt, sa visibilité, le tag Music et cette révision. Une publication publique exige son approbation explicite. Avant toute distribution, satisfaire les obligations GPL et Proton pour le build exact, préserver les notices et fournir le code source correspondant. Ne jamais publier les identifiants de signature. La QA indépendante, notamment la prévalidation audio/S03–S11, reste à terminer.
