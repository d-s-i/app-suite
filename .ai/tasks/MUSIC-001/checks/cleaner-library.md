# MUSIC-001 — Cleaner : REVISE

Après extraction Architect du chargement Media3 et de l’état du glisser-déposer, le point de départ passe 22 tests JVM et 18 cas Android. Aucun changement de fonctionnalité, d’interface, de Gherkin ni de procédure QA durant cette passe.

## Nettoyage

`MusicLibraryScreen.kt` distingue les messages d’accès/d’état vide et le pied de bibliothèque (confirmation de mise en file, mini-lecteur). Les mêmes éléments sont affichés dans le même ordre et les mêmes conditions. `MusicLibraryScreen` passe de CC 13 / CRAP 182 à CC 7 / CRAP 56. Les deux composants de présentation extraits, `LibraryStatus` et `LibraryPlaybackFooter`, valent 12 chacun à 0 % JVM. Le nombre de fonctions au-dessus du seuil passe de 22 à 24 (74 → 76 fonctions mesurées) : baisse du maximum, pas de baisse du nombre d’écarts.

## Vérification finale

- `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug` : succès, 22 tests JVM. `:music:acceptanceTest` sur le seul `monorepo-001-test` AOSP API 35 hors ligne : [18/18](cleaner-library-acceptance.xml), aucun ignoré.
- `crap 'nix develop .#android --command ./gradlew --offline --max-workers=1 :music:coverage --rerun-tasks' apps/music-app/src/main --threshold 6` : [sortie 2](cleaner-library-crap.log), maximum **156** contre 182 après Architect et 272 lors du précédent passage Cleaner. Couverture JaCoCo JVM uniquement ; les tests Android ne sont pas inclus. Le générateur Node est exercé par l’acceptation, sans score JaCoCo.
- [DRY](cleaner-library-dry.log) : aucun candidat. [Scan](cleaner-library-scan.log) : maximum **62** sites par fichier ; aucun mutant exécuté. Diagramme et overlay UML rafraîchis, serveur arrêté après génération.
- AVD d’acceptation arrêté. APK installé en place sur `android-dev` (`emulator-5554` vérifié), Calendar lancé, 21 fichiers préservés. Ni QA indépendante ni publication.

## Décision proposée

Les trois principales zones restantes sont `MusicScreen` (CC 12 / CRAP 156), `MusicView` (CC 11 / 132), et `QueueView` et `rememberMusicLibrary` (CC 10 / 110 chacun), toutes à 0 % JVM. Le [rapport complet](cleaner-library-crap.log) expose les 24 écarts. Proposition : revue Architect ciblée sur un état d’écran qui porte les commandes et leur disponibilité, laissant au rendu la bibliothèque, le lecteur et la file, et sur la séparation du résultat du sélecteur SAF et du chargement de la bibliothèque. La couverture Android opt-in exige une décision distincte ; elle n’a pas été activée et ne suffit pas pour CC > 6. Aucun seuil modifié ni assertion affaiblie.

L’utilisateur a approuvé la revue Architect ciblée (« ok »). Cette décision ne couvre pas l’instrumentation Android JaCoCo ; la revue n’a pas encore commencé.
