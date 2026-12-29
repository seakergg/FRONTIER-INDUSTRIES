package dev.seakergg.frontierindustries.mechanical.processing;

import dev.seakergg.frontierindustries.mechanical.KineticNetwork;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MachineProcessingEngineTest {
    private final MachineProcessingEngine engine = new MachineProcessingEngine();
    private static final MachineProcessingEngine.Recipe PLATE = new MachineProcessingEngine.Recipe(
            "frontier:plate", "mechanical_presser",
            Map.of("hytale:iron_ingot", 2), Map.of("frontier:iron_plate", 1),
            5.0, 4.0, 30.0);

    private static KineticNetwork.KineticState power(double rpm, double torque) {
        return new KineticNetwork.KineticState(rpm, 1, torque, true, false);
    }

    @Test void consumesInputsAndProducesOutputOnlyAfterFullProcessingTime() {
        var machine = new MachineProcessingEngine.MachineState("mechanical_presser", 4, 64);
        machine.inventory().addItems("hytale:iron_ingot", 4);
        var first = engine.tick(machine, PLATE, power(8, 100), 1.0);
        assertEquals(MachineProcessingEngine.Status.PROCESSING, first.status());
        assertEquals(2, machine.inventory().count("hytale:iron_ingot"));
        assertEquals(0, machine.inventory().count("frontier:iron_plate"));
        for (int i = 0; i < 3; i++) engine.tick(machine, PLATE, power(8, 100), 1.0);
        var completed = engine.tick(machine, PLATE, power(8, 100), 1.0);
        assertEquals(MachineProcessingEngine.Status.COMPLETED, completed.status());
        assertEquals(1, machine.inventory().count("frontier:iron_plate"));
        assertEquals(1, machine.completedBatches());
        assertNull(machine.activeRecipeId());
    }

    @Test void pausesWithoutPowerAndResumesWithoutLosingProgress() {
        var machine = new MachineProcessingEngine.MachineState("mechanical_presser", 4, 64);
        machine.inventory().addItems("hytale:iron_ingot", 2);
        engine.tick(machine, PLATE, power(8, 100), 1.0);
        engine.tick(machine, PLATE, power(8, 100), 1.0);
        var paused = engine.tick(machine, PLATE, KineticNetwork.KineticState.stopped(), 1.0);
        assertEquals(MachineProcessingEngine.Status.WAITING_FOR_POWER, paused.status());
        assertEquals(2.0, paused.progressSeconds());
        engine.tick(machine, PLATE, power(8, 100), 1.0);
        engine.tick(machine, PLATE, power(8, 100), 1.0);
        assertEquals(MachineProcessingEngine.Status.COMPLETED,
                engine.tick(machine, PLATE, power(8, 100), 1.0).status());
    }

    @Test void refusesToStartWithoutInputsOrSufficientPower() {
        var machine = new MachineProcessingEngine.MachineState("mechanical_presser", 4, 64);
        assertEquals(MachineProcessingEngine.Status.MISSING_INPUT,
                engine.tick(machine, PLATE, power(8, 100), 1.0).status());
        machine.inventory().addItems("hytale:iron_ingot", 2);
        assertEquals(MachineProcessingEngine.Status.WAITING_FOR_POWER,
                engine.tick(machine, PLATE, power(3, 100), 1.0).status());
        assertEquals(2, machine.inventory().count("hytale:iron_ingot"));
    }

    @Test void blocksCompletionWhenOutputCannotFitAndKeepsProgress() {
        var machine = new MachineProcessingEngine.MachineState("mechanical_presser", 2, 64);
        machine.inventory().addItems("hytale:iron_ingot", 2);
        engine.tick(machine, PLATE, power(8, 100), 1.0);
        machine.inventory().addItems("hytale:stone", 64);
        machine.inventory().addItems("hytale:coal", 64);
        engine.tick(machine, PLATE, power(8, 100), 1.0);
        engine.tick(machine, PLATE, power(8, 100), 1.0);
        engine.tick(machine, PLATE, power(8, 100), 1.0);
        var blocked = engine.tick(machine, PLATE, power(8, 100), 1.0);
        assertEquals(MachineProcessingEngine.Status.OUTPUT_BLOCKED, blocked.status());
        assertEquals(5.0, blocked.progressSeconds());
        assertEquals(0, machine.inventory().count("frontier:iron_plate"));
        assertEquals(0, machine.completedBatches());
    }

    @Test void disabledAndInvalidTicksDoNotMutateInventoryOrProgress() {
        var machine = new MachineProcessingEngine.MachineState("mechanical_presser", 4, 64);
        machine.inventory().addItems("hytale:iron_ingot", 2);
        machine.setEnabled(false);
        assertEquals(MachineProcessingEngine.Status.DISABLED,
                engine.tick(machine, PLATE, power(8, 100), 2.0).status());
        machine.setEnabled(true);
        assertEquals(MachineProcessingEngine.Status.INVALID_DELTA,
                engine.tick(machine, PLATE, power(8, 100), Double.NaN).status());
        assertEquals(2, machine.inventory().count("hytale:iron_ingot"));
        assertEquals(0.0, machine.progressSeconds());
    }

    @Test void rejectsRecipeForWrongMachineAndInvalidRecipeDefinitions() {
        var machine = new MachineProcessingEngine.MachineState("millstone", 4, 64);
        machine.inventory().addItems("hytale:iron_ingot", 2);
        assertEquals(MachineProcessingEngine.Status.MACHINE_MISMATCH,
                engine.tick(machine, PLATE, power(8, 100), 1.0).status());
        assertEquals(2, machine.inventory().count("hytale:iron_ingot"));
        assertThrows(IllegalArgumentException.class, () -> new MachineProcessingEngine.Recipe(
                "bad", "millstone", Map.of(), Map.of("x", 1), 1, 1, 1));
    }

    @Test void inventoryCapacityUsesPerItemStackLimits() {
        var machine = new MachineProcessingEngine.MachineState(
                "mechanical_presser", 2, itemId -> itemId.equals("frontier:single_stack") ? 1 : 64);
        machine.inventory().addItems("frontier:single_stack", 2);
        assertThrows(IllegalStateException.class,
                () -> machine.inventory().addItems("frontier:plate", 1));
    }


    @Test void catalogContainsOnlyRecipesForTheirDeclaredMachine() {
        assertEquals(5, MachineRecipeCatalog.RECIPES.size());
        assertEquals(2, MachineRecipeCatalog.forMachine("crushing_wheels").size());
        assertEquals(1, MachineRecipeCatalog.forMachine("millstone").size());
        assertEquals("frontier:pressed_iron_plate",
                MachineRecipeCatalog.byId("frontier:pressed_iron_plate").id());
    }
    @Test void mixerConsumesPersistentFluidVolumeOnlyWhenBatchStarts() {
        var recipe = new MachineProcessingEngine.Recipe(
                "frontier:mixed_mortar", "mixer",
                Map.of("frontier:limestone_powder", 2),
                Map.of("frontier:mortar", 2),
                6.0, 8.0, 10.0, "Fluid_Water", 10.0);
        var machine = new MachineProcessingEngine.MachineState("mixer", 4, 64);
        machine.inventory().addItems("frontier:limestone_powder", 2);

        class Reservoir implements FluidReservoir {
            private double volume;
            Reservoir(double volume) { this.volume = volume; }
            public boolean hasFluid(String id, double amount) {
                return "Fluid_Water".equals(id) && volume + 1.0e-9 >= amount;
            }
            public boolean consume(String id, double amount) {
                if (!hasFluid(id, amount)) return false;
                volume -= amount;
                return true;
            }
        }
        var water = new Reservoir(9.0);
        assertEquals(MachineProcessingEngine.Status.MISSING_FLUID,
                engine.tick(machine, recipe, power(12, 20), 1.0, water).status());
        assertEquals(2, machine.inventory().count("frontier:limestone_powder"));
        assertEquals(9.0, water.volume, 1.0e-9);

        water = new Reservoir(10.0);
        assertEquals(MachineProcessingEngine.Status.PROCESSING,
                engine.tick(machine, recipe, power(12, 20), 1.0, water).status());
        assertEquals(0.0, water.volume, 1.0e-9);
        assertEquals(0, machine.inventory().count("frontier:limestone_powder"));
        assertEquals(MachineProcessingEngine.Status.PROCESSING,
                engine.tick(machine, recipe, power(12, 20), 1.0, water).status());
        assertEquals(0.0, water.volume, 1.0e-9);
    }

}
