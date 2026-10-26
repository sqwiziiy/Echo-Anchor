# Releasing Echo Anchor

This repository publishes from a **published GitHub Release**. A push to `main` does not publish. The repository currently remains private; a GitHub Release in it is visible only to people who can access that repository.

## One-time setup

1. Create or select the Echo Anchor Modrinth project under the author's account. The existing `/mod/echo-anchor` slug belongs to a different mod. Choose a distinct available slug. This codebase was substantially produced with Codex assistance, so disclose AI-generated content truthfully and use an **unlisted** project status only if Modrinth permits it. Modrinth's [Content Rules](https://modrinth.com/legal/rules) and [AI disclosure guidance](https://support.modrinth.com/en/articles/16551575-disclosure-and-usage-of-ai) prohibit misrepresenting or bypassing disclosure. Do not select public/listed visibility to work around review. Leave the project icon/gallery empty unless the author has suitable non-AI images; actual unaltered game captures may be considered after checking current policy.
2. In the Echo Anchor GitHub repository, add the confirmed project's ID as the Actions variable `MODRINTH_PROJECT_ID`.
3. Add a repository Actions secret `MODRINTH_TOKEN` authorized for `VERSION_CREATE` on that project. Never put the value in the repository, logs, prompts, or issue comments.
4. The workflow checks that the configured project's API status is `unlisted`. It requests each new version as unlisted, and stops on project status, duplicate-version, permissions, or policy errors. It never creates a project or changes project visibility.

The Modrinth slug and project ID have not been selected or configured for this beta. No token is stored here. Until these one-time steps are complete, the workflow attaches the verified artifacts to GitHub and reports Modrinth as skipped; it does not create a public Modrinth page.

## Every future release

1. Update `mod_version` in `gradle.properties` and the matching release notes. Run `./gradlew clean test build stageJar` and `python3 tools/assets/validate_assets.py`; commit and push the release commit to `main`.
2. Create tag `vX.Y.Z` or `vX.Y.Z-beta.N` on that commit. Publish a GitHub Release using that tag (mark a beta as a prerelease). Do not add a separate `push: tags` publisher.
3. The `Release` GitHub Actions workflow checks out that tag, builds and tests it with Java 25, validates assets, version/tag/prerelease consistency and the single runtime JAR, then attaches the same JAR and SHA-256 file to the existing GitHub Release. If the permitted unlisted Modrinth project and secret exist, it automatically uploads the same bytes there as a version with Fabric, Minecraft 26.3, Fabric API required, and beta/release channel metadata.
4. Confirm the run, GitHub assets and (when configured) Modrinth version and SHA-512. Do not manually upload each Modrinth version. Existing same-name GitHub assets and Modrinth versions are skipped only when their binary hash matches; a mismatch fails rather than overwriting a published file.

## Troubleshooting

- **Build, test, asset or version check fails:** the job stops before uploading. Fix the tagged source or metadata, then publish a corrected new version/tag; don't replace bytes behind a published version.
- **GitHub release asset mismatch:** the job refuses to replace an existing same-name asset. Investigate the release/tag and use a new version rather than deleting or silently replacing a published binary.
- **Modrinth 401/403:** check the secret is set for this repository, token is valid, has `VERSION_CREATE`, and is authorized for the configured project. Never print the token while diagnosing.
- **Modrinth project status is not `unlisted`:** stop and resolve status/eligibility through Modrinth's approved author workflow. Automation intentionally refuses listed/public projects.
- **Duplicate Modrinth version:** an identical SHA-512 is an idempotent no-op; different bytes are a hard error. Publish a new version number for changed binaries.
- **Private repository/Actions costs:** check the owner's current GitHub plan, private-repository Actions minutes/storage and billing settings before relying on repeated CI runs. No cost/quota is assumed by this repository.

This automation uses `release.published` as its only trigger. It follows the user's other projects' GitHub Release → `mc-publish` convention, while this repository's version creator uses the [official Modrinth create-version API](https://docs.modrinth.com/api/operations/createversion/) so it can request and verify unlisted status instead of relying on an action with no documented unlisted-status input. The API's create-version operation requires an existing project and the `VERSION_CREATE` authorization scope. The workflow is configured locally but has not run in GitHub Actions or completed a Modrinth upload.
