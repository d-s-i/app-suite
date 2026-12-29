# app-suite — Instructions for Coding Agents

## Layout and ownership

- `apps/calendar-app/` (`:calendar`): Calendar source, tests, tools, public signing pin, README and app-specific AGENTS.md. Read both app documents before changing Calendar or its integration.
- `apps/audiobook-app/` (`:audiobook`): independent local audio player, own README and app-specific AGENTS.md; read both before changing Audiobook.
- `shared/design/` (`:design`): reusable presentation consumed by Calendar and Audiobook. Public API includes `SuiteTheme`, `SuiteColors`, `SuiteTextAction`, `SuiteIcons`, `SuiteIcon` and `SuiteIconButton`. No app behavior, data, permissions or signing credentials here.
- `docs/`: developer guides for design consumption, independent apps and publication.
- `.ai/`: shared workflow tracking and task sources of truth. Preserve existing task/scenario/QA IDs and history; no per-app copies of tasks.
- Root Gradle files and wrapper: common plugin versions, module registration and repository policy. No app-specific scripts or second wrapper at root.

Calendar and an Audiobook app (owner-requested Audiobook playback UI revisions under verification; external QA and release signing pending) currently exist. See README.md, docs/design.md and docs/adding-apps.md. New apps require separate Android identities, private data, permissions, versions and externally managed signing credentials. All apps must use `:design` for the same theme, icon vocabulary and shared controls for equivalent UI roles; do not copy visual components or substitute text glyphs/system drawables for in-app controls when a shared icon exists. Add a shared component only for a demonstrated repeated presentation need; keep product-specific controls local and document exceptions. Do not introduce speculative frameworks/components or share business logic merely because another app might need it. See `LICENSE.md` for the GPL-3.0-or-later license covering the project-owned app and shared code. Third-party terms and notices still apply; review and satisfy the applicable obligations before committing, pushing or publishing affected assets/APKs.

## Changes

- Implement only approved behavior, one task feature at a time. Ask before implementation changes outside approved scope or before adding any external dependency. Preserve existing user work.
- Reuse existing code, tests, parser and acceptance pipeline. No second parser/runner, hand-editing generated acceptance, or executable external-QA scripts as incidental work.
- MONOREPO-001 explicitly reuses existing tests; owner declined new tests. No second/fake app, CI, events, storage, reminders or visual redesign in this migration.
- The owner commits and pushes by default. For a specific release of any app in this monorepo, the owner may explicitly delegate committing the reviewed changes and pushing them to `main` on `d-s-i/app-suite`, but only if the assistant's active instructions also permit those actions. When the owner explicitly delegates a commit and push for a specific release, verify that the staged changes match the approved scope without requiring a second approval of the exact diff. Exclude unrelated changes and secrets, and use only a non-forced push to the verified `app-suite` remote. Never publish to, rename, delete, or otherwise modify `d-s-i/calendar`.
- At the owner's explicit request for a specific release of any app in this monorepo, the assistant may create that app's GitHub release and attach its verified signed APK and SHA-256 checksum **only in the `d-s-i/app-suite` GitHub monorepo, whether private or public**. Before uploading, verify the current visibility, obtain owner confirmation of the repository, visibility, app-specific tag and reviewed source revision already pushed by the owner, and follow the root rules plus any app-specific release instructions. For a public repository, the owner must explicitly approve public distribution of that specific release. This release-creation exception does not itself authorize commits or pushes; any delegated commit or push must separately satisfy the rule above. It does not authorize repository visibility changes, release-signing credentials in Git or the Nix store, or any upload before the applicable third-party licensing conditions (including Proton) are satisfied.
- Never publish credentials or place them in Git or the Nix store. Never regenerate Calendar's release key, change its identity, fall back to debug signing or erase data to bypass a failure.
- Do not run broad CRAP/DRY cleanup, source/Gherkin mutation or property tests unless explicitly requested under the appropriate role.

## Verification and delivery

Run commands from the repository root in the repository-owned `nix develop .#android` shell (locked JDK 17, Android platforms 35/36); use the one checked-in wrapper. The owner-specific `android start` helper remains canonical for starting the persistent `android-dev` AVD. See apps/calendar-app/README.md for outputs, test-device setup and exact delivery commands.

```sh
./gradlew :calendar:testDebugUnitTest :calendar:testAcceptanceGenerator :calendar:generateAcceptance
./gradlew :calendar:lintDebug :design:lintDebug :calendar:assembleDebug
./gradlew :calendar:assembleRelease :calendar:testReleaseArtifact
ANDROID_SERIAL=<dedicated-test-serial> ./gradlew :calendar:acceptanceTest
```

After shared changes, check all actual consuming apps (currently Calendar and Audiobook). Keep unit and generated acceptance tests separate. Use a dedicated offline AOSP test emulator without Play services for fixtures, never the owner's emulator/phone.

After each approved app implementation, rebuild debug, discover live devices and verify the owner's persistent visible AVD name `android-dev`. Install in place with the exact APK path and launch Calendar; both must succeed. Preserve all data/signatures, never uninstall/clear/wipe, and leave the owner emulator running with Calendar open. If stopped, use `android start` from the canonical `~/nixos-config/common/android-shell.sh`, not a temporary/read-only instance. Do not assume a fixed serial; ask if multiple matching owner instances exist.

For all current and future apps in this monorepo, verify the release APK artifact before an authorized upload (application ID, version, non-debuggability, release certificate and SHA-256). The owner personally confirms installation and launch of the published release, through Obtainium when applicable. An agent-run installation or launch of the signed release is not a pre-publication requirement. Record owner verification as pending until actual feedback; it does not replace development tests or independent QA. This does not change any app's publication authorization, destination, privacy, licensing, or debug delivery requirements.

Report changed files, actual command results, delivery serial/install/launch status and unverified surfaces. Build/UI regression success is not external QA, GrapheneOS verification or published release. MONOREPO S07 is exclusively the owner's release-APK check; never mark it PASS without owner feedback. Historical evidence remains historical; record fresh results after moves rather than rewriting old commands.
