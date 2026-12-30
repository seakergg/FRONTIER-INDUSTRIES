# Rezonant resource and processing specification

## Resource identity

Rezonant is an original Frontier Industries resource, separate from Zinc. Zinc keeps its own `Ore_Zinc` / `Ore_Zinc_Stone` assets, green-tinted texture, drops and progression. Rezonant uses its own `Ore_Rezonant` / `Ore_Rezonant_Stone` assets, dedicated dark steel-grey texture, drops and progression. Do not reuse Zinc's texture, item IDs, stone-block asset or drop configuration. Rezonant does not replace Copper and does not inherit Copper's generation configuration.

The ore texture is a dedicated 32×32 pixel-art asset. It uses a Silver-inspired sparse ore treatment with dark steel/lead-grey stone and restrained blue-grey metallic flecks. It is not a recolored Zinc asset and avoids bright blue, cyan and turquoise. The block uses the shared vanilla large-ore model while retaining its own texture, item identity, particle color and drop table.

## Distribution and drops

- Zones: 1, 2 and 3.
- Abundance target: comparable to vanilla Copper overall, without copying Copper's placement configuration.
- Placement must be independent from Copper: use a Rezonant-specific generation rule and independent density/noise seed or mask; never inherit, overwrite, replace, or edit Copper's generation asset.
- Rezonant must use a distinct vertical band from Copper in each supported zone. The bands must not overlap.
- Keep Rezonant restricted to zones 1, 2 and 3.
- A mined Rezonant ore block drops 1–5 `Frontier_Rezonant_Raw` using the native inclusive random quantity fields, plus one `Rock_Stone_Cobble`.

The 0.9.0 drop item schema supports `QuantityMin` and `QuantityMax` on a Single drop entry. The ore block now uses those fields for a uniform inclusive 1–5 Raw Rezonant roll. The native block asset and drop configuration are added; zone placement, Copper-independent density and non-overlapping Y bands remain pending inspection of the exact 0.9.0 world-generation assets.

## Mechanical processing

The raw resource is registered as `Frontier_Rezonant_Raw`; the processed material is `Frontier_Rezonant_Powder`.

| Machine | Input | Output | Duration | Minimum power |
|---|---|---|---:|---:|
| Crushing Wheels | 1 Raw Rezonant | 2 Rezonant Powder | 5 s | 10 RPM / 14 Nm |
| Millstone | 2 Raw Rezonant | 3 Rezonant Powder | 7 s | 8 RPM / 10 Nm |

Both recipes use the existing server-authoritative machine processing pipeline.

## Crystal Container

The Crystal Container uses Hytale's native `ItemContainerBlock` with 36 slots. The target recipe is 1 Chest, 10 Any Stone, 10 Plant Fiber and 2 Any Crystal Block. Crystal-specific model textures, the black circled five-point star, Shift-hover preview, and exact 0.9.0 generic ingredient tags remain pending until verified against vanilla assets/API.

## Remaining validation

- Inspect the exact 0.9.0 zone, biome and density assets and implement a Rezonant-only placement rule with non-overlapping vertical bands.
- Measure/test Copper-comparable abundance without editing or replacing Copper.
- Validate Rezonant ore generation in a fresh 0.9.0 world.
- Test both processing recipes in a live server, including power pauses, output blocking and save/reload.
- Complete Crystal Container recipe, crystal variants and UI behavior; validate native contents persistence in-game.
