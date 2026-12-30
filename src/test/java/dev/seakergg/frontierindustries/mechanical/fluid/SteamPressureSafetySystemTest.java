package dev.seakergg.frontierindustries.mechanical.fluid;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SteamPressureSafetySystemTest {
    private static FluidNetwork networkWithSteam(double volume) {
        var network = new FluidNetwork();
        network.registerNode("steam-pipe", new FluidNetwork.NodeSpec(
                FluidNetwork.NodeKind.PIPE, 100.0, 100.0));
        network.fill("steam-pipe", SteamPressureSafetySystem.STEAM_FLUID_ID, volume);
        return network;
    }

    @Test
    void reliefValveVentsAtConfiguredRateAndReportsRemainingOverPressure() {
        var network = networkWithSteam(100.0);
        var profile = new SteamPressureSafetySystem.PipeProfile(70.0, 50.0, 10.0);

        var tick = SteamPressureSafetySystem.apply(
                network, Map.of("steam-pipe", profile), 1.0);

        assertEquals(10.0, tick.totalVentedVolume(), 1.0e-9);
        assertEquals(10.0, tick.pipes().get("steam-pipe").ventedVolume(), 1.0e-9);
        assertEquals(100.0, tick.pipes().get("steam-pipe").pressureBefore(), 1.0e-9);
        assertEquals(90.0, tick.pipes().get("steam-pipe").pressureAfter(), 1.0e-9);
        assertTrue(tick.pipes().get("steam-pipe").reliefActive());
        assertTrue(tick.pipes().get("steam-pipe").overPressure());
        assertEquals(90.0, network.snapshot().get("steam-pipe").volume(), 1.0e-9);
    }

    @Test
    void reliefValveReturnsPipeToOpeningPressureWhenRateAllows() {
        var network = networkWithSteam(100.0);
        var profile = new SteamPressureSafetySystem.PipeProfile(70.0, 50.0, 100.0);

        var tick = SteamPressureSafetySystem.apply(
                network, Map.of("steam-pipe", profile), 1.0);

        assertEquals(50.0, tick.totalVentedVolume(), 1.0e-9);
        assertEquals(50.0, tick.pipes().get("steam-pipe").pressureAfter(), 1.0e-9);
        assertFalse(tick.pipes().get("steam-pipe").overPressure());
    }

    @Test
    void ignoresNonSteamNodesAndNodesWithoutProfiles() {
        var network = new FluidNetwork();
        network.registerNode("water-pipe", new FluidNetwork.NodeSpec(
                FluidNetwork.NodeKind.PIPE, 100.0, 100.0));
        network.fill("water-pipe", "Fluid_Water", 100.0);

        var tick = SteamPressureSafetySystem.apply(
                network,
                Map.of("water-pipe",
                        new SteamPressureSafetySystem.PipeProfile(70.0, 50.0, 10.0)),
                1.0);

        assertEquals(0.0, tick.totalVentedVolume(), 1.0e-9);
        assertFalse(tick.pipes().get("water-pipe").reliefActive());
        assertEquals(100.0, network.snapshot().get("water-pipe").volume(), 1.0e-9);
    }

    @Test
    void rejectsInvalidReliefProfilesAndTickDurations() {
        assertThrows(IllegalArgumentException.class,
                () -> new SteamPressureSafetySystem.PipeProfile(40.0, 50.0, 10.0));
        assertThrows(IllegalArgumentException.class,
                () -> SteamPressureSafetySystem.apply(
                        networkWithSteam(10.0),
                        Map.of("steam-pipe",
                                new SteamPressureSafetySystem.PipeProfile(70.0, 50.0, 10.0)),
                        0.0));
    }
}
