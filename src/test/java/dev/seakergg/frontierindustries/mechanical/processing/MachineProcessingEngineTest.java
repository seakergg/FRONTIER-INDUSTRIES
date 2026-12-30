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

    @Test void refusesProcessingWhenKineticNetworkReportsOverloadOrInvalidDirection() {
        var machine = new MachineProcessingEngine.MachineState("mechanical_presser", 4, 64);
        machine.inventory().addItems("hytale:iron_ingot", 2);

        var overloaded = new KineticNetwork.KineticState(8.0, 1, 100.0, true, true);
        assertEquals(MachineProcessingEngine.Status.WAITING_FOR_POWER,
                engine.tick(machine, PLATE, overloaded, 1.0).status());
        assertEquals(2, machine.inventory().count("hytale:iron_ingot"));
        assertEquals(0.0, machine.progressSeconds());

        var invalidDirection = new KineticNetwork.KineticState(8.0, 0, 100.0, true, false);
        assertEquals(MachineProcessingEngine.Status.WAITING_FOR_POWER,
                engine.tick(machine, PLATE, invalidDirection, 1.0).status());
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


    @Test void mixerRequiresFluidAndConsumesItOnlyWhenBatchStarts() {
        var recipe = MachineRecipeCatalog.byId("frontier:mixed_mortar");
        assertEquals("Fluid_Water", recipe.fluidInputId());
        assertEquals(1.0, recipe.fluidInputAmount(), 1e-9);

        var machine = new MachineProcessingEngine.MachineState("mixer", 4, 64);
        machine.inventory().addItems("Frontier_Limestone_Powder", 2);

        class Reservoir implements FluidReservoir {
            private double volume;
            Reservoir(double volume) { this.volume = volume; }
            @Override public boolean hasFluid(String id, double amount) {
                return "Fluid_Water".equals(id) && volume + 1.0e-9 >= amount;
            }
            @Override public boolean consume(String id, double amount) {
                if (!hasFluid(id, amount)) return false;
                volume -= amount;
                return true;
            }
        }

        var insufficient = new Reservoir(0.5);
        assertEquals(MachineProcessingEngine.Status.MISSING_FLUID,
                engine.tick(machine, recipe, power(12, 20), 1.0, insufficient).status());
        assertEquals(2, machine.inventory().count("Frontier_Limestone_Powder"));
        assertEquals(0.5, insufficient.volume, 1e-9);

        var water = new Reservoir(1.0);
        assertEquals(MachineProcessingEngine.Status.PROCESSING,
                engine.tick(machine, recipe, power(12, 20), 1.0, water).status());
        assertEquals(0.0, water.volume, 1e-9);
        assertEquals(0, machine.inventory().count("Frontier_Limestone_Powder"));

        assertEquals(MachineProcessingEngine.Status.PROCESSING,
                engine.tick(machine, recipe, power(12, 20), 1.0, water).status());
        assertEquals(0.0, water.volume, 1e-9);
    }

    @Test void outputBlockedBeforeStartDoesNotConsumeFluidOrItems() {
        var recipe = new MachineProcessingEngine.Recipe(
                "frontier:mixed_mortar", "mixer",
                Map.of("frontier:limestone_powder", 2),
                Map.of("frontier:mortar", 2),
                6.0, 8.0, 10.0, "Fluid_Water", 1.0);
        var machine = new MachineProcessingEngine.MachineState(
                "mixer", 1, itemId -> itemId.equals("frontier:mortar") ? 1 : 64);
        machine.inventory().addItems("frontier:limestone_powder", 2);

        class Reservoir implements FluidReservoir {
            private double volume = 1.0;
            @Override public boolean hasFluid(String id, double amount) {
                return "Fluid_Water".equals(id) && volume >= amount;
            }
            @Override public boolean consume(String id, double amount) {
                if (!hasFluid(id, amount)) return false;
                volume -= amount;
                return true;
            }
        }
        var water = new Reservoir();
        assertEquals(MachineProcessingEngine.Status.OUTPUT_BLOCKED,
                engine.tick(machine, recipe, power(12, 20), 1.0, water).status());
        assertEquals(1.0, water.volume, 1e-9);
        assertEquals(2, machine.inventory().count("frontier:limestone_powder"));
        assertNull(machine.activeRecipeId());
    }

    @Test void recipeCatalogReusesImmutableMachineListsAndDirectIdLookups() {
        var sawRecipes = MachineRecipeCatalog.forMachine("saw");
        assertSame(sawRecipes, MachineRecipeCatalog.forMachine("saw"));
        assertSame(MachineRecipeCatalog.RECIPES.get(4),
                MachineRecipeCatalog.byId("frontier:cut_iron_strips"));
        assertSame(MachineRecipeCatalog.forMachine("unknown"), MachineRecipeCatalog.forMachine("unknown"));
        assertTrue(sawRecipes.get(0).machineId().equals("saw"));
        assertThrows(UnsupportedOperationException.class, () -> sawRecipes.clear());
    }

    @Test void catalogContainsOnlyRecipesForTheirDeclaredMachine() {
        assertEquals(8, MachineRecipeCatalog.RECIPES.size());
        assertEquals(2, MachineRecipeCatalog.forMachine("crushing_wheels").size());
        assertEquals(1, MachineRecipeCatalog.forMachine("millstone").size());
        assertEquals(1, MachineRecipeCatalog.forMachine("saw").size());
        assertEquals(1, MachineRecipeCatalog.forMachine("drill").size());
        assertEquals(1, MachineRecipeCatalog.forMachine("crafting_grid").size());
        assertEquals("frontier:pressed_iron_plate",
                MachineRecipeCatalog.byId("frontier:pressed_iron_plate").id());
    }
}
