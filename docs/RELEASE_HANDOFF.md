# Stage 03 release handoff

## Current state

- Local candidate target: `2.0.0-beta.5`, Minecraft 26.3, Fabric, Java 25, required Fabric API `0.165.0+26.3`, GPL-3.0-only.
- Source branch is `main`; local Stage 03 commit is `df0884b6437c0d372cdcd23fbab0d70a22b77678`. The GitHub repository `sqwiziiy/echo-anchor` remains private. It was at `f2fe686101249b60ed7941b0b8cfd12be9995f33` while local beta.4 commit `67536ad2b9ea49257163d6968d75b2c0a860515b` was checked at the start. The local Stage 02 and Stage 03 commits are not pushed. SSH push access currently fails with `Permission denied (publickey)`; no release tag was created.
- `.github/workflows/release.yml` is configured for GitHub Release `published` events only. It does not publish from `main` pushes. It rebuilds the release tag, tests/validates it, adds the exact JAR and checksum to that existing release, and conditionally creates an unlisted Modrinth version.
- No Modrinth project ID/token was configured and no Modrinth version was created. `/mod/echo-anchor` is a different author's existing project and must not be used.
- Modrinth's current AI rules require an honest disclosure and do not permit public listing for projects made primarily with generative AI. This project has substantial Codex-assisted code and scripted assets. Keep it unlisted/private as Modrinth permits; initial project creation, AI disclosure, and status approval are still an author-side step.
- The beta.5 JAR is a release candidate until all visual acceptance criteria are satisfied. The daylit screenshots show the isolated head, torso, both arms and legs, but don't verify continuous movement or darkness/cleanup cases. See [the test report](TEST_REPORT_STAGE_03.md). Do not publish this candidate as a fully verified fix yet.

## Handoff checklist

1. Finish local visual evidence and the outstanding production-like server, restart/cooldown and edge-case checks. Keep screenshots in ignored `test-artifacts/`.
2. Review the release candidate and track the source/docs/workflow. Do not track `dist/`, world saves, MCPFabric binaries, credentials or test profile data.
3. After GitHub CLI login is available, push the existing local history to the private GitHub repository using a fast-forward only. Confirm `.github/workflows/release.yml` is on the default branch before publishing any release. Do not force-push.
4. Complete the one-time unlisted Modrinth project setup and configure repository Actions variable `MODRINTH_PROJECT_ID` and secret `MODRINTH_TOKEN` (`VERSION_CREATE`).
5. Only when release QA passes, tag the chosen source commit `v2.0.0-beta.5` and publish it as a GitHub prerelease. The release workflow then builds, validates and attaches assets and creates the same unlisted Modrinth version. Verify the GitHub Actions run and hashes at both destinations.
6. Stop this stage here. Future work may restart development and separately assess 1.21.x backports; no backports were started.

## Existing release conventions

The user's `OP-Trade-Cycling` and `Pour-and-Sip` repositories use `Kira-NT/mc-publish` in GitHub Actions. Their checked-in workflows were configured on pushes to `main` (and, for one, manual dispatch), which differs from Echo Anchor's required release-only event. Echo Anchor keeps the cross-platform GitHub Release → Modrinth pattern, but uses a small official-API publisher because the pipeline must enforce unlisted status and hash-based idempotency. No other repository's project IDs or credentials are reused.
