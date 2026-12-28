# Asset Pack Content

## Industrial material set

The Hytale asset pack contains original FRONTIER INDUSTRIES geometry and textures. It does not redistribute Create assets or Minecraft-specific code.

- **Zinc Ore** inherits the vanilla iron ore item definition and uses a separate green mineral overlay.
- **Zinc Ore Stone** follows the iron-ore-stone block pattern and drops Zinc Ore plus stone cobble.
- **Industrial Basin** now uses an original shallow-vat silhouette, not the vanilla cauldron mesh. Its rim, body, inner well, braces, and drain have separate material regions and a defined static hierarchy.
- **Waterwheel**, **Gear Housing**, **Mechanical Press**, and **Conveyor Belt** each have original blockymodel geometry, named mechanical pivots, a dedicated 64×64 inventory icon, and a shared industrial material atlas.

## Shared atlas and pixel rules

Common/BlockTextures/FrontierIndustries/Industrial_Atlas.png is a 512×128 RGBA atlas with four 128×128 tiles:
- X=0: forged iron
- X=128: patina bronze
- X=256: raw oak
- X=384: rubber/leather

The target density is 2 texels per model unit (32 model units = one block). Use nearest-neighbour scaling only. The palette is:
- Forged iron: base #3B4048, shadow #23262E, highlight #59616B
- Patina bronze: base #9E6B43, shadow #663E2A, highlight #C99563
- Raw oak: base #7A5638, shadow #4D3222, highlight #A17750
- Rubber/leather: base #2E292B, shadow #1A1619, highlight #4A4142

## Basin design decision

The original vanilla cauldron texture atlas is not part of this repository, and reusing a vanilla model with a guessed atlas would break UV mapping. Instead of copying or guessing that asset, the Basin has an original model and its own material regions in the shared atlas. Its proportions remain a compact, open-topped processing vat.

## Model authoring and validation boundary

Models use the Hytale blockymodel node hierarchy with named pivot nodes. Geometry is built from cuboids; rotating or sliding parts are children of their pivot nodes. The kinetic Java graph is implemented and unit-tested, but Hytale-side world placement, water-flow sampling, item transport, press recipes, and animation playback still require runtime integration and an in-game validation pass.
