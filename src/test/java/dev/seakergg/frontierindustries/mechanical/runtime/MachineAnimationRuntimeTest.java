package dev.seakergg.frontierindustries.mechanical.runtime;

import dev.seakergg.frontierindustries.mechanical.KineticMachineCatalog;
import dev.seakergg.frontierindustries.mechanical.fluid.FluidLevelVisualRuntime;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MachineAnimationRuntimeTest {
    @Test
    void authoredGeneratorSpeedsPlayAtTheirDesignedRate() {
        assertEquals(1.0f,
                MachineAnimationRuntime.calculateSpeed("waterwheel", 16.0, true, true, false), 0.0001f);
        assertEquals(1.0f,
                MachineAnimationRuntime.calculateSpeed("hand_crank", 12.0, true, true, false), 0.0001f);
        assertEquals(1.0f,
                MachineAnimationRuntime.calculateSpeed("windmill_shaft", 10.0, true, true, false), 0.0001f);
        assertEquals(1.0f,
                MachineAnimationRuntime.calculateSpeed("steam_engine", 24.0, true, true, false), 0.0001f);
    }

    @Test
    void poweredMachineAnimationTracksTheActualKineticRpm() {
        assertEquals(0.5f,
                MachineAnimationRuntime.calculateSpeed("millstone", 10.0, true, true, false), 0.0001f);
        assertEquals(2.0f,
                MachineAnimationRuntime.calculateSpeed("drill", 60.0, true, true, false), 0.0001f);
    }

    @Test
    void animationStopsWhenMachineIsUnpoweredDisabledOrOverloaded() {
        assertEquals(0.0f,
                MachineAnimationRuntime.calculateSpeed("millstone", 20.0, false, true, false));
        assertEquals(0.0f,
                MachineAnimationRuntime.calculateSpeed("millstone", 20.0, true, false, false));
        assertEquals(0.0f,
                MachineAnimationRuntime.calculateSpeed("millstone", 20.0, true, true, true));
    }

    @Test
    void invalidRpmAndUnknownMachineNeverProduceInvalidAnimationSpeeds() {
        assertEquals(0.0f,
                MachineAnimationRuntime.calculateSpeed("millstone", Double.NaN, true, true, false));
        assertEquals(0.0f,
                MachineAnimationRuntime.calculateSpeed("millstone", Double.POSITIVE_INFINITY, true, true, false));
        assertEquals(0.0f,
                MachineAnimationRuntime.calculateSpeed("millstone", -1.0, true, true, false));
        assertEquals(0.0f,
                MachineAnimationRuntime.calculateSpeed("unknown_machine", 20.0, true, true, false));
    }

    @Test
    void speedIsCappedBelowTheHytaleApiLimit() {
        float speed = MachineAnimationRuntime.calculateSpeed(
                "millstone", 100_000.0, true, true, false);

        assertEquals(99.0f, speed);
    }

    @Test
    void everyStationaryMachineHasAnAnimationProfile() {
        KineticMachineCatalog.MACHINES.stream()
                .filter(machine -> machine.module() != KineticMachineCatalog.Module.VEHICLES)
                .filter(machine -> !FluidLevelVisualRuntime.hasProfile(machine.id()))
                .forEach(machine -> assertTrue(
                        MachineAnimationRuntime.hasAnimationProfile(machine.id()),
                        "Missing animation timing for " + machine.id()));
    }


    @Test
    void tankAndBasinUseFluidVolumePhaseInsteadOfMechanicalSpeed() {
        assertFalse(MachineAnimationRuntime.hasAnimationProfile("tank"));
        assertFalse(MachineAnimationRuntime.hasAnimationProfile("industrial_basin"));
        assertTrue(FluidLevelVisualRuntime.hasProfile("tank"));
        assertTrue(FluidLevelVisualRuntime.hasProfile("industrial_basin"));

        assertEquals(0.0f, FluidLevelVisualRuntime.phaseForVolume("tank", 0.0, 1000.0));
        assertEquals(50.0f, FluidLevelVisualRuntime.phaseForVolume("tank", 500.0, 1000.0));
        assertEquals(99.0f, FluidLevelVisualRuntime.phaseForVolume("tank", 1000.0, 1000.0));
        assertEquals(50.0f, FluidLevelVisualRuntime.phaseForVolume("industrial_basin", 50.0, 100.0));
        assertEquals(99.0f, FluidLevelVisualRuntime.phaseForVolume("industrial_basin", 150.0, 100.0));
        assertEquals(0.0f, FluidLevelVisualRuntime.phaseForVolume("tank", Double.NaN, 1000.0));
        assertEquals(0.0f, FluidLevelVisualRuntime.phaseForVolume("unknown", 50.0, 100.0));
    }

    @Test
    void authoredCycleRateMatchesTheClipFrameDuration() {
        assertEquals(16.0, MachineAnimationRuntime.authoredCycleRpm("waterwheel"), 0.0001);
        assertEquals(12.0, MachineAnimationRuntime.authoredCycleRpm("hand_crank"), 0.0001);
        assertEquals(10.0, MachineAnimationRuntime.authoredCycleRpm("windmill_shaft"), 0.0001);
        assertEquals(24.0, MachineAnimationRuntime.authoredCycleRpm("steam_engine"), 0.0001);
        assertEquals(0.0, MachineAnimationRuntime.authoredCycleRpm("not_a_machine"), 0.0001);
    }
}
