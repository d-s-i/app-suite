# CAL-001-S02 — Isolation du calendrier de test

Sur l’émulateur dédié, l’ancienne version de `CalendarSteps` reproduisait la mesure de 136 px au lieu de 57,75 px. Les diagnostics ont montré que le test ouvrait la base par défaut, qui contenait une série quotidienne, et que la capture comptait aussi les pixels de sa barre d’événement. Le scénario vise un calendrier vide.

`CalendarSteps.kt` utilise désormais une base `LocalEvents` temporaire par scénario et la supprime après fermeture. Aucun changement de rendu, de Gherkin ni d’assertion. Sur le même émulateur contenant toujours la série dans sa base par défaut, le scénario isolé est passé après le correctif. La base par défaut n’a pas été effacée.

Vérifications : `:calendar:testDebugUnitTest` à jour, `:calendar:testAcceptanceGenerator` 12/12, `:calendar:assembleDebugAndroidTest`, `:calendar:assembleDebug` et `:calendar:lintDebug` réussis. Une première régression a été interrompue par la perte de l’émulateur ; la relance de `:calendar:acceptanceTest --offline` sur le même AVD dédié a donné 208 réussis, 3 ignorés, 0 échec, dont CAL-001-S02 réussi. Aucun changement sur `android-dev` ni publication. Logs : `/tmp/cal-s02-seeded-{red,green}.log` et `/tmp/cal-s02-full-retry.log`.
