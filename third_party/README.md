# Third-party components

Map+ is designed around two upstream projects with separate runtime roles:

| Component | Role | Upstream |
|---|---|---|
| BetterMap | Server-side persistent exploration for the vanilla map | https://github.com/ninesliced/Hytale-BetterMap |
| Hytale Horizon | Native client-side distant terrain rendering | https://github.com/Lizantros/Hytale_Horizon |

They are intentionally not combined into one JAR: one runs on the server and the other hooks the game client graphics layer.

## Redistribution and compatibility

- Hytale Horizon is MIT-licensed. Preserve its upstream copyright and license notice in any redistribution.
- BetterMap's LICENSE was not available at the inspected repository path. Do not vendor or redistribute its source until the project's applicable license is verified.
- The inspected BetterMap README targets Hytale Server API 0.8.x and explicitly excludes 0.9.0. Porting and compatibility tests are required before using it with the current FRONTIER INDUSTRIES target.
- Keep upstream source changes isolated and document the exact upstream revision used.
