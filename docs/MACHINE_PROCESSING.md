# Machine Processing Pipeline

## Scope of this implementation slice

The processing domain is a server-agnostic Java subsystem. It does not assume or fabricate Hytale inventory APIs. It provides deterministic recipe validation, bounded inventory capacity, input consumption, kinetic power gating, processing progress, output insertion, and pause/resume behavior. A later runtime adapter must connect it to real Hytale block inventories and persistence after the exact 0.8.3 inventory API and block-container lifecycle have been verified.

## Processing rules

- Every recipe declares a stable ID, machine ID, input item counts, output item counts, processing duration, minimum RPM, and minimum torque.
- A machine cannot start without all inputs and enough kinetic power. Output capacity is checked when the batch completes, so a finished batch waits safely if the output inventory is full.
- Inputs are consumed once when a batch starts.
- Losing power pauses progress; it does not consume more inputs or reset progress.
- Disabling a machine prevents progress.
- A recipe cannot be changed while another recipe is active.
- Completed output is inserted only when the inventory has enough stack capacity. If capacity is unavailable at completion, progress remains complete and the machine waits without duplicating output.
- Inventory mutations validate capacity before changing item counts.
- Delta time must be finite and positive and is capped to one second per tick to avoid large catch-up jumps.

## Initial recipes

| Recipe | Machine | Inputs | Outputs | Duration | Minimum power |
|---|---|---|---|---:|---:|
| Crushed copper ore | Crushing wheels | 1 copper ore | 2 crushed copper ore | 4 s | 8 RPM / 12 Nm |
| Ground wheat | Millstone | 2 wheat | 1 flour | 3 s | 6 RPM / 8 Nm |
| Pressed iron plate | Mechanical presser | 2 iron ingots | 1 iron plate | 5 s | 4 RPM / 30 Nm |
| Mixed mortar | Mixer | 2 limestone powder + 1 water bucket | 2 mortar | 6 s | 8 RPM / 10 Nm |

These are initial original Frontier Industries recipe identifiers and balancing values. Item identifiers must be reconciled with the final Hytale asset registry before the runtime adapter is enabled; no assumption is made that every listed namespace already exists in the base game.

## Verification boundary

Unit tests exercise processing completion, input consumption, power pauses, resume, missing inputs, insufficient power, output-full blocking, disabled machines, invalid delta time, and catalog integrity. This does not yet move real Hytale inventory stacks, persist machine queues in block entities, or expose a player-facing recipe UI. Those are subsequent integration tasks, not claimed as completed behavior.
