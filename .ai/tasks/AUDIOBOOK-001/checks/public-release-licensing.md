# Audiobooks 0.1.1 — Public release licensing preparation

The owner approved GPL-3.0-or-later for Audiobooks while keeping Proton. `apps/audiobook-app/LICENSE.md` records that choice and identifies the repository-owned shared presentation code distributed with Audiobooks. It does not relicense Calendar or unrelated monorepo content. Third-party notices remain in `shared/design/THIRD_PARTY_ICONS.md`.

The `:audiobook:releaseRuntimeClasspath` resolves `me.proton.core:presentation`, `presentation-compose`, and `util-kotlin` at `36.2.0`. Maven Central has version-matched `-sources.jar` files for all three. This verifies availability of those archives, not completeness of Corresponding Source: verify the source for bundled resources and the build inputs/scripts needed for that version. A generic upstream repository link or GitHub’s archive of the app alone is not proof that the required sources have been provided.

Before uploading `audiobooks-v0.1.1`: preserve and provide the applicable licenses and notices, verify access to Corresponding Source for the distributed APK (including the relevant Proton code, resources and build inputs), and identify it in the release. The owner must review, commit and push the license changes. Rebuild and verify from that reviewed revision with the existing Audiobooks release key. No upload has been made under this approval.
