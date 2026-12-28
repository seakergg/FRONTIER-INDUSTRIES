# FRONTIER INDUSTRIES

A Hytale expansion focused on balanced industrial automation, exploration, settlements, multiplayer cooperation, and a player-driven economy.

**Project version:** 0.1.0  
**Status:** Early development / pre-release

## Design pillars

- **Automation:** mechanical power, shafts, gears, conveyors, processing machines, and production lines.
- **Exploration:** biome-specific resources, ruins, expeditions, discoveries, and machine blueprints.
- **Economy:** player balances, a player marketplace, auctions, shops, jobs, and a transparent wealth leaderboard.
- **Research:** a technology tree that unlocks new production capabilities.
- **Settlements:** industrial sites, warehouses, logistics networks, and shared infrastructure.
- **Multiplayer:** server-authoritative machine state, shared factories, permissions, and trading.

Automation must not replace exploration. Advanced production depends on discoveries, rare regional materials, and blueprints found in the world.

## Economy design

The economy takes inspiration from the player-driven server economy popularized by DonutSMP, while being designed as an original, configurable system for FRONTIER INDUSTRIES:

- Player balances and auditable transactions
- Player-to-player transfers
- Auction house with listing fees and configurable limits
- Player-owned shops and buy/sell orders
- Sell interfaces for eligible resources and crafted goods
- Jobs and progression rewards for mining, exploration, manufacturing, and trading
- Wealth leaderboard (Baltop-style)
- Configurable taxes, sinks, and anti-inflation controls

The economy is intended as a gameplay trading system, not real-money wagering or gambling. Prices, fees, limits, and rewards will be configurable and balanced for each server.

## Technology

The plugin uses Java 25 and Gradle, following the current Hytale plugin template and Hytale Gradle tooling. Asset packs will be added alongside server-side plugin logic where needed.

## Build

Requires Java 25. Once the Gradle environment is configured:

```bash
gradle build
```

The packaged plugin JAR is written to `build/libs/`.

## Documentation

- [Roadmap](docs/ROADMAP.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Economy design](docs/ECONOMY.md)
- [Compatibility](docs/COMPATIBILITY.md)

## Development status

The first milestone establishes the project structure, plugin entry point, economy domain foundation, documentation, and CI. Gameplay systems are added incrementally and will be marked as implemented only after they are built and tested.

## License

No license has been selected yet. All rights remain with the project owner until a license is added.
