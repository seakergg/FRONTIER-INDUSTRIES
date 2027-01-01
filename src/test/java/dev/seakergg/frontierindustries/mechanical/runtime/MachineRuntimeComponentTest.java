package dev.seakergg.frontierindustries.mechanical.runtime;

import dev.seakergg.frontierindustries.mechanical.KineticNetwork;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MachineRuntimeComponentTest {
    @Test
    void environmentSamplingIsThrottledToFourReadsPerSecond() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent();

        assertFalse(machine.shouldSampleEnvironmentalInput(0.10f));
        assertFalse(machine.shouldSampleEnvironmentalInput(0.10f));
        assertTrue(machine.shouldSampleEnvironmentalInput(0.10f));
        assertFalse(machine.shouldSampleEnvironmentalInput(0.10f));
        assertTrue(machine.shouldSampleEnvironmentalInput(0.10f));
    }

    @Test
    void waterwheelProducesNoPowerWithoutMeasuredEnvironmentalInput() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent();

        machine.advance(0.25f);

        assertEquals(0.0, machine.getOutputRpm());
        assertEquals(0.0, machine.getOutputTorqueNm());
        assertEquals(0L, machine.getRuntimeTicks());
        assertEquals(0.0, machine.getRuntimeSeconds());
    }

    @Test
    void measuredInputProducesProportionalKineticOutput() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent();
        machine.setEnvironmentalInput(0.5);

        machine.advance(0.25f);

        assertEquals(8.0, machine.getOutputRpm(), 0.0001);
        assertEquals(128.0, machine.getOutputTorqueNm(), 0.0001);
        assertEquals(1L, machine.getRuntimeTicks());
        assertEquals(0.25, machine.getRuntimeSeconds(), 0.0001);
        assertFalse(machine.isOverloaded());
    }

    @Test
    void disablingMachineStopsOutputWithoutErasingLifetimeCounters() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent();
        machine.setEnvironmentalInput(1.0);
        machine.advance(0.5f);
        machine.setEnabled(false);
        machine.advance(0.5f);

        assertEquals(0.0, machine.getOutputRpm());
        assertEquals(0.0, machine.getOutputTorqueNm());
        assertEquals(1L, machine.getRuntimeTicks());
        assertEquals(0.5, machine.getRuntimeSeconds(), 0.0001);
    }

    @Test
    void conveyorTransferIsThrottledAndRequiresLiveKineticPower() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent();

        assertFalse(machine.shouldTransferConveyor(0.25f));
        machine.applyKineticState(new KineticNetwork.KineticState(16.0, 1, 52.8, true, false));

        assertFalse(machine.shouldTransferConveyor(0.10f));
        assertFalse(machine.shouldTransferConveyor(0.10f));
        assertTrue(machine.shouldTransferConveyor(0.10f));
        assertFalse(machine.shouldTransferConveyor(0.10f));
        assertTrue(machine.shouldTransferConveyor(0.10f));

        machine.applyKineticState(KineticNetwork.KineticState.stopped());
        assertFalse(machine.shouldTransferConveyor(0.25f));
    }

    @Test
    void poweredLogisticsRejectsInvalidOrNonPositiveKineticState() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent();

        machine.applyKineticState(new KineticNetwork.KineticState(0.0, 1, 20.0, true, false));
        assertFalse(machine.shouldTransferPoweredLogistics(0.25f));

        machine.applyKineticState(new KineticNetwork.KineticState(12.0, 0, 20.0, true, false));
        assertFalse(machine.shouldTransferPoweredLogistics(0.25f));

        machine.applyKineticState(new KineticNetwork.KineticState(12.0, 1, Double.NaN, true, false));
        assertFalse(machine.shouldTransferPoweredLogistics(0.25f));

        machine.applyKineticState(new KineticNetwork.KineticState(12.0, -1, 20.0, true, true));
        assertFalse(machine.shouldTransferPoweredLogistics(0.25f));

        machine.applyKineticState(new KineticNetwork.KineticState(12.0, -1, 20.0, true, false));
        assertTrue(machine.shouldTransferPoweredLogistics(0.25f));
    }

    @Test
    void deployerRouteDefaultsAndValidationAreMachineSpecific() {
        MachineRuntimeComponent deployer = new MachineRuntimeComponent("deployer_arm");
        assertEquals(-1, deployer.getDeployerPickupOffset());
        assertEquals(1, deployer.getDeployerDropOffset());
        deployer.setDeployerRoute(-3, 4);
        assertEquals(-3, deployer.getDeployerPickupOffset());
        assertEquals(4, deployer.getDeployerDropOffset());
        assertThrows(IllegalArgumentException.class, () -> deployer.setDeployerRoute(0, 1));
        assertThrows(IllegalArgumentException.class, () -> deployer.setDeployerRoute(2, 2));
        assertThrows(IllegalStateException.class,
                () -> new MachineRuntimeComponent("robot_arm").setDeployerRoute(-1, 1));
    }

    @Test
    void deployerWhitelistAndBlacklistAreValidatedAndPersisted() {
        MachineRuntimeComponent deployer = new MachineRuntimeComponent("deployer_arm");
        assertTrue(deployer.acceptsDeployerPickup("minecraft:stone"));
        assertFalse(deployer.isDeployerPickupRestricted());
        assertEquals(0, deployer.getDeployerFilterEntryCount());
        deployer.setDeployerFilter(true, " minecraft:iron_ingot, minecraft:copper_ingot,minecraft:iron_ingot ");
        assertTrue(deployer.isDeployerPickupRestricted());
        assertEquals(2, deployer.getDeployerFilterEntryCount());
        assertEquals("minecraft:copper_ingot,minecraft:iron_ingot", deployer.getDeployerFilterItemIds());
        assertTrue(deployer.acceptsDeployerPickup("minecraft:iron_ingot"));
        assertFalse(deployer.acceptsDeployerPickup("minecraft:stone"));

        MachineRuntimeComponent copy = (MachineRuntimeComponent) deployer.clone();
        assertTrue(copy.isDeployerFilterWhitelist());
        assertEquals(deployer.getDeployerFilterItemIds(), copy.getDeployerFilterItemIds());
        assertTrue(copy.acceptsDeployerPickup("minecraft:copper_ingot"));

        copy.setDeployerFilter(false, "minecraft:stone");
        assertFalse(copy.acceptsDeployerPickup("minecraft:stone"));
        assertTrue(copy.acceptsDeployerPickup("minecraft:iron_ingot"));
        copy.setDeployerFilter(false, "");
        assertTrue(copy.acceptsDeployerPickup("minecraft:stone"));
    }

    @Test
    void deployerFilterRejectsInvalidIdsUnsupportedMachinesAndOversizedLists() {
        MachineRuntimeComponent deployer = new MachineRuntimeComponent("deployer_arm");
        assertThrows(IllegalArgumentException.class,
                () -> deployer.setDeployerFilter(true, "minecraft:bad item"));
        assertThrows(IllegalStateException.class,
                () -> new MachineRuntimeComponent("robot_arm")
                        .setDeployerFilter(true, "minecraft:stone"));
        String ids = java.util.stream.IntStream.range(0, 33)
                .mapToObj(index -> "frontier:item_" + index)
                .collect(java.util.stream.Collectors.joining(","));
        assertThrows(IllegalArgumentException.class, () -> deployer.setDeployerFilter(true, ids));
    }

    @Test
    void robotArmPickupAndDropPositionsAreConfigurableAndPersistAcrossClone() {
        MachineRuntimeComponent arm = new MachineRuntimeComponent("robot_arm");
        arm.setRobotArmPositions(-3, 5);

        MachineRuntimeComponent copy = (MachineRuntimeComponent) arm.clone();

        assertNotNull(copy);
        assertEquals(-3, copy.getRobotArmPickupOffset());
        assertEquals(5, copy.getRobotArmDropOffset());
    }

    @Test
    void robotArmPositionsRejectInvalidReachAndNonRobotMachines() {
        MachineRuntimeComponent arm = new MachineRuntimeComponent("robot_arm");

        assertThrows(IllegalArgumentException.class, () -> arm.setRobotArmPositions(0, 1));
        assertThrows(IllegalArgumentException.class, () -> arm.setRobotArmPositions(-1, -1));
        assertThrows(IllegalArgumentException.class, () -> arm.setRobotArmPositions(-9, 1));
        assertThrows(IllegalArgumentException.class,
                () -> arm.setRobotArmPositions(Integer.MIN_VALUE, 1));
        assertThrows(IllegalArgumentException.class,
                () -> arm.setRobotArmPositions(1, Integer.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> arm.setRobotArmPositions(-1, 9));
        assertThrows(IllegalStateException.class,
                () -> new MachineRuntimeComponent("conveyor_belt").setRobotArmPositions(-1, 1));
    }

    @Test
    void passiveLogisticsWhitelistAndBlacklistAreValidatedAndPersisted() {
        MachineRuntimeComponent funnel = new MachineRuntimeComponent("funnel");
        funnel.setLogisticsFilter(true, "minecraft:iron_ingot,minecraft:copper_ingot");
        assertTrue(funnel.acceptsLogisticsPickup("minecraft:iron_ingot"));
        assertFalse(funnel.acceptsLogisticsPickup("minecraft:stone"));

        MachineRuntimeComponent copy = (MachineRuntimeComponent) funnel.clone();
        assertTrue(copy.isLogisticsFilterWhitelist());
        assertEquals(funnel.getLogisticsFilterItemIds(), copy.getLogisticsFilterItemIds());
        copy.setLogisticsFilter(false, "minecraft:stone");
        assertFalse(copy.acceptsLogisticsPickup("minecraft:stone"));
        assertTrue(copy.acceptsLogisticsPickup("minecraft:iron_ingot"));
        copy.setLogisticsFilter(false, "");
        assertTrue(copy.acceptsLogisticsPickup("minecraft:stone"));
    }

    @Test
    void passiveLogisticsTransferModesAreConfigurableAndPersisted() {
        MachineRuntimeComponent funnel = new MachineRuntimeComponent("funnel");
        assertTrue(funnel.isLogisticsInsertionEnabled());
        assertTrue(funnel.isLogisticsExtractionEnabled());

        funnel.setLogisticsTransferModes(false, true);
        MachineRuntimeComponent copy = (MachineRuntimeComponent) funnel.clone();
        assertFalse(copy.isLogisticsInsertionEnabled());
        assertTrue(copy.isLogisticsExtractionEnabled());

        copy.setLogisticsTransferModes(true, false);
        assertTrue(copy.isLogisticsInsertionEnabled());
        assertFalse(copy.isLogisticsExtractionEnabled());
        assertThrows(IllegalStateException.class,
                () -> new MachineRuntimeComponent("conveyor_belt")
                        .setLogisticsTransferModes(false, false));
    }

    @Test
    void passiveLogisticsRouteOffsetsAreBoundedAndPersistAcrossClone() {
        MachineRuntimeComponent tunnel = new MachineRuntimeComponent("tunnel");
        assertEquals(-1, tunnel.getLogisticsInputOffset());
        assertEquals(1, tunnel.getLogisticsOutputOffset());

        tunnel.setLogisticsRouteOffsets(-4, 7);
        MachineRuntimeComponent copy = (MachineRuntimeComponent) tunnel.clone();
        assertEquals(-4, copy.getLogisticsInputOffset());
        assertEquals(7, copy.getLogisticsOutputOffset());

        assertThrows(IllegalArgumentException.class, () -> tunnel.setLogisticsRouteOffsets(0, 1));
        assertThrows(IllegalArgumentException.class, () -> tunnel.setLogisticsRouteOffsets(-1, -1));
        assertThrows(IllegalArgumentException.class, () -> tunnel.setLogisticsRouteOffsets(-9, 1));
        assertThrows(IllegalArgumentException.class, () -> tunnel.setLogisticsRouteOffsets(-1, 9));
        assertThrows(IllegalStateException.class,
                () -> new MachineRuntimeComponent("conveyor_belt").setLogisticsRouteOffsets(-1, 1));
    }

    @Test
    void passiveOutputPriorityAdvancesOnlyAfterSuccessfulBufferedExtraction() {
        MachineRuntimeComponent funnel = new MachineRuntimeComponent("funnel");
        funnel.setLogisticsRouteOffsets(-1, -3, 1, 3);

        funnel.recordLogisticsOutputTransfer(false, true);
        assertFalse(funnel.isLogisticsSecondaryOutputPreferred());
        funnel.recordLogisticsOutputTransfer(true, false);
        assertFalse(funnel.isLogisticsSecondaryOutputPreferred());
        funnel.recordLogisticsOutputTransfer(true, true);
        assertTrue(funnel.isLogisticsSecondaryOutputPreferred());
        funnel.recordLogisticsOutputTransfer(true, true);
        assertFalse(funnel.isLogisticsSecondaryOutputPreferred());

        funnel.setLogisticsTransferModes(true, false);
        funnel.recordLogisticsOutputTransfer(true, true);
        assertFalse(funnel.isLogisticsSecondaryOutputPreferred());
    }

    @Test
    void passiveLogisticsSupportsTwoPrioritizedInputsAndOutputsAndPersistsThem() {
        MachineRuntimeComponent funnel = new MachineRuntimeComponent("funnel");
        funnel.setLogisticsRouteOffsets(-2, -5, 3, 7);

        MachineRuntimeComponent copy = (MachineRuntimeComponent) funnel.clone();
        assertEquals(-2, copy.getLogisticsInputOffset());
        assertEquals(-5, copy.getLogisticsSecondaryInputOffset());
        assertEquals(3, copy.getLogisticsOutputOffset());
        assertEquals(7, copy.getLogisticsSecondaryOutputOffset());
        assertFalse(copy.isLogisticsSecondaryOutputPreferred());
        copy.advanceLogisticsOutputPriority();
        assertTrue(copy.isLogisticsSecondaryOutputPreferred());
        MachineRuntimeComponent persistedPriority = (MachineRuntimeComponent) copy.clone();
        assertTrue(persistedPriority.isLogisticsSecondaryOutputPreferred());

        copy.setLogisticsRouteOffsets(-1, 0, 1, 0);
        copy.advanceLogisticsOutputPriority();
        assertFalse(copy.isLogisticsSecondaryOutputPreferred());
        assertEquals(0, copy.getLogisticsSecondaryInputOffset());
        assertEquals(0, copy.getLogisticsSecondaryOutputOffset());
        assertThrows(IllegalArgumentException.class,
                () -> funnel.setLogisticsRouteOffsets(-2, -2, 3, 7));
        assertThrows(IllegalArgumentException.class,
                () -> funnel.setLogisticsRouteOffsets(-2, -5, 3, 3));
        assertThrows(IllegalArgumentException.class,
                () -> funnel.setLogisticsRouteOffsets(-2, 3, 3, 7));
        assertThrows(IllegalArgumentException.class,
                () -> funnel.setLogisticsRouteOffsets(-2, -5, 3, -5));
        assertThrows(IllegalArgumentException.class,
                () -> funnel.setLogisticsRouteOffsets(-9, 0, 3, 0));
        assertThrows(IllegalArgumentException.class,
                () -> funnel.setLogisticsRouteOffsets(0, -5, 3, 7));
        assertThrows(IllegalArgumentException.class,
                () -> funnel.setLogisticsRouteOffsets(-2, -5, 0, 7));
    }

    @Test
    void conveyorSplitterCursorPersistsAndAdvancesOnlyAfterSuccessfulTransfer() {
        MachineRuntimeComponent conveyor = new MachineRuntimeComponent("conveyor_belt");

        var first = new ConveyorRouteGraph.Node(1, 0, 0);
        var second = new ConveyorRouteGraph.Node(0, 0, 1);
        var third = new ConveyorRouteGraph.Node(0, 0, -1);
        var outputs = List.of(first, second, third);
        var orderedFirst = third;
        var orderedSecond = second;
        var orderedThird = first;

        assertEquals(orderedFirst, conveyor.selectConveyorSplitterOutput(outputs));
        conveyor.recordConveyorSplitterTransfer(false, outputs.size());
        assertEquals(orderedFirst, conveyor.selectConveyorSplitterOutput(outputs));
        conveyor.recordConveyorSplitterTransfer(true, outputs.size());
        assertEquals(orderedSecond, conveyor.selectConveyorSplitterOutput(outputs));
        conveyor.recordConveyorSplitterTransfer(false, outputs.size());
        assertEquals(orderedSecond, conveyor.selectConveyorSplitterOutput(outputs));

        MachineRuntimeComponent copy = (MachineRuntimeComponent) conveyor.clone();
        assertEquals(orderedSecond, copy.selectConveyorSplitterOutput(outputs));
        copy.recordConveyorSplitterTransfer(true, outputs.size());
        assertEquals(orderedThird, copy.selectConveyorSplitterOutput(outputs));
        copy.recordConveyorSplitterTransfer(true, outputs.size());
        assertEquals(orderedFirst, copy.selectConveyorSplitterOutput(outputs));

        copy.recordConveyorSplitterTransfer(true, 0);
        assertEquals(0, copy.getConveyorSplitterCursor());
        assertNull(copy.selectConveyorSplitterOutput(List.of()));
        assertNull(copy.selectConveyorSplitterOutput(null));

        copy.recordConveyorSplitterTransfer(true, outputs.size());
        copy.recordConveyorSplitterTransfer(true, outputs.size());
        assertEquals(second, copy.selectConveyorSplitterOutput(List.of(first, second)),
                "Shrinking the connected output set must normalize the cursor against coordinate order.");

        MachineRuntimeComponent duplicateSafe = new MachineRuntimeComponent("conveyor_belt");
        List<ConveyorRouteGraph.Node> duplicatedOutputs = List.of(first, second, first, third, second);
        assertEquals(orderedFirst, duplicateSafe.selectConveyorSplitterOutput(duplicatedOutputs));
        duplicateSafe.recordConveyorSplitterTransfer(true, duplicatedOutputs);
        assertEquals(orderedSecond, duplicateSafe.selectConveyorSplitterOutput(duplicatedOutputs));
        duplicateSafe.recordConveyorSplitterTransfer(false, duplicatedOutputs);
        assertEquals(orderedSecond, duplicateSafe.selectConveyorSplitterOutput(duplicatedOutputs));
        assertThrows(IllegalStateException.class,
                () -> new MachineRuntimeComponent("funnel")
                        .recordConveyorSplitterTransfer(true, 2));
        assertThrows(IllegalStateException.class,
                () -> new MachineRuntimeComponent("funnel")
                        .selectConveyorSplitterOutput(outputs));
    }

    @Test
    void splitterCursorAdvancesOnlyForTheCurrentlySelectedSuccessfulDestination() {
        MachineRuntimeComponent conveyor = new MachineRuntimeComponent("conveyor_belt");
        var first = new ConveyorRouteGraph.Node(1, 0, 0);
        var second = new ConveyorRouteGraph.Node(0, 0, 1);
        var third = new ConveyorRouteGraph.Node(0, 0, -1);
        List<ConveyorRouteGraph.Node> outputs = List.of(first, second, third);
        var orderedFirst = third;
        var orderedSecond = second;

        assertFalse(conveyor.recordConveyorSplitterTransfer(true, outputs, orderedSecond),
                "A successful transfer to a destination other than the selected output must not advance the cursor.");
        assertEquals(orderedFirst, conveyor.selectConveyorSplitterOutput(outputs));

        assertFalse(conveyor.recordConveyorSplitterTransfer(false, outputs, orderedFirst),
                "A failed transfer must retain the current output turn.");
        assertEquals(orderedFirst, conveyor.selectConveyorSplitterOutput(outputs));

        assertTrue(conveyor.recordConveyorSplitterTransfer(true, outputs, orderedFirst));
        assertEquals(orderedSecond, conveyor.selectConveyorSplitterOutput(outputs));

        assertFalse(conveyor.recordConveyorSplitterTransfer(true, outputs, null));
        assertEquals(orderedSecond, conveyor.selectConveyorSplitterOutput(outputs));

        assertFalse(conveyor.recordConveyorSplitterTransfer(true, List.of(), orderedSecond));
        assertEquals(0, conveyor.getConveyorSplitterCursor(),
                "Removing every output must reset the persisted cursor.");
        assertFalse(conveyor.recordConveyorSplitterTransfer(true, null, orderedSecond));
        assertEquals(0, conveyor.getConveyorSplitterCursor(),
                "A missing output snapshot must reset stale splitter state.");
    }

    @Test
    void passiveLogisticsFilterRejectsInvalidIdsAndUnsupportedMachines() {
        MachineRuntimeComponent tunnel = new MachineRuntimeComponent("tunnel");
        assertThrows(IllegalArgumentException.class,
                () -> tunnel.setLogisticsFilter(true, "minecraft:bad item"));
        assertThrows(IllegalStateException.class,
                () -> new MachineRuntimeComponent("conveyor_belt")
                        .setLogisticsFilter(true, "minecraft:stone"));
        assertFalse(new MachineRuntimeComponent("robot_arm")
                .acceptsLogisticsPickup("minecraft:stone"));
        String ids = java.util.stream.IntStream.range(0, 33)
                .mapToObj(index -> "frontier:item_" + index)
                .collect(java.util.stream.Collectors.joining(","));
        assertThrows(IllegalArgumentException.class, () -> tunnel.setLogisticsFilter(true, ids));
    }

    @Test
    void robotArmWhitelistAcceptsOnlyConfiguredItemIds() {
        MachineRuntimeComponent arm = new MachineRuntimeComponent("robot_arm");
        arm.setRobotArmFilter(true, "minecraft:iron_ingot, minecraft:copper_ingot");

        assertTrue(arm.acceptsRobotArmPickup("minecraft:iron_ingot"));
        assertTrue(arm.acceptsRobotArmPickup("minecraft:copper_ingot"));
        assertFalse(arm.acceptsRobotArmPickup("minecraft:gold_ingot"));
        assertFalse(arm.acceptsRobotArmPickup(""));
        assertEquals("minecraft:copper_ingot,minecraft:iron_ingot",
                arm.getRobotArmFilterItemIds());
    }

    @Test
    void robotArmBlacklistRejectsConfiguredItemsAndDefaultsToAllowAll() {
        MachineRuntimeComponent arm = new MachineRuntimeComponent("robot_arm");

        assertTrue(arm.acceptsRobotArmPickup("minecraft:iron_ingot"));
        arm.setRobotArmFilter(false, "minecraft:stone");
        assertFalse(arm.acceptsRobotArmPickup("minecraft:stone"));
        assertTrue(arm.acceptsRobotArmPickup("minecraft:iron_ingot"));
        arm.setRobotArmFilter(false, "");
        assertTrue(arm.acceptsRobotArmPickup("minecraft:stone"));
    }

    @Test
    void robotArmFilterIsValidatedAndSurvivesClone() {
        MachineRuntimeComponent arm = new MachineRuntimeComponent("robot_arm");
        arm.setRobotArmFilter(true, "minecraft:iron_ingot,minecraft:copper_ingot");

        MachineRuntimeComponent copy = (MachineRuntimeComponent) arm.clone();

        assertNotNull(copy);
        assertTrue(copy.isRobotArmFilterWhitelist());
        assertEquals(arm.getRobotArmFilterItemIds(), copy.getRobotArmFilterItemIds());
        assertTrue(copy.acceptsRobotArmPickup("minecraft:iron_ingot"));
        assertThrows(IllegalArgumentException.class,
                () -> arm.setRobotArmFilter(true, "invalid id with spaces"));
        assertThrows(IllegalStateException.class,
                () -> new MachineRuntimeComponent("conveyor_belt")
                        .setRobotArmFilter(true, "minecraft:iron_ingot"));
    }

    @Test
    void robotArmFilterRejectsMoreThanThirtyTwoUniqueItems() {
        MachineRuntimeComponent arm = new MachineRuntimeComponent("robot_arm");
        String ids = java.util.stream.IntStream.range(0, 33)
                .mapToObj(index -> "frontier:item_" + index)
                .collect(java.util.stream.Collectors.joining(","));

        assertThrows(IllegalArgumentException.class, () -> arm.setRobotArmFilter(true, ids));
    }

    @Test
    void robotArmRunsOneTransferPerShaftRevolution() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent("robot_arm");
        machine.applyKineticState(new KineticNetwork.KineticState(20.0, 1, 52.8, true, false));

        for (int i = 0; i < 29; i++) {
            assertFalse(machine.shouldTransferRobotArm(0.10f));
        }
        assertTrue(machine.shouldTransferRobotArm(0.10f));
        assertFalse(machine.shouldTransferRobotArm(0.10f));
    }

    @Test
    void robotArmRevolutionProgressSurvivesComponentClone() {
        MachineRuntimeComponent original = new MachineRuntimeComponent("robot_arm");
        original.applyKineticState(new KineticNetwork.KineticState(20.0, 1, 52.8, true, false));
        for (int i = 0; i < 15; i++) {
            assertFalse(original.shouldTransferRobotArm(0.10f));
        }

        MachineRuntimeComponent copy = (MachineRuntimeComponent) original.clone();
        assertNotNull(copy);
        copy.applyKineticState(new KineticNetwork.KineticState(20.0, 1, 52.8, true, false));
        for (int i = 0; i < 14; i++) {
            assertFalse(copy.shouldTransferRobotArm(0.10f));
        }
        assertTrue(copy.shouldTransferRobotArm(0.10f));
    }

    @Test
    void disablingRobotArmResetsAnIncompleteRevolution() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent("robot_arm");
        machine.applyKineticState(new KineticNetwork.KineticState(60.0, 1, 52.8, true, false));

        assertFalse(machine.shouldTransferRobotArm(0.50f));
        machine.setEnabled(false);
        machine.setEnabled(true);
        machine.applyKineticState(new KineticNetwork.KineticState(60.0, 1, 52.8, true, false));

        assertFalse(machine.shouldTransferRobotArm(0.50f),
                "A disabled arm must not resume a stale half-completed revolution.");
        assertTrue(machine.shouldTransferRobotArm(0.50f));
    }

    @Test
    void robotArmCycleRateTracksRpmAndStopsWithoutValidPower() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent("robot_arm");
        machine.applyKineticState(new KineticNetwork.KineticState(40.0, -1, 52.8, true, false));

        for (int i = 0; i < 14; i++) {
            assertFalse(machine.shouldTransferRobotArm(0.10f));
        }
        assertTrue(machine.shouldTransferRobotArm(0.10f));

        machine.applyKineticState(new KineticNetwork.KineticState(60.0, -1, 52.8, true, false));
        assertFalse(machine.shouldTransferRobotArm(0.50f),
                "A fresh half revolution should not trigger a transfer.");

        machine.applyKineticState(KineticNetwork.KineticState.stopped());
        assertFalse(machine.shouldTransferRobotArm(0.10f));
        machine.applyKineticState(new KineticNetwork.KineticState(60.0, -1, 52.8, true, false));
        assertFalse(machine.shouldTransferRobotArm(0.50f),
                "Power loss must discard the unfinished revolution.");
        assertTrue(machine.shouldTransferRobotArm(0.50f));
    }

    @Test
    void passiveLogisticsTransfersAreThrottledButDoNotNeedKineticPower() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent();

        assertFalse(machine.shouldTransferPassiveLogistics(0.10f));
        assertFalse(machine.shouldTransferPassiveLogistics(0.10f));
        assertTrue(machine.shouldTransferPassiveLogistics(0.10f));

        machine.setEnabled(false);
        assertFalse(machine.shouldTransferPassiveLogistics(0.25f));
    }

    @Test
    void environmentalInputMustBeNormalized() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent();

        assertThrows(IllegalArgumentException.class, () -> machine.setEnvironmentalInput(-0.1));
        assertThrows(IllegalArgumentException.class, () -> machine.setEnvironmentalInput(1.1));
        assertThrows(IllegalArgumentException.class, () -> machine.setEnvironmentalInput(Double.NaN));
    }

    @Test
    void invalidDeltaDoesNotAdvanceOrCorruptExistingOutput() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent();
        machine.setEnvironmentalInput(0.5);
        machine.advance(0.25f);

        machine.advance(Float.NaN);
        machine.advance(Float.POSITIVE_INFINITY);
        machine.advance(-0.1f);
        machine.advance(0.0f);

        assertEquals(8.0, machine.getOutputRpm(), 0.0001);
        assertEquals(128.0, machine.getOutputTorqueNm(), 0.0001);
        assertEquals(1L, machine.getRuntimeTicks());
        assertEquals(0.25, machine.getRuntimeSeconds(), 0.0001);
    }

    @Test
    void applyingNetworkStateExposesRpmTorqueAndDirection() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent();

        machine.applyKineticState(new KineticNetwork.KineticState(16.0, -1, 52.8, true, false));

        assertEquals(16.0, machine.getKineticRpm(), 0.0001);
        assertEquals(52.8, machine.getKineticTorqueNm(), 0.0001);
        assertEquals(-1, machine.getKineticDirection());
        assertTrue(machine.isKineticPowered());
        assertFalse(machine.isOverloaded());
    }

    @Test
    void stoppedNetworkStateClearsLiveOutput() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent();
        machine.applyKineticState(new KineticNetwork.KineticState(16.0, 1, 52.8, true, false));

        machine.applyKineticState(KineticNetwork.KineticState.stopped());

        assertEquals(0.0, machine.getKineticRpm());
        assertEquals(0.0, machine.getKineticTorqueNm());
        assertEquals(0, machine.getKineticDirection());
        assertFalse(machine.isKineticPowered());
    }

    @Test
    void kineticOverloadClearsWhenNetworkRecovers() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent();
        machine.applyKineticState(new KineticNetwork.KineticState(16.0, 1, 52.8, true, true));
        assertTrue(machine.isOverloaded());

        machine.applyKineticState(new KineticNetwork.KineticState(16.0, 1, 52.8, true, false));

        assertFalse(machine.isOverloaded());
        assertTrue(machine.isKineticPowered());
    }


    @Test
    void disablingMachineImmediatelyClearsTransientKineticState() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent();
        machine.applyKineticState(new KineticNetwork.KineticState(16.0, 1, 52.8, true, true));

        machine.setEnabled(false);

        assertFalse(machine.isKineticPowered());
        assertFalse(machine.isOverloaded());
        assertEquals(0.0, machine.getKineticRpm(), 1e-9);
        assertEquals(0.0, machine.getKineticTorqueNm(), 1e-9);
    }



    @Test
    void handCrankProducesPowerOnlyForARecentManualInputPulse() {
        MachineRuntimeComponent idleWaterwheel = new MachineRuntimeComponent();
        assertFalse(idleWaterwheel.pulseManualInput());

        MachineRuntimeComponent machine = new MachineRuntimeComponent("hand_crank");
        machine.advance(0.10f);
        assertEquals(0.0, machine.getOutputRpm());

        assertTrue(machine.pulseManualInput());
        machine.advance(0.10f);

        assertEquals(12.0, machine.getOutputRpm(), 0.0001);
        assertEquals(48.0, machine.getOutputTorqueNm(), 0.0001);
        assertEquals(0.35f, machine.getManualInputRemainingSeconds(), 0.0001f);

        machine.advance(0.40f);

        assertEquals(0.0, machine.getOutputRpm());
        assertEquals(0.0, machine.getOutputTorqueNm());
        assertEquals(0.0f, machine.getManualInputRemainingSeconds(), 0.0001f);
    }

    @Test
    void repeatedHandCrankInputsExtendButCannotExceedThePulseLimit() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent("hand_crank");

        assertTrue(machine.pulseManualInput());
        assertTrue(machine.pulseManualInput());
        assertTrue(machine.pulseManualInput());
        assertTrue(machine.pulseManualInput());

        assertEquals(1.5f, machine.getManualInputRemainingSeconds(), 0.0001f);
        machine.advance(0.10f);
        assertEquals(12.0, machine.getOutputRpm(), 0.0001);
    }

    @Test
    void disablingHandCrankImmediatelyClearsItsManualDrivePulse() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent("hand_crank");
        assertTrue(machine.pulseManualInput());

        machine.setEnabled(false);

        assertEquals(0.0f, machine.getManualInputRemainingSeconds(), 0.0001f);
        machine.advance(0.10f);
        assertEquals(0.0, machine.getOutputRpm());
        assertEquals(0.0, machine.getOutputTorqueNm());
    }

    @Test
    void steamEngineOutputDirectionPersistsAcrossClone() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent("steam_engine");
        machine.applySteamEngineOutput(
                new KineticNetwork.KineticState(90.0, -1, 20.0, true, false));

        MachineRuntimeComponent copy = (MachineRuntimeComponent) machine.clone();

        assertNotNull(copy);
        assertEquals(90.0, copy.getOutputRpm(), 1.0e-9);
        assertEquals(20.0, copy.getOutputTorqueNm(), 1.0e-9);
        assertEquals(-1, copy.getOutputDirection());
    }

    @Test
    void invalidSteamEngineOutputDirectionStopsGenerator() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent("steam_engine");
        machine.applySteamEngineOutput(
                new KineticNetwork.KineticState(90.0, 0, 20.0, true, false));

        assertEquals(0.0, machine.getOutputRpm(), 1.0e-9);
        assertEquals(0.0, machine.getOutputTorqueNm(), 1.0e-9);
        assertTrue(machine.isOverloaded());
    }

    @Test
    void clonePreservesPersistentMachineState() {
        MachineRuntimeComponent original = new MachineRuntimeComponent();
        original.setEnvironmentalInput(0.75);
        original.advance(1.0f);

        MachineRuntimeComponent copy = (MachineRuntimeComponent) original.clone();

        assertNotNull(copy);
        assertEquals(original.getMachineId(), copy.getMachineId());
        assertEquals(original.getSourceStrength(), copy.getSourceStrength());
        assertEquals(original.getOutputRpm(), copy.getOutputRpm());
        assertEquals(original.getOutputTorqueNm(), copy.getOutputTorqueNm());
        assertEquals(original.getRuntimeTicks(), copy.getRuntimeTicks());
        assertEquals(original.getRuntimeSeconds(), copy.getRuntimeSeconds());
    }
}
