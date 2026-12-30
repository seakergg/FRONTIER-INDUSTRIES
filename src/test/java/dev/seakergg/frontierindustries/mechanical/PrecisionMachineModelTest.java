package dev.seakergg.frontierindustries.mechanical;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PrecisionMachineModelTest {
    private static final Path MODELS = Path.of(
            "src/main/resources/Common/Blocks/FrontierIndustries");
    private static final Path ANIMATIONS = Path.of(
            "src/main/resources/Common/Blocks/Animations/FrontierIndustries");

    @Test
    void robotArmUsesACompleteNestedArticulationInsteadOfAStaticCluster() throws IOException {
        JsonObject model = read(MODELS.resolve("Robot_Arm.blockymodel"));
        JsonObject animation = read(ANIMATIONS.resolve("robot_arm.blockyanim"));
        JsonArray roots = model.getAsJsonArray("nodes");

        JsonObject shoulder = requireNode(roots, "ShoulderPivot");
        JsonObject upperArm = requireNode(shoulder.getAsJsonArray("children"), "UpperArmPivot");
        JsonObject elbow = requireNode(upperArm.getAsJsonArray("children"), "ElbowPivot");
        JsonObject gripper = requireNode(elbow.getAsJsonArray("children"), "GripperPivot");

        assertTrue(contains(roots, "TurntableBase"), "Robot arm needs a stable rotating base");
        assertTrue(contains(shoulder.getAsJsonArray("children"), "ShoulderHousing"));
        assertTrue(contains(upperArm.getAsJsonArray("children"), "UpperArmHousing"));
        assertTrue(contains(elbow.getAsJsonArray("children"), "ForearmHousing"));
        assertTrue(contains(gripper.getAsJsonArray("children"), "GripperPalm"));
        JsonObject leftFinger = requireNode(gripper.getAsJsonArray("children"), "FingerLeftPivot");
        JsonObject rightFinger = requireNode(gripper.getAsJsonArray("children"), "FingerRightPivot");
        assertTrue(contains(leftFinger.getAsJsonArray("children"), "GripperFingerLeft"));
        assertTrue(contains(leftFinger.getAsJsonArray("children"), "GripperInnerPadLeft"));
        assertTrue(contains(rightFinger.getAsJsonArray("children"), "GripperFingerRight"));
        assertTrue(contains(rightFinger.getAsJsonArray("children"), "GripperInnerPadRight"));

        JsonObject tracks = animation.getAsJsonObject("nodeAnimations");
        for (String pivot : new String[]{"ShoulderPivot", "UpperArmPivot", "ElbowPivot", "GripperPivot", "FingerLeftPivot", "FingerRightPivot"}) {
            assertTrue(tracks.has(pivot), "Robot arm animation is missing articulated pivot " + pivot);
            assertTrue(contains(roots, pivot), "Animation pivot " + pivot + " is absent from the model");
        }
        assertFalse(tracks.has("DeployPivot"),
                "Robot arm must not accidentally reuse the separate Deployer Arm pivot");
    }

    @Test
    void robotArmGripperFingersOpenInOppositeDirectionsAndReturnToNeutral() throws IOException {
        JsonObject animation = read(ANIMATIONS.resolve("robot_arm.blockyanim"));
        JsonObject tracks = animation.getAsJsonObject("nodeAnimations");

        JsonObject left = keyframeAt(tracks.getAsJsonObject("FingerLeftPivot")
                .getAsJsonArray("orientation"), 45);
        JsonObject right = keyframeAt(tracks.getAsJsonObject("FingerRightPivot")
                .getAsJsonArray("orientation"), 45);
        assertNotNull(left, "Left gripper finger needs an opening keyframe");
        assertNotNull(right, "Right gripper finger needs an opening keyframe");

        double leftZ = left.getAsJsonObject("delta").get("z").getAsDouble();
        double rightZ = right.getAsJsonObject("delta").get("z").getAsDouble();
        assertTrue(leftZ * rightZ < 0,
                "Gripper fingers must rotate in opposite directions to open symmetrically");
        assertEquals(Math.abs(leftZ), Math.abs(rightZ), 0.000001,
                "Gripper finger opening angles must be symmetrical");

        for (String pivot : new String[]{"FingerLeftPivot", "FingerRightPivot"}) {
            JsonArray frames = tracks.getAsJsonObject(pivot).getAsJsonArray("orientation");
            JsonObject neutral = keyframeAt(frames, 90);
            assertNotNull(neutral, pivot + " must return to neutral at the midpoint");
            JsonObject delta = neutral.getAsJsonObject("delta");
            assertEquals(0.0, delta.get("x").getAsDouble(), 0.000001);
            assertEquals(0.0, delta.get("y").getAsDouble(), 0.000001);
            assertEquals(0.0, delta.get("z").getAsDouble(), 0.000001);
            assertEquals(1.0, delta.get("w").getAsDouble(), 0.000001);
        }
    }

    @Test
    void tunnelDrillHasAFullCutterHeadAndAnimatesOnlyItsDedicatedRotor() throws IOException {
        JsonObject model = read(MODELS.resolve("Drill.blockymodel"));
        JsonObject animation = read(ANIMATIONS.resolve("drill.blockyanim"));
        JsonArray roots = model.getAsJsonArray("nodes");
        JsonObject cutter = requireNode(roots, "CutterHeadPivot");
        JsonArray cutterParts = cutter.getAsJsonArray("children");

        assertTrue(contains(roots, "CrawlerChassis"), "Tunnel drill needs a crawler chassis");
        assertTrue(contains(roots, "TrackLeft"), "Tunnel drill is missing its left track");
        assertTrue(contains(roots, "TrackRight"), "Tunnel drill is missing its right track");
        assertTrue(contains(roots, "MainShield"), "Tunnel drill is missing the cutter shield");
        assertTrue(contains(roots, "RearDriveHousing"), "Tunnel drill is missing its rear drive housing");

        Set<String> teeth = new HashSet<>();
        Set<String> rim = new HashSet<>();
        for (JsonElement element : cutterParts) {
            String name = element.getAsJsonObject().get("name").getAsString();
            if (name.matches("CuttingTooth[1-8]")) teeth.add(name);
            if (name.matches("CutterRimSegment[1-8]")) rim.add(name);
        }
        assertEquals(8, teeth.size(), "Cutter head must have eight distinct cutting teeth");
        assertEquals(8, rim.size(), "Cutter head must have eight rim segments");
        assertTrue(contains(cutterParts, "CutterHub"), "Cutter head needs a central drive hub");
        assertTrue(contains(cutterParts, "CutterCenterPlate"), "Cutter head needs a center plate");

        JsonObject tracks = animation.getAsJsonObject("nodeAnimations");
        assertTrue(tracks.has("CutterHeadPivot"), "Tunnel drill must animate its actual cutter head");
        assertFalse(tracks.has("DrillSpindle"), "Obsolete column-drill animation pivot must not remain");
    }

    private static JsonObject keyframeAt(JsonArray frames, int time) {
        for (JsonElement element : frames) {
            JsonObject frame = element.getAsJsonObject();
            if (frame.get("time").getAsInt() == time) return frame;
        }
        return null;
    }

    @Test
    void millstoneRotorUsesUniqueBodyNodeAndVerticalRotationAxis() throws IOException {
        JsonObject model = read(MODELS.resolve("Millstone.blockymodel"));
        JsonObject animation = read(ANIMATIONS.resolve("millstone.blockyanim"));
        JsonObject pivot = requireNode(model.getAsJsonArray("nodes"), "UpperStone");
        assertNotNull(requireNode(pivot.getAsJsonArray("children"), "UpperStoneBody"));
        assertFalse(pivot.getAsJsonArray("children").asList().stream()
                .anyMatch(n -> n.getAsJsonObject().get("name").getAsString().equals("UpperStone")),
                "Rotor body must not reuse its animated pivot name");

        JsonArray frames = animation.getAsJsonObject("nodeAnimations")
                .getAsJsonObject("UpperStone").getAsJsonArray("orientation");
        JsonObject quarterTurn = keyframeAt(frames, 45);
        assertNotNull(quarterTurn);
        JsonObject delta = quarterTurn.getAsJsonObject("delta");
        assertTrue(Math.abs(delta.get("y").getAsDouble()) > 0.7,
                "Horizontal millstone must rotate around its vertical Y axis");
        assertEquals(0.0, delta.get("x").getAsDouble(), 0.000001);
        assertEquals(0.0, delta.get("z").getAsDouble(), 0.000001);
    }

    @Test
    void crushingWheelsHaveAxialDrumsAndOppositeCounterRotation() throws IOException {
        JsonObject model = read(MODELS.resolve("Crushing_Wheels.blockymodel"));
        JsonObject animation = read(ANIMATIONS.resolve("crushing_wheels.blockyanim"));
        JsonArray roots = model.getAsJsonArray("nodes");
        JsonObject tracks = animation.getAsJsonObject("nodeAnimations");

        for (String side : new String[]{"LeftCrusher", "RightCrusher"}) {
            JsonObject pivot = requireNode(roots, side);
            JsonObject drum = requireNode(pivot.getAsJsonArray("children"), side + "Drum");
            JsonObject size = drum.getAsJsonObject("shape").getAsJsonObject("settings")
                    .getAsJsonObject("size");
            assertTrue(size.get("z").getAsDouble() > size.get("x").getAsDouble() * 2,
                    side + " drum axle must run through the machine depth");
            for (String suffix : new String[]{"ToothTop", "ToothBottom", "ToothFront", "ToothRear"}) {
                assertNotNull(requireNode(pivot.getAsJsonArray("children"), side + suffix),
                        side + " is missing radial crushing teeth");
            }
        }

        JsonObject left = keyframeAt(tracks.getAsJsonObject("LeftCrusher")
                .getAsJsonArray("orientation"), 45);
        JsonObject right = keyframeAt(tracks.getAsJsonObject("RightCrusher")
                .getAsJsonArray("orientation"), 45);
        assertNotNull(left);
        assertNotNull(right);
        double leftZ = left.getAsJsonObject("delta").get("z").getAsDouble();
        double rightZ = right.getAsJsonObject("delta").get("z").getAsDouble();
        assertTrue(leftZ * rightZ < 0,
                "Crusher drums must counter-rotate around their shared Z axle direction");
    }

    @Test
    void sawBladeRotatesAroundItsArborAxis() throws IOException {
        JsonObject model = read(MODELS.resolve("Saw.blockymodel"));
        JsonObject animation = read(ANIMATIONS.resolve("saw.blockyanim"));
        JsonObject disk = requireNode(model.getAsJsonArray("nodes"), "SawDisk");
        JsonObject blade = requireNode(disk.getAsJsonArray("children"), "SawBlade");
        JsonObject size = blade.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size");
        assertTrue(size.get("y").getAsDouble() > size.get("x").getAsDouble() * 5,
                "Saw blade must remain a thin disk perpendicular to its X arbor");

        JsonObject quarterTurn = keyframeAt(animation.getAsJsonObject("nodeAnimations")
                .getAsJsonObject("SawDisk").getAsJsonArray("orientation"), 30);
        assertNotNull(quarterTurn);
        JsonObject delta = quarterTurn.getAsJsonObject("delta");
        assertTrue(Math.abs(delta.get("x").getAsDouble()) > 0.7,
                "Saw blade must rotate around the X arbor");
        assertEquals(0.0, delta.get("z").getAsDouble(), 0.000001);
    }

    @Test
    void funnelHasFourSlopedBodyBracesAndSixRimFasteners() throws IOException {
        JsonArray roots = read(MODELS.resolve("Funnel.blockymodel")).getAsJsonArray("nodes");
        for (String name : new String[]{"FunnelBraceFront", "FunnelBraceBack",
                "FunnelBraceLeft", "FunnelBraceRight"}) {
            JsonObject brace = requireNode(roots, name);
            JsonObject size = brace.getAsJsonObject("shape").getAsJsonObject("settings")
                    .getAsJsonObject("size");
            assertEquals(3.0, size.get("x").getAsDouble(), 0.000001);
            assertEquals(15.0, size.get("y").getAsDouble(), 0.000001);
            assertEquals(3.0, size.get("z").getAsDouble(), 0.000001);
            assertEquals(128, brace.getAsJsonObject("shape").getAsJsonObject("textureLayout")
                    .getAsJsonObject("front").getAsJsonObject("offset").get("x").getAsInt());
        }
        for (String name : new String[]{"RimBoltA", "RimBoltB", "RimBoltC",
                "RimBoltD", "RimBoltE", "RimBoltF"}) {
            assertNotNull(requireNode(roots, name));
        }
        assertNotNull(requireNode(roots, "FunnelGate"));
    }

    @Test
    void spoutValveWheelHasReinforcedRadialSpokesAndFixedOutletFlange() throws IOException {
        JsonObject model = read(MODELS.resolve("Spout.blockymodel"));
        JsonArray roots = model.getAsJsonArray("nodes");
        JsonObject valve = requireNode(roots, "SpoutValve");
        JsonArray movingParts = valve.getAsJsonArray("children");
        for (String name : new String[]{"ValveWheelHub", "ValveSpokeHorizontal",
                "ValveSpokeVertical", "ValveSpokeDiagonalA", "ValveSpokeDiagonalB"}) {
            assertNotNull(requireNode(movingParts, name),
                    name + " must rotate with the valve wheel");
        }
        JsonArray tracks = read(ANIMATIONS.resolve("spout.blockyanim"))
                .getAsJsonObject("nodeAnimations").getAsJsonObject("SpoutValve")
                .getAsJsonArray("orientation");
        assertFalse(tracks.isEmpty(), "Valve wheel must retain its rotation animation");
        assertNotNull(requireNode(roots, "StemBronzeCollar"));
        assertNotNull(requireNode(roots, "OutletFlange"));
        for (int i = 1; i <= 4; i++) {
            assertNotNull(requireNode(roots, "OutletFlangeBolt" + i));
        }
    }

    @Test
    void tankHasEvenlyDistributedHoopRivetsAndSightGlassFasteners() throws IOException {
        JsonObject model = read(MODELS.resolve("Tank.blockymodel"));
        JsonArray roots = model.getAsJsonArray("nodes");
        for (String band : new String[]{"Upper", "Lower"}) {
            for (int i = 1; i <= 8; i++) {
                JsonObject rivet = requireNode(roots, band + "HoopRivet" + i);
                JsonObject size = rivet.getAsJsonObject("shape").getAsJsonObject("settings")
                        .getAsJsonObject("size");
                assertEquals(2.0, size.get("x").getAsDouble(), 0.000001);
                assertEquals(2.0, size.get("y").getAsDouble(), 0.000001);
                assertEquals(1.0, size.get("z").getAsDouble(), 0.000001);
                int tile = rivet.getAsJsonObject("shape").getAsJsonObject("textureLayout")
                        .getAsJsonObject("front").getAsJsonObject("offset").get("x").getAsInt();
                assertEquals(128, tile, "Hoop rivets must use the bronze atlas tile");
            }
        }
        for (String name : new String[]{"SightGlassBoltTopLeft", "SightGlassBoltTopRight",
                "SightGlassBoltBottomLeft", "SightGlassBoltBottomRight"}) {
            assertNotNull(requireNode(roots, name));
        }
    }

    @Test
    void pumpCylindersHaveSymmetricReinforcementAndFrontFasteners() throws IOException {
        JsonObject model = read(MODELS.resolve("Pump.blockymodel"));
        JsonArray roots = model.getAsJsonArray("nodes");
        for (String side : new String[]{"Left", "Right"}) {
            JsonObject cylinder = requireNode(roots, "PumpCylinder" + side.substring(0, 1));
            JsonArray details = cylinder.getAsJsonArray("children");
            JsonObject lower = requireNode(details, "CylinderLowerBand" + side);
            JsonObject upper = requireNode(details, "CylinderUpperBand" + side);
            JsonObject lowBolt = requireNode(details, "CylinderFrontBoltLow" + side);
            JsonObject highBolt = requireNode(details, "CylinderFrontBoltHigh" + side);
            assertEquals(-7.0, lower.get("position").getAsJsonObject().get("y").getAsDouble(), 0.000001);
            assertEquals(7.0, upper.get("position").getAsJsonObject().get("y").getAsDouble(), 0.000001);
            assertEquals(6.7, lowBolt.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001);
            assertEquals(6.7, highBolt.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001);
            for (JsonObject detail : new JsonObject[]{lower, upper, lowBolt, highBolt}) {
                JsonObject offset = detail.getAsJsonObject("shape").getAsJsonObject("textureLayout")
                        .getAsJsonObject("front").getAsJsonObject("offset");
                assertEquals(128, offset.get("x").getAsInt());
                assertEquals(0, offset.get("y").getAsInt());
            }
        }
    }

    @Test
    void pumpHasTwoIndependentlyAnimatedReciprocatingPistons() throws IOException {
        JsonObject model = read(MODELS.resolve("Pump.blockymodel"));
        JsonObject animation = read(ANIMATIONS.resolve("pump.blockyanim"));
        JsonArray roots = model.getAsJsonArray("nodes");

        for (String side : new String[]{"Left", "Right"}) {
            JsonObject piston = requireNode(roots, "Piston" + side + "Pivot");
            JsonArray parts = piston.getAsJsonArray("children");
            JsonObject head = requireNode(parts, "PistonHead" + side);
            JsonObject rod = requireNode(parts, "PistonRod" + side);
            assertNotNull(requireNode(parts, "PistonRodCollar" + side));
            assertEquals(7.0, head.getAsJsonObject("shape").getAsJsonObject("settings")
                    .getAsJsonObject("size").get("x").getAsDouble(), 0.000001);
            assertTrue(rod.getAsJsonObject("shape").getAsJsonObject("settings")
                    .getAsJsonObject("size").get("y").getAsDouble() >= 8.0);

            JsonArray travel = animation.getAsJsonObject("nodeAnimations")
                    .getAsJsonObject("Piston" + side + "Pivot").getAsJsonArray("position");
            JsonObject firstStroke = keyframeAt(travel, 38);
            JsonObject returnStroke = keyframeAt(travel, 113);
            assertNotNull(firstStroke);
            assertNotNull(returnStroke);
            assertNotEquals(0.0, firstStroke.getAsJsonObject("delta").get("y").getAsDouble());
            assertEquals(-firstStroke.getAsJsonObject("delta").get("y").getAsDouble(),
                    returnStroke.getAsJsonObject("delta").get("y").getAsDouble(), 0.000001);
        }

        double leftStroke = keyframeAt(animation.getAsJsonObject("nodeAnimations")
                .getAsJsonObject("PistonLeftPivot").getAsJsonArray("position"), 38)
                .getAsJsonObject("delta").get("y").getAsDouble();
        double rightStroke = keyframeAt(animation.getAsJsonObject("nodeAnimations")
                .getAsJsonObject("PistonRightPivot").getAsJsonArray("position"), 38)
                .getAsJsonObject("delta").get("y").getAsDouble();
        assertEquals(-leftStroke, rightStroke, 0.000001,
                "The two pump pistons must work in opposite phases");
    }

    @Test
    void pumpPistonMaterialsUseDistinctAlignedAtlasTiles() throws IOException {
        JsonObject model = read(MODELS.resolve("Pump.blockymodel"));
        JsonArray roots = model.getAsJsonArray("nodes");
        for (String name : new String[]{"PistonHeadLeft", "PistonRodLeft",
                "PistonHeadRight", "PistonRodRight", "PistonPackingLeft", "PistonPackingRight"}) {
            JsonObject part = requireNode(roots, name);
            JsonObject layout = part.getAsJsonObject("shape").getAsJsonObject("textureLayout");
            Set<Integer> tiles = new HashSet<>();
            for (var face : layout.entrySet()) {
                int x = face.getValue().getAsJsonObject().getAsJsonObject("offset")
                        .get("x").getAsInt();
                int y = face.getValue().getAsJsonObject().getAsJsonObject("offset")
                        .get("y").getAsInt();
                assertTrue(x >= 0 && x <= 640 && x % 128 == 0,
                        name + " has an invalid atlas tile");
                assertEquals(0, y, name + " must use the single-row industrial atlas");
                tiles.add(x);
            }
            assertEquals(1, tiles.size(), name + " must keep a consistent material on all faces");
        }
        assertNotEquals(
                requireNode(roots, "PistonHeadLeft").getAsJsonObject("shape")
                        .getAsJsonObject("textureLayout").getAsJsonObject("top")
                        .getAsJsonObject("offset").get("x").getAsInt(),
                requireNode(roots, "PistonRodLeft").getAsJsonObject("shape")
                        .getAsJsonObject("textureLayout").getAsJsonObject("top")
                        .getAsJsonObject("offset").get("x").getAsInt(),
                "Piston head and rod must use different atlas materials");
    }

    @Test
    void pumpRotorUsesItsFlywheelAxleAndHasStableDriveGeometry() throws IOException {
        JsonObject model = read(MODELS.resolve("Pump.blockymodel"));
        JsonObject animation = read(ANIMATIONS.resolve("pump.blockyanim"));
        JsonObject rotor = requireNode(model.getAsJsonArray("nodes"), "PumpRotor");
        JsonObject flywheel = requireNode(rotor.getAsJsonArray("children"), "Flywheel");
        JsonObject size = flywheel.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size");
        assertTrue(size.get("x").getAsDouble() > size.get("z").getAsDouble() * 4,
                "Pump flywheel must be a thin disc perpendicular to its Z axle");
        assertNotNull(requireNode(rotor.getAsJsonArray("children"), "DriveCrank"));
        assertNotNull(requireNode(rotor.getAsJsonArray("children"), "ConnectingRod"));

        JsonObject quarterTurn = keyframeAt(animation.getAsJsonObject("nodeAnimations")
                .getAsJsonObject("PumpRotor").getAsJsonArray("orientation"), 38);
        assertNotNull(quarterTurn);
        JsonObject delta = quarterTurn.getAsJsonObject("delta");
        assertTrue(Math.abs(delta.get("z").getAsDouble()) > 0.7,
                "Pump rotor must turn around its Z axle");
        assertEquals(0.0, delta.get("x").getAsDouble(), 0.000001);
        assertEquals(0.0, delta.get("y").getAsDouble(), 0.000001);
    }

    @Test
    void encasedFanRotorSpinsAroundTheDuctAxis() throws IOException {
        JsonObject model = read(MODELS.resolve("Encased_Fan.blockymodel"));
        JsonObject animation = read(ANIMATIONS.resolve("encased_fan.blockyanim"));
        JsonObject rotor = requireNode(model.getAsJsonArray("nodes"), "FanRotor");
        for (String blade : new String[]{"BladeN", "BladeS", "BladeE", "BladeW"}) {
            assertNotNull(requireNode(rotor.getAsJsonArray("children"), blade));
        }
        JsonObject quarterTurn = keyframeAt(animation.getAsJsonObject("nodeAnimations")
                .getAsJsonObject("FanRotor").getAsJsonArray("orientation"), 30);
        assertNotNull(quarterTurn);
        JsonObject delta = quarterTurn.getAsJsonObject("delta");
        assertTrue(Math.abs(delta.get("z").getAsDouble()) > 0.7,
                "Fan rotor must spin around the duct's Z axis");
        assertEquals(0.0, delta.get("x").getAsDouble(), 0.000001);
        assertEquals(0.0, delta.get("y").getAsDouble(), 0.000001);
    }

    @Test
    void tunnelDrillCutterCompletesAContinuousFullRotation() throws IOException {
        JsonObject animation = read(ANIMATIONS.resolve("drill.blockyanim"));
        JsonArray frames = animation.getAsJsonObject("nodeAnimations")
                .getAsJsonObject("CutterHeadPivot").getAsJsonArray("orientation");
        JsonObject quarter = keyframeAt(frames, 30);
        JsonObject half = keyframeAt(frames, 60);
        JsonObject threeQuarter = keyframeAt(frames, 90);
        JsonObject full = keyframeAt(frames, 120);
        assertNotNull(quarter);
        assertNotNull(half);
        assertNotNull(threeQuarter);
        assertNotNull(full);

        assertTrue(quarter.getAsJsonObject("delta").get("z").getAsDouble() > 0.7);
        assertEquals(1.0, half.getAsJsonObject("delta").get("z").getAsDouble(), 0.000001);
        JsonObject threeQuarterDelta = threeQuarter.getAsJsonObject("delta");
        assertTrue(threeQuarterDelta.get("z").getAsDouble() > 0.7,
                "Cutter must continue forward through 270 degrees, not reverse");
        assertTrue(threeQuarterDelta.get("w").getAsDouble() < -0.7);
        JsonObject fullDelta = full.getAsJsonObject("delta");
        assertEquals(0.0, fullDelta.get("z").getAsDouble(), 0.000001);
        assertEquals(-1.0, fullDelta.get("w").getAsDouble(), 0.000001,
                "Full revolution must end at the equivalent negative identity quaternion");
    }

    @Test
    void mechanicalPressRamMovesVerticallyWithinItsGuides() throws IOException {
        JsonObject model = read(MODELS.resolve("Mechanical_Presser.blockymodel"));
        JsonObject animation = read(ANIMATIONS.resolve("mechanical_presser.blockyanim"));
        JsonArray roots = model.getAsJsonArray("nodes");
        JsonObject ram = requireNode(roots, "PressRam");
        assertTrue(contains(ram.getAsJsonArray("children"), "RamStem"));
        assertTrue(contains(ram.getAsJsonArray("children"), "RamHead"));
        assertTrue(contains(roots, "RamGuideLeft"));
        assertTrue(contains(roots, "RamGuideRight"));

        JsonArray frames = animation.getAsJsonObject("nodeAnimations")
                .getAsJsonObject("PressRam").getAsJsonArray("position");
        JsonObject down = keyframeAt(frames, 45);
        JsonObject up = keyframeAt(frames, 135);
        assertNotNull(down);
        assertNotNull(up);
        assertTrue(down.getAsJsonObject("delta").get("y").getAsDouble() < 0,
                "Press ram must travel downward on its working stroke");
        assertTrue(up.getAsJsonObject("delta").get("y").getAsDouble() > 0,
                "Press ram must travel upward on its return stroke");
    }

    @Test
    void mixerHasVerticalShaftAndCrossedPaddles() throws IOException {
        JsonObject model = read(MODELS.resolve("Mixer.blockymodel"));
        JsonObject animation = read(ANIMATIONS.resolve("mixer.blockyanim"));
        JsonArray roots = model.getAsJsonArray("nodes");
        JsonObject shaft = requireNode(roots, "MixerShaft");
        assertTrue(shaft.get("position").getAsJsonObject().get("y").getAsDouble() > 0,
                "Mixer shaft pivot must be above the vat");
        JsonArray parts = shaft.getAsJsonArray("children");
        JsonObject paddleA = requireNode(parts, "PaddleA");
        JsonObject paddleB = requireNode(parts, "PaddleB");
        JsonObject a = paddleA.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size");
        JsonObject b = paddleB.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size");
        assertTrue(a.get("x").getAsDouble() > a.get("z").getAsDouble() * 4,
                "First mixer paddle must span across the shaft");
        assertTrue(b.get("z").getAsDouble() > b.get("x").getAsDouble() * 4,
                "Second mixer paddle must cross the first paddle");

        JsonArray frames = animation.getAsJsonObject("nodeAnimations")
                .getAsJsonObject("MixerShaft").getAsJsonArray("orientation");
        JsonObject quarterTurn = keyframeAt(frames, 45);
        assertNotNull(quarterTurn);
        JsonObject delta = quarterTurn.getAsJsonObject("delta");
        assertTrue(Math.abs(delta.get("y").getAsDouble()) > 0.7,
                "Mixer must rotate around its vertical Y shaft");
        assertEquals(0.0, delta.get("x").getAsDouble(), 0.000001);
        assertEquals(0.0, delta.get("z").getAsDouble(), 0.000001);
    }

    @Test
    void mechanicalPressFlywheelRotatesAroundItsAxle() throws IOException {
        JsonObject model = read(MODELS.resolve("Mechanical_Presser.blockymodel"));
        JsonObject animation = read(ANIMATIONS.resolve("mechanical_presser.blockyanim"));
        JsonObject flywheel = requireNode(model.getAsJsonArray("nodes"), "Flywheel");
        JsonObject disc = requireNode(flywheel.getAsJsonArray("children"), "FlywheelDisc");
        JsonObject size = disc.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size");
        assertTrue(size.get("y").getAsDouble() > size.get("x").getAsDouble() * 3,
                "Flywheel disc must lie in the YZ plane with an X axle");

        JsonArray frames = animation.getAsJsonObject("nodeAnimations")
                .getAsJsonObject("Flywheel").getAsJsonArray("orientation");
        JsonObject quarterTurn = keyframeAt(frames, 45);
        assertNotNull(quarterTurn, "Flywheel needs a quarter-turn keyframe");
        JsonObject delta = quarterTurn.getAsJsonObject("delta");
        assertTrue(Math.abs(delta.get("x").getAsDouble()) > 0.7,
                "Flywheel must rotate around its X axle");
        assertEquals(0.0, delta.get("z").getAsDouble(), 0.000001,
                "Flywheel must not rotate around the face normal");
    }

    @Test
    void conveyorRollersUseTransverseAxlesAndAnimateAroundThoseAxles() throws IOException {
        JsonObject model = read(MODELS.resolve("Conveyor_Belt.blockymodel"));
        JsonObject animation = read(ANIMATIONS.resolve("conveyor_belt.blockyanim"));
        JsonArray roots = model.getAsJsonArray("nodes");

        for (String pivot : new String[]{"DriveRoller", "ReturnRoller"}) {
            JsonObject rollerPivot = requireNode(roots, pivot);
            JsonObject roller = requireNode(rollerPivot.getAsJsonArray("children"),
                    pivot + "Core");
            JsonObject size = roller.getAsJsonObject("shape")
                    .getAsJsonObject("settings").getAsJsonObject("size");
            assertTrue(size.get("x").getAsDouble() > size.get("y").getAsDouble() * 3,
                    pivot + " must span the belt width along its axle");
            assertEquals(size.get("y").getAsDouble(), size.get("z").getAsDouble(), 0.000001,
                    pivot + " must have a round, symmetric roller cross-section");

            JsonArray frames = animation.getAsJsonObject("nodeAnimations")
                    .getAsJsonObject(pivot).getAsJsonArray("orientation");
            JsonObject quarterTurn = keyframeAt(frames, 30);
            assertNotNull(quarterTurn, pivot + " needs a quarter-turn keyframe");
            JsonObject delta = quarterTurn.getAsJsonObject("delta");
            assertTrue(Math.abs(delta.get("x").getAsDouble()) > 0.7,
                    pivot + " must rotate around its transverse X axle");
            assertEquals(0.0, delta.get("z").getAsDouble(), 0.000001,
                    pivot + " must not rotate around the belt travel axis");
        }
    }


    @Test
    void encasedFanHasReinforcedBladeTipsAndFourCornerMotorFasteners() throws IOException {
        JsonObject model = read(MODELS.resolve("Encased_Fan.blockymodel"));
        JsonArray roots = model.getAsJsonArray("nodes");
        JsonObject rotor = requireNode(roots, "FanRotor");
        JsonArray blades = rotor.getAsJsonArray("children");
        for (String tip : new String[]{
                "BladeTipNorth", "BladeTipSouth", "BladeTipEast", "BladeTipWest"}) {
            JsonObject node = requireNode(blades, tip);
            JsonObject size = node.getAsJsonObject("shape").getAsJsonObject("settings")
                    .getAsJsonObject("size");
            assertTrue(size.get("x").getAsDouble() >= 3 || size.get("y").getAsDouble() >= 3,
                    tip + " must have visible reinforced geometry");
        }
        for (String bolt : new String[]{
                "MotorBoltTopLeft", "MotorBoltTopRight",
                "MotorBoltRearLeft", "MotorBoltRearRight"}) {
            assertNotNull(requireNode(roots, bolt), "Fan housing is missing " + bolt);
        }
        assertEquals(4, blades.asList().stream()
                .filter(e -> e.getAsJsonObject().get("name").getAsString().startsWith("BladeTip"))
                .count(), "Fan must have four blade-tip reinforcements");
    }


    @Test
    void handCrankGripHasContinuousHandleAndAlignedRetainers() throws IOException {
        JsonObject model = read(MODELS.resolve("Hand_Crank.blockymodel"));
        JsonObject rotor = requireNode(model.getAsJsonArray("nodes"), "CrankRotor");
        JsonArray parts = rotor.getAsJsonArray("children");
        JsonObject grip = requireNode(parts, "WoodGrip");
        JsonObject cap = requireNode(parts, "GripEndCap");
        JsonObject ferrule = requireNode(parts, "GripFerrule");
        JsonObject retainer = requireNode(parts, "GripRetainer");

        JsonObject gripSize = grip.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size");
        assertEquals(12.0, gripSize.get("x").getAsDouble(), 0.000001);
        assertEquals(7.0, gripSize.get("y").getAsDouble(), 0.000001);
        assertEquals(7.0, gripSize.get("z").getAsDouble(), 0.000001);
        for (JsonObject fitting : new JsonObject[]{cap, ferrule, retainer}) {
            assertEquals(0.0, fitting.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001);
        }
        assertEquals(128.0, ferrule.getAsJsonObject("shape").getAsJsonObject("textureLayout")
                .getAsJsonObject("front").getAsJsonObject("offset").get("x").getAsDouble(), 0.000001);
        assertEquals(128.0, retainer.getAsJsonObject("shape").getAsJsonObject("textureLayout")
                .getAsJsonObject("front").getAsJsonObject("offset").get("x").getAsDouble(), 0.000001);

        JsonObject animation = read(ANIMATIONS.resolve("hand_crank.blockyanim"));
        assertTrue(animation.getAsJsonObject("nodeAnimations").has("CrankRotor"),
                "Grip and retainers must follow the rotating crank assembly");
    }

    @Test
    void windmillSailsHaveSymmetricOakSparsAndBronzeRootClampsOnTheAnimatedRotor() throws IOException {
        JsonObject model = read(MODELS.resolve("Windmill_Shaft.blockymodel"));
        JsonObject animation = read(ANIMATIONS.resolve("windmill_shaft.blockyanim"));
        JsonObject root = requireNode(model.getAsJsonArray("nodes"), "MachineRoot");
        JsonObject mast = requireNode(root.getAsJsonArray("children"), "Mast");
        JsonObject rotor = requireNode(root.getAsJsonArray("children"), "WindRotor");
        JsonArray parts = rotor.getAsJsonArray("children");

        assertFalse(contains(rotor.getAsJsonArray("children"), "Mast"),
                "Stationary mast must remain outside the rotating hierarchy");
        assertNotNull(mast);
        for (String sail : new String[]{"SailNorth", "SailSouth", "SailEast", "SailWest"}) {
            assertNotNull(requireNode(parts, sail), "Windmill is missing " + sail);
        }

        String[] spars = {
                "SailSparNorthLeft", "SailSparNorthRight",
                "SailSparSouthLeft", "SailSparSouthRight",
                "SailSparEastUpper", "SailSparEastLower",
                "SailSparWestUpper", "SailSparWestLower"
        };
        for (String name : spars) {
            JsonObject spar = requireNode(parts, name);
            JsonObject shape = spar.getAsJsonObject("shape");
            JsonObject size = shape.getAsJsonObject("settings").getAsJsonObject("size");
            assertEquals(256.0, shape.getAsJsonObject("textureLayout")
                    .getAsJsonObject("front").getAsJsonObject("offset").get("x").getAsDouble(),
                    0.000001, name + " must use the oak material tile");
            assertEquals(1.0, size.get("x").getAsDouble() == 1.0
                    ? size.get("x").getAsDouble() : size.get("y").getAsDouble(), 0.000001,
                    name + " must use a one-unit pixel-aligned spar width");
            assertEquals(2.0, size.get("z").getAsDouble(), 0.000001,
                    name + " must stay flush with the canvas depth");
        }

        assertEquals(-2.5, requireNode(parts, "SailSparNorthLeft")
                .getAsJsonObject("position").get("x").getAsDouble(), 0.000001);
        assertEquals(2.5, requireNode(parts, "SailSparNorthRight")
                .getAsJsonObject("position").get("x").getAsDouble(), 0.000001);
        assertEquals(2.5, requireNode(parts, "SailSparEastUpper")
                .getAsJsonObject("position").get("y").getAsDouble(), 0.000001);
        assertEquals(-2.5, requireNode(parts, "SailSparEastLower")
                .getAsJsonObject("position").get("y").getAsDouble(), 0.000001);

        for (String clampName : new String[]{
                "SailRootClampNorth", "SailRootClampSouth",
                "SailRootClampEast", "SailRootClampWest"}) {
            JsonObject clamp = requireNode(parts, clampName);
            assertEquals(128.0, clamp.getAsJsonObject("shape")
                    .getAsJsonObject("textureLayout").getAsJsonObject("front")
                    .getAsJsonObject("offset").get("x").getAsDouble(), 0.000001,
                    clampName + " must use the bronze material tile");
        }
        assertEquals(6.0, requireNode(parts, "SailRootClampNorth")
                .getAsJsonObject("position").get("y").getAsDouble(), 0.000001);
        assertEquals(-6.0, requireNode(parts, "SailRootClampSouth")
                .getAsJsonObject("position").get("y").getAsDouble(), 0.000001);
        assertEquals(6.0, requireNode(parts, "SailRootClampEast")
                .getAsJsonObject("position").get("x").getAsDouble(), 0.000001);
        assertEquals(-6.0, requireNode(parts, "SailRootClampWest")
                .getAsJsonObject("position").get("x").getAsDouble(), 0.000001);

        JsonArray frames = animation.getAsJsonObject("nodeAnimations")
                .getAsJsonObject("WindRotor").getAsJsonArray("orientation");
        assertEquals(5, frames.size());
        assertEquals(360, animation.get("duration").getAsInt(),
                "Windmill animation must complete one full revolution");
        int[] expectedTimes = {0, 90, 180, 270, 360};
        double previousX = 0.0;
        double previousY = 0.0;
        double previousZ = 0.0;
        double previousW = 1.0;
        for (int i = 0; i < frames.size(); i++) {
            JsonObject frame = frames.get(i).getAsJsonObject();
            assertEquals(expectedTimes[i], frame.get("time").getAsInt());
            assertEquals("linear", frame.get("interpolationType").getAsString(),
                    "Windmill rotor must not pause between quarter turns");
            JsonObject q = frame.getAsJsonObject("delta");
            double x = q.get("x").getAsDouble();
            double y = q.get("y").getAsDouble();
            double z = q.get("z").getAsDouble();
            double w = q.get("w").getAsDouble();
            double norm = Math.sqrt(x * x + y * y + z * z + w * w);
            assertEquals(1.0, norm, 0.000001,
                    "Windmill rotor keyframe quaternion must be normalized");
            assertEquals(0.0, x, 0.000001, "Rotor must not tilt around X");
            assertEquals(0.0, y, 0.000001, "Rotor must not tilt around Y");
            if (i > 0) {
                double stepDot = Math.abs(previousX * x + previousY * y
                        + previousZ * z + previousW * w);
                assertEquals(Math.cos(Math.toRadians(45.0)), stepDot, 0.000001,
                        "Each 90-degree interval must use the same angular step");
            }
            previousX = x;
            previousY = y;
            previousZ = z;
            previousW = w;
        }
        assertEquals(0.0, Math.abs(previousX * 0.0 + previousY * 0.0
                + previousZ * 0.0 + previousW * 1.0), 0.000001,
                "A full revolution must end at the same physical orientation as its start");
    }

    @Test
    void waterwheelFitsThreeByThreeByOneBlockEnvelope() throws IOException {
        JsonObject model = read(MODELS.resolve("Waterwheel.blockymodel"));
        JsonObject root = requireNode(model.getAsJsonArray("nodes"), "MachineRoot");
        JsonObject rotor = requireNode(root.getAsJsonArray("children"), "WheelRotor");
        assertEquals(0.0, rotor.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001,
                "Waterwheel rotor must be centered in the one-block depth envelope");
        JsonObject axle = requireNode(rotor.getAsJsonArray("children"), "Axle");
        JsonObject axleSize = axle.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size");
        assertEquals(16.0, axleSize.get("z").getAsDouble(), 0.000001,
                "Waterwheel axle must fit within one block of depth");
        for (int i = 1; i <= 8; i++) {
            assertNotNull(requireNode(rotor.getAsJsonArray("children"), "RimSegment" + i));
            assertNotNull(requireNode(rotor.getAsJsonArray("children"), "Spoke" + i));
            JsonObject bucket = requireNode(rotor.getAsJsonArray("children"), "WaterBucket" + i);
            JsonArray bucketDetails = bucket.getAsJsonArray("children");
            assertNotNull(requireNode(bucketDetails, "BucketSideBandLeft" + i));
            assertNotNull(requireNode(bucketDetails, "BucketSideBandRight" + i));
            assertNotNull(requireNode(bucketDetails, "BucketOuterLip" + i));
        }
        double maxRadius = 0.0;
        for (int i = 1; i <= 8; i++) {
            JsonObject bucket = requireNode(rotor.getAsJsonArray("children"), "WaterBucket" + i);
            JsonObject pos = bucket.get("position").getAsJsonObject();
            JsonObject size = bucket.getAsJsonObject("shape").getAsJsonObject("settings")
                    .getAsJsonObject("size");
            maxRadius = Math.max(maxRadius, Math.hypot(pos.get("x").getAsDouble(),
                    pos.get("y").getAsDouble()) + size.get("x").getAsDouble() / 2.0);
        }
        assertTrue(maxRadius <= 24.0,
                "Waterwheel must stay inside the 3x3-block (48 model-unit) face");
        double[] bounds = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
        collectBounds(model.getAsJsonArray("nodes"), new double[]{0, 0, 0},
                new double[]{0, 0, 0, 1}, bounds);
        assertTrue(bounds[0] >= -24.0 && bounds[3] <= 24.0,
                "Waterwheel geometry exceeds the 3-block width: " + bounds[0] + ".." + bounds[3]);
        assertTrue(bounds[1] >= -24.0 && bounds[4] <= 24.0,
                "Waterwheel geometry exceeds the 3-block height: " + bounds[1] + ".." + bounds[4]);
        assertTrue(bounds[2] >= -8.0 && bounds[5] <= 8.0,
                "Waterwheel geometry exceeds the 1-block depth: " + bounds[2] + ".." + bounds[5]);
    }

    @Test
    void waterwheelCompletesAContinuousForwardRotationAroundItsAxle() throws IOException {
        JsonObject animation = read(ANIMATIONS.resolve("waterwheel.blockyanim"));
        JsonArray frames = animation.getAsJsonObject("nodeAnimations")
                .getAsJsonObject("WheelRotor").getAsJsonArray("orientation");
        assertEquals(225, animation.get("duration").getAsInt());
        JsonObject quarter = keyframeAt(frames, 56);
        JsonObject half = keyframeAt(frames, 113);
        JsonObject threeQuarter = keyframeAt(frames, 169);
        JsonObject full = keyframeAt(frames, 225);
        assertNotNull(quarter);
        assertNotNull(half);
        assertNotNull(threeQuarter);
        assertNotNull(full);

        for (JsonObject frame : new JsonObject[]{quarter, half, threeQuarter, full}) {
            JsonObject delta = frame.getAsJsonObject("delta");
            assertEquals(0.0, delta.get("x").getAsDouble(), 0.000001);
            assertEquals(0.0, delta.get("y").getAsDouble(), 0.000001);
            assertTrue(delta.get("z").getAsDouble() >= 0.0,
                    "Waterwheel must rotate forward around its Z axle");
        }
        assertEquals(1.0, half.getAsJsonObject("delta").get("z").getAsDouble(), 0.000001);
        assertTrue(threeQuarter.getAsJsonObject("delta").get("w").getAsDouble() < -0.7,
                "Waterwheel must continue through 270 degrees without reversing");
        assertEquals(-1.0, full.getAsJsonObject("delta").get("w").getAsDouble(), 0.000001,
                "Waterwheel must complete a full revolution");
    }

    @Test
    void tunnelFrameHasSymmetricPostBandsAndRoofAndFootFasteners() throws IOException {
        JsonObject model = read(MODELS.resolve("Tunnel.blockymodel"));
        JsonArray nodes = model.getAsJsonArray("nodes");
        for (String name : new String[]{"LeftPostUpperBand", "RightPostUpperBand",
                "LeftPostLowerBand", "RightPostLowerBand"}) {
            JsonObject band = requireNode(nodes, name);
            JsonObject size = band.getAsJsonObject("shape").getAsJsonObject("settings")
                    .getAsJsonObject("size");
            assertEquals(6.0, size.get("x").getAsDouble(), 0.000001);
            assertEquals(2.0, size.get("y").getAsDouble(), 0.000001);
            assertEquals(1.0, size.get("z").getAsDouble(), 0.000001);
            assertEquals(128, band.getAsJsonObject("shape").getAsJsonObject("textureLayout")
                    .getAsJsonObject("front").getAsJsonObject("offset").get("x").getAsInt());
        }
        for (String name : new String[]{"LeftFootBoltFront", "RightFootBoltFront",
                "LeftRoofBoltFront", "RightRoofBoltFront",
                "LeftRoofBoltBack", "RightRoofBoltBack"}) {
            JsonObject bolt = requireNode(nodes, name);
            JsonObject size = bolt.getAsJsonObject("shape").getAsJsonObject("settings")
                    .getAsJsonObject("size");
            assertEquals(2.0, size.get("x").getAsDouble(), 0.000001);
            assertEquals(2.0, size.get("y").getAsDouble(), 0.000001);
            assertEquals(1.0, size.get("z").getAsDouble(), 0.000001);
        }
    }

    @Test
    void craftingGridHasSymmetricFrameBandsAndFourBaseMountingBolts() throws IOException {
        JsonObject model = read(MODELS.resolve("Crafting_Grid.blockymodel"));
        JsonArray nodes = model.getAsJsonArray("nodes");
        for (String name : new String[]{"LeftFrameUpperBand", "RightFrameUpperBand",
                "LeftFrameLowerBand", "RightFrameLowerBand"}) {
            JsonObject band = requireNode(nodes, name);
            JsonObject size = band.getAsJsonObject("shape").getAsJsonObject("settings")
                    .getAsJsonObject("size");
            assertEquals(6.0, size.get("x").getAsDouble(), 0.000001);
            assertEquals(2.0, size.get("y").getAsDouble(), 0.000001);
            assertEquals(1.0, size.get("z").getAsDouble(), 0.000001);
            assertEquals(128, band.getAsJsonObject("shape").getAsJsonObject("textureLayout")
                    .getAsJsonObject("front").getAsJsonObject("offset").get("x").getAsInt());
        }
        for (String name : new String[]{"BaseBoltFrontLeft", "BaseBoltFrontRight",
                "BaseBoltBackLeft", "BaseBoltBackRight"}) {
            JsonObject bolt = requireNode(nodes, name);
            JsonObject size = bolt.getAsJsonObject("shape").getAsJsonObject("settings")
                    .getAsJsonObject("size");
            assertEquals(2.0, size.get("x").getAsDouble(), 0.000001);
            assertEquals(2.0, size.get("y").getAsDouble(), 0.000001);
            assertEquals(1.0, size.get("z").getAsDouble(), 0.000001);
        }
    }

    @Test
    void steamBoilerHasEvenHoopRivetsAndFourFootMountingBolts() throws IOException {
        JsonObject model = read(MODELS.resolve("Steam_Boiler.blockymodel"));
        JsonArray nodes = model.getAsJsonArray("nodes");
        for (String prefix : new String[]{"Front", "Rear"}) {
            for (int i = 1; i <= 8; i++) {
                JsonObject rivet = requireNode(nodes, prefix + "HoopRivet" + i);
                JsonObject size = rivet.getAsJsonObject("shape").getAsJsonObject("settings")
                        .getAsJsonObject("size");
                assertEquals(2.0, size.get("x").getAsDouble(), 0.000001);
                assertEquals(2.0, size.get("y").getAsDouble(), 0.000001);
                assertEquals(1.0, size.get("z").getAsDouble(), 0.000001);
            }
        }
        for (String name : new String[]{"BoilerFootBoltFrontLeft", "BoilerFootBoltFrontRight",
                "BoilerFootBoltRearLeft", "BoilerFootBoltRearRight"}) {
            JsonObject bolt = requireNode(nodes, name);
            JsonObject size = bolt.getAsJsonObject("shape").getAsJsonObject("settings")
                    .getAsJsonObject("size");
            assertEquals(2.0, size.get("x").getAsDouble(), 0.000001);
            assertEquals(2.0, size.get("y").getAsDouble(), 0.000001);
            assertEquals(1.0, size.get("z").getAsDouble(), 0.000001);
        }
    }

    @Test
    void steamEngineCylinderHasAlignedEndCapsAndRadialReinforcementBands() throws IOException {
        JsonArray roots = read(MODELS.resolve("Steam_Engine.blockymodel")).getAsJsonArray("nodes");
        JsonObject frontCap = requireNode(roots, "CylinderCap");
        JsonObject rearCap = requireNode(roots, "RearCylinderCap");
        assertEquals(-12.0, frontCap.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        assertEquals(12.0, rearCap.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        for (JsonObject cap : new JsonObject[]{frontCap, rearCap}) {
            JsonObject size = cap.getAsJsonObject("shape").getAsJsonObject("settings")
                    .getAsJsonObject("size");
            assertEquals(3.0, size.get("x").getAsDouble(), 0.000001);
            assertEquals(16.0, size.get("y").getAsDouble(), 0.000001);
            assertEquals(15.0, size.get("z").getAsDouble(), 0.000001);
        }
        JsonObject frontBand = requireNode(roots, "CylinderBandFront");
        JsonObject rearBand = requireNode(roots, "CylinderBandRear");
        assertEquals(-frontBand.get("position").getAsJsonObject().get("x").getAsDouble(),
                rearBand.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        for (JsonObject band : new JsonObject[]{frontBand, rearBand}) {
            JsonObject size = band.getAsJsonObject("shape").getAsJsonObject("settings")
                    .getAsJsonObject("size");
            assertEquals(2.0, size.get("x").getAsDouble(), 0.000001);
            assertEquals(14.0, size.get("y").getAsDouble(), 0.000001);
            assertEquals(13.0, size.get("z").getAsDouble(), 0.000001);
        }
        for (String name : new String[]{"CylinderFrontBoltUpper", "CylinderFrontBoltLower",
                "CylinderFrontBoltUpperRearSide", "CylinderFrontBoltLowerRearSide",
                "CylinderRearBoltUpper", "CylinderRearBoltLower",
                "CylinderRearBoltUpperRearSide", "CylinderRearBoltLowerRearSide"}) {
            assertNotNull(requireNode(roots, name), "Cylinder cap fixing missing: " + name);
        }
    }

    @Test
    void steamEngineHasTopMountedSteamInletAndBoltedInspectionPlate() throws IOException {
        JsonArray roots = read(MODELS.resolve("Steam_Engine.blockymodel")).getAsJsonArray("nodes");
        for (String name : new String[]{"SteamInletNeck", "SteamInletPipe", "SteamInletFlange",
                "SteamInletFlangeBoltFrontLeft", "SteamInletFlangeBoltFrontRight",
                "SteamInletFlangeBoltRearLeft", "SteamInletFlangeBoltRearRight",
                "CylinderInspectionPlate"}) {
            assertNotNull(requireNode(roots, name), "Missing steam cylinder fitting: " + name);
        }
        JsonObject neck = requireNode(roots, "SteamInletNeck");
        JsonObject pipe = requireNode(roots, "SteamInletPipe");
        JsonObject flange = requireNode(roots, "SteamInletFlange");
        assertTrue(neck.get("position").getAsJsonObject().get("y").getAsDouble() > 6.5,
                "Steam inlet neck must sit above the cylinder shell");
        assertTrue(pipe.get("position").getAsJsonObject().get("y").getAsDouble()
                > neck.get("position").getAsJsonObject().get("y").getAsDouble(),
                "Steam inlet pipe must extend upward from the neck");
        assertEquals(9.0, flange.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size").get("x").getAsDouble(), 0.000001);
        JsonObject leftFront = requireNode(roots, "SteamInletFlangeBoltFrontLeft");
        JsonObject rightFront = requireNode(roots, "SteamInletFlangeBoltFrontRight");
        assertEquals(-leftFront.get("position").getAsJsonObject().get("x").getAsDouble(),
                rightFront.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        JsonObject plate = requireNode(roots, "CylinderInspectionPlate");
        assertTrue(plate.get("position").getAsJsonObject().get("y").getAsDouble() < -6.5,
                "Inspection plate must sit beneath the cylinder shell");
    }

    @Test
    void steamEngineSteamInletUnionHasPairedCollarsAndSymmetricFasteners() throws IOException {
        JsonArray roots = read(MODELS.resolve("Steam_Engine.blockymodel")).getAsJsonArray("nodes");
        JsonObject lower = requireNode(roots, "SteamInletLowerUnionCollar");
        JsonObject upper = requireNode(roots, "SteamInletUpperUnionCollar");
        JsonObject core = requireNode(roots, "SteamInletUnionCore");
        double lowerY = lower.get("position").getAsJsonObject().get("y").getAsDouble();
        double upperY = upper.get("position").getAsJsonObject().get("y").getAsDouble();
        assertTrue(upperY > lowerY, "Upper union collar must sit above the lower collar");
        assertEquals(3.2, upperY - lowerY, 0.000001,
                "Union collars must be evenly spaced around the pipe coupling");
        assertEquals(4.8, core.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size").get("x").getAsDouble(), 0.000001);
        JsonObject frontLeft = requireNode(roots, "SteamInletUnionBoltFrontLeft");
        JsonObject frontRight = requireNode(roots, "SteamInletUnionBoltFrontRight");
        JsonObject rearLeft = requireNode(roots, "SteamInletUnionBoltRearLeft");
        JsonObject rearRight = requireNode(roots, "SteamInletUnionBoltRearRight");
        assertEquals(-frontLeft.get("position").getAsJsonObject().get("x").getAsDouble(),
                frontRight.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        assertEquals(frontLeft.get("position").getAsJsonObject().get("z").getAsDouble(),
                frontRight.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001);
        assertEquals(frontLeft.get("position").getAsJsonObject().get("x").getAsDouble(),
                rearLeft.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        assertEquals(-frontLeft.get("position").getAsJsonObject().get("z").getAsDouble(),
                rearLeft.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001);
        assertEquals(frontRight.get("position").getAsJsonObject().get("x").getAsDouble(),
                rearRight.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        assertEquals(-frontRight.get("position").getAsJsonObject().get("z").getAsDouble(),
                rearRight.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001);
    }

    @Test
    void steamEngineFlywheelHasCoaxialAxleStubsAndSymmetricHubBolts() throws IOException {
        JsonArray roots = read(MODELS.resolve("Steam_Engine.blockymodel")).getAsJsonArray("nodes");
        JsonObject flywheel = requireNode(roots, "Flywheel");
        JsonArray children = flywheel.getAsJsonArray("children");
        JsonObject frontAxle = requireNode(children, "FlywheelFrontAxleStub");
        JsonObject rearAxle = requireNode(children, "FlywheelRearAxleStub");
        JsonObject frontCollar = requireNode(children, "FlywheelFrontAxleCollar");
        JsonObject rearCollar = requireNode(children, "FlywheelRearAxleCollar");
        for (JsonObject axle : new JsonObject[]{frontAxle, rearAxle}) {
            JsonObject pos = axle.getAsJsonObject("position");
            JsonObject size = axle.getAsJsonObject("shape").getAsJsonObject("settings").getAsJsonObject("size");
            assertEquals(0.0, pos.get("x").getAsDouble(), 0.000001);
            assertEquals(0.0, pos.get("y").getAsDouble(), 0.000001);
            assertEquals(4.0, size.get("x").getAsDouble(), 0.000001);
            assertEquals(4.0, size.get("y").getAsDouble(), 0.000001);
        }
        assertEquals(13.5, frontAxle.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001);
        assertEquals(-11.5, rearAxle.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001);
        assertEquals(20.4, frontCollar.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001);
        assertEquals(-18.4, rearCollar.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001);
        assertEquals(14.0, frontAxle.get("shape").getAsJsonObject().get("settings").getAsJsonObject()
                .get("size").getAsJsonObject().get("z").getAsDouble(), 0.000001);
        assertEquals(14.0, rearAxle.get("shape").getAsJsonObject().get("settings").getAsJsonObject()
                .get("size").getAsJsonObject().get("z").getAsDouble(), 0.000001);
        assertTrue(overlapsAlongZ(frontAxle, 15.5, 4.0),
                "Front axle stub must pass through the stationary front bearing");
        assertTrue(overlapsAlongZ(rearAxle, -13.5, 4.0),
                "Rear axle stub must pass through the stationary rear bearing");
        JsonObject upperLeft = requireNode(children, "FlywheelHubBoltUpperLeft");
        JsonObject upperRight = requireNode(children, "FlywheelHubBoltUpperRight");
        JsonObject lowerLeft = requireNode(children, "FlywheelHubBoltLowerLeft");
        JsonObject lowerRight = requireNode(children, "FlywheelHubBoltLowerRight");
        assertEquals(-upperLeft.get("position").getAsJsonObject().get("x").getAsDouble(),
                upperRight.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        assertEquals(upperLeft.get("position").getAsJsonObject().get("y").getAsDouble(),
                upperRight.get("position").getAsJsonObject().get("y").getAsDouble(), 0.000001);
        assertEquals(upperLeft.get("position").getAsJsonObject().get("x").getAsDouble(),
                lowerLeft.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        assertEquals(-upperLeft.get("position").getAsJsonObject().get("y").getAsDouble(),
                lowerLeft.get("position").getAsJsonObject().get("y").getAsDouble(), 0.000001);
        assertEquals(upperRight.get("position").getAsJsonObject().get("x").getAsDouble(),
                lowerRight.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        assertEquals(-upperRight.get("position").getAsJsonObject().get("y").getAsDouble(),
                lowerRight.get("position").getAsJsonObject().get("y").getAsDouble(), 0.000001);
    }

    @Test
    void steamEngineFlywheelBearingsStayFixedOutsideRotatingFlywheelHierarchy() throws IOException {
        JsonArray roots = read(MODELS.resolve("Steam_Engine.blockymodel")).getAsJsonArray("nodes");
        JsonObject flywheel = requireNode(roots, "Flywheel");
        JsonArray rotatingChildren = flywheel.getAsJsonArray("children");
        String[] fixedNames = {
                "FlywheelFrontBearingPedestalLeft", "FlywheelFrontBearingPedestalRight",
                "FlywheelRearBearingPedestalLeft", "FlywheelRearBearingPedestalRight",
                "FlywheelFrontBearingTop", "FlywheelFrontBearingBottom",
                "FlywheelRearBearingTop", "FlywheelRearBearingBottom",
                "FlywheelFrontBearingBoltUpperLeft", "FlywheelFrontBearingBoltUpperRight",
                "FlywheelRearBearingBoltUpperLeft", "FlywheelRearBearingBoltUpperRight"
        };
        for (String name : fixedNames) {
            assertNotNull(find(roots, name), "Missing stationary bearing component: " + name);
            assertFalse(contains(rotatingChildren, name),
                    "Bearing component must not rotate with the flywheel: " + name);
        }
        JsonObject frontLeft = requireNode(roots, "FlywheelFrontBearingPedestalLeft");
        JsonObject frontRight = requireNode(roots, "FlywheelFrontBearingPedestalRight");
        JsonObject rearLeft = requireNode(roots, "FlywheelRearBearingPedestalLeft");
        JsonObject rearRight = requireNode(roots, "FlywheelRearBearingPedestalRight");
        assertEquals(24.0, frontLeft.get("position").getAsJsonObject().get("x").getAsDouble()
                + frontRight.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        assertEquals(24.0, rearLeft.get("position").getAsJsonObject().get("x").getAsDouble()
                + rearRight.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        assertEquals(frontLeft.get("position").getAsJsonObject().get("z").getAsDouble(),
                frontRight.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001);
        assertEquals(rearLeft.get("position").getAsJsonObject().get("z").getAsDouble(),
                rearRight.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001);
        JsonObject frontTop = requireNode(roots, "FlywheelFrontBearingTop");
        JsonObject frontBottom = requireNode(roots, "FlywheelFrontBearingBottom");
        assertEquals(0.0, frontTop.get("position").getAsJsonObject().get("y").getAsDouble()
                + frontBottom.get("position").getAsJsonObject().get("y").getAsDouble(), 0.000001);
        JsonObject rearTop = requireNode(roots, "FlywheelRearBearingTop");
        JsonObject rearBottom = requireNode(roots, "FlywheelRearBearingBottom");
        assertEquals(0.0, rearTop.get("position").getAsJsonObject().get("y").getAsDouble()
                + rearBottom.get("position").getAsJsonObject().get("y").getAsDouble(), 0.000001);
    }

    @Test
    void steamEngineBearingOilCupsAreFixedAndAlignedAboveBothBearingHousings() throws IOException {
        JsonArray roots = read(MODELS.resolve("Steam_Engine.blockymodel")).getAsJsonArray("nodes");
        String[] oilCupNodes = {
                "FrontBearingOilCupBase", "FrontBearingOilCupReservoir",
                "FrontBearingOilCupCap", "FrontBearingOilCupSightPlug",
                "RearBearingOilCupBase", "RearBearingOilCupReservoir",
                "RearBearingOilCupCap", "RearBearingOilCupSightPlug"
        };
        for (String name : oilCupNodes) {
            assertNotNull(find(roots, name), "Missing bearing oil-cup component: " + name);
            assertFalse(contains(requireNode(roots, "Flywheel").getAsJsonArray("children"), name),
                    "Oil cup must remain stationary: " + name);
        }
        JsonObject frontBase = requireNode(roots, "FrontBearingOilCupBase");
        JsonObject rearBase = requireNode(roots, "RearBearingOilCupBase");
        assertEquals(12.0, frontBase.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        assertEquals(12.0, rearBase.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        assertEquals(15.5, frontBase.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001);
        assertEquals(-13.5, rearBase.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001);
        for (String prefix : new String[]{"Front", "Rear"}) {
            JsonObject base = requireNode(roots, prefix + "BearingOilCupBase");
            JsonObject reservoir = requireNode(roots, prefix + "BearingOilCupReservoir");
            JsonObject cap = requireNode(roots, prefix + "BearingOilCupCap");
            assertTrue(base.get("position").getAsJsonObject().get("y").getAsDouble()
                    < reservoir.get("position").getAsJsonObject().get("y").getAsDouble());
            assertTrue(reservoir.get("position").getAsJsonObject().get("y").getAsDouble()
                    < cap.get("position").getAsJsonObject().get("y").getAsDouble());
        }
    }

    @Test
    void steamEngineUsesUniquePistonPivotAndMeshNames() throws IOException {
        JsonObject model = read(MODELS.resolve("Steam_Engine.blockymodel"));
        JsonObject animation = read(ANIMATIONS.resolve("steam_engine.blockyanim"));
        JsonArray nodes = model.getAsJsonArray("nodes");
        JsonObject pistonPivot = requireNode(nodes, "PistonRod");
        JsonObject pistonMesh = requireNode(pistonPivot.getAsJsonArray("children"), "PistonRodMesh");
        assertEquals("none", pistonPivot.getAsJsonObject("shape").get("type").getAsString());
        assertEquals("box", pistonMesh.getAsJsonObject("shape").get("type").getAsString());
        assertTrue(animation.getAsJsonObject("nodeAnimations").has("PistonRod"),
                "Piston animation must target the pivot");
        assertFalse(animation.getAsJsonObject("nodeAnimations").has("PistonRodMesh"));
    }

    @Test
    void steamEngineFlywheelHasEightRimBoltsAndBaseHasFourMounts() throws IOException {
        JsonObject model = read(MODELS.resolve("Steam_Engine.blockymodel"));
        JsonArray nodes = model.getAsJsonArray("nodes");
        JsonObject flywheel = requireNode(nodes, "Flywheel");
        JsonArray flywheelChildren = flywheel.getAsJsonArray("children");
        for (int i = 1; i <= 8; i++) {
            JsonObject bolt = requireNode(flywheelChildren, "FlywheelRimBolt" + i);
            JsonObject size = bolt.getAsJsonObject("shape").getAsJsonObject("settings")
                    .getAsJsonObject("size");
            assertEquals(2.0, size.get("x").getAsDouble(), 0.000001);
            assertEquals(2.0, size.get("y").getAsDouble(), 0.000001);
            assertEquals(1.5, size.get("z").getAsDouble(), 0.000001);
            assertEquals(128, bolt.getAsJsonObject("shape").getAsJsonObject("textureLayout")
                    .getAsJsonObject("front").getAsJsonObject("offset").get("x").getAsInt());
        }
        for (String name : new String[]{"BaseBoltFrontLeft", "BaseBoltFrontRight",
                "BaseBoltRearLeft", "BaseBoltRearRight"}) {
            assertTrue(contains(nodes, name), "Missing steam engine mounting bolt: " + name);
        }
    }

    @Test
    void steamEngineEccentricPinRotatesWithFlywheelAroundItsAxle() throws IOException {
        JsonObject model = read(MODELS.resolve("Steam_Engine.blockymodel"));
        JsonObject animation = read(ANIMATIONS.resolve("steam_engine.blockyanim"));
        JsonObject flywheel = requireNode(model.getAsJsonArray("nodes"), "Flywheel");
        JsonObject pin = requireNode(flywheel.getAsJsonArray("children"), "EccentricCrankPin");
        assertEquals(6.0, pin.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        assertEquals(0.0, pin.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001);
        JsonArray keys = animation.getAsJsonObject("nodeAnimations")
                .getAsJsonObject("Flywheel").getAsJsonArray("orientation");
        JsonObject quarter = keys.get(8).getAsJsonObject().getAsJsonObject("delta");
        assertEquals(0.7071067811865475, quarter.get("z").getAsDouble(), 0.000001);
        assertEquals(0.0, quarter.get("x").getAsDouble(), 0.000001);
        assertEquals(1.0, keys.get(16).getAsJsonObject().getAsJsonObject("delta")
                .get("z").getAsDouble(), 0.000001);
    }

    @Test
    void steamEngineCrankPinAndPistonRodHaveSeparateBearingFittings() throws IOException {
        JsonObject model = read(MODELS.resolve("Steam_Engine.blockymodel"));
        JsonArray nodes = model.getAsJsonArray("nodes");
        JsonObject pin = requireNode(nodes, "EccentricCrankPin");
        assertTrue(contains(pin.getAsJsonArray("children"), "CrankPinBearing"));
        assertTrue(contains(pin.getAsJsonArray("children"), "CrankPinRetainer"));
        assertTrue(contains(pin.getAsJsonArray("children"), "CrankPinOuterCap"));
        JsonObject piston = requireNode(nodes, "PistonRod");
        assertTrue(contains(piston.getAsJsonArray("children"), "PistonRodCollar"));
        assertTrue(contains(piston.getAsJsonArray("children"), "PistonRodEndCap"));
        JsonObject bearing = requireNode(pin.getAsJsonArray("children"), "CrankPinBearing");
        assertEquals(8.0, bearing.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size").get("x").getAsDouble(), 0.000001);
    }

    @Test
    void steamEngineSliderCrankHasAlignedFlywheelAndAnimatedConnectingRod() throws IOException {
        JsonObject model = read(MODELS.resolve("Steam_Engine.blockymodel"));
        JsonObject animation = read(ANIMATIONS.resolve("steam_engine.blockyanim"));
        JsonObject flywheel = requireNode(model.getAsJsonArray("nodes"), "Flywheel");
        JsonObject disc = requireNode(flywheel.getAsJsonArray("children"), "FlywheelDisc");
        JsonObject discSize = disc.getAsJsonObject("shape").getAsJsonObject("settings").getAsJsonObject("size");
        assertEquals(4.0, discSize.get("z").getAsDouble(), 0.000001);
        assertEquals(22.0, discSize.get("x").getAsDouble(), 0.000001);
        JsonObject piston = requireNode(model.getAsJsonArray("nodes"), "PistonRod");
        JsonObject link = requireNode(piston.getAsJsonArray("children"), "ConnectingRodPivot");
        assertTrue(contains(link.getAsJsonArray("children"), "ConnectingRodBeam"));
        assertTrue(contains(link.getAsJsonArray("children"), "ConnectingRodBigEnd"));
        assertTrue(contains(link.getAsJsonArray("children"), "ConnectingRodSmallEnd"));
        JsonObject crankPin = requireNode(model.getAsJsonArray("nodes"), "EccentricCrankPin");
        JsonObject bearing = requireNode(crankPin.getAsJsonArray("children"), "CrankPinBearing");
        assertEquals(0.0, bearing.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        assertEquals(3.0, bearing.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size").get("z").getAsDouble(), 0.000001);
        assertEquals(3.2, requireNode(crankPin.getAsJsonArray("children"), "CrankPinRetainer")
                .get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001);
        JsonObject anims = animation.getAsJsonObject("nodeAnimations");
        assertEquals(33, anims.getAsJsonObject("PistonRod").getAsJsonArray("position").size());
        assertEquals(33, anims.getAsJsonObject("ConnectingRodPivot")
                .getAsJsonArray("orientation").size());
        JsonObject halfStroke = anims.getAsJsonObject("PistonRod").getAsJsonArray("position")
                .get(16).getAsJsonObject().getAsJsonObject("delta");
        assertEquals(-12.0, halfStroke.get("x").getAsDouble(), 0.00001);
        JsonObject beam = requireNode(link.getAsJsonArray("children"), "ConnectingRodBeam");
        assertEquals(12.0, beam.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size").get("x").getAsDouble(), 0.000001);
        JsonObject crankPinPosition = crankPin.get("position").getAsJsonObject();
        assertEquals(6.0, crankPinPosition.get("x").getAsDouble(), 0.000001);
        assertEquals(0.0, crankPinPosition.get("y").getAsDouble(), 0.000001);
        JsonArray rodOrientations = anims.getAsJsonObject("ConnectingRodPivot")
                .getAsJsonArray("orientation");
        JsonObject quarterTurn = rodOrientations.get(8).getAsJsonObject().getAsJsonObject("delta");
        assertEquals(Math.sin(Math.PI / 12.0), quarterTurn.get("z").getAsDouble(), 0.000001);
        assertEquals(Math.cos(Math.PI / 12.0), quarterTurn.get("w").getAsDouble(), 0.000001);
        JsonObject pistonQuarterStroke = anims.getAsJsonObject("PistonRod")
                .getAsJsonArray("position").get(8).getAsJsonObject().getAsJsonObject("delta");
        assertEquals(-4.392304845, pistonQuarterStroke.get("x").getAsDouble(), 0.000001);
        JsonObject connectingRodQuarterTurn = anims.getAsJsonObject("ConnectingRodPivot")
                .getAsJsonArray("orientation").get(8).getAsJsonObject().getAsJsonObject("delta");
        assertEquals(Math.sin(Math.PI / 12.0), connectingRodQuarterTurn.get("z").getAsDouble(), 0.000001);
        assertEquals(Math.cos(Math.PI / 12.0), connectingRodQuarterTurn.get("w").getAsDouble(), 0.000001);
    }

    @Test
    void steamEngineSliderCrankRemainsClosedAtAllThirtyThreeAnimationSamples() throws IOException {
        JsonObject tracks = read(ANIMATIONS.resolve("steam_engine.blockyanim"))
                .getAsJsonObject("nodeAnimations");
        JsonArray flywheel = tracks.getAsJsonObject("Flywheel").getAsJsonArray("orientation");
        JsonArray piston = tracks.getAsJsonObject("PistonRod").getAsJsonArray("position");
        JsonArray rod = tracks.getAsJsonObject("ConnectingRodPivot").getAsJsonArray("orientation");
        assertEquals(33, flywheel.size());
        assertEquals(33, piston.size());
        assertEquals(33, rod.size());

        double crankRadius = 6.0;
        double rodLength = 12.0;
        for (int i = 0; i < 33; i++) {
            JsonObject crankQ = flywheel.get(i).getAsJsonObject().getAsJsonObject("delta");
            double crankAngle = 2.0 * Math.atan2(crankQ.get("z").getAsDouble(),
                    crankQ.get("w").getAsDouble());
            JsonObject pistonDelta = piston.get(i).getAsJsonObject().getAsJsonObject("delta");
            JsonObject rodQ = rod.get(i).getAsJsonObject().getAsJsonObject("delta");
            double rodAngle = 2.0 * Math.atan2(rodQ.get("z").getAsDouble(),
                    rodQ.get("w").getAsDouble());

            double pinX = 12.0 + crankRadius * Math.cos(crankAngle);
            double pinY = crankRadius * Math.sin(crankAngle);
            double smallEndX = 6.0 + pistonDelta.get("x").getAsDouble();
            double bigEndX = smallEndX + rodLength * Math.cos(rodAngle);
            double bigEndY = rodLength * Math.sin(rodAngle);

            assertEquals(pinX, bigEndX, 0.00002,
                    "Connecting rod must reach the eccentric pin in X at sample " + i);
            assertEquals(pinY, bigEndY, 0.00002,
                    "Connecting rod must reach the eccentric pin in Y at sample " + i);
            assertEquals(rodLength, Math.hypot(bigEndX - smallEndX, bigEndY), 0.00002,
                    "Connecting rod length must remain constant at sample " + i);
        }
    }

    @Test
    void steamEngineSliderCrankInterpolationStaysWithinHalfTenthUnitBetweenKeyframes() throws IOException {
        JsonObject tracks = read(ANIMATIONS.resolve("steam_engine.blockyanim"))
                .getAsJsonObject("nodeAnimations");
        JsonArray flywheel = tracks.getAsJsonObject("Flywheel").getAsJsonArray("orientation");
        JsonArray piston = tracks.getAsJsonObject("PistonRod").getAsJsonArray("position");
        JsonArray rod = tracks.getAsJsonObject("ConnectingRodPivot").getAsJsonArray("orientation");
        assertEquals(33, flywheel.size());
        assertEquals(flywheel.size(), piston.size());
        assertEquals(flywheel.size(), rod.size());

        double maximumError = 0.0;
        for (int i = 0; i < flywheel.size() - 1; i++) {
            JsonObject crankStart = flywheel.get(i).getAsJsonObject().getAsJsonObject("delta");
            JsonObject crankEnd = flywheel.get(i + 1).getAsJsonObject().getAsJsonObject("delta");
            JsonObject rodStart = rod.get(i).getAsJsonObject().getAsJsonObject("delta");
            JsonObject rodEnd = rod.get(i + 1).getAsJsonObject().getAsJsonObject("delta");
            JsonObject pistonStart = piston.get(i).getAsJsonObject().getAsJsonObject("delta");
            JsonObject pistonEnd = piston.get(i + 1).getAsJsonObject().getAsJsonObject("delta");

            double crankStartAngle = zRotation(crankStart);
            double crankEndAngle = zRotation(crankEnd);
            double rodStartAngle = zRotation(rodStart);
            double rodEndAngle = zRotation(rodEnd);
            double pistonStartX = pistonStart.get("x").getAsDouble();
            double pistonEndX = pistonEnd.get("x").getAsDouble();

            for (int substep = 1; substep <= 3; substep++) {
                double alpha = substep * 0.25;
                double crankAngle = crankStartAngle + (crankEndAngle - crankStartAngle) * alpha;
                double rodAngle = rodStartAngle + (rodEndAngle - rodStartAngle) * alpha;
                double pistonX = pistonStartX + (pistonEndX - pistonStartX) * alpha;

                double pinX = 12.0 + 6.0 * Math.cos(crankAngle);
                double pinY = 6.0 * Math.sin(crankAngle);
                double smallEndX = 6.0 + pistonX;
                double rodEndX = smallEndX + 12.0 * Math.cos(rodAngle);
                double rodEndY = 12.0 * Math.sin(rodAngle);
                double error = Math.hypot(pinX - rodEndX, pinY - rodEndY);
                maximumError = Math.max(maximumError, error);
            }
        }

        assertTrue(maximumError <= 0.05,
                "Interpolated linkage must remain within 0.05 model units at quarter-interval samples; "
                        + "maximum error was " + maximumError);
    }

    private static double zRotation(JsonObject quaternion) {
        return 2.0 * Math.atan2(quaternion.get("z").getAsDouble(),
                quaternion.get("w").getAsDouble());
    }

    @Test
    void steamEnginePistonStrokeMatchesConnectingRodCrankGeometry() throws IOException {
        JsonObject animation = read(ANIMATIONS.resolve("steam_engine.blockyanim"));
        JsonObject tracks = animation.getAsJsonObject("nodeAnimations");
        JsonArray pistonKeys = tracks.getAsJsonObject("PistonRod").getAsJsonArray("position");
        JsonArray rodKeys = tracks.getAsJsonObject("ConnectingRodPivot").getAsJsonArray("orientation");
        double crankRadius = 6.0;
        double connectingRodLength = 12.0;
        double[] angles = {0.0, Math.PI / 2.0, Math.PI, 3.0 * Math.PI / 2.0, 2.0 * Math.PI};
        int[] keyIndices = {0, 8, 16, 24, 32};
        for (int i = 0; i < angles.length; i++) {
            double angle = angles[i];
            double crankX = crankRadius * Math.cos(angle);
            double crankY = crankRadius * Math.sin(angle);
            double rodHorizontal = Math.sqrt(connectingRodLength * connectingRodLength - crankY * crankY);
            double expectedPistonDelta = crankX - rodHorizontal + connectingRodLength - crankRadius;
            JsonObject pistonDelta = pistonKeys.get(keyIndices[i]).getAsJsonObject().getAsJsonObject("delta");
            assertEquals(expectedPistonDelta, pistonDelta.get("x").getAsDouble(), 0.00001,
                    "Piston must follow the exact slider-crank equation at keyframe " + i);
            double rodAngle = Math.atan2(crankY, rodHorizontal);
            JsonObject rodRotation = rodKeys.get(keyIndices[i]).getAsJsonObject().getAsJsonObject("delta");
            assertEquals(Math.sin(rodAngle / 2.0), rodRotation.get("z").getAsDouble(), 0.00001,
                    "Connecting rod angle must follow the crank pin at keyframe " + i);
            assertEquals(Math.cos(rodAngle / 2.0), rodRotation.get("w").getAsDouble(), 0.00001,
                    "Connecting rod quaternion must remain normalized at keyframe " + i);
            assertEquals(connectingRodLength,
                    Math.hypot(rodHorizontal, crankY), 0.00001,
                    "Connecting rod centre distance must remain constant");
        }
    }

    @Test
    void steamEngineAnimationTracksUseSynchronizedEvenlySpacedNormalizedKeyframes() throws IOException {
        JsonObject animation = read(ANIMATIONS.resolve("steam_engine.blockyanim"));
        JsonObject tracks = animation.getAsJsonObject("nodeAnimations");
        JsonArray flywheel = tracks.getAsJsonObject("Flywheel").getAsJsonArray("orientation");
        JsonArray piston = tracks.getAsJsonObject("PistonRod").getAsJsonArray("position");
        JsonArray rod = tracks.getAsJsonObject("ConnectingRodPivot").getAsJsonArray("orientation");
        double duration = animation.get("duration").getAsDouble();
        assertEquals(33, flywheel.size());
        assertEquals(33, piston.size());
        assertEquals(33, rod.size());
        for (int i = 0; i < 33; i++) {
            double expectedTime = duration * i / 32.0;
            JsonObject flywheelKey = flywheel.get(i).getAsJsonObject();
            JsonObject pistonKey = piston.get(i).getAsJsonObject();
            JsonObject rodKey = rod.get(i).getAsJsonObject();
            assertEquals(expectedTime, flywheelKey.get("time").getAsDouble(), 0.000001);
            assertEquals(expectedTime, pistonKey.get("time").getAsDouble(), 0.000001);
            assertEquals(expectedTime, rodKey.get("time").getAsDouble(), 0.000001);
            JsonObject flyQ = flywheelKey.getAsJsonObject("delta");
            JsonObject rodQ = rodKey.getAsJsonObject("delta");
            double flyNorm = Math.sqrt(Math.pow(flyQ.get("x").getAsDouble(), 2)
                    + Math.pow(flyQ.get("y").getAsDouble(), 2)
                    + Math.pow(flyQ.get("z").getAsDouble(), 2)
                    + Math.pow(flyQ.get("w").getAsDouble(), 2));
            double rodNorm = Math.sqrt(Math.pow(rodQ.get("x").getAsDouble(), 2)
                    + Math.pow(rodQ.get("y").getAsDouble(), 2)
                    + Math.pow(rodQ.get("z").getAsDouble(), 2)
                    + Math.pow(rodQ.get("w").getAsDouble(), 2));
            assertEquals(1.0, flyNorm, 0.000001, "Flywheel quaternion must be normalized at " + i);
            assertEquals(1.0, rodNorm, 0.000001, "Connecting-rod quaternion must be normalized at " + i);
            assertEquals("linear", flywheelKey.get("interpolationType").getAsString());
            assertEquals("linear", pistonKey.get("interpolationType").getAsString());
            assertEquals("linear", rodKey.get("interpolationType").getAsString());
        }
    }

    @Test
    void steamEngineEveryAnimationTrackTargetsAnExistingNodeAndStaysInsideItsTimeline() throws IOException {
        JsonObject model = read(MODELS.resolve("Steam_Engine.blockymodel"));
        JsonObject animation = read(ANIMATIONS.resolve("steam_engine.blockyanim"));
        Set<String> nodeNames = new HashSet<>();
        collectNodeNames(model.getAsJsonArray("nodes"), nodeNames);
        double duration = animation.get("duration").getAsDouble();
        assertTrue(duration > 0.0, "Animation duration must be positive");

        JsonObject tracks = animation.getAsJsonObject("nodeAnimations");
        assertFalse(tracks.entrySet().isEmpty(), "Steam engine animation must contain tracks");
        for (var entry : tracks.entrySet()) {
            String nodeName = entry.getKey();
            assertTrue(nodeNames.contains(nodeName),
                    "Animation track references missing model node: " + nodeName);
            JsonObject channels = entry.getValue().getAsJsonObject();
            for (String channel : new String[]{"position", "orientation", "shapeStretch",
                    "shapeVisible", "shapeUvOffset"}) {
                if (!channels.has(channel) || !channels.get(channel).isJsonArray()) continue;
                JsonArray keys = channels.getAsJsonArray(channel);
                double previousTime = -1.0;
                for (int i = 0; i < keys.size(); i++) {
                    JsonObject key = keys.get(i).getAsJsonObject();
                    double time = key.get("time").getAsDouble();
                    assertTrue(Double.isFinite(time), nodeName + "." + channel + " has non-finite time");
                    assertTrue(time >= 0.0 && time <= duration,
                            nodeName + "." + channel + " keyframe lies outside animation duration");
                    assertTrue(time > previousTime,
                            nodeName + "." + channel + " keyframe times must be strictly increasing");
                    previousTime = time;
                    if (key.has("delta") && key.get("delta").isJsonObject()) {
                        JsonObject delta = key.getAsJsonObject("delta");
                        for (var component : delta.entrySet()) {
                            assertTrue(Double.isFinite(component.getValue().getAsDouble()),
                                    nodeName + "." + channel + " contains a non-finite delta");
                        }
                        if ("orientation".equals(channel)) {
                            double norm = Math.sqrt(Math.pow(delta.get("x").getAsDouble(), 2)
                                    + Math.pow(delta.get("y").getAsDouble(), 2)
                                    + Math.pow(delta.get("z").getAsDouble(), 2)
                                    + Math.pow(delta.get("w").getAsDouble(), 2));
                            assertEquals(1.0, norm, 0.000001,
                                    nodeName + " orientation quaternion must be normalized at keyframe " + i);
                        }
                    }
                }
            }
        }
    }

    @Test
    void steamEngineCrossheadMaintainsRailClearanceAndFullStrokeSupport() throws IOException {
        JsonArray roots = read(MODELS.resolve("Steam_Engine.blockymodel")).getAsJsonArray("nodes");
        JsonObject upper = requireNode(roots, "CrossheadGuideUpper");
        JsonObject lower = requireNode(roots, "CrossheadGuideLower");
        JsonObject shoe = requireNode(roots, "CrossheadShoe");
        JsonObject piston = requireNode(roots, "PistonRod");
        JsonObject animation = read(ANIMATIONS.resolve("steam_engine.blockyanim"));
        JsonArray pistonKeys = animation.getAsJsonObject("nodeAnimations")
                .getAsJsonObject("PistonRod").getAsJsonArray("position");

        double upperY = upper.getAsJsonObject("position").get("y").getAsDouble();
        double lowerY = lower.getAsJsonObject("position").get("y").getAsDouble();
        double railHalfHeight = upper.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size").get("y").getAsDouble() / 2.0;
        double shoeHalfHeight = shoe.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size").get("y").getAsDouble() / 2.0;
        double upperClearance = upperY - railHalfHeight - shoeHalfHeight;
        double lowerClearance = -lowerY - railHalfHeight - shoeHalfHeight;
        assertTrue(upperClearance >= 0.049 && upperClearance <= 0.051,
                "Upper crosshead shoe clearance must remain 0.05 model units");
        assertTrue(lowerClearance >= 0.049 && lowerClearance <= 0.051,
                "Lower crosshead shoe clearance must remain 0.05 model units");

        double railCenterX = upper.getAsJsonObject("position").get("x").getAsDouble();
        double railHalfLength = upper.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size").get("x").getAsDouble() / 2.0;
        double shoeHalfLength = shoe.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size").get("x").getAsDouble() / 2.0;
        double pistonBaseX = piston.getAsJsonObject("position").get("x").getAsDouble()
                + shoe.getAsJsonObject("position").get("x").getAsDouble();
        double railMinX = railCenterX - railHalfLength;
        double railMaxX = railCenterX + railHalfLength;
        double minimumSupportMargin = Double.POSITIVE_INFINITY;
        for (int i = 0; i < pistonKeys.size(); i++) {
            JsonObject delta = pistonKeys.get(i).getAsJsonObject().getAsJsonObject("delta");
            double shoeCenterX = pistonBaseX + delta.get("x").getAsDouble();
            double shoeMinX = shoeCenterX - shoeHalfLength;
            double shoeMaxX = shoeCenterX + shoeHalfLength;
            double leftMargin = shoeMinX - railMinX;
            double rightMargin = railMaxX - shoeMaxX;
            minimumSupportMargin = Math.min(minimumSupportMargin, Math.min(leftMargin, rightMargin));
            assertTrue(leftMargin >= 0.0 && rightMargin >= 0.0,
                    "Crosshead shoe must remain supported by both guide rails at keyframe " + i);
        }
        assertTrue(minimumSupportMargin >= 1.49 && minimumSupportMargin <= 1.51,
                "Crosshead must retain at least 1.5 units of guide-rail support at stroke extremes");
        JsonObject tracks = animation.getAsJsonObject("nodeAnimations");
        assertFalse(tracks.has("CrossheadGuideUpper"), "Upper guide rail must remain stationary");
        assertFalse(tracks.has("CrossheadGuideLower"), "Lower guide rail must remain stationary");
    }

    @Test
    void steamEngineConnectingRodBeamSpansBothBearingCentersAndAllHardwareSharesItsPivot() throws IOException {
        JsonArray roots = read(MODELS.resolve("Steam_Engine.blockymodel")).getAsJsonArray("nodes");
        JsonObject piston = requireNode(roots, "PistonRod");
        JsonObject pivot = requireNode(piston.getAsJsonArray("children"), "ConnectingRodPivot");
        JsonArray children = pivot.getAsJsonArray("children");
        JsonObject beam = requireNode(children, "ConnectingRodBeam");
        JsonObject big = requireNode(children, "ConnectingRodBigEnd");
        JsonObject small = requireNode(children, "ConnectingRodSmallEnd");

        double beamCenter = beam.getAsJsonObject("position").get("x").getAsDouble();
        double beamLength = beam.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size").get("x").getAsDouble();
        double beamMin = beamCenter - beamLength / 2.0;
        double beamMax = beamCenter + beamLength / 2.0;
        double smallCenter = small.getAsJsonObject("position").get("x").getAsDouble();
        double bigCenter = big.getAsJsonObject("position").get("x").getAsDouble();
        assertEquals(smallCenter, beamMin, 0.000001,
                "Connecting rod beam must begin at the small-end bearing center");
        assertEquals(bigCenter, beamMax, 0.000001,
                "Connecting rod beam must terminate at the big-end bearing center");

        for (String end : new String[]{"BigEnd", "SmallEnd"}) {
            JsonObject bearing = requireNode(children, "ConnectingRod" + end);
            JsonArray fittings = bearing.getAsJsonArray("children");
            JsonObject cap = requireNode(fittings, "ConnectingRod" + end + "Cap");
            JsonObject left = requireNode(fittings, "ConnectingRod" + end + "BoltLeft");
            JsonObject right = requireNode(fittings, "ConnectingRod" + end + "BoltRight");
            assertEquals(0.0, cap.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
            assertEquals(-left.get("position").getAsJsonObject().get("x").getAsDouble(),
                    right.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
            assertTrue(left.get("position").getAsJsonObject().get("z").getAsDouble() > 0.0);
            assertTrue(right.get("position").getAsJsonObject().get("z").getAsDouble() > 0.0);
        }

        JsonObject rotationTrack = read(ANIMATIONS.resolve("steam_engine.blockyanim"))
                .getAsJsonObject("nodeAnimations").getAsJsonObject("ConnectingRodPivot");
        JsonArray rotations = rotationTrack.getAsJsonArray("orientation");
        assertEquals(33, rotations.size(), "Connecting rod must follow all 33 synchronized cycle samples");
        for (int i = 0; i < rotations.size(); i++) {
            JsonObject q = rotations.get(i).getAsJsonObject().getAsJsonObject("delta");
            double norm = Math.sqrt(Math.pow(q.get("x").getAsDouble(), 2)
                    + Math.pow(q.get("y").getAsDouble(), 2)
                    + Math.pow(q.get("z").getAsDouble(), 2)
                    + Math.pow(q.get("w").getAsDouble(), 2));
            assertEquals(1.0, norm, 0.000001, "Connecting rod rotation must remain normalized");
        }
    }

    @Test
    void steamEngineConnectingRodEndsAlignWithSliderAndEccentricPinAcrossFullCycle() throws IOException {
        JsonArray roots = read(MODELS.resolve("Steam_Engine.blockymodel")).getAsJsonArray("nodes");
        JsonObject piston = requireNode(roots, "PistonRod");
        JsonObject link = requireNode(piston.getAsJsonArray("children"), "ConnectingRodPivot");
        JsonObject smallEnd = requireNode(link.getAsJsonArray("children"), "ConnectingRodSmallEnd");
        JsonObject bigEnd = requireNode(link.getAsJsonArray("children"), "ConnectingRodBigEnd");
        JsonObject flywheel = requireNode(roots, "Flywheel");
        JsonObject crankPin = requireNode(flywheel.getAsJsonArray("children"), "EccentricCrankPin");
        JsonObject animation = read(ANIMATIONS.resolve("steam_engine.blockyanim"));
        JsonObject tracks = animation.getAsJsonObject("nodeAnimations");
        JsonArray pistonKeys = tracks.getAsJsonObject("PistonRod").getAsJsonArray("position");
        JsonArray rodKeys = tracks.getAsJsonObject("ConnectingRodPivot").getAsJsonArray("orientation");
        JsonArray flywheelKeys = tracks.getAsJsonObject("Flywheel").getAsJsonArray("orientation");

        double pistonBaseX = piston.get("position").getAsJsonObject().get("x").getAsDouble()
                + link.get("position").getAsJsonObject().get("x").getAsDouble()
                + smallEnd.get("position").getAsJsonObject().get("x").getAsDouble();
        double crankCenterX = flywheel.get("position").getAsJsonObject().get("x").getAsDouble();
        double crankCenterY = flywheel.get("position").getAsJsonObject().get("y").getAsDouble();
        double crankRadius = crankPin.get("position").getAsJsonObject().get("x").getAsDouble();
        double rodLength = bigEnd.get("position").getAsJsonObject().get("x").getAsDouble()
                - smallEnd.get("position").getAsJsonObject().get("x").getAsDouble();

        assertEquals(33, pistonKeys.size());
        assertEquals(33, rodKeys.size());
        assertEquals(33, flywheelKeys.size());
        for (int i = 0; i < 33; i++) {
            JsonObject pistonDelta = pistonKeys.get(i).getAsJsonObject().getAsJsonObject("delta");
            JsonObject rodRotation = rodKeys.get(i).getAsJsonObject().getAsJsonObject("delta");
            JsonObject flywheelRotation = flywheelKeys.get(i).getAsJsonObject().getAsJsonObject("delta");

            double pistonX = pistonBaseX + pistonDelta.get("x").getAsDouble();
            double rodSin = 2.0 * rodRotation.get("z").getAsDouble() * rodRotation.get("w").getAsDouble();
            double rodCos = 1.0 - 2.0 * rodRotation.get("z").getAsDouble()
                    * rodRotation.get("z").getAsDouble();
            double bigEndX = pistonX + rodLength * rodCos;
            double bigEndY = rodLength * rodSin;

            double crankSin = 2.0 * flywheelRotation.get("z").getAsDouble()
                    * flywheelRotation.get("w").getAsDouble();
            double crankCos = 1.0 - 2.0 * flywheelRotation.get("z").getAsDouble()
                    * flywheelRotation.get("z").getAsDouble();
            double crankPinX = crankCenterX + crankRadius * crankCos;
            double crankPinY = crankCenterY + crankRadius * crankSin;

            assertEquals(crankPinX, bigEndX, 0.00001,
                    "Connecting rod big end must meet the crank pin on X at keyframe " + i);
            assertEquals(crankPinY, bigEndY, 0.00001,
                    "Connecting rod big end must meet the crank pin on Y at keyframe " + i);
            assertEquals(rodLength, Math.hypot(bigEndX - pistonX, bigEndY), 0.00001,
                    "Connecting rod length must remain constant at keyframe " + i);
        }
    }

    @Test
    void steamEngineConnectingRodBeamHasSymmetricSideRibsAndWeb() throws IOException {
        JsonArray roots = read(MODELS.resolve("Steam_Engine.blockymodel")).getAsJsonArray("nodes");
        JsonObject piston = requireNode(roots, "PistonRod");
        JsonObject link = requireNode(piston.getAsJsonArray("children"), "ConnectingRodPivot");
        JsonObject beam = requireNode(link.getAsJsonArray("children"), "ConnectingRodBeam");
        JsonArray details = beam.getAsJsonArray("children");
        JsonObject front = requireNode(details, "ConnectingRodSideRibFront");
        JsonObject rear = requireNode(details, "ConnectingRodSideRibRear");
        assertEquals(9.0, front.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size").get("x").getAsDouble(), 0.000001);
        assertEquals(-front.get("position").getAsJsonObject().get("z").getAsDouble(),
                rear.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001);
        assertNotNull(requireNode(details, "ConnectingRodWebCenter"));
        for (String name : new String[]{"ConnectingRodRibBoltFrontLeft",
                "ConnectingRodRibBoltFrontRight", "ConnectingRodRibBoltRearLeft",
                "ConnectingRodRibBoltRearRight"}) {
            assertNotNull(requireNode(details, name));
        }
    }

    @Test
    void steamEngineConnectingRodEndsHaveSeparateBearingCapsAndBolts() throws IOException {
        JsonArray roots = read(MODELS.resolve("Steam_Engine.blockymodel")).getAsJsonArray("nodes");
        JsonObject piston = requireNode(roots, "PistonRod");
        JsonObject link = requireNode(piston.getAsJsonArray("children"), "ConnectingRodPivot");
        for (String end : new String[]{"BigEnd", "SmallEnd"}) {
            JsonObject bearing = requireNode(link.getAsJsonArray("children"), "ConnectingRod" + end);
            JsonArray fittings = bearing.getAsJsonArray("children");
            assertNotNull(requireNode(fittings, "ConnectingRod" + end + "Cap"));
            JsonObject left = requireNode(fittings, "ConnectingRod" + end + "BoltLeft");
            JsonObject right = requireNode(fittings, "ConnectingRod" + end + "BoltRight");
            assertEquals(-1.6, left.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
            assertEquals(1.6, right.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        }
    }

    @Test
    void steamEngineCrossheadHasMovingWearPadsAndLubricationCups() throws IOException {
        JsonArray roots = read(MODELS.resolve("Steam_Engine.blockymodel")).getAsJsonArray("nodes");
        JsonObject piston = requireNode(roots, "PistonRod");
        JsonArray moving = piston.getAsJsonArray("children");
        for (String name : new String[]{"CrossheadWearPadFront", "CrossheadWearPadRear"}) {
            JsonObject pad = requireNode(moving, name);
            JsonObject size = pad.getAsJsonObject("shape").getAsJsonObject("settings")
                    .getAsJsonObject("size");
            assertEquals(5.0, size.get("x").getAsDouble(), 0.000001);
            assertEquals(0.7, size.get("z").getAsDouble(), 0.000001);
            assertEquals(128, pad.getAsJsonObject("shape").getAsJsonObject("textureLayout")
                    .getAsJsonObject("front").getAsJsonObject("offset").get("x").getAsInt());
        }
        JsonObject upper = requireNode(moving, "CrossheadGreaseCupUpper");
        JsonObject lower = requireNode(moving, "CrossheadGreaseCupLower");
        assertEquals(-upper.get("position").getAsJsonObject().get("y").getAsDouble(),
                lower.get("position").getAsJsonObject().get("y").getAsDouble(), 0.000001);
    }

    @Test
    void steamEngineCrossheadWearPadsAndRetainersRemainSymmetricAndMoveWithShoe() throws IOException {
        JsonArray roots = read(MODELS.resolve("Steam_Engine.blockymodel")).getAsJsonArray("nodes");
        JsonObject piston = requireNode(roots, "PistonRod");
        JsonArray moving = piston.getAsJsonArray("children");
        JsonObject shoe = requireNode(moving, "CrossheadShoe");
        JsonObject front = requireNode(moving, "CrossheadWearPadFront");
        JsonObject rear = requireNode(moving, "CrossheadWearPadRear");
        JsonObject upper = requireNode(moving, "CrossheadRetainerUpper");
        JsonObject lower = requireNode(moving, "CrossheadRetainerLower");

        for (String axis : new String[]{"x", "y"}) {
            assertEquals(front.get("position").getAsJsonObject().get(axis).getAsDouble(),
                    rear.get("position").getAsJsonObject().get(axis).getAsDouble(), 0.000001,
                    "Wear pads must share their longitudinal and vertical center");
        }
        assertEquals(-front.get("position").getAsJsonObject().get("z").getAsDouble(),
                rear.get("position").getAsJsonObject().get("z").getAsDouble(), 0.000001,
                "Front and rear wear pads must be mirrored across the shoe center plane");
        assertEquals(-upper.get("position").getAsJsonObject().get("y").getAsDouble(),
                lower.get("position").getAsJsonObject().get("y").getAsDouble(), 0.000001,
                "Retainers must be vertically symmetric");
        assertEquals(upper.getAsJsonObject("shape").getAsJsonObject("settings")
                        .getAsJsonObject("size").get("x").getAsDouble(),
                lower.getAsJsonObject("shape").getAsJsonObject("settings")
                        .getAsJsonObject("size").get("x").getAsDouble(), 0.000001);
        assertEquals(upper.getAsJsonObject("shape").getAsJsonObject("settings")
                        .getAsJsonObject("size").get("z").getAsDouble(),
                lower.getAsJsonObject("shape").getAsJsonObject("settings")
                        .getAsJsonObject("size").get("z").getAsDouble(), 0.000001);

        JsonObject tracks = read(ANIMATIONS.resolve("steam_engine.blockyanim"))
                .getAsJsonObject("nodeAnimations");
        assertTrue(tracks.has("PistonRod"), "Crosshead carrier must have a movement track");
        for (String name : new String[]{"CrossheadShoe", "CrossheadWearPadFront",
                "CrossheadWearPadRear", "CrossheadRetainerUpper", "CrossheadRetainerLower",
                "CrossheadGreaseCupUpper", "CrossheadGreaseCupLower"}) {
            assertFalse(tracks.has(name), name + " must inherit movement from the PistonRod hierarchy");
            assertNotNull(requireNode(moving, name), name + " must be a child of the moving crosshead");
        }
        assertNotNull(shoe);
    }

    @Test
    void steamEngineCrossheadRemainsInsideGuideAndWearStripTravelAcrossFullCycle() throws IOException {
        JsonArray roots = read(MODELS.resolve("Steam_Engine.blockymodel")).getAsJsonArray("nodes");
        JsonObject animation = read(ANIMATIONS.resolve("steam_engine.blockyanim"));
        JsonObject piston = requireNode(roots, "PistonRod");
        JsonObject shoe = requireNode(piston.getAsJsonArray("children"), "CrossheadShoe");
        double shoeHalfLength = shoe.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size").get("x").getAsDouble() / 2.0;
        double shoeLocalX = shoe.get("position").getAsJsonObject().get("x").getAsDouble();
        double pistonOriginX = piston.get("position").getAsJsonObject().get("x").getAsDouble();
        JsonObject rail = requireNode(roots, "CrossheadGuideUpper");
        JsonObject railSize = rail.getAsJsonObject("shape").getAsJsonObject("settings").getAsJsonObject("size");
        double railMin = rail.get("position").getAsJsonObject().get("x").getAsDouble()
                - railSize.get("x").getAsDouble() / 2.0;
        double railMax = rail.get("position").getAsJsonObject().get("x").getAsDouble()
                + railSize.get("x").getAsDouble() / 2.0;
        JsonObject strip = requireNode(roots, "GuideWearStripUpper");
        JsonObject stripSize = strip.getAsJsonObject("shape").getAsJsonObject("settings").getAsJsonObject("size");
        double stripMin = strip.get("position").getAsJsonObject().get("x").getAsDouble()
                - stripSize.get("x").getAsDouble() / 2.0;
        double stripMax = strip.get("position").getAsJsonObject().get("x").getAsDouble()
                + stripSize.get("x").getAsDouble() / 2.0;
        JsonArray keys = animation.getAsJsonObject("nodeAnimations").getAsJsonObject("PistonRod")
                .getAsJsonArray("position");
        assertEquals(33, keys.size());
        for (int i = 0; i < keys.size(); i++) {
            double deltaX = keys.get(i).getAsJsonObject().getAsJsonObject("delta").get("x").getAsDouble();
            double centerX = pistonOriginX + deltaX + shoeLocalX;
            double minX = centerX - shoeHalfLength;
            double maxX = centerX + shoeHalfLength;
            assertTrue(minX >= railMin && maxX <= railMax,
                    "Crosshead leaves fixed guide rail at keyframe " + i + ": [" + minX + ", " + maxX + "]");
            assertTrue(minX >= stripMin && maxX <= stripMax,
                    "Crosshead leaves bronze wear strip at keyframe " + i + ": [" + minX + ", " + maxX + "]");
        }
    }

    @Test
    void steamEngineGuideRailsHaveBronzeWearStripsAndSymmetricEndClamps() throws IOException {
        JsonArray roots = read(MODELS.resolve("Steam_Engine.blockymodel")).getAsJsonArray("nodes");
        for (String name : new String[]{"GuideWearStripUpper", "GuideWearStripLower"}) {
            JsonObject strip = requireNode(roots, name);
            JsonObject size = strip.getAsJsonObject("shape").getAsJsonObject("settings")
                    .getAsJsonObject("size");
            assertEquals(18.0, size.get("x").getAsDouble(), 0.000001);
            assertEquals(0.35, size.get("y").getAsDouble(), 0.000001);
            assertEquals(128, strip.getAsJsonObject("shape").getAsJsonObject("textureLayout")
                    .getAsJsonObject("front").getAsJsonObject("offset").get("x").getAsInt());
        }
        for (String side : new String[]{"Upper", "Lower"}) {
            JsonObject left = requireNode(roots, "GuideRailEndClamp" + side + "Left");
            JsonObject right = requireNode(roots, "GuideRailEndClamp" + side + "Right");
            assertEquals(-18.0, left.get("position").getAsJsonObject().get("x").getAsDouble()
                            + right.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001,
                    "End clamps must be symmetric around the guide rail center at X=-9");
        }
    }

    @Test
    void steamEngineCrossheadSlidesBetweenFixedParallelGuideRails() throws IOException {
        JsonObject model = read(MODELS.resolve("Steam_Engine.blockymodel"));
        JsonArray roots = model.getAsJsonArray("nodes");
        JsonObject upper = requireNode(roots, "CrossheadGuideUpper");
        JsonObject lower = requireNode(roots, "CrossheadGuideLower");
        JsonObject upperSize = upper.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size");
        JsonObject lowerSize = lower.getAsJsonObject("shape").getAsJsonObject("settings")
                .getAsJsonObject("size");
        assertEquals(20.0, upperSize.get("x").getAsDouble(), 0.000001);
        assertEquals(20.0, lowerSize.get("x").getAsDouble(), 0.000001);
        assertEquals(-9.0, upper.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        assertEquals(-9.0, lower.get("position").getAsJsonObject().get("x").getAsDouble(), 0.000001);
        assertEquals(4.3, upper.get("position").getAsJsonObject().get("y").getAsDouble(), 0.000001);
        assertEquals(-4.3, lower.get("position").getAsJsonObject().get("y").getAsDouble(), 0.000001);
        JsonObject piston = requireNode(roots, "PistonRod");
        assertTrue(contains(piston.getAsJsonArray("children"), "CrossheadShoe"));
        assertTrue(contains(piston.getAsJsonArray("children"), "CrossheadRetainerUpper"));
        assertTrue(contains(piston.getAsJsonArray("children"), "CrossheadRetainerLower"));
    }

    private static void collectNodeNames(JsonArray nodes, Set<String> names) {
        for (JsonElement element : nodes) {
            JsonObject node = element.getAsJsonObject();
            String name = node.get("name").getAsString();
            assertTrue(names.add(name), "Duplicate model node name: " + name);
            if (node.has("children")) {
                collectNodeNames(node.getAsJsonArray("children"), names);
            }
        }
    }

    private static void collectBounds(JsonArray nodes, double[] parentPosition,
                                      double[] parentOrientation, double[] bounds) {
        for (JsonElement element : nodes) {
            JsonObject node = element.getAsJsonObject();
            JsonObject position = node.get("position").getAsJsonObject();
            JsonObject orientation = node.getAsJsonObject("orientation");
            double[] localPosition = {position.get("x").getAsDouble(),
                    position.get("y").getAsDouble(), position.get("z").getAsDouble()};
            double[] localOrientation = {orientation.get("x").getAsDouble(),
                    orientation.get("y").getAsDouble(), orientation.get("z").getAsDouble(),
                    orientation.get("w").getAsDouble()};
            double[] rotatedPosition = rotate(localPosition, parentOrientation);
            double[] worldPosition = {parentPosition[0] + rotatedPosition[0],
                    parentPosition[1] + rotatedPosition[1], parentPosition[2] + rotatedPosition[2]};
            double[] worldOrientation = multiply(parentOrientation, localOrientation);
            JsonObject shape = node.getAsJsonObject("shape");
            if (shape != null && shape.has("settings") && shape.getAsJsonObject("settings").has("size")) {
                JsonObject size = shape.getAsJsonObject("settings").getAsJsonObject("size");
                double[] half = {size.get("x").getAsDouble() / 2.0,
                        size.get("y").getAsDouble() / 2.0, size.get("z").getAsDouble() / 2.0};
                JsonObject offset = shape.has("offset") ? shape.getAsJsonObject("offset") : null;
                double[] localOffset = offset == null ? new double[]{0, 0, 0}
                        : new double[]{offset.get("x").getAsDouble(),
                        offset.get("y").getAsDouble(), offset.get("z").getAsDouble()};
                double[] worldOffset = rotate(localOffset, worldOrientation);
                for (int x : new int[]{-1, 1}) for (int y : new int[]{-1, 1})
                    for (int z : new int[]{-1, 1}) {
                        double[] corner = rotate(new double[]{x * half[0], y * half[1], z * half[2]},
                                worldOrientation);
                        for (int axis = 0; axis < 3; axis++) {
                            double value = worldPosition[axis] + worldOffset[axis] + corner[axis];
                            bounds[axis] = Math.min(bounds[axis], value);
                            bounds[axis + 3] = Math.max(bounds[axis + 3], value);
                        }
                    }
            }
            if (node.has("children")) {
                collectBounds(node.getAsJsonArray("children"), worldPosition, worldOrientation, bounds);
            }
        }
    }

    private static double[] rotate(double[] vector, double[] q) {
        double dot = q[0] * vector[0] + q[1] * vector[1] + q[2] * vector[2];
        double norm = q[0] * q[0] + q[1] * q[1] + q[2] * q[2];
        double[] cross = {q[1] * vector[2] - q[2] * vector[1],
                q[2] * vector[0] - q[0] * vector[2],
                q[0] * vector[1] - q[1] * vector[0]};
        return new double[]{
                2 * dot * q[0] + (q[3] * q[3] - norm) * vector[0] + 2 * q[3] * cross[0],
                2 * dot * q[1] + (q[3] * q[3] - norm) * vector[1] + 2 * q[3] * cross[1],
                2 * dot * q[2] + (q[3] * q[3] - norm) * vector[2] + 2 * q[3] * cross[2]
        };
    }

    private static double[] multiply(double[] a, double[] b) {
        return new double[]{
                a[3] * b[0] + a[0] * b[3] + a[1] * b[2] - a[2] * b[1],
                a[3] * b[1] - a[0] * b[2] + a[1] * b[3] + a[2] * b[0],
                a[3] * b[2] + a[0] * b[1] - a[1] * b[0] + a[2] * b[3],
                a[3] * b[3] - a[0] * b[0] - a[1] * b[1] - a[2] * b[2]
        };
    }

    private static boolean overlapsAlongZ(JsonObject axle, double bearingCenterZ, double bearingDepth) {
        JsonObject position = axle.getAsJsonObject("position");
        JsonObject size = axle.getAsJsonObject("shape").getAsJsonObject("settings").getAsJsonObject("size");
        double axleMin = position.get("z").getAsDouble() - size.get("z").getAsDouble() / 2.0;
        double axleMax = position.get("z").getAsDouble() + size.get("z").getAsDouble() / 2.0;
        double bearingMin = bearingCenterZ - bearingDepth / 2.0;
        double bearingMax = bearingCenterZ + bearingDepth / 2.0;
        return axleMin <= bearingMin && axleMax >= bearingMax;
    }

    private static JsonObject read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing model asset: " + path);
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }

    private static JsonObject requireNode(JsonArray nodes, String name) {
        JsonObject node = find(nodes, name);
        assertNotNull(node, "Missing model node " + name);
        return node;
    }

    private static boolean contains(JsonArray nodes, String name) {
        return find(nodes, name) != null;
    }

    private static JsonObject find(JsonArray nodes, String name) {
        for (JsonElement element : nodes) {
            JsonObject node = element.getAsJsonObject();
            if (name.equals(node.get("name").getAsString())) return node;
            if (node.has("children")) {
                JsonObject nested = find(node.getAsJsonArray("children"), name);
                if (nested != null) return nested;
            }
        }
        return null;
    }
}
