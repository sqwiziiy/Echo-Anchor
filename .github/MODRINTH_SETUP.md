# Modrinth automatic publishing — one-time setup

Echo Anchor's CI is already set up to publish a **version** on Modrinth using the
**same JAR** attached to a GitHub Release. No recurring manual uploads are needed.
The publishing action does **not** create a brand-new Modrinth **project**:
Modrinth's version-creation API requires an existing project.

## First version on a not-yet-published project

A new Modrinth project is normally in `draft` status and can receive its
first JAR **before** its project page is approved or listed. GitHub CI now
handles this intentionally:

- **Project `draft`, `processing`, or `private`:** create version `draft`. The JAR is
  uploaded but **not publicly available**; neither the project's status nor
  moderation settings are changed.
- **Project `unlisted`:** create version `unlisted` and preserve that status.
- Other statuses are rejected with an explicit message, not silently switched
  to a publicly listed project.

After the first draft version exists, complete the project description and AI
disclosures in Modrinth, then request the allowed **unlisted** visibility
through the site's normal review controls. A draft version does **not**
automatically become unlisted when the project does: review the version's
visibility in your dashboard and publish it as `unlisted` when allowed.
Version edits/status changes require appropriate Modrinth permissions.
The CI script does **not** change an existing draft version's status.

If GitHub Release already succeeded but the original Modrinth step failed
because it required `unlisted` status, run **Actions → Sync Modrinth** with the
existing tag. Do **not** rerun **Release** or create a duplicate GitHub tag.

## One-time steps

1. Create your own Echo Anchor project in [Modrinth](https://modrinth.com/dashboard/projects)
   if you do not already have one. Use an available slug distinct from any
   unrelated `echo-anchor` listing. For this substantially Codex-built mod,
   apply the honest **Contains AI-generated content** disclosure and use
   eventual **unlisted** visibility, consistent with the current
   [Modrinth rules](https://modrinth.com/legal/rules) and
   [AI disclosure guidance](https://support.modrinth.com/en/articles/16551575-disclosure-and-usage-of-ai).
   Modrinth may require an initial version or moderation before the project can
   become unlisted; complete that setup in the site UI. Never claim approval
   until it is granted.
2. Copy your real **project ID or project slug**. On the GitHub repository go to
   **Settings → Secrets and variables → Actions → Variables → New repository variable**,
   and save it under the exact name **`MODRINTH_PROJECT_ID`**.
   Direct link: https://github.com/sqwiziiy/Echo-Anchor/settings/variables/actions
3. Create a Modrinth personal access token in your
   [Modrinth account settings](https://modrinth.com/settings/account).
   It must have **`VERSION_CREATE`** permission for version uploads.
   Treat it as a password. Do **not** paste it into source files, commits,
   workflow YAML, discussions, screenshots or chat.
4. In GitHub **Settings → Secrets and variables → Actions → Secrets → New repository secret**,
   store the token as **`MODRINTH_TOKEN`**.
   Direct link: https://github.com/sqwiziiy/Echo-Anchor/settings/secrets/actions

## Every new beta release

Open [**Actions → Release**](https://github.com/sqwiziiy/Echo-Anchor/actions/workflows/release.yml),
choose **Run workflow** from `main`. The workflow tests/builds the tagged
version, creates a GitHub prerelease and attaches its JAR and SHA256, then calls
`.github/scripts/publish_modrinth.py` to create the **same version** on the
existing **unlisted** Modrinth project. If credentials are absent, it skips
Modrinth. Ordinary pushes to `main` never publish releases.

## Already published GitHub Release before configuring the token?

Adding a GitHub secret does not automatically rerun old workflows, and the
normal `Release` workflow refuses to recreate an existing tag.

Open [**Actions → Sync Modrinth**](https://github.com/sqwiziiy/Echo-Anchor/actions/workflows/modrinth-sync.yml),
choose **Run workflow**, select `main`, and enter the **existing** release tag
(e.g. `v2.0.0-beta.5`). This workflow checks out the matching tag, downloads
the exact release JAR and checksum from GitHub, validates both and syncs to
Modrinth **without creating another tag or GitHub Release**.

Duplicate protection: if Modrinth already has that version with the same
SHA-512 JAR hash, it is skipped; if it has different bytes, publication fails
rather than overwriting the existing version.

The workflow checks project visibility and **refuses** to create a listed
version or change an existing project's visibility. It does not disclose or
log the PAT value. A `403` normally indicates missing permissions or a
project your token cannot manage. A `404` may indicate a wrong project ID
or lack of access. Modrinth moderation and visibility constraints still apply.

## Supported release details

- `v2.0.0-beta.5` → `2.0.0-beta.5` (beta).
- Minecraft **26.3** / **Fabric** / Java **25+**.
- Required Modrinth dependency: **Fabric API**.
- Same JAR on both GitHub and Modrinth, without JEI or MCPFabric.
- Publication has **not** been proven end-to-end until the GitHub Actions run
  succeeds and a real Modrinth version appears.
