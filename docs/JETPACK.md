# Frontier Jetpack

## Design

The Frontier Jetpack is chest-slot equipment, not a rideable vehicle. Its original Blockymodel has a reinforced back harness, twin forged-metal canisters, paired lower nozzles, and a central control valve. It uses the mod's existing industrial material atlas and the shared forged-iron / bronze palette.

## Flight model

- Fuel capacity: 100 units.
- Powered thrust consumption: 10 units per second.
- Nominal vertical acceleration: 8 game-units per second squared.
- Fuel is consumed only while the player is equipped and actively requesting thrust.
- Releasing thrust consumes no fuel.
- A server tick gap is capped to 0.25 seconds for fuel accounting to prevent a long pause from draining the whole tank.
- Refueling is bounded by the tank capacity.

## Implementation boundary

The item asset declares the chest armor slot and one extra jump. The Java controller implements and tests fuel accounting and thrust state independently. It does not yet apply continuous movement to a live Hytale player: the exact player-input binding, equipped-armor lookup, and client-synchronized movement path must be integrated and tested against the current 0.8.3 server API before the jetpack can be called fully functional in-game. The controller's acceleration is an output for that adapter, not a direct physics mutation.
