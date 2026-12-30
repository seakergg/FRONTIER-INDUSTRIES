# Map+ integration

**Status:** integration work started; upstream compatibility and runtime integration are not yet verified.

FRONTIER INDUSTRIES Map+ is a two-part feature set because the two upstream projects operate on different sides of Hytale:

1. **Persistent vanilla map (server plugin):** based on the behavior in [Hytale BetterMap](https://github.com/ninesliced/Hytale-BetterMap). It records explored map regions per player and world so the vanilla map opened with `M` keeps previously visited areas visible. It must not replace the vanilla map screen or introduce a competing map UI.
2. **Distant terrain (native client component):** based on [Hytale Horizon](https://github.com/Lizantros/Hytale_Horizon). It renders terrain already observed by the client beyond the normal view distance. It is a client-side native graphics hook, not a Hytale server plugin.

## Required player experience

- Pressing `M` continues to open the vanilla Hytale map.
- Previously explored areas remain revealed after reconnects and restarts.
- The player position remains visible on the vanilla map so the player can orient toward home.
- Exploration data is isolated by world and player; no cross-world map leakage.
- Distant terrain is rendered only from terrain the client has already observed. It must not reveal unexplored areas.
- The map persistence component must not require the Horizon client component, and Horizon must still work without the server plugin.

## Compatibility findings

- BetterMap's current README says it targets Hytale Server API `0.8.0` and supports `>=0.8.0 <0.9.0`. FRONTIER INDUSTRIES is being developed against a newer API line, so its server plugin cannot be copied in unchanged. Port it only after checking every API call against the current official server API.
- Horizon is a native SDL/OpenGL client component. It cannot be registered as a Java server plugin or shaded into the FRONTIER INDUSTRIES server JAR. Keep it as a separate client-side deliverable with its upstream MIT notice.
- Horizon's own README reports that real-game testing is incomplete on Windows and macOS; Linux has been tried. Do not mark those platforms verified without actual game tests.
- BetterMap's repository did not expose a LICENSE file at the inspected path. Do not copy or redistribute its source until its applicable license is confirmed. A link/reference is safe; source vendoring is blocked pending license verification.

## Integration phases

### Phase 1 — source and API audit
- Pin upstream revisions and record their licenses.
- Audit BetterMap's persistence model, map discovery event handling, and vanilla map compatibility.
- Audit Horizon's platform hooks, build requirements, cache format, and install/uninstall behavior.
- Confirm the current Hytale client/server version and supported modding entry points.

### Phase 2 — persistent map port
- Port only the exploration persistence behavior into a dedicated server-side Map+ module.
- Store explored cells in bounded, versioned per-world/per-player files.
- Batch writes and use atomic replacement; never write on every movement tick.
- Preserve vanilla map discovery and rendering. Do not inject a replacement map UI.
- Add migration, corruption recovery, and multiplayer isolation tests.

### Phase 3 — distant terrain client package
- Keep Horizon in its own native client package and build pipeline.
- Preserve upstream notices and its separate installation/uninstallation path.
- Do not bundle NVIDIA components by default.
- Verify each supported OS against a real Hytale client before publishing.

### Phase 4 — combined release
- Publish a server package for persistent vanilla map exploration and a separate client package for distant terrain.
- Document that both parts are optional and independently configurable.
- Test the exact combination on a clean server and client.

## Acceptance tests

- Explore a region, leave it, reconnect, and confirm the vanilla `M` map still shows it.
- Restart the server and confirm exploration remains.
- Join a second world and confirm its map starts independently.
- Join as another player and confirm private exploration is not leaked.
- Confirm the vanilla player marker continues to update.
- Confirm Horizon draws only previously observed terrain and does not request or reveal unknown chunks.
- Confirm disabling either component does not break the other.
- Run automated tests and real-client smoke tests before claiming release readiness.

## Upstream references

- BetterMap: https://github.com/ninesliced/Hytale-BetterMap
- Horizon: https://github.com/Lizantros/Hytale_Horizon
- Horizon architecture: https://github.com/Lizantros/Hytale_Horizon/blob/main/ARCHITECTURE.md
- Horizon license: https://github.com/Lizantros/Hytale_Horizon/blob/main/LICENSE
