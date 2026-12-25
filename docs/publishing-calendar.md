# Publishing Calendar from app-suite

Destination: **`d-s-i/app-suite`**, a new repository. Keep **`d-s-i/calendar`** at
its existing address; do not rename, delete, archive or publish changes there as
part of this migration. Current release: [Calendar 0.1.1](https://github.com/d-s-i/app-suite/releases/tag/calendar-v0.1.1), published by the agent with explicit owner authorization, after the owner pushed the code. The owner subsequently made app-suite public and confirmed installation through Obtainium; coder delivery is closed. For the artifact record and verification limits, see [publication evidence](../.ai/tasks/MONOREPO-001/checks/github-release.md). The following checklist applies to future publications as well.

## Before publishing

The owner commits and pushes source by default. Delegation for a specific
Calendar release requires explicit approval of the staged changes and must be
permitted by both the root `AGENTS.md` and the assistant’s active instructions.
At the owner's explicit request, the assistant may create that GitHub release
and attach the verified signed APK (and optionally its public checksum) in
`d-s-i/app-suite`. Never publish from uncommitted changes.

- Confirm repository visibility and the specific Calendar release tag with the owner.
- Review and satisfy the GPL and other distribution obligations for included
  Proton Core and Proton Calendar components before pushing affected source or
  publishing the APK. Private local-use approval does not cover distribution.
- Confirm every release/installed version that the new release must replace.
  Set an approved `versionName` and a `versionCode` higher than those builds in
  `apps/calendar-app/build.gradle.kts`. Rebuild and verify; the release tag must
  match `versionName`.
- Verify a secure external backup of the existing Calendar signing credentials,
  or record the owner's explicit waiver for this release. Do not create a new
  key for this repository or copy credentials into it.
- Review **all** intended files: the checkout includes pre-existing uncommitted
  work and untracked task documents. Preserve `.ai/tasks/{CAL-001,EVENTS-001,
  PERSISTENCE-001,REMINDERS-001,MONOREPO-001}` and existing Git history; do not
  initialize a new unrelated history or publish only an exported snapshot.
- Review the final staged diff and history for secrets before pushing. Publish
  the public certificate pin, never keystores/passwords, local SDK configuration,
  APK build directories or private signing state. A limited local content review
  is not a general security audit.

## Publish the reviewed code

Create `d-s-i/app-suite` on GitHub with the chosen visibility, **without** an
initial README/license/commit so the existing history can be pushed directly.
The local workspace already has:

```text
origin     git@github.com:d-s-i/calendar.git
app-suite  git@github.com:d-s-i/app-suite.git
```

Remotes are local Git configuration, not versioned files. In another clone, add
`app-suite` explicitly if absent. After the owner reviews exactly what will be
committed, the owner (or an explicitly authorized assistant where permitted)
commits and pushes to the **explicit `app-suite` remote**. Delegated pushes
must target `main` and must not be forced:

```sh
git remote -v
git status --short
git diff --cached --check
git diff --cached --stat
# After the owner's review and commit:
git push -u app-suite HEAD
```

Do not use a bare `git push` while the old branch may still track `origin`.
Do not force-push or change the old repository. Confirm on GitHub that the new
repo contains the prior commit history, Calendar, shared design and task files.
The agent has made no commits/pushes and has not created either remote repository.

## Build and attach the signed APK

After the reviewed source and approved version have been committed and pushed,
build from that exact commit with no local source changes included. Follow
[the Calendar build/signing instructions](../apps/calendar-app/README.md#signed-release-for-github--obtainium).
An explicit request from the owner to publish the specific release is sufficient approval to proceed without rerunning Android emulator tests. CAL-001 UI acceptance remains available for development verification but is not a publication prerequisite. Record it as not rerun if it was not run for the release; do not report a pass. The signed artifact checks remain required:

```sh
./gradlew :calendar:assembleRelease :calendar:testReleaseArtifact
sha256sum apps/calendar-app/build/outputs/apk/release/calendar-release.apk
```

On GitHub, create the approved tag/release in `d-s-i/app-suite` at that
already-pushed, reviewed commit (do not push a local tag), and
attach **only the verified release APK** (and optionally its public checksum),
not `calendar-debug.apk`, an unsigned APK, an AAR or any signing files. Application ID
must remain `app.local.calendar`, non-debuggable and signed by the existing pin
in `apps/calendar-app/release-certificate.sha256`. Do not reuse a tag for a different build.

The owner personally downloads/checks the attached APK; comparing its SHA-256 to
the verified local APK is sufficient without reinstalling the phone. Record the
repo URL, release URL, commit/tag, APK version/code/hash and owner's actual
verification result in the task delivery record. Until then S06/S07 are NOT_RUN,
not PASS. Obtainium's tracked repository can then be changed by the owner to
`d-s-i/app-suite`; no Obtainium configuration or installation was tested here.
Future multi-app release selection is a separate decision.

If an installation has a debug certificate, a release cannot update it in place.
Never uninstall/clear data, change `applicationId`, regenerate a key or fall back
to debug signing to make publication appear successful.
