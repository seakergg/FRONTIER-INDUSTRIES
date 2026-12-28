# Roadmap
## 0.1.0 — Foundation
- [x] Repository and project identity
- [x] Java 25 / Gradle Hytale plugin scaffold
- [x] Plugin entry point
- [x] In-memory economy ledger prototype and unit tests
- [x] Architecture, economy, and compatibility documentation
- [x] CI workflow
- [ ] Verify CI against the current Hytale patchline
- [x] Enable Hytale asset-pack packaging
- [x] Add persistent player data
## 0.2.0 — Economy MVP
- [x] Persistent balances and transaction history (atomic JSON file store; schema v2)
- [x] Load economy data from the Hytale plugin data directory during setup
- [x] /balance wallet command
- [x] /pay <player> <amount> online-player transfer command
- [x] Permission-protected /eco give, /eco take, and /eco set admin commands
- [x] /eco history transaction audit command
- [x] Configurable currency label and transfer/admin amount limits
- [x] Configurable one-time first-join starting balance with reconnect protection
- [ ] Transfer fees and configurable economy sinks
- [x] Add Zinc Ore by inheriting the vanilla iron ore and stone-ore assets
- [x] Add an original Industrial Basin model and texture mapping
- [x] Replace the cauldron inheritance with the original Basin model and shared palette
- [ ] Add functional basin processing behavior
- [ ] Verify permission assignment and command behavior on a running Hytale server
## 0.3.0 — Player marketplace
- [ ] Player-owned shops and buy/sell offers
- [ ] Auction listings, expiry, search, and atomic purchases
- [ ] Listing fees, transaction tax, and wealth leaderboard
- [ ] Duplicate-settlement protections
## 0.4.0 — Jobs and resource economy
- [ ] Mining, exploration, manufacturing, and trading jobs
- [ ] Configurable sell values for eligible resources
- [ ] Inflation controls and economy metrics
## 0.5.0 — Mechanical automation
- [x] Shared kinetic graph with RPM, torque, direction, ratios, efficiency, and overload handling
- [x] Original waterwheel, gear housing, mechanical press, and conveyor model hierarchies
- [x] Shared industrial palette atlas and per-machine inventory icons
- [ ] Hytale world placement and block-state integration
- [ ] Water-flow sampling and waterwheel output calculation
- [ ] Shafts, gears, and mechanical power network runtime integration
- [ ] Conveyor item transport and belt animation
- [ ] Mechanical press recipes, basin processing, and machine inventory system
## 0.6.0 — Exploration and research
- [ ] Region-specific resources, ruins, and blueprints
- [ ] Research stations and technology tiers
## 0.7.0 — Settlements and multiplayer
- [ ] Industrial plots, shared storage, and permissions
- [ ] Shared factories and logistics
- [ ] Multiplayer synchronization and performance tests
## 1.0.0 — Release candidate
- [ ] Compatibility matrix, persistence migrations, profiling
- [ ] Admin/player guides, release packaging, and checksums
