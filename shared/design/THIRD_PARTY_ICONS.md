# Proton Core resources — provenance and distribution

The following **five unmodified** Android vector resources are by **© 2022 Proton Technologies AG**, sourced from the published [Proton Core Android `presentation` 36.2.0 AAR](https://repo.maven.apache.org/maven2/me/proton/core/presentation/36.2.0/presentation-36.2.0.aar) (the version used by the inspected Proton Calendar 2.34.2). Each file retains its upstream GPL notice:

| Resource | SHA-256 of upstream AAR entry |
| --- | --- |
| `src/main/res/drawable/ic_proton_clock.xml` | `4e705b2962fb88329f5e6a5da1d7bff6eaa8f3d93d8996abe0d7f9101ef9fb4f` |
| `src/main/res/drawable/ic_proton_earth.xml` | `1c30f7b473b367e3076d520e30b51e3fbb398e59f65d0678d91bc0b2626066cd` |
| `src/main/res/drawable/ic_proton_arrows_rotate.xml` | `0312c363fa519345ce1e1ec2561600f1017f1fac7cb806fc03d1e44a4068c48c` |
| `src/main/res/drawable/ic_proton_text_align_left.xml` | `1264be57ac115a0831d0777cf3c7bb93282d929caa5257bd39ec4fa6d25096a5` |
| `src/main/res/drawable/ic_proton_plus.xml` | `80314c37ef5e66ae568d27bcf0d1edf3237810ddb622a8b9f7e40b0c4765d603` |

The files are licensed **GNU GPL version 3 or later**; the GPLv3 text is at [`third_party/proton-core/GPL-3.0.txt`](third_party/proton-core/GPL-3.0.txt). `src/main/res/values/colors.xml` is a local resource that resolves the vectors' upstream `@color/icon_norm` references; app-level tint now uses `SuiteColors.current().Muted` for form icons and `SuiteColors.current().Accent` for the toolbar plus.

The shared `:design` module now also depends on the authentic [Proton Core `presentation` 36.2.0 AAR](https://repo.maven.apache.org/maven2/me/proton/core/presentation/36.2.0/presentation-36.2.0.aar) and [Core `presentation-compose` 36.2.0 AAR](https://repo.maven.apache.org/maven2/me/proton/core/presentation-compose/36.2.0/presentation-compose-36.2.0.aar). The first provides `ProtonTheme.Calendar` Android styles/day-night resources; the second supplies the actual Compose `ProtonTheme` and `ProtonTextButton` used through our shared adapter. The locally authored inline `SuiteWheelPicker` uses the Core theme but no upstream picker source; it replaces the typed recurrence field and Day/Week dropdown with drag-on-value selectors without importing Proton's separate-screen implementation. The Core AAR manifest declares ProtonCore GPLv3-or-later; both Calendar and Audiobooks package these dependencies. Distribution requires complying with the applicable upstream license. The AAR's unrelated force-update activity and HTTPS queries, plus its transitive startup/profile manifest entries, are excluded from both apps' merged manifests; no app INTERNET permission was added.

`SuiteIcons` now also exposes **existing** vectors directly from the same pinned Proton Core `presentation` AAR (Back/Menu/Add/Edit/Delete, Play/Pause/Skip/Chapter and audio-file roles). No additional asset or dependency was downloaded or copied for these controls; they retain the AAR's GPLv3-or-later provenance. `SuiteIcon` and `SuiteIconButton` are locally authored Compose wrappers used by both apps for a common icon source, size, tint and accessibility behavior. Android's notification-only icons remain system drawables rather than Compose controls.

The original approval was for private local use. The owner has since approved [GPL-3.0-or-later for all app-suite apps and project-owned shared code](../../LICENSE.md), including Calendar and Audiobooks. Before releasing an APK containing these resources, verify the corresponding source for the exact build and provide it to recipients, preserve upstream notices, and check the other applicable distribution obligations. These are Proton-authored icons, not an icon set owned by this repository. Do not remove their notices or claim Proton endorsement.
