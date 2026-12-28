# Asset Pack Content

## Initial industrial assets

The plugin now includes an Hytale asset pack.

- **Zinc Ore** inherits the vanilla iron ore item definition.
- **Zinc Ore Stone** inherits the vanilla iron ore stone pattern, uses a dedicated green mineral overlay, and drops Zinc Ore plus stone cobble.
- **Industrial Basin** inherits the vanilla `Alchemy_Cauldron` item and model as the initial visual base.

The zinc overlay is a crisp 32×32 RGBA pixel texture. Its inventory icon is a separate 64×64 pixel-art PNG.

## Basin texture limitation

The vanilla cauldron model and texture paths are `Blocks/Miscellaneous/Cauldron.blockymodel` and `Blocks/Miscellaneous/Cauldron_Texture.png`. The current asset definition inherits that known-good model/UV mapping. A faithful basin recolor requires the exact vanilla cauldron texture atlas so its UV regions can be recolored without guessing. The texture atlas is not included in this repository; the basin therefore keeps the inherited vanilla texture in this first asset pass. The next asset pass should recolor the original atlas while preserving its UV layout.

## Licensing and implementation boundary

Create's Java source is MIT-licensed, but its `src/main/resources/assets/` content is All Rights Reserved. Its Minecraft implementation is also not a drop-in Hytale plugin. FRONTIER INDUSTRIES uses Create as a mechanical-design reference only; it does not redistribute Create assets or Minecraft-specific code.
