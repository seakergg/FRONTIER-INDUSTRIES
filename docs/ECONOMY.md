# Economy Design
## Direction
The economy borrows broad player-driven survival-server patterns popularized by DonutSMP, but FRONTIER INDUSTRIES will use original code, names, UI, and balance rules.
## Core systems
1. **Wallet:** per-player balance and configurable currency display.
2. **Payments:** player-to-player transfers with validation and history.
3. **Auction House:** timed listings, search, configurable listing fees, atomic purchases.
4. **Player Shops:** player-owned buy/sell offers with stock and price controls.
5. **Sell interface:** configurable values for eligible gathered and crafted resources.
6. **Jobs:** rewards for mining, exploration, manufacturing, logistics, and trading milestones.
7. **Wealth leaderboard:** configurable visibility and refresh interval.
8. **Economy controls:** taxes, fees, sinks, transaction limits, and audit tools.
## Balancing safeguards
- No real-money wagering or gambling mechanics.
- No pay-to-win requirement for core progression.
- Avoid unlimited currency creation through repeatable reward loops.
- Every currency mutation has a ledger record and reason.
- Auction/shop settlement must be atomic and protected against duplicate completion.
- Prices and rewards are configurable by server operators.
- Resource values reflect supply, effort, exploration risk, and crafting complexity.
## Relationship to industry
Factories create goods, but advanced blueprints and rare regional inputs remain exploration-gated. Automation has throughput, power, transport, and maintenance constraints so one factory cannot trivialize the economy.
## Implementation status
The economy service supports persistent JSON storage with schema versioning, ordered transaction history, and atomic replacement writes. The Hytale plugin loads it from its dedicated data directory. The /balance command displays a player's wallet, and /pay <player> <amount> transfers credits to an online player. The /eco command provides permission-protected give, take, set, and history subcommands. Permissions are frontierindustries.economy.admin.give, frontierindustries.economy.admin.take, frontierindustries.economy.admin.set, and frontierindustries.economy.admin.history; server operators must grant the required nodes to trusted staff. The history command displays the latest 20 ledger entries. Shops, auctions, jobs, and UI remain planned.
