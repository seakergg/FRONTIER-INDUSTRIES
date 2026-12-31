package dev.seakergg.frontierindustries.mechanical;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RobotArmDrillAssetQualityTest {
    private static final Path MODELS = Path.of("src/main/resources/Common/Blocks/FrontierIndustries");

    @Test
    void robotArmUsesARealNestedArticulationChain() throws IOException {
        JsonObject model = read("Robot_Arm.blockymodel");
        JsonArray roots = model.getAsJsonArray("nodes");
        JsonObject root = named(roots, "MachineRoot");
        assertNotNull(root);
        JsonObject shoulder = named(children(root), "ShoulderPivot");
        assertNotNull(shoulder, "Shoulder must be a child of the machine root");
        assertNotNull(named(children(shoulder), "UpperArmPivot"),
                "Upper arm must move with the shoulder");
        JsonObject upper = named(children(shoulder), "UpperArmPivot");
        JsonObject elbow = named(children(upper), "ElbowPivot");
        assertNotNull(elbow, "Elbow must be nested under the upper arm pivot");
        JsonObject gripper = named(children(elbow), "GripperPivot");
        assertNotNull(gripper, "Gripper must follow the forearm and elbow");
        JsonObject leftFinger = named(children(gripper), "FingerLeftPivot");
        JsonObject rightFinger = named(children(gripper), "FingerRightPivot");
        assertNotNull(leftFinger, "Left gripper finger needs its own animation pivot");
        assertNotNull(rightFinger, "Right gripper finger needs its own animation pivot");
        assertNotNull(named(children(leftFinger), "GripperFingerLeft"));
        assertNotNull(named(children(leftFinger), "GripperInnerPadLeft"));
        assertNotNull(named(children(rightFinger), "GripperFingerRight"));
        assertNotNull(named(children(rightFinger), "GripperInnerPadRight"));
    }

    @Test
    void robotArmAnimationKeepsArticulatedJointsAndGripperFingersInSync() throws IOException {
        Path animationPath = Path.of(
                "src/main/resources/Common/Blocks/Animations/FrontierIndustries/robot_arm.blockyanim");
        JsonObject animation = JsonParser.parseString(Files.readString(animationPath)).getAsJsonObject();
        assertEquals(180, animation.get("duration").getAsInt());
        JsonObject tracks = animation.getAsJsonObject("nodeAnimations");

        for (String pivot : List.of(
                "ShoulderPivot", "UpperArmPivot", "ElbowPivot", "GripperPivot",
                "FingerLeftPivot", "FingerRightPivot")) {
            assertTrue(tracks.has(pivot), "Robot arm animation is missing " + pivot);
            JsonArray frames = tracks.getAsJsonObject(pivot).getAsJsonArray("orientation");
            assertEquals(5, frames.size(), pivot + " must keep the complete five-phase motion cycle");
            assertEquals(0, frames.get(0).getAsJsonObject().get("time").getAsInt());
            assertEquals(180, frames.get(4).getAsJsonObject().get("time").getAsInt());
            for (JsonElement element : frames) {
                JsonObject delta = element.getAsJsonObject().getAsJsonObject("delta");
                double norm = Math.sqrt(
                        square(delta.get("x").getAsDouble())
                                + square(delta.get("y").getAsDouble())
                                + square(delta.get("z").getAsDouble())
                                + square(delta.get("w").getAsDouble()));
                assertEquals(1.0, norm, 0.00001,
                        pivot + " contains a non-normalized rotation quaternion");
            }
        }

        JsonArray left = tracks.getAsJsonObject("FingerLeftPivot").getAsJsonArray("orientation");
        JsonArray right = tracks.getAsJsonObject("FingerRightPivot").getAsJsonArray("orientation");
        for (int frame = 1; frame < 4; frame++) {
            double leftZ = left.get(frame).getAsJsonObject()
                    .getAsJsonObject("delta").get("z").getAsDouble();
            double rightZ = right.get(frame).getAsJsonObject()
                    .getAsJsonObject("delta").get("z").getAsDouble();
            assertEquals(-leftZ, rightZ, 0.000001,
                    "Gripper fingers must rotate symmetrically in opposite directions");
        }
    }

    private static double square(double value) {
        return value * value;
    }

    @Test
    void deployerJawsAreChildrenOfTheAnimatedToolSocket() throws IOException {
        JsonObject model = read("Deployer_Arm.blockymodel");
        JsonObject root = named(model.getAsJsonArray("nodes"), "MachineRoot");
        assertNotNull(root);
        JsonObject deployPivot = named(children(root), "DeployPivot");
        assertNotNull(deployPivot);
        JsonObject socket = named(children(deployPivot), "ToolSocket");
        assertNotNull(socket);
        JsonObject left = named(children(socket), "DeployJawLeft");
        JsonObject right = named(children(socket), "DeployJawRight");
        assertNotNull(left, "Left jaw must travel with the animated tool socket");
        assertNotNull(right, "Right jaw must travel with the animated tool socket");
        assertEquals(-25, left.getAsJsonObject("position").get("x").getAsInt());
        assertEquals(18, left.getAsJsonObject("position").get("y").getAsInt());
        assertEquals(-15, right.getAsJsonObject("position").get("x").getAsInt());
        assertEquals(18, right.getAsJsonObject("position").get("y").getAsInt());
        assertNull(named(children(root), "DeployJawLeft"),
                "Left jaw must not remain detached at the machine root");
        assertNull(named(children(root), "DeployJawRight"),
                "Right jaw must not remain detached at the machine root");
    }

    @Test
    void deployerArmAnimatesItsWristToolAndSymmetricJaws() throws IOException {
        Path animationPath = Path.of(
                "src/main/resources/Common/Blocks/Animations/FrontierIndustries/deployer_arm.blockyanim");
        JsonObject animation = JsonParser.parseString(Files.readString(animationPath)).getAsJsonObject();
        assertEquals(180, animation.get("duration").getAsInt());
        JsonObject tracks = animation.getAsJsonObject("nodeAnimations");

        for (String node : List.of("DeployPivot", "Wrist", "ToolSocket",
                "DeployJawLeft", "DeployJawRight")) {
            assertTrue(tracks.has(node), "Deployer animation is missing " + node);
            JsonArray frames = tracks.getAsJsonObject(node).getAsJsonArray("orientation");
            assertEquals(5, frames.size(), node + " must keep five synchronized motion phases");
            assertEquals(0, frames.get(0).getAsJsonObject().get("time").getAsInt());
            assertEquals(180, frames.get(4).getAsJsonObject().get("time").getAsInt());
            for (JsonElement element : frames) {
                JsonObject delta = element.getAsJsonObject().getAsJsonObject("delta");
                double norm = Math.sqrt(square(delta.get("x").getAsDouble())
                        + square(delta.get("y").getAsDouble())
                        + square(delta.get("z").getAsDouble())
                        + square(delta.get("w").getAsDouble()));
                assertEquals(1.0, norm, 0.00001,
                        node + " contains a non-normalized rotation quaternion");
            }
        }

        JsonArray left = tracks.getAsJsonObject("DeployJawLeft").getAsJsonArray("orientation");
        JsonArray right = tracks.getAsJsonObject("DeployJawRight").getAsJsonArray("orientation");
        for (int frame = 1; frame < 4; frame++) {
            double leftZ = left.get(frame).getAsJsonObject()
                    .getAsJsonObject("delta").get("z").getAsDouble();
            double rightZ = right.get(frame).getAsJsonObject()
                    .getAsJsonObject("delta").get("z").getAsDouble();
            assertEquals(-leftZ, rightZ, 0.000001,
                    "Deployer jaws must open and close symmetrically");
        }
    }

    @Test
    void tunnelDrillHasAReadableCutterHeadAndCrawlerAssembly() throws IOException {
        JsonObject model = read("Drill.blockymodel");
        JsonObject root = named(model.getAsJsonArray("nodes"), "MachineRoot");
        assertNotNull(root);
        JsonArray nodes = flatten(children(root));
        assertTrue(has(nodes, "CrawlerChassis"));
        assertTrue(has(nodes, "TrackLeft"));
        assertTrue(has(nodes, "TrackRight"));
        assertTrue(has(nodes, "MainShield"));
        JsonObject cutter = named(children(root), "CutterHeadPivot");
        assertNotNull(cutter, "Tunnel cutter needs a dedicated animated pivot");
        JsonArray cutterParts = flatten(children(cutter));
        assertTrue(has(cutterParts, "CutterCenterPlate"));
        assertTrue(has(cutterParts, "CutterHub"));
        for (int segment = 1; segment <= 8; segment++) {
            assertTrue(has(cutterParts, "CutterRimSegment" + segment),
                    "Cutter head is missing rim segment " + segment);
        }
        long teeth = cutterParts.asList().stream()
                .map(JsonElement::getAsJsonObject)
                .filter(node -> node.get("name").getAsString().startsWith("CuttingTooth"))
                .count();
        assertEquals(8, teeth, "Cutter head must have eight distinct cutting teeth");
    }

    @Test
    void allNewModelFacesUseValidIndustrialAtlasTiles() throws IOException {
        for (String file : List.of("Robot_Arm.blockymodel", "Drill.blockymodel", "Deployer_Arm.blockymodel")) {
            JsonObject model = read(file);
            validateAtlas(model.getAsJsonArray("nodes"), file);
        }
    }

    private static JsonObject read(String file) throws IOException {
        return JsonParser.parseString(Files.readString(MODELS.resolve(file))).getAsJsonObject();
    }

    private static JsonArray children(JsonObject node) {
        return node.getAsJsonArray("children");
    }

    private static JsonObject named(JsonArray nodes, String name) {
        for (JsonElement element : nodes) {
            JsonObject node = element.getAsJsonObject();
            if (node.get("name").getAsString().equals(name)) return node;
        }
        return null;
    }

    private static boolean has(JsonArray nodes, String name) {
        return named(nodes, name) != null;
    }

    private static JsonArray flatten(JsonArray nodes) {
        JsonArray result = new JsonArray();
        for (JsonElement element : nodes) {
            JsonObject node = element.getAsJsonObject();
            result.add(node);
            if (node.has("children")) {
                for (JsonElement child : flatten(node.getAsJsonArray("children"))) result.add(child);
            }
        }
        return result;
    }

    private static void validateAtlas(JsonArray nodes, String file) {
        for (JsonElement element : nodes) {
            JsonObject node = element.getAsJsonObject();
            JsonObject shape = node.getAsJsonObject("shape");
            if (shape != null && shape.has("textureLayout")) {
                for (var face : shape.getAsJsonObject("textureLayout").entrySet()) {
                    JsonObject offset = face.getValue().getAsJsonObject().getAsJsonObject("offset");
                    double x = offset.get("x").getAsDouble();
                    double y = offset.get("y").getAsDouble();
                    assertTrue(x >= 0 && x <= 640 && x % 128 == 0,
                            file + " has invalid atlas X offset on " + node.get("name"));
                    assertEquals(0, y, file + " uses a single-row 768x128 atlas");
                }
            }
            if (node.has("children")) validateAtlas(node.getAsJsonArray("children"), file);
        }
    }
}
