# Compatibility
## Current target
- Hytale server plugin API
- Java 25
- Gradle with AzureDoom Hytale tooling
- Hytale release patchline dependency (0.+)
The Hytale API and plugin tooling evolve quickly. The first CI run and a local server smoke test are the compatibility checks; configured version ranges alone do not prove compatibility.
## Verification checklist
- [ ] Build against the current release patchline
- [ ] Start a local test server with the plugin installed
- [ ] Confirm plugin discovery and lifecycle callbacks
- [ ] Verify asset-pack loading when assets are introduced
- [ ] Record the exact tested server build in release notes
## Updating the target
When changing patchlines, update hytale_version, patchline, and manifestServerVersion together, then rerun the build and local server smoke test.
