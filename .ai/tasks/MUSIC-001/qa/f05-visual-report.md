# QA Report — MUSIC-001-F05, reprise visuelle

## Correctif et revalidation S16

Le callback de fin enregistrait la durée du dernier chapitre, mais les sauvegardes suivantes relisaient la position brute du lecteur, qui peut s’arrêter légèrement avant la durée indexée. `MusicPlaybackService.kt` et `AudiobookRules.kt` utilisent désormais la durée indexée pour le dernier chapitre effectivement terminé, sans appliquer cette règle aux lectures en cours ni aux autres chapitres. `AudiobookRulesTest.kt` couvre la fin avec un écart de durée, la lecture en cours et la fin d’un chapitre intermédiaire.

[Reproduction sur le nouvel APK](evidence/f05-s16-fix/public.log) : le même fichier QA de 5 s reste dans **Terminés** avec l’action « Réécouter », y compris après réouverture de l’onglet. L’ANR SystemUI du premier lancement a été contourné par un redémarrage de l’AVD de test ; aucun test sur le téléphone propriétaire. [Tests JVM, lint et build](evidence/f05-s16-fix/build.log) réussis. [Acceptation F05](evidence/f05-s16-fix/regression.xml) : **28/29**, seul S23 à 2× reste hors tolérance (117 s pour 120 s attendues). Le CRAP de la révision précédente n’est plus actuel. [APK debug](evidence/f05-s16-fix/delivery.log) installé en place sur `android-dev` ; Flow lancé, Calendar au premier plan. Pas de PASS QA global.

## Statut historique

**FAIL — S16 reproduit par l’interface publique.** Les observations ont été faites sur le même APK que la [campagne précédente](f05-report.md), sur `monorepo-001-test` hors ligne. Le problème de sortie audio n’a pas empêché la poursuite visuelle. La campagne indépendante reste incomplète.

## QA scenarios

| ID | Scénario | Résultat | Preuve |
|---|---|---|---|
| S16 | Filtrer les statuts | FAIL | [Premier parcours](evidence/f05-visual/s16.log), [reproduction](evidence/f05-visual/s16-reproduction.log) : le livre fini est d’abord proposé avec « Réécouter », puis classé « En cours » à 0 s restantes. « Terminés » affiche 0 livre. |
| S19 | Sélection de chapitre en pause puis en lecture | PASS | [Parcours](evidence/f05-visual/s19.log) : sélection de Départ depuis Traversée, fermeture du sélecteur, état lecture/pause conservé dans les deux cas. |
| S20 / S25 | Navigation de chapitre en pause et onglets | PASS | Preuves inchangées de la [campagne précédente](f05-report.md). |

Observations non classées :
- [S13](evidence/f05-visual/s13-s14.log) : Atlas et Solo apparaissent, Racine et Bonus non. Le catalogue réutilisé conserve toutefois Arrivée d’un essai précédent, malgré l’absence du fichier à cette étape. Refaire le scénario depuis un catalogue QA vierge ; l’état initial demandé n’était pas rempli.
- [S14](evidence/f05-visual/s13-s14.log) : Neuf apparaît une fois après changement d’onglet sans import individuel. Son fichier « Première piste » porte le titre embarqué « Nouveau livre » dans la fixture. La preuve ne valide pas le libellé attendu.
- [S15](evidence/f05-visual/s15.log) : après ajout du prologue, la reprise reste dans Traversée. La position du livre passe de 0:55 à 1:25, exactement les 30 s ajoutées avant ce chapitre ; la reprise avance ensuite à 1:26. Le repère oral initial n’a pas été vérifié.

## Failures

| ID | Expected | Observed | Classification | Reproduced |
|---|---|---|---|---|
| S16 | Le livre Terminé reste dans le filtre Terminés après lecture de son unique fichier jusqu’à la fin. | Avec le MP3 QA de 5 s, le lecteur atteint la fin et se met en pause. Le filtre Terminés reste vide après réouverture de l’onglet, et le livre revient dans En cours à 0 s restantes. | Écart produit observable. La cause côté sauvegarde n’est pas encore vérifiée par un correctif. | Oui, après relance du livre jusqu’à la fin et nouvelle vérification du filtre. |

## Changes made

- Captures XML, captures écran, journaux des actions via `scripts/public-view.mjs` et suivi QA mis à jour. Réutilisation des fixtures parlées indépendantes et de l’APK de la campagne précédente.
- Aucun fichier produit, test, procédure ou configuration modifié. Fixtures de cette reprise retirées sur l’AVD de test ; aucun appareil propriétaire utilisé.
- Les vérifications JVM, build, Gherkin et acceptation consignées dans le rapport précédent restent celles du même APK. Aucune nouvelle suite Gradle, CRAP/DRY ou mutation dans cette reprise visuelle.

## Remaining issues

Corriger et revérifier S16, terminer les parcours visuels non classés et les contrôles audibles de S17/S24. Aucun verdict global PASS et aucune publication. Les statuts Hardener et des autres fonctionnalités restent inchangés.

## Human decisions required

Aucune décision produit nécessaire pour reproduire S16 ; le filtre attendu est explicite. Pour les contrôles audibles, rétablir l’AVD ou choisir le téléphone de test dédié. Pour les libellés, vérifier les fixtures avec des titres embarqués alignés avant de conclure sur S14.
