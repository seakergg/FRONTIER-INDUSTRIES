# Original machine asset policy

The shared 768×128 RGBA atlas contains six distinct 128×128 material tiles with hard nearest-neighbour pixel edges: forged iron platework, patinated bronze, directional natural oak, subdued rubber drive-belt, stone and mortar, and muted waxed canvas/leather. Each tile has its own surface pattern and restrained material-specific hue range. Three module-specific transparent 64×64 inventory icons are provided for foundation machinery, essence industry, and transport craft.

All models, textures, and icons are original assets. No third-party mod asset is redistributed. CI validates Java code and resource packaging, not in-game rendering or Blockbench editor compatibility.

## Expanded natural industrial palette

The industrial palette is deliberately separate from Hytale's special-material palette. The following 30 shades are approved for ordinary machinery, structural blocks, trims, workshop furniture, and non-magical materials. Use the darker values for recesses and outlines, mid-tones for the main surface, and the lightest values only for restrained edge highlights.

| Material family | Shadow | Deep | Base | Light | Highlight |
|---|---:|---:|---:|---:|---:|
| Forged iron | `#202329` | `#303640` | `#454D57` | `#626B75` | `#89919A` |
| Aged bronze | `#38251D` | `#593A28` | `#805538` | `#A9784F` | `#C69A6B` |
| Warm copper | `#49271F` | `#713B2B` | `#99563A` | `#B87550` | `#D49A70` |
| Natural oak | `#30251D` | `#4B3525` | `#6B4A31` | `#8C6846` | `#B08A60` |
| Stone and mortar | `#343330` | `#504D47` | `#706C62` | `#918B7D` | `#B2AA99` |
| Muted canvas and leather | `#211D1B` | `#38302B` | `#51463D` | `#706052` | `#927D68` |

### Special materials and crystals

Do not recolor Hytale-native special materials, crystals, Void Essence, or other distinctive magical resources to match the industrial palette. Preserve their established Hytale hue, value range, silhouette readability, and visual identity. Their colors are intentional gameplay signals, not ordinary machine paint. Industrial housings around them may use the palette above, but the special material itself must remain visually recognizable as the Hytale material.

### Color restrictions and pixel-art rules

- No neon cyan, electric turquoise, or saturated blue as a default industrial accent.
- Do not apply a global hue shift to the shared atlas or all item icons. Recolor only inspected, clearly industrial regions.
- Keep material families distinct through hue and value, not through glow or excessive saturation.
- Preserve source image dimensions, alpha, atlas tile coordinates, and UV references.
- Use nearest-neighbour pixel edges; never blur, smooth, or resample pixel-art textures.
- Apply hue-shifted shadows and highlights within each family. Avoid pure black outlines and flat single-color fills.
- Hytale-native crystals and special resources are exempt from the industrial color restriction and must retain their vanilla visual language.

## Surface-pattern language

Color is only one part of the material identity. Industrial textures must also use distinct, readable pixel patterns. Do not solve material variety by recoloring one repeated noise pattern.

### Required pattern treatments

- **Forged iron and steel:** broad dark plates, deliberate panel breaks, occasional rivet pairs, short directional grind marks, and sparse edge wear. Keep scratches aligned to the plate surface; avoid uniform diagonal noise.
- **Aged bronze:** cast-metal mottling in large, low-contrast patches, darker oxidation gathered in seams and recesses, narrow polished edges, and occasional hammered facets. Do not use turquoise patina as a default.
- **Warm copper:** visible rolled or hammered bands, alternating broad warm mid-tone regions, small dark oxidation spots, and bright wear only on exposed corners. The pattern must not resemble bronze by simply changing its hue.
- **Natural oak:** long, irregular grain lines following the plank direction, a few darker knots, end-grain marks at cut faces, and clear plank seams. Avoid evenly spaced barcode-like stripes.
- **Stone and mortar:** irregular block faces, sparse mineral flecks, chipped corners, shallow cracks, and varied aggregate sizes. Avoid a regular brick grid unless the model is explicitly brickwork.
- **Canvas and leather:** woven crosshatch for canvas; broad folded creases, stitched borders, and restrained scuffing for leather. Keep these two surface patterns visually distinct.

### Atlas and model consistency

- Give each 128×128 atlas tile a clear primary pattern and a restrained secondary detail. The pattern must remain readable at the in-game block scale.
- Keep seams and directional grain consistent with the corresponding model face orientation and UV mapping.
- Do not place high-contrast detail across tile borders. Keep all wear inside its material tile.
- Use clustered pixels and deliberate shapes rather than random single-pixel noise. Vary cluster size by material: fine grain for metal, broader shapes for wood and stone.
- The Frontier Industries blue atlas tile uses subdued diagonal brushed bands and is an industrial accent surface, not a replacement for any Hytale-native crystal or Void Essence asset. Keep all vanilla crystal, Void Essence, and other special-resource textures unchanged.
- Inventory icons must inherit the same material language as their corresponding block textures; do not add unrelated glow, gradients, or decorative noise.
