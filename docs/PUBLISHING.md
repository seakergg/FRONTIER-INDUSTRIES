# CurseForge Publishing

## What the automation does

A published GitHub Release triggers `.github/workflows/curseforge-publish.yml`. The workflow rebuilds and tests the plugin, then uploads the resulting JAR through the official CurseForge project upload endpoint.

- GitHub prereleases are submitted as CurseForge `alpha` files.
- Normal GitHub releases are submitted as CurseForge `release` files.
- The GitHub release body becomes the CurseForge changelog.
- CurseForge moderation still applies. Uploading does not bypass review or guarantee immediate publication.
- If credentials are not configured, the workflow builds successfully and skips the upload.

## One-time setup

1. Create a Hytale project in the CurseForge author dashboard and complete its project details.
2. Copy the numeric project ID shown on the project page.
3. Create an API token in your CurseForge account's API Tokens page.
4. In the GitHub repository, open **Settings → Secrets and variables → Actions**.
5. Add a repository **variable** named `CURSEFORGE_PROJECT_ID` containing the numeric project ID.
6. Add a repository **secret** named `CURSEFORGE_API_TOKEN` containing the API token.

Never commit the token, paste it into source files, or place it in a workflow variable.

## Release process

Publish a GitHub Release after the build is ready. The workflow rebuilds the exact release commit and submits its plugin JAR to CurseForge. Monitor the workflow run and the CurseForge author dashboard for the review result.

Supported version metadata is intentionally not guessed. Set Hytale compatibility versions in the CurseForge project/file submission settings when the matching version identifiers are confirmed.

## Official references

- CurseForge Upload API: https://support.curseforge.com/support/solutions/articles/9000197321
- Creating and submitting a project: https://support.curseforge.com/support/solutions/articles/9000197241-creating-and-submitting-a-project
- Hytale modding on CurseForge: https://support.curseforge.com/support/solutions/articles/9000273178-hytale-modding
