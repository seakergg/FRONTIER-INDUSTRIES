# CurseForge Publishing

## Current project configuration

- Game: Hytale
- Project class: Mods
- Project ID: `1915489`
- Plugin artifact: the Gradle-built `.jar` from `build/libs/`
- Hytale compatibility declared by the manifest: `>=0.9.0-pre <0.10.0`
- Java toolchain: Java 27, matching the main build workflow and `gradle.properties`

The project ID is stored in `gradle.properties` and is also the fallback in the publishing workflow. A repository variable named `CURSEFORGE_PROJECT_ID` may override it.

## What the publishing workflow does

The workflow is `.github/workflows/curseforge-publish.yml`. It can be started by either:

- Publishing a GitHub Release. A normal release is submitted as a CurseForge `release`; a GitHub prerelease is submitted as `beta`.
- Manually running **Actions → Publish to CurseForge → Run workflow**. Choose `beta` for the current pre-release series or `release` for a stable release, and enter release notes.

The workflow checks credentials first, rebuilds and tests the plugin, then uploads the JAR to the official CurseForge project upload endpoint. Missing credentials now fail the workflow explicitly; they no longer produce a misleading successful build with a skipped upload.

A successful API response means CurseForge accepted the file for processing. It does not mean the file is already public: moderation must still approve it. For Hytale plugins, CurseForge's publishing guide specifies the **Mods** class and a JAR upload.

## Required one-time credential setup

A repository owner or maintainer must configure the upload token:

1. Open the CurseForge author dashboard and create or open the Hytale project.
2. Confirm that its project ID is `1915489`.
3. Create an API token in the CurseForge account.
4. In the GitHub repository, open **Settings → Secrets and variables → Actions**.
5. Add a repository **secret** named `CURSEFORGE_API_TOKEN` with that token as its value.
6. Optionally add a repository **variable** named `CURSEFORGE_PROJECT_ID` with value `1915489`.

Never commit the token, paste it into source files, or place it in a workflow variable. The token must remain a GitHub Actions secret.

## Current publication status

The repository has a working build pipeline and a configured upload workflow, but a public CurseForge release is not confirmed until the upload workflow completes successfully and the file passes CurseForge moderation. Do not mark the mod as published based only on a successful GitHub build.

## Official references

- [Hytale publishing guide](https://hytalemodding.dev/en/docs/publishing/curseforge)
- [CurseForge Hytale modding](https://support.curseforge.com/support/solutions/articles/9000273178-hytale-modding)
- [CurseForge upload API](https://support.curseforge.com/support/solutions/articles/9000197321)
- [Creating and submitting a project](https://support.curseforge.com/support/solutions/articles/9000197241)
