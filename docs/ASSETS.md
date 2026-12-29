# Original machine asset policy

The shared 768×128 RGBA atlas contains six distinct 128×128 material tiles with hard nearest-neighbour pixel edges. Each material has its own surface language: machined iron seams and rivet rhythm, patinated bronze bands, directional oak grain, woven rubber/leather, faceted essence glow, and waxed-canvas weave. Three module-specific transparent 64×64 inventory icons are provided for foundation machinery, essence industry, and transport craft.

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
