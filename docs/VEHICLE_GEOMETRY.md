# Transport Craft — Geometry Pass

All six transport craft now have original, vehicle-specific Blocky prop geometry. The aircraft use distinct fuselages, wings, tail surfaces, cockpit/cabin details, landing structures and propulsion assemblies. The airship and sky freighter use buoyant envelopes with separate gondolas and stabilizing fins. The water cargo aircraft uses twin floats. The quadrotor has four separate rotor pivots. The sky freighter is a non-combat logistics craft; no weapon mounts or combat systems are included.

| Craft | Propulsion pivot(s) | Distinguishing geometry |
|---|---|---|
| Biplane | Propeller | Staggered upper/lower wings, struts, cockpit and tail |
| Airship | PropellerPair | Gas envelope, gondola, keel and fins |
| Pedal glider | PedalCrank | Open pedal drive, long wings and landing skid |
| Quadrotor | RotorFrontLeft, RotorFrontRight, RotorRearLeft, RotorRearRight | Four independent rotor assemblies and cabin |
| Water cargo aircraft | Propeller | High wing, twin floats and cockpit |
| Sky freighter | PropellerLeft | Large envelope, cargo gondola, keel and twin props |

The six craft use the shared 32-unit material convention, with larger dimensions where a multi-block vehicle silhouette requires it. This geometry pass does not implement native vehicle spawning, seats, steering, lift, collision or cargo interaction.

## Civilian watercraft

| Craft | Propulsion pivot | Distinguishing geometry | Capacity |
|---|---|---|---|
| River launch | PropellerPivot | Narrow timber hull, covered cabin, raised bow and stern decks, side rails and stern propeller | 2 passengers, 2 cargo slots |
| Mechanical barge | DriveWheelPivot | Wide cargo hull, enclosed hold, raised bridge, smokestack, deck rails and paddle-wheel drive | 6 passengers, 24 cargo slots |

Both are non-combat watercraft and use the shared industrial material atlas. Their profiles describe intended transport properties; native spawning, steering, buoyancy, collision, seating and cargo interaction still require runtime integration with the Hytale vehicle API.

| Offroad utility | WheelFrontLeft, WheelFrontRight, WheelRearLeft, WheelRearRight | Boxy four-seat cabin, raised chassis, front/rear bumpers, roof rack, spare wheel and four animated wheels | 4 passengers, 8 cargo slots |

## Runtime cargo-slot semantics

The server-agnostic vehicle registry reserves a fixed indexed slot array for each registered vehicle. Empty slots remain addressable; cargo can be placed into or removed from an exact slot without shifting later contents, while automatic insertion reuses the first available slot. The registry exposes the configured slot count, and snapshot cargo entries are represented as `Optional<Cargo>` values so integrations can preserve slot indices. This is domain logic only: native inventory UI, item transfer validation and Hytale entity synchronization are not yet connected.
