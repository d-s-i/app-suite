# QA Report — MUSIC-001-F05, suite visuelle après S19

## Statut : BLOCKED — campagne publique incomplète et régression non entièrement verte

APK `1c0902269a413ce9404eedcfd6df1643af38c2ab20358909e0df266165057ab0`, vérifié par SHA-256 et installé sur `monorepo-001-test` hors ligne. Dérogation propriétaire : audibilité et repères oraux non vérifiés, autres critères inchangés.

## Scénarios QA

| ID | Résultat | Preuve |
|---|---|---|
| S19 | PASS | [Reproduction après scan sans redémarrage](evidence/f05-s19-fixed/public.log), sur ce même APK, lors de la campagne précédente. |
| S22 | PASS | [Départ à 0:35](evidence/f05-s19-visual/s22-retry-live-b.png), [+15 s : Traversée à 0:50](evidence/f05-s19-visual/s22-retry-live-f.png), [−15 s : Départ à 0:35](evidence/f05-s19-visual/s22-retry-live-r.png). Timeline à 2:30 et lecture active dans les trois captures. Le premier essai était parti de 0:34, ce n’était pas un échec produit. |
| S24 | PASS sur les critères conservés | [Restart depuis Android](evidence/f05-s19-visual/s24.log), [uptime avant](evidence/f05-s19-visual/s24-uptime-before.log) et [après](evidence/f05-s19-visual/s24-uptime-after.log). Traversée, 0:47 et 1,5× conservés ; la progression atteint 0:49 après Reprendre. Repère oral dispensé. |
| S25 | PASS | [Parcours](evidence/f05-s19-visual/s25.log), [états sélectionnés](evidence/f05-s19-visual/s25-assertions.log) et captures [Livres](evidence/f05-s19-visual/s25-books-selected.png) / [Musique](evidence/f05-s19-visual/s25-music-selected.png). Note et livre ouvert au-dessus des libellés, surbrillance correcte. |

S17 : [preuve partielle](evidence/f05-s19-visual/s17.log). B demeure en file après lancement d’Atlas ; les contrôles visibles basculent entre A et Atlas ; Atlas reprend Traversée à la position sauvegardée affichée puis avance. L’exclusivité sonore est dispensée. L’instant de reprise n’a pas été comparé à un relevé juste avant le basculement, donc pas de verdict complet S17.

## Échecs

| ID | Attendu | Observé | Classification | Reproduit |
|---|---|---|---|---|
| S18 automatisé | Accorder l’autorisation Audiobooks via DocumentsUI avant d’ouvrir Atlas | Délai de 10 s dans `openAudiobooksTab`, avant la vérification du lecteur | Échec de préparation dans la suite automatisée ; cause non établie | Non, [relance seule 1/1](evidence/f05-s19-visual/retry.log) |

## Changements et vérification

- Réutilisation des fixtures parlées QA et de `scripts/public-view.mjs` (`ANDROID_SERIAL=emulator-5562`, `MUSIC_QA_EVIDENCE=evidence/f05-s19-visual` sous le répertoire QA). S22 : lecture depuis 0:30, attente de 5,12 s, capture puis avance, capture puis retour, capture puis pause, par saisie publique Android. Les répétitions et valeurs sont consignées dans [s22.log](evidence/f05-s19-visual/s22.log) ; voir également [installation et prévol](evidence/f05-s19-visual/preflight.log).
- Aucun code, script, test ou critère modifié. Fixtures de cette campagne supprimées avant la suite. AVD de test arrêté ; `android-dev` [restauré avec Calendar](evidence/f05-s19-visual/restore.log), sans nouvelle installation.
- `ANDROID_SERIAL=emulator-5562 ./gradlew --offline --max-workers=1 -Dorg.gradle.jvmargs=-Xmx1536m :music:testDebugUnitTest :music:lintDebug :music:assembleDebug :music:acceptanceTest -PmusicAcceptanceFeature=MUSIC-001-F05` dans le shell Android : JVM/lint/build réussis ; acceptation **28/29** ([log](evidence/f05-s19-visual/regression.log), [XML](evidence/f05-s19-visual/regression.xml)). La relance ne remplace pas la suite. Analyse et [DRY Gherkin](evidence/f05-s19-visual/gherkin-dry.json) exécutés. CRAP/DRY Cleaner restent ceux du même code ; aucun mutant lancé.

## Points restants et décisions humaines

La matrice publique S21 et la mesure publique S23 ne sont pas exécutées dans cette campagne. Les résultats automatisés ne les remplacent pas. S17 reste à compléter, et les résultats des autres APK restent historiques. La dispense audio ne change pas la tolérance de S23. Aucune nouvelle décision demandée ni validation globale ou publication.
