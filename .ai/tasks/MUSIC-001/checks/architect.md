# MUSIC-001 — Architect

Statut : PASS pour la revue et la modification architecturale de ce périmètre, pas pour CRAP, QA indépendante ou clôture.

## Entrées

Demande et spécification approuvées, AC-MUSIC-01–11, Gherkin F01–F04, procédure QA, code et suites Music, architecture du monorepo, rapports Coder F01–F04 et rapport Cleaner (CRAP JVM, DRY et scan). Pas de rapport de propriétés configuré pour Music.

## Constats et changements

| Importance | Zone | Constat et action |
| --- | --- | --- |
| Moyenne | `MainActivity.kt` : transport | La composition décidait des transitions et pilotait directement Media3. `MusicTransport.kt` rassemble la file, l’ordre et la décision dans une classe interne sans Android/Compose/Media3 ; l’activité applique les commandes explicites. Le chargement, le thread du lecteur, les permissions et fichiers temporaires restent à la périphérie. |
| Faible | File et panneaux | Le déplacement est une géométrie de présentation ; la modification de la file passe par `MusicTransport.move`. Les panneaux et leurs états de navigation restent dans la couche écran. Pas de nouveau port ou module pour une deuxième implémentation inexistante. |
| Info | Gradle / API | `:music → :design` (confirmé dans `debugRuntimeClasspath`), comme les deux autres apps ; aucune arête runtime entre apps ni dépendance inverse du design. Le générateur Calendar est réutilisé à la construction, pas embarqué. Pas de modification du manifeste, de l’identité, des ressources partagées ni d’API publique. |

Ajout de deux tests JVM du contrat de transport : sélection/bascule produisent des commandes, répétition naturelle et état non prêt préservent la file, Suivant explicite la consomme puis la bibliothèque reprend. Pas de nouveau framework de propriétés : transitions finies vérifiées par exemples déterministes et par les tests existants de file/ordre. Pas de contrôle architectural dédié configuré ni ajouté ; inspection des imports et de la résolution Gradle effectuée.

## Vérification

- `:music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:assembleDebugAndroidTest :music:dependencies --configuration debugRuntimeClasspath` : succès, 20 tests JVM.
- `ANDROID_SERIAL=emulator-5580 ./gradlew --offline --max-workers=1 :music:acceptanceTest` : [18/18](architect-acceptance.xml), AOSP API 35 dédié et hors ligne. Gherkin et procédure QA inchangés.
- AVD de test arrêté. APK debug installé en place sur `android-dev` vérifié (`emulator-5554`), Calendar lancé, 21 fichiers préservés. Ni QA indépendante ni publication.

## CRAP / DRY et décision

Le rapport Cleaner précédent (maximum CRAP JVM 552, 21 au-dessus du seuil ; aucun candidat DRY) est historique après cette modification. Aucun CRAP, DRY ou scan relancé sous Architect. Relancer Cleaner pour la mesure actuelle. Les mesures JVM ne couvrent pas les composables joués exclusivement par l’AVD. Une instrumentation JaCoCo Android opt-in pour Music est une décision distincte ; ni activée ni nécessaire à la séparation du transport. Aucun seuil n’a été changé.
