package dev.seakergg.frontierindustries.mechanical;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class MachineAssetReferenceTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path COMMON = RESOURCES.resolve("Common");

    @Test
    void allMachineItemsResolveModelsAnimationsTexturesAndIcons() throws IOException {
        Path itemsDirectory = RESOURCES.resolve("Server/Item/Items");
        List<Path> items;
        try (Stream<Path> paths = Files.list(itemsDirectory)) {
            items = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().matches("(Machine|Essence|Vehicle)_.*\\.json"))
                    .sorted()
                    .toList();
        }

        assertEquals(44, items.size(), "The three modules, four shaft components, Chunk Loader, two watercraft, and off-road vehicle must expose all 44 items");

        for (Path itemPath : items) {
            JsonObject item = readJson(itemPath);
            String icon = requiredString(item, "Icon", itemPath);
            assertResourceExists(COMMON, icon, itemPath + " icon");

            if (!item.has("BlockType")) {
                continue;
            }

            JsonObject block = item.getAsJsonObject("BlockType");
            String modelPath = requiredString(block, "CustomModel", itemPath);
            String animationPath = requiredString(block, "CustomModelAnimation", itemPath);
            assertResourceExists(COMMON, modelPath, itemPath + " model");
            assertResourceExists(COMMON, animationPath, itemPath + " animation");

            JsonArray textures = block.getAsJsonArray("CustomModelTexture");
            assertNotNull(textures, itemPath + " must declare a model texture");
            assertFalse(textures.isEmpty(), itemPath + " must declare a model texture");
            assertResourceExists(COMMON, requiredString(textures.get(0).getAsJsonObject(), "Texture", itemPath),
                    itemPath + " texture");

            assertAnimationPivotsExist(modelPath, animationPath);
        }
    }



    @Test
    void conveyorBeltHasContinuousSurfaceTravelAndDedicatedRollerMotion() throws IOException {
        Path modelPath = COMMON.resolve("Blocks/FrontierIndustries/Conveyor_Belt.blockymodel");
        Path animationPath = COMMON.resolve(
                "Blocks/Animations/FrontierIndustries/conveyor_belt.blockyanim");
        JsonObject model = readJson(modelPath);
        JsonObject animation = readJson(animationPath);
        JsonObject tracks = animation.getAsJsonObject("nodeAnimations");

        for (String pivot : List.of("DriveRoller", "ReturnRoller", "BeltTop", "BeltReturn")) {
            assertNotNull(findNamedNode(model.getAsJsonArray("nodes"), pivot),
                    "Conveyor model is missing animated pivot " + pivot);
            assertTrue(tracks.has(pivot), "Conveyor animation is missing track " + pivot);
        }

        assertLoopingUvTrack(tracks.getAsJsonObject("BeltTop")
                .getAsJsonArray("shapeUvOffset"), 32.0, animation.get("duration").getAsInt(),
                "top belt surface");
        assertLoopingUvTrack(tracks.getAsJsonObject("BeltReturn")
                .getAsJsonArray("shapeUvOffset"), -32.0, animation.get("duration").getAsInt(),
                "return belt surface");

        for (String roller : List.of("DriveRoller", "ReturnRoller")) {
            JsonArray frames = tracks.getAsJsonObject(roller).getAsJsonArray("orientation");
            assertTrue(frames.size() >= 3, roller + " needs enough keyframes for continuous rotation");
            JsonObject first = frames.get(0).getAsJsonObject().getAsJsonObject("delta");
            JsonObject quarter = frames.get(1).getAsJsonObject().getAsJsonObject("delta");
            JsonObject half = frames.get(2).getAsJsonObject().getAsJsonObject("delta");
            assertEquals(0.0, first.get("x").getAsDouble(), 0.000001);
            assertEquals(1.0, first.get("w").getAsDouble(), 0.000001);
            assertTrue(Math.abs(quarter.get("x").getAsDouble()) > 0.6,
                    roller + " must rotate around its axle rather than translate");
            assertTrue(Math.abs(half.get("x").getAsDouble()) > 0.99,
                    roller + " must complete the half-turn portion of its cycle");
        }
    }

    private static void assertLoopingUvTrack(
            JsonArray frames, double expectedTravel, int duration, String description) {
        assertEquals(2, frames.size(), description + " must use a simple two-keyframe loop");
        JsonObject start = frames.get(0).getAsJsonObject();
        JsonObject end = frames.get(1).getAsJsonObject();
        assertEquals(0, start.get("time").getAsInt(), description + " must start at frame zero");
        assertEquals(duration, end.get("time").getAsInt(),
                description + " must end exactly at the clip boundary");
        assertEquals(0.0, start.getAsJsonObject("delta").get("x").getAsDouble(), 0.000001);
        assertEquals(expectedTravel, end.getAsJsonObject("delta").get("x").getAsDouble(), 0.000001,
                description + " must scroll in the intended direction");
        assertEquals(0.0, start.getAsJsonObject("delta").get("y").getAsDouble(), 0.000001);
        assertEquals(0.0, end.getAsJsonObject("delta").get("y").getAsDouble(), 0.000001);
    }

    @Test
    void everyBlockyModelHasUniqueNodeIdsAcrossItsFullHierarchy() throws IOException {
        Path modelsDirectory = COMMON.resolve("Blocks/FrontierIndustries");
        List<Path> models;
        try (Stream<Path> paths = Files.list(modelsDirectory)) {
            models = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".blockymodel"))
                    .sorted()
                    .toList();
        }

        assertFalse(models.isEmpty(), "The Frontier Industries model directory must not be empty");
        for (Path modelPath : models) {
            JsonObject model = readJson(modelPath);
            JsonArray nodes = model.getAsJsonArray("nodes");
            assertNotNull(nodes, modelPath + " must declare its root nodes");
            List<String> ids = new ArrayList<>();
            collectNodeIds(nodes, ids, modelPath);
            assertFalse(ids.isEmpty(), modelPath + " must contain at least one model node");
            assertEquals(ids.size(), ids.stream().distinct().count(),
                    modelPath + " contains duplicate node IDs; node names and animation pivots are not IDs");
        }
    }

    @Test
    void movingMachineDetailsRemainChildrenOfTheirAnimatedPivots() throws IOException {
        Map<String, Map<String, List<String>>> expected = Map.ofEntries(
                Map.entry("Hand_Crank.blockymodel", Map.of("CrankRotor", List.of("GripEndCap"))),
                Map.entry("Windmill_Shaft.blockymodel", Map.of("WindRotor", List.of(
                        "SailEdgeNorth", "SailEdgeSouth", "SailEdgeEast", "SailEdgeWest",
                        "HubFacePlate", "HubBoltNorth", "HubBoltSouth",
                        "SailSparNorthLeft", "SailSparNorthRight",
                        "SailSparSouthLeft", "SailSparSouthRight",
                        "SailSparEastUpper", "SailSparEastLower",
                        "SailSparWestUpper", "SailSparWestLower",
                        "SailRootClampNorth", "SailRootClampSouth",
                        "SailRootClampEast", "SailRootClampWest"))),
                Map.entry("Gear_Housing.blockymodel", Map.of("InputShaft", List.of("InputCollar"))),
                Map.entry("Mechanical_Presser.blockymodel", Map.of("Flywheel", List.of("FlywheelRivet"))),
                Map.entry("Conveyor_Belt.blockymodel", Map.of("BeltTop", List.of("BeltCleatA", "BeltCleatB"))),
                Map.entry("Millstone.blockymodel", Map.of("UpperStone", List.of(
                        "GrindingRing", "StoneBoltA", "StoneBoltB", "StoneBoltC", "StoneBoltD"))),
                Map.entry("Crushing_Wheels.blockymodel", Map.of(
                        "LeftCrusher", List.of("BearingCapLeft"),
                        "RightCrusher", List.of("BearingCapRight"))),
                Map.entry("Saw.blockymodel", Map.of("SawDisk", List.of("ArborCap"))),
                Map.entry("Robot_Arm.blockymodel", Map.of(
                        "GripperPivot", List.of("FingerLeftPivot", "FingerRightPivot"),
                        "FingerLeftPivot", List.of("GripperFingerLeft", "GripperInnerPadLeft"),
                        "FingerRightPivot", List.of("GripperFingerRight", "GripperInnerPadRight"))),
                Map.entry("Drill.blockymodel", Map.of("CutterHeadPivot", List.of("CutterHub", "CutterCenterPlate"))),
                Map.entry("Encased_Fan.blockymodel", Map.of("FanRotor", List.of("RotorHubCap"))),
                Map.entry("Steam_Engine.blockymodel", Map.of("Flywheel", List.of("FlywheelRim", "FlywheelHubCap"))),
                Map.entry("Steam_Boiler.blockymodel", Map.of("PressureValve", List.of("SafetyLever"))),
                Map.entry("Spout.blockymodel", Map.of("SpoutValve", List.of("ValveWheel", "ValveGripA", "ValveGripB"))),
                Map.entry("Funnel.blockymodel", Map.of("FunnelGate", List.of("GateStopLatch"))),
                Map.entry("Essence_Trapdoor.blockymodel", Map.of("HatchPivot", List.of(
                        "HatchPlate", "HingeBarrelA", "HingeBarrelB", "HingeBarrelC"))),
                Map.entry("Essence_Lantern.blockymodel", Map.of("LanternCore", List.of("CoreRetainerTop")))
        );

        Path modelsDirectory = COMMON.resolve("Blocks/FrontierIndustries");
        for (Map.Entry<String, Map<String, List<String>>> modelEntry : expected.entrySet()) {
            Path modelPath = modelsDirectory.resolve(modelEntry.getKey());
            JsonObject model = readJson(modelPath);
            JsonArray nodes = model.getAsJsonArray("nodes");
            for (Map.Entry<String, List<String>> pivotEntry : modelEntry.getValue().entrySet()) {
                JsonObject pivot = findNamedNode(nodes, pivotEntry.getKey());
                assertNotNull(pivot, modelPath + " is missing animation pivot " + pivotEntry.getKey());
                JsonArray children = pivot.getAsJsonArray("children");
                assertNotNull(children, modelPath + " pivot " + pivotEntry.getKey() + " has no child list");
                for (String childName : pivotEntry.getValue()) {
                    assertTrue(containsNamedNode(children, childName),
                            modelPath + " moving detail " + childName
                                    + " must remain attached to animated pivot " + pivotEntry.getKey());
                }
            }
        }
    }

    @Test
    void allMachineModelGeometryAndAtlasOffsetsAreValid() throws IOException {
        Path modelsDirectory = COMMON.resolve("Blocks/FrontierIndustries");
        List<Path> models;
        try (Stream<Path> paths = Files.list(modelsDirectory)) {
            models = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".blockymodel"))
                    .sorted()
                    .toList();
        }

        assertFalse(models.isEmpty(), "The machine model directory must not be empty");
        Path atlasPath = COMMON.resolve("BlockTextures/FrontierIndustries/Industrial_Atlas.png");
        BufferedImage atlas = ImageIO.read(atlasPath.toFile());
        assertNotNull(atlas, "The industrial model atlas must be a readable PNG");
        assertEquals(768, atlas.getWidth(), "The industrial atlas must contain six 128-pixel material columns");
        assertEquals(128, atlas.getHeight(), "The industrial atlas currently contains one 128-pixel material row");

        for (Path modelPath : models) {
            JsonObject model = readJson(modelPath);
            validateModelGeometry(model.getAsJsonArray("nodes"), modelPath, atlas.getWidth(), atlas.getHeight());
        }
    }

    private static void validateModelGeometry(JsonElement element, Path modelPath, int atlasWidth, int atlasHeight) {
        if (element == null || element.isJsonNull()) {
            return;
        }
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                validateModelGeometry(child, modelPath, atlasWidth, atlasHeight);
            }
            return;
        }
        if (!element.isJsonObject()) {
            return;
        }

        JsonObject node = element.getAsJsonObject();
        if (node.has("shape") && node.get("shape").isJsonObject()) {
            JsonObject shape = node.getAsJsonObject("shape");
            if (shape.has("settings") && shape.get("settings").isJsonObject()) {
                JsonObject settings = shape.getAsJsonObject("settings");
                if (settings.has("size") && settings.get("size").isJsonObject()) {
                    JsonObject size = settings.getAsJsonObject("size");
                    for (String axis : List.of("x", "y", "z")) {
                        assertTrue(size.has(axis), modelPath + " node " + node.get("name")
                                + " is missing size axis " + axis);
                        double value = size.get(axis).getAsDouble();
                        assertTrue(Double.isFinite(value) && value > 0,
                                modelPath + " node " + node.get("name")
                                        + " has invalid " + axis + " dimension " + value);
                    }
                }
            }

            if (shape.has("textureLayout") && shape.get("textureLayout").isJsonObject()) {
                JsonObject layout = shape.getAsJsonObject("textureLayout");
                for (Map.Entry<String, JsonElement> face : layout.entrySet()) {
                    JsonObject faceLayout = face.getValue().getAsJsonObject();
                    if (!faceLayout.has("offset")) {
                        continue;
                    }
                    JsonObject offset = faceLayout.getAsJsonObject("offset");
                    double x = offset.get("x").getAsDouble();
                    double y = offset.get("y").getAsDouble();
                    assertTrue(Double.isFinite(x) && x >= 0 && x % 128 == 0 && x + 128 <= atlasWidth,
                            modelPath + " node " + node.get("name") + " face " + face.getKey()
                                    + " selects a 128-pixel tile outside the atlas width: " + x);
                    assertTrue(Double.isFinite(y) && y >= 0 && y % 128 == 0 && y + 128 <= atlasHeight,
                            modelPath + " node " + node.get("name") + " face " + face.getKey()
                                    + " selects a 128-pixel tile outside the atlas height: " + y);
                }
            }
        }

        if (node.has("children")) {
            validateModelGeometry(node.get("children"), modelPath, atlasWidth, atlasHeight);
        }
    }

    @Test
    void blockyModelPathsAreUniqueWithoutCaseSensitivity() throws IOException {
        Path modelsDirectory = COMMON.resolve("Blocks/FrontierIndustries");
        List<String> normalizedPaths;
        try (Stream<Path> paths = Files.walk(modelsDirectory)) {
            normalizedPaths = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".blockymodel"))
                    .map(path -> modelsDirectory.relativize(path).toString()
                            .replace('\\', '/').toLowerCase(java.util.Locale.ROOT))
                    .sorted()
                    .toList();
        }

        assertFalse(normalizedPaths.isEmpty(), "The model directory must contain registered machine models");
        assertEquals(normalizedPaths.size(), normalizedPaths.stream().distinct().count(),
                "BlockyModel paths must not differ only by letter case; such assets collide on case-insensitive filesystems");
    }

    @Test
    void allMachineAnimationClipsContainValidLoopingMotionTracks() throws IOException {
        Path animationsDirectory = COMMON.resolve("Blocks/Animations/FrontierIndustries");
        List<Path> animations;
        try (Stream<Path> paths = Files.list(animationsDirectory)) {
            animations = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".blockyanim"))
                    .sorted()
                    .toList();
        }

        assertEquals(44, animations.size(), "All 44 machine and vehicle assets must have animation clips");
        for (Path animationPath : animations) {
            JsonObject animation = readJson(animationPath);
            int duration = animation.get("duration").getAsInt();
            assertTrue(duration > 0, animationPath + " must have a positive duration");
            assertFalse(animation.get("holdLastKeyframe").getAsBoolean(),
                    animationPath + " must loop its motion");

            JsonObject nodeAnimations = animation.getAsJsonObject("nodeAnimations");
            assertNotNull(nodeAnimations, animationPath + " must declare node animations");
            assertFalse(nodeAnimations.entrySet().isEmpty(),
                    animationPath + " must animate at least one model node");

            for (Map.Entry<String, JsonElement> nodeEntry : nodeAnimations.entrySet()) {
                JsonObject tracks = nodeEntry.getValue().getAsJsonObject();
                boolean hasMotion = false;
                for (String trackName : List.of(
                        "position", "orientation", "shapeStretch", "shapeVisible", "shapeUvOffset")) {
                    if (!tracks.has(trackName) || !tracks.get(trackName).isJsonArray()) {
                        continue;
                    }
                    JsonArray keyframes = tracks.getAsJsonArray(trackName);
                    if (keyframes.size() >= 2) {
                        hasMotion = true;
                    }
                    int previousTime = -1;
                    for (JsonElement keyframeElement : keyframes) {
                        int time = keyframeElement.getAsJsonObject().get("time").getAsInt();
                        assertTrue(time >= 0 && time <= duration,
                                animationPath + " has a keyframe outside its clip duration");
                        assertTrue(time >= previousTime,
                                animationPath + " keyframes must be sorted by time");
                        previousTime = time;
                    }
                }
                assertTrue(hasMotion, animationPath + " node " + nodeEntry.getKey()
                        + " must have at least two motion keyframes");
            }
        }
    }

    @Test
    void shaftSegmentsAndCouplingResolveTheirOriginalModels() throws IOException {
        Map<String, String> expected = Map.of(
                "Machine_Shaft_X.json", "Shaft_X",
                "Machine_Shaft_Y.json", "Shaft_Y",
                "Machine_Shaft_Z.json", "Shaft_Z",
                "Machine_Shaft_Coupling.json", "Shaft_Coupling");
        Path itemsDirectory = RESOURCES.resolve("Server/Item/Items");
        for (Map.Entry<String, String> entry : expected.entrySet()) {
            Path itemPath = itemsDirectory.resolve(entry.getKey());
            JsonObject item = readJson(itemPath);
            JsonObject block = item.getAsJsonObject("BlockType");
            String expectedModel = "Blocks/FrontierIndustries/" + entry.getValue() + ".blockymodel";
            assertEquals(expectedModel, requiredString(block, "CustomModel", itemPath));
            assertResourceExists(COMMON, expectedModel, entry.getKey() + " model");
            assertResourceExists(COMMON,
                    requiredString(block, "CustomModelAnimation", itemPath),
                    entry.getKey() + " animation");
        }
        JsonObject shaftX = readJson(COMMON.resolve("Blocks/FrontierIndustries/Shaft_X.blockymodel"));
        JsonObject shaftY = readJson(COMMON.resolve("Blocks/FrontierIndustries/Shaft_Y.blockymodel"));
        JsonObject shaftZ = readJson(COMMON.resolve("Blocks/FrontierIndustries/Shaft_Z.blockymodel"));
        JsonObject coupling = readJson(COMMON.resolve("Blocks/FrontierIndustries/Shaft_Coupling.blockymodel"));
        assertTrue(containsNamedNode(shaftX.get("nodes"), "ShaftCore"));
        assertTrue(containsNamedNode(shaftY.get("nodes"), "ShaftCore"));
        assertTrue(containsNamedNode(shaftZ.get("nodes"), "ShaftCore"));
        assertTrue(containsNamedNode(coupling.get("nodes"), "CouplingHub"));
        assertTrue(containsNamedNode(coupling.get("nodes"), "ArmX"));
        assertTrue(containsNamedNode(coupling.get("nodes"), "ArmY"));
        assertTrue(containsNamedNode(coupling.get("nodes"), "ArmZ"));
    }

    @Test
    void frontierWorkbenchItemResolvesItsDedicatedModelAndAtlas() throws IOException {
        Path itemPath = RESOURCES.resolve("Server/Item/Items/Frontier_Workbench.json");
        JsonObject item = readJson(itemPath);
        JsonObject block = item.getAsJsonObject("BlockType");
        assertEquals("Blocks/FrontierIndustries/Workbench.blockymodel",
                requiredString(block, "CustomModel", itemPath));
        assertResourceExists(COMMON, requiredString(block, "CustomModel", itemPath), "Frontier Workbench model");
        JsonArray textures = block.getAsJsonArray("CustomModelTexture");
        assertNotNull(textures);
        assertResourceExists(COMMON,
                requiredString(textures.get(0).getAsJsonObject(), "Texture", itemPath),
                "Frontier Workbench atlas");
        JsonObject model = readJson(COMMON.resolve("Blocks/FrontierIndustries/Workbench.blockymodel"));
        assertTrue(model.has("nodes"));
        assertTrue(containsNamedNode(model.get("nodes"), "OakWorkbenchTop"));
        assertTrue(containsNamedNode(model.get("nodes"), "ViceJaw"));
    }


    @Test
    void handCrankHasARegisteredPrimaryInteractionForManualDrive() throws IOException {
        Path itemPath = RESOURCES.resolve("Server/Item/Items/Machine_Hand_Crank.json");
        JsonObject item = readJson(itemPath);
        JsonObject block = item.getAsJsonObject("BlockType");
        JsonObject interactions = block.getAsJsonObject("Interactions");
        assertNotNull(interactions, "Hand crank must expose a block interaction");
        assertEquals("Frontier_ManualCrank", interactions.get("Primary").getAsString());

        Path rootPath = RESOURCES.resolve(
                "Server/Item/RootInteractions/Frontier_ManualCrank.json");
        JsonObject root = readJson(rootPath);
        assertTrue(root.has("Interactions"), "Manual crank root interaction must be a valid entry point");
        assertTrue(root.getAsJsonArray("Interactions").isEmpty(),
                "The server event handler supplies the manual-drive pulse without extra client-side effects");
    }


    @Test
    void fluidCanisterAndStorageBlocksExposeMatchingUseInteractions() throws IOException {
        Path canisterPath = RESOURCES.resolve("Server/Item/Items/Frontier_Fluid_Canister.json");
        JsonObject canister = readJson(canisterPath);
        assertEquals("Frontier_FluidCanisterUse",
                canister.getAsJsonObject("Interactions").get("Use").getAsString());

        Path canisterRootPath = RESOURCES.resolve(
                "Server/Item/RootInteractions/Frontier_FluidCanisterUse.json");
        JsonObject canisterRoot = readJson(canisterRootPath);
        JsonArray canisterSteps = canisterRoot.getAsJsonArray("Interactions");
        assertEquals(1, canisterSteps.size());
        assertEquals("UseBlock", canisterSteps.get(0).getAsJsonObject().get("Type").getAsString());

        Path storageRootPath = RESOURCES.resolve(
                "Server/Item/RootInteractions/Frontier_FluidStorageUse.json");
        JsonObject storageRoot = readJson(storageRootPath);
        assertTrue(storageRoot.getAsJsonArray("Interactions").isEmpty());

        for (String file : List.of("Machine_Tank.json", "Machine_Basin.json")) {
            Path blockPath = RESOURCES.resolve("Server/Item/Items").resolve(file);
            JsonObject block = readJson(blockPath).getAsJsonObject("BlockType");
            assertEquals("Frontier_FluidStorageUse",
                    block.getAsJsonObject("Interactions").get("Use").getAsString(), file);
            assertTrue(block.has("InteractionHint"), file + " should advertise fluid canister use");
            assertTrue(block.getAsJsonObject("BlockEntity").getAsJsonObject("Components")
                    .has("FrontierFluidStorage"), file + " must have persistent fluid storage");
        }
    }


    @Test
    void fluidCanisterUsesItsDedicatedOriginalItemModelAndAtlas() throws IOException {
        Path itemPath = RESOURCES.resolve("Server/Item/Items/Frontier_Fluid_Canister.json");
        JsonObject item = readJson(itemPath);
        String modelPath = requiredString(item, "Model", itemPath);
        String texturePath = requiredString(item, "Texture", itemPath);
        String iconPath = requiredString(item, "Icon", itemPath);

        assertEquals("Icons/ItemsGenerated/Frontier_Fluid_Canister.png", iconPath);
        Path iconFile = COMMON.resolve(iconPath);
        assertTrue(Files.isRegularFile(iconFile), "Fluid canister icon must exist");
        BufferedImage icon = ImageIO.read(iconFile.toFile());
        assertNotNull(icon);
        assertEquals(32, icon.getWidth());
        assertEquals(32, icon.getHeight());
        assertEquals(0, (icon.getRGB(0, 0) >>> 24) & 0xFF,
                "Canister icon background must remain transparent");

        assertEquals("Items/Frontier_Fluid_Canister.blockymodel", modelPath);
        assertResourceExists(COMMON, modelPath, "Fluid canister item model");
        assertResourceExists(COMMON, texturePath, "Fluid canister atlas");

        JsonObject model = readJson(COMMON.resolve(modelPath));
        assertEquals("prop", model.get("format").getAsString());
        assertTrue(containsNamedNode(model.get("nodes"), "CanisterRoot"));
        assertTrue(containsNamedNode(model.get("nodes"), "CanisterBody"));
        assertTrue(containsNamedNode(model.get("nodes"), "FluidSightGlass"));
        assertTrue(containsNamedNode(model.get("nodes"), "HandleGrip"));
        assertTrue(containsNamedNode(model.get("nodes"), "Cap"));
    }

    @Test
    void waterwheelDeclaresTheRegisteredPersistentRuntimeComponent() throws IOException {
        JsonObject item = readJson(RESOURCES.resolve("Server/Item/Items/Machine_Waterwheel.json"));
        JsonObject blockEntity = item.getAsJsonObject("BlockType").getAsJsonObject("BlockEntity");
        assertNotNull(blockEntity, "Waterwheel must create a block entity");
        JsonObject components = blockEntity.getAsJsonObject("Components");
        assertTrue(components.has("FrontierMachineRuntime"));
        JsonObject runtime = components.getAsJsonObject("FrontierMachineRuntime");
        assertEquals("waterwheel", runtime.get("MachineId").getAsString());
        assertEquals(0.0, runtime.get("SourceStrength").getAsDouble(), 0.0001,
                "A waterwheel must not generate power before environmental flow is sampled");
    }

    @Test
    void everyFoundationAndEssenceMachineDeclaresItsRuntimeProfile() throws IOException {
        Map<String, String> expectedProfiles = Map.ofEntries(
                Map.entry("Machine_Basin.json", "industrial_basin"),
                Map.entry("Machine_Conveyor_Belt.json", "conveyor_belt"),
                Map.entry("Machine_Crafting_Grid.json", "crafting_grid"),
                Map.entry("Machine_Chunk_Loader.json", "chunk_loader"),
                Map.entry("Machine_Crushing_Wheels.json", "crushing_wheels"),
                Map.entry("Machine_Deployer_Arm.json", "deployer_arm"),
                Map.entry("Machine_Drill.json", "drill"),
                Map.entry("Machine_Encased_Fan.json", "encased_fan"),
                Map.entry("Machine_Fluid_Pipe.json", "fluid_pipe"),
                Map.entry("Machine_Funnel.json", "funnel"),
                Map.entry("Machine_Gear_Housing.json", "gear_housing"),
                Map.entry("Machine_Hand_Crank.json", "hand_crank"),
                Map.entry("Machine_Mechanical_Presser.json", "mechanical_presser"),
                Map.entry("Machine_Millstone.json", "millstone"),
                Map.entry("Machine_Mixer.json", "mixer"),
                Map.entry("Machine_Pump.json", "pump"),
                Map.entry("Machine_Robot_Arm.json", "robot_arm"),
                Map.entry("Machine_Saw.json", "saw"),
                Map.entry("Machine_Spout.json", "spout"),
                Map.entry("Machine_Steam_Boiler.json", "steam_boiler"),
                Map.entry("Machine_Steam_Engine.json", "steam_engine"),
                Map.entry("Machine_Tank.json", "tank"),
                Map.entry("Machine_Tunnel.json", "tunnel"),
                Map.entry("Machine_Waterwheel.json", "waterwheel"),
                Map.entry("Machine_Windmill_Shaft.json", "windmill_shaft"),
                Map.entry("Essence_Flame_Enchanter.json", "flame_enchanter"),
                Map.entry("Essence_Flame_Forge.json", "flame_forge"),
                Map.entry("Essence_Lantern.json", "essence_lantern"),
                Map.entry("Essence_Mechanical_Grinder.json", "essence_grinder"),
                Map.entry("Essence_Printing_Press.json", "printing_press"),
                Map.entry("Essence_Trapdoor.json", "essence_trapdoor")
        );

        Path itemsDirectory = RESOURCES.resolve("Server/Item/Items");
        for (Map.Entry<String, String> expected : expectedProfiles.entrySet()) {
            Path itemPath = itemsDirectory.resolve(expected.getKey());
            JsonObject item = readJson(itemPath);
            JsonObject blockEntity = item.getAsJsonObject("BlockType").getAsJsonObject("BlockEntity");
            assertNotNull(blockEntity, expected.getKey() + " must declare a block entity");
            JsonObject components = blockEntity.getAsJsonObject("Components");
            assertNotNull(components, expected.getKey() + " must declare block entity components");
            assertTrue(components.has("FrontierMachineRuntime"),
                    expected.getKey() + " is missing the machine runtime component");
            assertEquals(expected.getValue(),
                    components.getAsJsonObject("FrontierMachineRuntime").get("MachineId").getAsString(),
                    expected.getKey() + " has the wrong machine profile");
        }
        assertEquals(31, expectedProfiles.size());
    }

    @Test
    void recipeMachinesDeclarePersistentProcessingState() throws IOException {
        Map<String, String> recipeMachines = Map.of(
                "Machine_Crushing_Wheels.json", "crushing_wheels",
                "Machine_Millstone.json", "millstone",
                "Machine_Mechanical_Presser.json", "mechanical_presser",
                "Machine_Mixer.json", "mixer",
                "Machine_Saw.json", "saw",
                "Machine_Drill.json", "drill",
                "Machine_Crafting_Grid.json", "crafting_grid"
        );
        Path itemsDirectory = RESOURCES.resolve("Server/Item/Items");
        for (Map.Entry<String, String> entry : recipeMachines.entrySet()) {
            Path itemPath = itemsDirectory.resolve(entry.getKey());
            JsonObject item = readJson(itemPath);
            JsonObject components = item.getAsJsonObject("BlockType")
                    .getAsJsonObject("BlockEntity").getAsJsonObject("Components");
            assertTrue(components.has("FrontierMachineRuntime"), entry.getKey() + " needs machine runtime");
            assertTrue(components.has("FrontierMachineProcessing"),
                    entry.getKey() + " needs persisted processing state");
            JsonObject processing = components.getAsJsonObject("FrontierMachineProcessing");
            assertEquals("", processing.get("ActiveRecipeId").getAsString());
            assertEquals(0.0, processing.get("ProgressSeconds").getAsDouble(), 0.0001);
            assertEquals(0L, processing.get("CompletedBatches").getAsLong());
            assertTrue(processing.get("Enabled").getAsBoolean());

            JsonObject nativeContainer = components.getAsJsonObject("ItemContainerBlock");
            assertNotNull(nativeContainer, entry.getKey() + " needs a native Hytale container");
            assertEquals(4, nativeContainer.get("Capacity").getAsInt());
            assertTrue(nativeContainer.get("StayOpenWhenEmpty").getAsBoolean());
            JsonObject itemContainer = nativeContainer.getAsJsonObject("ItemContainer");
            assertEquals("Simple", itemContainer.get("Id").getAsString());
            assertEquals(4, itemContainer.get("Capacity").getAsInt());

            JsonObject interactions = item.getAsJsonObject("BlockType").getAsJsonObject("Interactions");
            assertEquals("Frontier_OpenMachineContainer", interactions.get("Primary").getAsString());
        }
        assertEquals(7, recipeMachines.size());
    }


    @Test
    void conveyorHasNativeSingleSlotInventoryAndOpenInteraction() throws IOException {
        Path itemPath = RESOURCES.resolve("Server/Item/Items/Machine_Conveyor_Belt.json");
        JsonObject item = readJson(itemPath);
        JsonObject components = item.getAsJsonObject("BlockType")
                .getAsJsonObject("BlockEntity").getAsJsonObject("Components");
        assertTrue(components.has("FrontierMachineRuntime"));
        assertTrue(components.has("ItemContainerBlock"));
        assertFalse(components.has("FrontierMachineProcessing"));
        JsonObject container = components.getAsJsonObject("ItemContainerBlock");
        assertEquals(1, container.get("Capacity").getAsInt());
        assertEquals(1, container.getAsJsonObject("ItemContainer").get("Capacity").getAsInt());
        assertTrue(container.get("StayOpenWhenEmpty").getAsBoolean());
        assertEquals("Frontier_OpenMachineContainer",
                item.getAsJsonObject("BlockType").getAsJsonObject("Interactions")
                        .get("Primary").getAsString());
    }

    @Test
    void robotArmHasPoweredNativeItemRoutingBuffer() throws IOException {
        Path itemPath = RESOURCES.resolve("Server/Item/Items/Machine_Robot_Arm.json");
        JsonObject item = readJson(itemPath);
        JsonObject block = item.getAsJsonObject("BlockType");
        JsonObject components = block.getAsJsonObject("BlockEntity").getAsJsonObject("Components");
        assertEquals("robot_arm",
                components.getAsJsonObject("FrontierMachineRuntime").get("MachineId").getAsString());
        JsonObject container = components.getAsJsonObject("ItemContainerBlock");
        assertNotNull(container, "Robot arm needs a native item buffer");
        assertEquals(1, container.get("Capacity").getAsInt());
        assertEquals(1, container.getAsJsonObject("ItemContainer").get("Capacity").getAsInt());
        assertTrue(container.get("StayOpenWhenEmpty").getAsBoolean());
        assertEquals("Frontier_OpenMachineContainer",
                block.getAsJsonObject("Interactions").get("Primary").getAsString());
    }

    @Test
    void deployerArmHasPoweredNativeItemBufferAndRouting() throws IOException {
        Path itemPath = RESOURCES.resolve("Server/Item/Items/Machine_Deployer_Arm.json");
        JsonObject item = readJson(itemPath);
        JsonObject block = item.getAsJsonObject("BlockType");
        JsonObject components = block.getAsJsonObject("BlockEntity").getAsJsonObject("Components");
        assertEquals("deployer_arm",
                components.getAsJsonObject("FrontierMachineRuntime").get("MachineId").getAsString());
        JsonObject container = components.getAsJsonObject("ItemContainerBlock");
        assertNotNull(container, "Deployer arm needs a native item buffer");
        assertEquals(1, container.get("Capacity").getAsInt());
        assertEquals(1, container.getAsJsonObject("ItemContainer").get("Capacity").getAsInt());
        assertTrue(container.get("StayOpenWhenEmpty").getAsBoolean());
        assertEquals("Frontier_OpenMachineContainer",
                block.getAsJsonObject("Interactions").get("Primary").getAsString());
    }

    @Test
    void funnelAndTunnelExposeNativeDirectionalItemBuffers() throws IOException {
        Path itemsDirectory = RESOURCES.resolve("Server/Item/Items");
        for (String itemName : List.of("Machine_Funnel.json", "Machine_Tunnel.json")) {
            Path itemPath = itemsDirectory.resolve(itemName);
            JsonObject item = readJson(itemPath);
            JsonObject components = item.getAsJsonObject("BlockType")
                    .getAsJsonObject("BlockEntity").getAsJsonObject("Components");
            assertTrue(components.has("FrontierMachineRuntime"), itemName + " needs machine runtime");
            assertTrue(components.has("ItemContainerBlock"), itemName + " needs a native item buffer");
            JsonObject container = components.getAsJsonObject("ItemContainerBlock");
            assertEquals(1, container.get("Capacity").getAsInt());
            assertEquals(1, container.getAsJsonObject("ItemContainer").get("Capacity").getAsInt());
            assertTrue(container.get("StayOpenWhenEmpty").getAsBoolean());
            assertEquals("Frontier_OpenMachineContainer",
                    item.getAsJsonObject("BlockType").getAsJsonObject("Interactions")
                            .get("Primary").getAsString());
        }

        JsonObject funnel = readJson(itemsDirectory.resolve("Machine_Funnel.json"));
        assertTrue(funnel.getAsJsonObject("BlockType").getAsJsonObject("BlockEntity")
                .getAsJsonObject("Components").has("FrontierFluidStorage"),
                "Funnel must retain its fluid port alongside item routing");
    }

    @Test
    void industrialBasinHasItemAndFluidStorageTogether() throws IOException {
        Path itemPath = RESOURCES.resolve("Server/Item/Items/Machine_Basin.json");
        JsonObject item = readJson(itemPath);
        JsonObject components = item.getAsJsonObject("BlockType")
                .getAsJsonObject("BlockEntity").getAsJsonObject("Components");
        assertTrue(components.has("FrontierFluidStorage"));
        assertTrue(components.has("ItemContainerBlock"));
        JsonObject fluid = components.getAsJsonObject("FrontierFluidStorage");
        assertEquals(100, fluid.get("Capacity").getAsInt());
        JsonObject inventory = components.getAsJsonObject("ItemContainerBlock");
        assertEquals(4, inventory.get("Capacity").getAsInt());
        assertEquals(4, inventory.getAsJsonObject("ItemContainer").get("Capacity").getAsInt());
        assertEquals("Frontier_OpenMachineContainer",
                item.getAsJsonObject("BlockType").getAsJsonObject("Interactions")
                        .get("Primary").getAsString());
    }

    @Test
    void machineContainerRootInteractionOpensNativeBlockInventory() throws IOException {
        Path interactionPath = RESOURCES.resolve(
                "Server/Item/RootInteractions/Frontier_OpenMachineContainer.json");
        JsonObject root = readJson(interactionPath);
        JsonArray interactions = root.getAsJsonArray("Interactions");
        assertNotNull(interactions);
        assertEquals(1, interactions.size());
        assertEquals("OpenContainer", interactions.get(0).getAsJsonObject()
                .get("Type").getAsString());
    }


    @Test
    void processingMaterialItemsInheritValidBaseAssets() throws IOException {
        Map<String, String> materials = Map.of(
                "Frontier_Crushed_Copper_Ore.json", "Ore_Copper",
                "Frontier_Iron_Plate.json", "Ingredient_Bar_Iron",
                "Frontier_Limestone_Powder.json", "Rubble_Lime",
                "Frontier_Mortar.json", "Rubble_Lime",
                "Frontier_Metal_Strip.json", "Frontier_Iron_Plate",
                "Frontier_Gear_Blank.json", "Frontier_Iron_Plate",
                "Frontier_Gear.json", "Frontier_Gear_Blank"
        );
        Path itemsDirectory = RESOURCES.resolve("Server/Item/Items");
        for (Map.Entry<String, String> entry : materials.entrySet()) {
            Path itemPath = itemsDirectory.resolve(entry.getKey());
            JsonObject item = readJson(itemPath);
            assertEquals(entry.getValue(), requiredString(item, "Parent", itemPath));
            assertEquals(64, item.get("MaxStack").getAsInt());
            JsonObject translations = item.getAsJsonObject("TranslationProperties");
            assertNotNull(translations);
            assertTrue(requiredString(translations, "Name", itemPath).startsWith("server.items."));
            assertTrue(requiredString(translations, "Description", itemPath).startsWith("server.items."));
        }
        assertEquals(7, materials.size());
    }


    @Test
    void mechanicalPumpModelExposesFlowPortsOnItsRuntimeAxis() throws IOException {
        Path modelPath = COMMON.resolve("Blocks/FrontierIndustries/Pump.blockymodel");
        JsonObject model = readJson(modelPath);
        JsonArray nodes = model.getAsJsonArray("nodes");
        assertTrue(containsNamedNode(nodes, "InletPort"));
        assertTrue(containsNamedNode(nodes, "OutletPort"));
        assertTrue(containsNamedNode(nodes, "PumpCylinderL"));
        assertTrue(containsNamedNode(nodes, "PumpCylinderR"));
    }


    @Test
    void fluidMachineBlocksDeclarePersistentStorageProfiles() throws IOException {
        Map<String, String> fluidMachines = Map.of(
                "Machine_Fluid_Pipe.json", "PIPE",
                "Machine_Tank.json", "TANK",
                "Machine_Mixer.json", "MACHINE_PORT",
                "Machine_Basin.json", "MACHINE_PORT",
                "Machine_Spout.json", "MACHINE_PORT",
                "Machine_Funnel.json", "MACHINE_PORT",
                "Machine_Steam_Boiler.json", "MACHINE_PORT",
                "Machine_Steam_Engine.json", "MACHINE_PORT"
        );
        Map<String, Double> capacities = Map.of(
                "Machine_Fluid_Pipe.json", 25.0,
                "Machine_Tank.json", 1000.0,
                "Machine_Mixer.json", 25.0,
                "Machine_Basin.json", 100.0,
                "Machine_Spout.json", 10.0,
                "Machine_Funnel.json", 10.0,
                "Machine_Steam_Boiler.json", 100.0,
                "Machine_Steam_Engine.json", 25.0
        );
        Path itemsDirectory = RESOURCES.resolve("Server/Item/Items");
        for (Map.Entry<String, String> entry : fluidMachines.entrySet()) {
            Path itemPath = itemsDirectory.resolve(entry.getKey());
            JsonObject item = readJson(itemPath);
            JsonObject components = item.getAsJsonObject("BlockType")
                    .getAsJsonObject("BlockEntity").getAsJsonObject("Components");
            assertTrue(components.has("FrontierFluidStorage"), entry.getKey() + " needs fluid storage");
            JsonObject fluid = components.getAsJsonObject("FrontierFluidStorage");
            assertEquals(entry.getValue(), requiredString(fluid, "Kind", itemPath));
            assertEquals("", fluid.get("FluidId").getAsString());
            assertEquals(0.0, fluid.get("Volume").getAsDouble(), 0.0001);
            assertEquals(capacities.get(entry.getKey()), fluid.get("Capacity").getAsDouble(), 0.0001);
            assertTrue(fluid.get("Enabled").getAsBoolean());
        }
        assertEquals(8, fluidMachines.size());
    }


    @Test
    void steamBoilerDeclaresPersistentPlantBurnerAndFuelInventory() throws IOException {
        Path itemPath = RESOURCES.resolve("Server/Item/Items/Machine_Steam_Boiler.json");
        JsonObject item = readJson(itemPath);
        JsonObject block = item.getAsJsonObject("BlockType");
        JsonObject components = block.getAsJsonObject("BlockEntity").getAsJsonObject("Components");

        assertTrue(components.has("FrontierSteamPlant"));
        JsonObject plant = components.getAsJsonObject("FrontierSteamPlant");
        assertEquals(0.0, plant.get("Water").getAsDouble(), 0.0001);
        assertEquals(0.0, plant.get("Steam").getAsDouble(), 0.0001);
        assertEquals(0.0, plant.get("StoredHeat").getAsDouble(), 0.0001);
        assertTrue(plant.get("Enabled").getAsBoolean());

        assertTrue(components.has("FrontierSteamBurner"));
        JsonObject burner = components.getAsJsonObject("FrontierSteamBurner");
        assertEquals("", burner.get("FuelId").getAsString());
        assertEquals(0.0, burner.get("FuelUnits").getAsDouble(), 0.0001);
        assertTrue(burner.get("Enabled").getAsBoolean());

        assertTrue(components.has("ItemContainerBlock"));
        assertEquals(2, components.getAsJsonObject("ItemContainerBlock")
                .get("Capacity").getAsInt());
        assertEquals("Frontier_OpenMachineContainer",
                block.getAsJsonObject("Interactions").get("Primary").getAsString());
    }

    @Test
    void everyVehicleProfileResolvesItsModelAndAnimation() throws IOException {
        Path directory = RESOURCES.resolve("Server/Entity/VehicleProfiles");
        List<Path> profiles;
        try (Stream<Path> paths = Files.list(directory)) {
            profiles = paths.filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .toList();
        }

        assertEquals(9, profiles.size(), "All nine transport vehicles need a profile");
        for (Path profilePath : profiles) {
            JsonObject profile = readJson(profilePath);
            String model = requiredString(profile, "Model", profilePath);
            String animation = requiredString(profile, "Animation", profilePath);
            assertResourceExists(COMMON, model, profilePath + " model");
            assertResourceExists(COMMON, animation, profilePath + " animation");
            assertAnimationPivotsExist(model, animation);
        }
    }

    @Test
    void sharedAtlasAndModuleIconsHaveExpectedPixelDimensions() throws IOException {
        assertImageSize(COMMON.resolve("BlockTextures/FrontierIndustries/Industrial_Atlas.png"), 768, 128);
        assertImageSize(COMMON.resolve("Icons/ItemsGenerated/Foundation_Machine.png"), 64, 64);
        assertImageSize(COMMON.resolve("Icons/ItemsGenerated/Essence_Machine.png"), 64, 64);
        assertImageSize(COMMON.resolve("Icons/ItemsGenerated/Vehicle_Craft.png"), 64, 64);
    }

    @Test
    void allBlockyModelsAndAnimationsContainFiniteTransformsAndPositiveGeometry() throws IOException {
        Path modelsDirectory = COMMON.resolve("Blocks/FrontierIndustries");
        List<Path> models;
        try (Stream<Path> paths = Files.walk(modelsDirectory)) {
            models = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".blockymodel"))
                    .sorted()
                    .toList();
        }
        assertFalse(models.isEmpty(), "At least one machine model must be present");
        for (Path modelPath : models) {
            JsonObject model = readJson(modelPath);
            assertFiniteNumbers(model, modelPath.toString());
            assertValidModelNodes(model.getAsJsonArray("nodes"), modelPath);
        }

        Path animationsDirectory = COMMON.resolve("Blocks/Animations/FrontierIndustries");
        List<Path> animations;
        try (Stream<Path> paths = Files.walk(animationsDirectory)) {
            animations = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".blockyanim"))
                    .sorted()
                    .toList();
        }
        assertFalse(animations.isEmpty(), "At least one machine animation must be present");
        for (Path animationPath : animations) {
            JsonObject animation = readJson(animationPath);
            assertFiniteNumbers(animation, animationPath.toString());
            JsonObject nodeAnimations = animation.getAsJsonObject("nodeAnimations");
            assertNotNull(nodeAnimations, animationPath + " must contain node animation tracks");
            for (Map.Entry<String, JsonElement> node : nodeAnimations.entrySet()) {
                JsonObject tracks = node.getValue().getAsJsonObject();
                if (tracks.has("orientation")) {
                    for (JsonElement keyframe : tracks.getAsJsonArray("orientation")) {
                        assertUnitQuaternion(keyframe.getAsJsonObject().getAsJsonObject("delta"),
                                animationPath + " / " + node.getKey());
                    }
                }
            }
        }
    }

    private static void assertValidModelNodes(JsonArray nodes, Path modelPath) {
        assertNotNull(nodes, modelPath + " must declare nodes");
        for (JsonElement element : nodes) {
            JsonObject node = element.getAsJsonObject();
            if (node.has("orientation")) {
                assertUnitQuaternion(node.getAsJsonObject("orientation"), modelPath + " / " + node.get("name").getAsString());
            }
            if (node.has("shape") && node.get("shape").isJsonObject()) {
                JsonObject shape = node.getAsJsonObject("shape");
                if ("box".equals(shape.has("type") ? shape.get("type").getAsString() : "")) {
                    JsonObject size = shape.getAsJsonObject("settings").getAsJsonObject("size");
                    for (String axis : List.of("x", "y", "z")) {
                        assertTrue(size.get(axis).getAsDouble() > 0.0,
                                modelPath + " / " + node.get("name").getAsString()
                                        + " has non-positive box size on " + axis);
                    }
                }
            }
            if (node.has("children")) {
                assertValidModelNodes(node.getAsJsonArray("children"), modelPath);
            }
        }
    }

    private static void assertUnitQuaternion(JsonObject quaternion, String source) {
        assertNotNull(quaternion, source + " has a missing quaternion");
        double x = quaternion.get("x").getAsDouble();
        double y = quaternion.get("y").getAsDouble();
        double z = quaternion.get("z").getAsDouble();
        double w = quaternion.get("w").getAsDouble();
        double length = Math.sqrt(x * x + y * y + z * z + w * w);
        assertTrue(Double.isFinite(length) && Math.abs(length - 1.0) <= 0.001,
                source + " has a non-normalized quaternion (length=" + length + ")");
    }

    private static void assertFiniteNumbers(JsonElement element, String source) {
        if (element == null || element.isJsonNull()) {
            return;
        }
        if (element.isJsonPrimitive()) {
            if (element.getAsJsonPrimitive().isNumber()) {
                assertTrue(Double.isFinite(element.getAsDouble()),
                        source + " contains a non-finite numeric value");
            }
            return;
        }
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                assertFiniteNumbers(child, source);
            }
            return;
        }
        if (element.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
                assertFiniteNumbers(entry.getValue(), source + " / " + entry.getKey());
            }
        }
    }

    @Test
    void everyGeneratedItemIconIsReadableAndSquare() throws IOException {
        Path iconsDirectory = COMMON.resolve("Icons/ItemsGenerated");
        List<Path> icons;
        try (Stream<Path> paths = Files.walk(iconsDirectory)) {
            icons = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".png"))
                    .sorted()
                    .toList();
        }
        assertFalse(icons.isEmpty(), "Generated item icons must be present");
        for (Path iconPath : icons) {
            BufferedImage icon = ImageIO.read(iconPath.toFile());
            assertNotNull(icon, "Unreadable item icon: " + iconPath);
            assertTrue(icon.getWidth() > 0 && icon.getHeight() > 0,
                    iconPath + " must have positive dimensions");
            assertEquals(icon.getWidth(), icon.getHeight(),
                    iconPath + " must be square to avoid stretched inventory rendering");
        }
    }

    @Test
    void everyPngResourceIsReadableAndHasValidDimensions() throws IOException {
        try (Stream<Path> paths = Files.walk(COMMON)) {
            List<Path> pngs = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".png"))
                    .sorted()
                    .toList();
            assertFalse(pngs.isEmpty(), "The mod must contain PNG resources");
            for (Path pngPath : pngs) {
                BufferedImage image = ImageIO.read(pngPath.toFile());
                assertNotNull(image, "Unreadable PNG resource: " + pngPath);
                assertTrue(image.getWidth() > 0 && image.getHeight() > 0,
                        pngPath + " must have positive dimensions");
            }
        }
    }

    @Test
    void industrialAtlasContainsSixDistinctReadableMaterialTiles() throws IOException {
        Path atlasPath = COMMON.resolve("BlockTextures/FrontierIndustries/Industrial_Atlas.png");
        BufferedImage atlas = ImageIO.read(atlasPath.toFile());
        assertNotNull(atlas, "The industrial atlas must be a readable PNG");
        assertEquals(768, atlas.getWidth(), "The industrial atlas must retain six 128-pixel columns");
        assertEquals(128, atlas.getHeight(), "The industrial atlas must retain its 128-pixel tile height");

        List<double[]> averageColors = new ArrayList<>();
        for (int tile = 0; tile < 6; tile++) {
            long red = 0;
            long green = 0;
            long blue = 0;
            java.util.Set<Integer> colors = new java.util.HashSet<>();
            for (int y = 0; y < 128; y++) {
                for (int x = tile * 128; x < (tile + 1) * 128; x++) {
                    int argb = atlas.getRGB(x, y);
                    assertTrue(((argb >>> 24) & 0xFF) > 0,
                            "Material tile " + tile + " must not contain fully transparent texels");
                    red += (argb >>> 16) & 0xFF;
                    green += (argb >>> 8) & 0xFF;
                    blue += argb & 0xFF;
                    colors.add(argb & 0x00FFFFFF);
                }
            }
            assertTrue(colors.size() > 1,
                    "Material tile " + tile + " must contain visible color variation; found "
                            + colors.size() + " distinct RGB value(s)");
            double texelCount = 128.0 * 128.0;
            averageColors.add(new double[]{red / texelCount, green / texelCount, blue / texelCount});
        }

        for (int first = 0; first < averageColors.size(); first++) {
            for (int second = first + 1; second < averageColors.size(); second++) {
                double[] a = averageColors.get(first);
                double[] b = averageColors.get(second);
                double distance = Math.sqrt(
                        Math.pow(a[0] - b[0], 2)
                                + Math.pow(a[1] - b[1], 2)
                                + Math.pow(a[2] - b[2], 2));
                assertTrue(distance >= 8.0,
                        "Material tiles " + first + " and " + second
                                + " must remain visually distinguishable by their base palette");
            }
        }
    }

    @Test
    void steamEngineUsesConsistentMaterialTilesAcrossEveryBoxFace() throws IOException {
        Path modelPath = COMMON.resolve("Blocks/FrontierIndustries/Steam_Engine.blockymodel");
        JsonObject model = readJson(modelPath);
        JsonArray nodes = model.getAsJsonArray("nodes");
        Map<String, Integer> expectedTiles = Map.ofEntries(
                Map.entry("Cylinder", 0),
                Map.entry("Base", 0),
                Map.entry("ConnectingRodBeam", 0),
                Map.entry("CrossheadGuideUpper", 0),
                Map.entry("CrossheadGuideLower", 0),
                Map.entry("CylinderCap", 128),
                Map.entry("PistonRodMesh", 128),
                Map.entry("FlywheelDisc", 128),
                Map.entry("FlywheelRim", 128),
                Map.entry("FlywheelFrontBearingPedestalLeft", 256),
                Map.entry("FlywheelRearBearingPedestalRight", 256),
                Map.entry("FrontBearingOilCupReservoir", 256),
                Map.entry("RearBearingOilCupReservoir", 256));

        for (Map.Entry<String, Integer> entry : expectedTiles.entrySet()) {
            JsonObject node = findNamedNode(nodes, entry.getKey());
            assertNotNull(node, "Steam Engine is missing material node " + entry.getKey());
            JsonObject shape = node.getAsJsonObject("shape");
            assertEquals("box", shape.get("type").getAsString(),
                    entry.getKey() + " must remain a textured box");
            JsonObject layout = shape.getAsJsonObject("textureLayout");
            for (String face : List.of("top", "bottom", "front", "back", "left", "right")) {
                JsonObject offset = layout.getAsJsonObject(face).getAsJsonObject("offset");
                assertEquals(entry.getValue().doubleValue(), offset.get("x").getAsDouble(),
                        0.000001, entry.getKey() + " / " + face + " has the wrong material tile");
                assertEquals(0.0, offset.get("y").getAsDouble(), 0.000001,
                        entry.getKey() + " / " + face + " must use the single atlas row");
            }
        }

        assertUniformFaceTile(nodes, modelPath);
    }

    private static void assertUniformFaceTile(JsonArray nodes, Path modelPath) {
        for (JsonElement element : nodes) {
            JsonObject node = element.getAsJsonObject();
            if (node.has("shape") && node.getAsJsonObject("shape").has("type")
                    && "box".equals(node.getAsJsonObject("shape").get("type").getAsString())) {
                JsonObject layout = node.getAsJsonObject("shape").getAsJsonObject("textureLayout");
                String material = null;
                for (String face : List.of("top", "bottom", "front", "back", "left", "right")) {
                    JsonObject offset = layout.getAsJsonObject(face).getAsJsonObject("offset");
                    String current = offset.get("x").getAsString() + ":" + offset.get("y").getAsString();
                    if (material == null) {
                        material = current;
                    } else {
                        assertEquals(material, current, modelPath + " / "
                                + node.get("name").getAsString()
                                + " must use one coherent atlas material on all six faces");
                    }
                }
            }
            if (node.has("children")) {
                assertUniformFaceTile(node.getAsJsonArray("children"), modelPath);
            }
        }
    }

    @Test
    void everyBoxModelFaceHasValidAtlasUvMetadata() throws IOException {
        Path atlasPath = COMMON.resolve("BlockTextures/FrontierIndustries/Industrial_Atlas.png");
        BufferedImage atlas = ImageIO.read(atlasPath.toFile());
        assertNotNull(atlas, "The industrial atlas must be a readable PNG");
        int atlasWidth = atlas.getWidth();
        int atlasHeight = atlas.getHeight();
        assertTrue(atlasWidth > 0 && atlasHeight > 0, "The industrial atlas must have positive dimensions");

        Path modelsDirectory = COMMON.resolve("Blocks/FrontierIndustries");
        try (Stream<Path> paths = Files.walk(modelsDirectory)) {
            List<Path> models = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".blockymodel"))
                    .sorted()
                    .toList();
            assertFalse(models.isEmpty(), "Machine BlockyModels must be present");
            for (Path modelPath : models) {
                JsonObject model = readJson(modelPath);
                assertBoxTextureLayouts(model.getAsJsonArray("nodes"), modelPath, atlasWidth, atlasHeight);
            }
        }
    }

    private static void assertBoxTextureLayouts(
            JsonArray nodes, Path modelPath, int atlasWidth, int atlasHeight) {
        assertNotNull(nodes, modelPath + " must declare model nodes");
        for (JsonElement element : nodes) {
            JsonObject node = element.getAsJsonObject();
            if (node.has("shape") && node.get("shape").isJsonObject()) {
                JsonObject shape = node.getAsJsonObject("shape");
                if ("box".equals(shape.has("type") ? shape.get("type").getAsString() : "")) {
                    JsonObject layout = shape.getAsJsonObject("textureLayout");
                    assertNotNull(layout, modelPath + " / " + node.get("name").getAsString()
                            + " must define custom face UV metadata");
                    for (String face : List.of("top", "bottom", "front", "back", "left", "right")) {
                        String context = modelPath + " / " + node.get("name").getAsString() + " / " + face;
                        assertTrue(layout.has(face), context + " is missing its UV face");
                        JsonObject faceLayout = layout.getAsJsonObject(face);
                        JsonObject offset = faceLayout.getAsJsonObject("offset");
                        assertNotNull(offset, context + " is missing its atlas offset");
                        double x = offset.get("x").getAsDouble();
                        double y = offset.get("y").getAsDouble();
                        assertTrue(Double.isFinite(x) && Double.isFinite(y) && x >= 0.0 && y >= 0.0,
                                context + " has an invalid atlas offset");
                        assertTrue(x < atlasWidth && y < atlasHeight,
                                context + " starts outside the industrial texture atlas");
                        assertEquals(0.0, x % 128.0, 0.000001,
                                context + " must start on a 128-pixel atlas tile boundary");
                        assertEquals(0.0, y % 128.0, 0.000001,
                                context + " must start on a 128-pixel atlas tile boundary");
                        assertTrue(x + 128.0 <= atlasWidth && y + 128.0 <= atlasHeight,
                                context + " references a tile that extends beyond the atlas bounds");

                        JsonObject mirror = faceLayout.getAsJsonObject("mirror");
                        assertNotNull(mirror, context + " must declare UV mirror flags");
                        assertTrue(mirror.has("x") && mirror.get("x").isJsonPrimitive()
                                        && mirror.get("x").getAsJsonPrimitive().isBoolean(),
                                context + " must declare a boolean horizontal mirror flag");
                        assertTrue(mirror.has("y") && mirror.get("y").isJsonPrimitive()
                                        && mirror.get("y").getAsJsonPrimitive().isBoolean(),
                                context + " must declare a boolean vertical mirror flag");
                        double angle = faceLayout.get("angle").getAsDouble();
                        assertTrue(Double.isFinite(angle), context + " has a non-finite UV rotation");
                    }
                }
            }
            if (node.has("children")) {
                assertBoxTextureLayouts(node.getAsJsonArray("children"), modelPath, atlasWidth, atlasHeight);
            }
        }
    }

    private static void assertAnimationPivotsExist(String modelPath, String animationPath) throws IOException {
        JsonObject model = readJson(COMMON.resolve(modelPath));
        JsonObject animation = readJson(COMMON.resolve(animationPath));
        assertTrue(model.has("nodes"), modelPath + " must contain a node hierarchy");
        JsonObject tracks = animation.getAsJsonObject("nodeAnimations");
        assertNotNull(tracks, animationPath + " must contain node animation tracks");
        for (Map.Entry<String, JsonElement> track : tracks.entrySet()) {
            assertTrue(containsNamedNode(model.get("nodes"), track.getKey()),
                    animationPath + " references missing model pivot " + track.getKey() + " in " + modelPath);
        }
    }

    private static JsonObject findNamedNode(JsonElement element, String name) {
        if (element == null || element.isJsonNull()) {
            return null;
        }
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                JsonObject found = findNamedNode(child, name);
                if (found != null) {
                    return found;
                }
            }
        } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            if (object.has("name") && name.equals(object.get("name").getAsString())) {
                return object;
            }
            if (object.has("children")) {
                return findNamedNode(object.get("children"), name);
            }
        }
        return null;
    }

    private static void collectNodeIds(JsonElement element, List<String> ids, Path modelPath) {
        if (element == null || element.isJsonNull()) {
            return;
        }
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                collectNodeIds(child, ids, modelPath);
            }
            return;
        }
        if (!element.isJsonObject()) {
            return;
        }

        JsonObject node = element.getAsJsonObject();
        if (node.has("id")) {
            String id = node.get("id").getAsString();
            assertFalse(id.isBlank(), modelPath + " contains an empty node ID");
            ids.add(id);
        } else if (node.has("name")) {
            fail(modelPath + " contains a named node without an ID: " + node.get("name").getAsString());
        }
        if (node.has("children")) {
            collectNodeIds(node.get("children"), ids, modelPath);
        }
    }

    private static boolean containsNamedNode(JsonElement element, String name) {
        if (element == null || element.isJsonNull()) {
            return false;
        }
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                if (containsNamedNode(child, name)) {
                    return true;
                }
            }
        } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            if (object.has("name") && name.equals(object.get("name").getAsString())) {
                return true;
            }
            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                if (containsNamedNode(entry.getValue(), name)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static JsonObject readJson(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing JSON file: " + path);
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }

    private static String requiredString(JsonObject object, String key, Path source) {
        assertTrue(object.has(key) && object.get(key).isJsonPrimitive(),
                source + " is missing required string property " + key);
        String value = object.get(key).getAsString();
        assertFalse(value.isBlank(), source + " has an empty " + key);
        return value;
    }

    private static void assertResourceExists(Path root, String relativePath, String description) {
        Path resolved = root.resolve(relativePath).normalize();
        assertTrue(resolved.startsWith(root.normalize()), description + " path escapes its resource root");
        assertTrue(Files.isRegularFile(resolved), description + " does not exist: " + relativePath);
    }

    private static void assertImageSize(Path path, int width, int height) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing image: " + path);
        BufferedImage image = ImageIO.read(path.toFile());
        assertNotNull(image, "Unreadable PNG: " + path);
        assertEquals(width, image.getWidth(), path + " width");
        assertEquals(height, image.getHeight(), path + " height");
    }
}
