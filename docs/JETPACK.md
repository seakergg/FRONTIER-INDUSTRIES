# Frontier Jetpack

## Equipment

The Frontier Jetpack is a chest-slot armor item with an original twin-canister model. It grants one extra jump and uses the player's standard Hytale flight controls while equipped.

## Runtime behavior

- The runtime scans the player's armor inventory for `Equipment_Jetpack`.
- When the item is equipped and the player's default game-mode settings do not already allow flight, the system temporarily changes `MovementManager` settings to `FlyMode.Allowed`.
- The runtime sets a bounded horizontal flight speed of 5 and vertical flight speed of 8. The update is sent through the player's `PlayerRef` packet handler so the client receives the same movement settings.
- Fuel is stored as `FrontierJetpackFuel` metadata on the equipped armor ItemStack. A new jetpack starts with 100 units.
- Fuel is consumed at 10 units per second only while the player is in the Hytale `flying` movement state. Merely wearing the jetpack does not drain fuel.
- Fuel metadata is persisted every 0.25 seconds, and the controller caps a single tick's accounted delta at 0.25 seconds to prevent large server pauses from draining the entire tank.
- At zero fuel, the runtime disables the jetpack-provided flight permission.
- When the item is unequipped, the runtime restores the player's default movement settings.
- Players whose default game mode already allows or forces flight are left unchanged; their existing game-mode movement permissions are not overridden and the jetpack does not drain fuel for that pre-existing flight.

## Current limitations

- No refueling item or charging station is implemented yet.
- The item has no dedicated fuel gauge HUD; fuel is stored in item metadata.
- Actual takeoff, flight control, replication, and landing behavior must still be checked on a live Hytale server/client. CI validates API compilation and controller logic, not in-game movement feel.


## Art assets

The chest item uses an original twin-canister BlockyModel and a dedicated transparent 32×32 pixel-art inventory icon. The icon uses the shared forged-iron, bronze, and turquoise palette with hard pixel edges.
