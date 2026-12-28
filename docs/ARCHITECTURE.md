# Architecture
## Goals
FRONTIER INDUSTRIES is a server-authoritative Hytale plugin with optional asset-pack content. Valuable state such as inventories, machine ownership, and currency must be validated on the server.
## Layers
- **Plugin bootstrap:** Hytale lifecycle, command and event registration.
- **Domain:** Java-only rules for economy, recipes, research, and logistics.
- **Application services:** coordinate domain operations with player actions and server events.
- **Persistence:** versioned storage adapters for balances, listings, machines, research, and settlements.
- **Content assets:** supported Hytale asset-pack formats for blocks, items, icons, models, and UI.
## Economy boundaries
Client-provided prices and balances are never trusted. Transfers, purchases, auctions, and shop transactions are validated and committed server-side. Every balance mutation has a ledger entry.
## Multiplayer
Use stable player/listing identifiers, atomic settlement, idempotency protections, and server-authoritative state. Do not trust client claims about value or ownership.
## Persistence
The 0.1.0 economy service is an in-memory prototype only. Persistent storage, schema versioning, crash recovery, and migrations are required before live-server use.
## Extensibility
Prices, fees, job rewards, recipes, research costs, and progression gates must be configurable.
