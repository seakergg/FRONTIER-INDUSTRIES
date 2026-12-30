# Frontier Industries — Structures and Creatures

## Factory ruins

Three original factory prefab variants are registered:
- Small workshop: compact ruined shell and exposed machine line.
- Medium processing plant: larger production floor and industrial machinery.
- Large factory complex: broad multi-bay ruin with a more extensive machine layout.

## Kobold / Goblin scrap dungeon

`Kobold_Scrap_Dungeon.prefab.json` is the architecture for a multi-room underground scrap ruin. The worldgen assignments include both a kobold-themed placement and a Goblin Chapter-I themed variant. The latter uses Hytale's existing Goblin encounter assets rather than copying their models or textures. NPC placements and loot are separate from the block prefab so they can be tuned without rebuilding the structure.

## Rezonant Wisp

The Rezonant Wisp has an original 3D model and 128×128 pixel texture. Its model retains the Spark Living rig's node names so the inherited floating-creature animation set remains compatible. The model and texture are Frontier Industries assets; the existing role and drop profile remain separate.

## World generation and validation

Prefab placements are connected through the current repository's HytaleGenerator assignment/biome graph. Because Hytale's newer typed WorldGen asset system supersedes legacy generator JSON in newer builds, this wiring must be checked against the exact target server build before claiming compatibility. CI validates JSON wiring and prefab coordinates; fresh-world in-game placement, encounter loading and NPC animation still require runtime testing.


## Kobold Sentry

The dungeon prefab now carries three spawn-marker entities linked to `Frontier_Kobold_Dungeon`. The original `Frontier_Kobold_Sentry` has a custom BlockyModel and 64×64 pixel-art texture, a server model definition, a hostile NPC role with a movement profile, and a dedicated dungeon beacon. It is a Frontier-owned creature, not a copied Goblin model. Its encounter behavior and fresh-world spawn behavior still require in-game validation.
