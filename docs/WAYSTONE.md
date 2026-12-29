# Waystone

The Frontier Waystone is an original stone-and-void-crystal landmark asset intended to become the mod's player travel anchor.

## Crafting

Craft one Waystone at the Frontier Workbench:

- 20 Rock (any stone resource represented by Hytale's generic `Rock` resource type)
- 5 Hytale's vanilla Void Essence
- 1 Iron Bar
- Craft time: 12 seconds

The recipe references Hytale's existing `Ingredient_Void_Essence` item directly. The mod does not register or duplicate this vanilla item.

## Current implementation boundary

- The Waystone block item, original pedestal/crystal model, and native Workbench recipe are registered as assets.
- The item recipe and model references are covered by automated asset tests.
- Persistent waypoint registration, naming, discovery, cross-world/dimension validation, and player teleportation are not implemented in this asset-only slice. The block must not be described as a functional teleport destination until those server systems are implemented and tested on Hytale 0.9.0.
