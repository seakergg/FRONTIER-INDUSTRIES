# Machine model quality assurance

This document defines the repeatable validation gates for the 30 Foundation and Essence machine models. The active target is Hytale 0.9.0 pre-release.

## Automated checks

Run the repository build from the project root:

```bash
gradle --no-daemon clean build
```

The machine asset tests verify:

1. Every registered machine item resolves its model, animation, atlas texture and icon.
2. Every animation track targets a named node in its model.
3. Every model node has a non-empty, unique ID across its complete hierarchy.
4. Every model shape has finite, positive X/Y/Z dimensions.
5. Every atlas face offset addresses a 128×128 tile in the 768×128 industrial atlas.
6. Moving detail parts stay parented to the animated pivot that owns their motion.
7. Animation clips have positive duration, sorted keyframes, in-range timestamps and looping tracks.

These checks validate resource structure and references. They do not prove that the rendered result is visually correct in the game.

## Model construction rules

- Keep the existing top-level model roots and named animation pivots stable.
- Parent every rotating, sliding or hinged detail to the moving pivot. Do not animate a fitting independently if it is mechanically fixed to a moving assembly.
- Preserve the existing model-space coordinates when reparenting: subtract the pivot's model-space position from the child's position.
- Keep fixed frames, feet, guards and pipe fittings under the static machine root.
- Do not add a support stand to the Waterwheel. It is a standalone rotor asset.
- Use distinct geometry per machine; avoid copying one generic detail cluster across unrelated machines.
- Keep fasteners, seams and bevels readable at normal block placement distance. Do not rely on tiny details that disappear at gameplay scale.
- Avoid coplanar decorative surfaces and overlapping faces that can cause z-fighting.
- Keep the atlas layout and texture dimensions stable unless every affected model UV is updated in the same change.

## Supporting machine and assembly assets

The machine quality pass also covers the reusable workshop and transmission components that make the 30 machines connect into one system:

| Asset | Added detail |
|---|---|
| Shaft X | Outer collar bands, keyed ridge and four radial fasteners |
| Shaft Y | Outer collar bands, vertical key ridge and four radial fasteners |
| Shaft Z | Outer collar bands, axial key ridge and four radial fasteners |
| Shaft Coupling | Hub face plate, four hub bolts and three axis-specific split bands |
| Frontier Workbench | Four tabletop edge trims, vise handle/grips, tool-board braces and apron bolts |
| Chunk Loader | Four base bolts, four top-rim pieces, core guard bars and housing panel seams |

These are support/assembly assets in addition to the 30 primary machine models. The shaft segments remain visually distinct by axis while sharing a consistent forged-metal language.
## Material rules

- Ordinary machinery uses the restrained forged-iron, bronze, copper, oak, stone and muted leather/canvas palettes defined in ASSETS.md.
- Use material-specific pixel patterns, not a single noise texture recolored for each material.
- Keep shadows broad and readable, use hue-shifted midtones, and reserve bright pixels for small edge highlights.
- Keep pixel edges crisp with nearest-neighbour sampling.
- Do not recolor Hytale-native crystals, Void Essence or other special resources. Industrial housings may be recolored independently.
- Neon cyan and electric turquoise are not default industrial accents.

## In-game visual verification matrix

For each machine, verify the following in a clean Hytale 0.9.0 pre-release client:

| Check | Acceptance condition |
|---|---|
| Placement | Model appears in the intended block cell and correct orientation |
| Silhouette | Main machine shape is readable from front, side and three-quarter views |
| Scale | No major component clips outside the intended block footprint without design intent |
| Pivot | Rotating/sliding/hinged details move around the intended mechanical axis |
| Loop | Animation returns seamlessly to its starting pose |
| UV | No stretched, mirrored, missing or incorrectly tiled atlas faces |
| Materials | Iron, bronze, copper, wood, stone and special essence remain visually distinct |
| Lighting | No excessive gloss, washed-out highlights or unintended glow |
| Collision | Interaction and player movement are not obstructed by invisible oversized bounds |
| Runtime | Powered machines animate only when the runtime state permits it |

## Current pass boundaries

- Pass 01 adds machine-specific fittings and geometry to all 30 Foundation and Essence models.
- Pass 02 aligns moving detail parts with their existing animation pivots and adds automated hierarchy, dimension and atlas-offset tests.
- A successful automated build is necessary but not sufficient for release. Actual Hytale 0.9.0 rendering and runtime checks remain a separate gate.
