# Rezonant resource and processing specification

## Resource identity

Rezonant is an original Frontier Industries resource. It is completely separate from the existing Zinc ore: Zinc keeps its own `Ore_Zinc` / `Ore_Zinc_Stone` assets, green-tinted texture, drops and progression. Rezonant must use its own `Ore_Rezonant` / `Ore_Rezonant_Stone` assets, dedicated dark steel-grey texture, drops and progression. Do not reuse Zinc's texture, item IDs, stone-block asset or drop configuration. Rezonant must not replace or duplicate an existing Hytale crystal. Its visual design follows the vanilla Silver ore silhouette and pixel-art treatment, recolored to dark steel/lead grey with a restrained blue-grey undertone. Use a deep shadow, readable midtone and muted metallic highlight; avoid bright blue, cyan and turquoise. Preserve the Silver template's rock pixels, dimensions, UV layout, pixel boundaries and texel density. The item registration now inherits `Ore_Silver` as its base; the dedicated recolored ore texture and stone-block asset are still pending because the source texture and exact binary asset workflow have not been verified in this environment.

## Distribution and drops

- Zones: 1, 2 and 3.
- Frequency target: comparable to vanilla Copper, not a rare progression ore.
- Vertical distribution target: comparable to Copper's native height bands in each supported zone.
- A mined ore block must yield 1–5 Raw Rezonant, with a uniform inclusive integer roll, plus the normal host stone drop where the verified Hytale drop schema supports it.

The repository does not yet contain a verified 0.9.0 world-generation or random drop-list schema for this custom ore. Therefore the exact zone placement, Copper-equivalent density, and 1–5 drop are explicit acceptance criteria, not claimed as implemented. Do not invent a JSON schema or ship a block that silently drops a fixed amount.

## Mechanical processing

The raw resource is registered as `Frontier_Rezonant_Raw`; the processed material is `Frontier_Rezonant_Powder`.

| Machine | Input | Output | Duration | Minimum power |
|---|---|---|---:|---:|
| Crushing Wheels | 1 Raw Rezonant | 2 Rezonant Powder | 5 s | 10 RPM / 14 Nm |
| Millstone | 2 Raw Rezonant | 3 Rezonant Powder | 7 s | 8 RPM / 10 Nm |

Both recipes use the existing server-authoritative machine processing pipeline. Item IDs are validated against the loaded Hytale registry at startup; unresolved recipes remain disabled rather than producing invalid stacks.

## Crystal Container

The Crystal Container remains a separate feature. Its target recipe is 1 Chest, 10 Any Stone, 10 Plant Fiber and 2 Any Crystal Block. Crystal-specific model textures, the black circled five-point star, Shift-hover preview, and exact 0.9.0 generic ingredient tags remain pending until verified against the installed target assets/API. The native 36-slot container foundation is in the Crystal Container PR.

## Required completion checks

- Add a dedicated Rezonant ore block with an original dark, worn metallic texture.
- Verify and implement zone 1–3 world-generation configuration against Hytale 0.9.0 assets.
- Match Copper distribution bands and density using the target game's actual generation settings.
- Implement and test a uniform 1–5 Raw Rezonant drop.
- Test both processing recipes in a live 0.9.0 server, including power pauses, output blocking and save/reload.
- Complete crystal-specific container variants and confirm native contents persistence in-game.
