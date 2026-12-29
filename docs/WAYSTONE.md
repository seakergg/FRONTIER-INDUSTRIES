# Waystone

The Frontier Waystone is an original stone-and-void-crystal landmark asset intended to become the mod's player travel anchor.

## Crafting

Craft one Waystone at the Frontier Workbench:

- 20 Rock (any stone resource represented by Hytale's generic `Rock` resource type)
- 5 Frontier Void Essence
- 1 Iron Bar
- Craft time: 12 seconds

`Frontier_Void_Essence` is the condensed item ingredient. It is distinct from the existing `Fluid_Void_Essence` fluid identity; native SimpleCrafting recipes consume inventory items, not fluid stored inside machine tanks.

## Current implementation boundary

- The Waystone block item, original pedestal/crystal model, and native Workbench recipe are registered as assets.
- The item recipe and model references are covered by automated asset tests.
- Persistent waypoint registration, naming, discovery, cross-world/dimension validation, and player teleportation are not implemented in this asset-only slice. The block must not be described as a functional teleport destination until those server systems are implemented and tested on Hytale 0.9.0.
