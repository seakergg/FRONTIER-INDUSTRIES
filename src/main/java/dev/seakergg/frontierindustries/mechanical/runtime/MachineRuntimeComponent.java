package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import dev.seakergg.frontierindustries.mechanical.KineticMachineCatalog;
import dev.seakergg.frontierindustries.mechanical.KineticNetwork;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.annotation.Nullable;

/**
 * Persistent per-block runtime state for the machine network.
 *
 * Environmental input is zero by default. Environmental generators require a
 * server-side world sample; the hand crank instead receives bounded, transient
 * power pulses from successful block interactions.
 */
public final class MachineRuntimeComponent implements Component<ChunkStore> {
    public static final String COMPONENT_ID = "FrontierMachineRuntime";

    public static final BuilderCodec<MachineRuntimeComponent> CODEC =
            BuilderCodec.builder(MachineRuntimeComponent.class, MachineRuntimeComponent::new)
                    .append(new KeyedCodec<>("MachineId", Codec.STRING),
                            (state, value) -> state.machineId = value,
                            state -> state.machineId).add()
                    .append(new KeyedCodec<>("Enabled", Codec.BOOLEAN),
                            (state, value) -> state.enabled = value,
                            state -> state.enabled).add()
                    .append(new KeyedCodec<>("SourceStrength", Codec.DOUBLE),
                            (state, value) -> state.sourceStrength = value,
                            state -> state.sourceStrength).add()
                    .append(new KeyedCodec<>("RuntimeTicks", Codec.LONG),
                            (state, value) -> state.runtimeTicks = value,
                            state -> state.runtimeTicks).add()
                    .append(new KeyedCodec<>("RuntimeSeconds", Codec.DOUBLE),
                            (state, value) -> state.runtimeSeconds = value,
                            state -> state.runtimeSeconds).add()
                    .append(new KeyedCodec<>("OutputRpm", Codec.DOUBLE),
                            (state, value) -> state.outputRpm = value,
                            state -> state.outputRpm).add()
                    .append(new KeyedCodec<>("OutputTorqueNm", Codec.DOUBLE),
                            (state, value) -> state.outputTorqueNm = value,
                            state -> state.outputTorqueNm).add()
                    .append(new KeyedCodec<>("OutputDirection", Codec.INTEGER),
                            (state, value) -> state.outputDirection = value,
                            state -> state.outputDirection).add()
                    .append(new KeyedCodec<>("Overloaded", Codec.BOOLEAN),
                            (state, value) -> state.overloaded = value,
                            state -> state.overloaded).add()
                    .append(new KeyedCodec<>("DeployerPickupOffset", Codec.INTEGER),
                            (state, value) -> state.deployerPickupOffset = value,
                            state -> state.deployerPickupOffset).add()
                    .append(new KeyedCodec<>("DeployerDropOffset", Codec.INTEGER),
                            (state, value) -> state.deployerDropOffset = value,
                            state -> state.deployerDropOffset).add()
                    .append(new KeyedCodec<>("DeployerFilterWhitelist", Codec.BOOLEAN),
                            (state, value) -> state.deployerFilterWhitelist = value,
                            state -> state.deployerFilterWhitelist).add()
                    .append(new KeyedCodec<>("DeployerFilterItemIds", Codec.STRING),
                            (state, value) -> state.deployerFilterItemIds = value == null ? "" : value,
                            state -> state.deployerFilterItemIds).add()
                    .append(new KeyedCodec<>("RobotArmPickupOffset", Codec.INTEGER),
                            (state, value) -> state.robotArmPickupOffset = value,
                            state -> state.robotArmPickupOffset).add()
                    .append(new KeyedCodec<>("RobotArmDropOffset", Codec.INTEGER),
                            (state, value) -> state.robotArmDropOffset = value,
                            state -> state.robotArmDropOffset).add()
                    .append(new KeyedCodec<>("RobotArmFilterWhitelist", Codec.BOOLEAN),
                            (state, value) -> state.robotArmFilterWhitelist = value,
                            state -> state.robotArmFilterWhitelist).add()
                    .append(new KeyedCodec<>("RobotArmFilterItemIds", Codec.STRING),
                            (state, value) -> state.robotArmFilterItemIds = value == null ? "" : value,
                            state -> state.robotArmFilterItemIds).add()
                    .append(new KeyedCodec<>("LogisticsFilterWhitelist", Codec.BOOLEAN),
                            (state, value) -> state.logisticsFilterWhitelist = value,
                            state -> state.logisticsFilterWhitelist).add()
                    .append(new KeyedCodec<>("LogisticsFilterItemIds", Codec.STRING),
                            (state, value) -> state.logisticsFilterItemIds = value == null ? "" : value,
                            state -> state.logisticsFilterItemIds).add()
                    .append(new KeyedCodec<>("LogisticsInsertionEnabled", Codec.BOOLEAN),
                            (state, value) -> state.logisticsInsertionEnabled = value,
                            state -> state.logisticsInsertionEnabled).add()
                    .append(new KeyedCodec<>("LogisticsExtractionEnabled", Codec.BOOLEAN),
                            (state, value) -> state.logisticsExtractionEnabled = value,
                            state -> state.logisticsExtractionEnabled).add()
                    .append(new KeyedCodec<>("LogisticsInputOffset", Codec.INTEGER),
                            (state, value) -> state.logisticsInputOffset = value,
                            state -> state.logisticsInputOffset).add()
                    .append(new KeyedCodec<>("LogisticsOutputOffset", Codec.INTEGER),
                            (state, value) -> state.logisticsOutputOffset = value,
                            state -> state.logisticsOutputOffset).add()
                    .append(new KeyedCodec<>("LogisticsSecondaryInputOffset", Codec.INTEGER),
                            (state, value) -> state.logisticsSecondaryInputOffset = value,
                            state -> state.logisticsSecondaryInputOffset).add()
                    .append(new KeyedCodec<>("LogisticsSecondaryOutputOffset", Codec.INTEGER),
                            (state, value) -> state.logisticsSecondaryOutputOffset = value,
                            state -> state.logisticsSecondaryOutputOffset).add()
                    .append(new KeyedCodec<>("LogisticsPreferSecondaryOutput", Codec.BOOLEAN),
                            (state, value) -> state.logisticsPreferSecondaryOutput = value,
                            state -> state.logisticsPreferSecondaryOutput).add()
                    .append(new KeyedCodec<>("ConveyorSplitterCursor", Codec.INTEGER),
                            (state, value) -> state.conveyorSplitterCursor = Math.max(0, value),
                            state -> state.conveyorSplitterCursor).add()
                    .build();

    private static final Map<String, KineticMachineCatalog.MachineProfile> PROFILES =
            KineticMachineCatalog.MACHINES.stream().collect(Collectors.toUnmodifiableMap(
                    KineticMachineCatalog.MachineProfile::id, Function.identity()));

    private String machineId = "waterwheel";
    private boolean enabled = true;
    private double sourceStrength;
    private long runtimeTicks;
    private double runtimeSeconds;
    private double outputRpm;
    private double outputTorqueNm;
    private int outputDirection = 1;
    private boolean overloaded;
    private double kineticRpm;
    private double kineticTorqueNm;
    private int kineticDirection;
    private boolean kineticPowered;
    private boolean kineticOverloaded;
    private float environmentalSampleAccumulatorSeconds;
    private float conveyorTransferAccumulatorSeconds;
    private double robotArmRevolutionProgress;
    private int deployerPickupOffset = -1;
    private int deployerDropOffset = 1;
    private boolean deployerFilterWhitelist;
    private String deployerFilterItemIds = "";
    private int robotArmPickupOffset = -1;
    private int robotArmDropOffset = 1;
    private boolean robotArmFilterWhitelist;
    private String robotArmFilterItemIds = "";
    private boolean logisticsFilterWhitelist;
    private String logisticsFilterItemIds = "";
    private boolean logisticsInsertionEnabled = true;
    private boolean logisticsExtractionEnabled = true;
    private int logisticsInputOffset = -1;
    private int logisticsOutputOffset = 1;
    private int logisticsSecondaryInputOffset;
    private int logisticsSecondaryOutputOffset;
    private boolean logisticsPreferSecondaryOutput;
    private int conveyorSplitterCursor;
    private transient String deployerFilterCacheSource;
    private transient Set<String> deployerFilterCache = Set.of();
    private transient String robotArmFilterCacheSource;
    private transient Set<String> robotArmFilterCache = Set.of();
    private transient String logisticsFilterCacheSource;
    private transient Set<String> logisticsFilterCache = Set.of();
    private float manualInputRemainingSeconds;

    public MachineRuntimeComponent() {
    }

    MachineRuntimeComponent(String machineId) {
        this.machineId = machineId;
    }

    private MachineRuntimeComponent(MachineRuntimeComponent source) {
        machineId = source.machineId;
        enabled = source.enabled;
        sourceStrength = source.sourceStrength;
        runtimeTicks = source.runtimeTicks;
        runtimeSeconds = source.runtimeSeconds;
        outputRpm = source.outputRpm;
        outputTorqueNm = source.outputTorqueNm;
        outputDirection = source.outputDirection;
        overloaded = source.overloaded;
        kineticRpm = source.kineticRpm;
        kineticTorqueNm = source.kineticTorqueNm;
        kineticDirection = source.kineticDirection;
        kineticPowered = source.kineticPowered;
        kineticOverloaded = source.kineticOverloaded;
        environmentalSampleAccumulatorSeconds = source.environmentalSampleAccumulatorSeconds;
        conveyorTransferAccumulatorSeconds = source.conveyorTransferAccumulatorSeconds;
        robotArmRevolutionProgress = source.robotArmRevolutionProgress;
        deployerPickupOffset = source.deployerPickupOffset;
        deployerDropOffset = source.deployerDropOffset;
        deployerFilterWhitelist = source.deployerFilterWhitelist;
        deployerFilterItemIds = source.deployerFilterItemIds;
        robotArmPickupOffset = source.robotArmPickupOffset;
        robotArmDropOffset = source.robotArmDropOffset;
        robotArmFilterWhitelist = source.robotArmFilterWhitelist;
        robotArmFilterItemIds = source.robotArmFilterItemIds;
        logisticsFilterWhitelist = source.logisticsFilterWhitelist;
        logisticsFilterItemIds = source.logisticsFilterItemIds;
        logisticsInsertionEnabled = source.logisticsInsertionEnabled;
        logisticsExtractionEnabled = source.logisticsExtractionEnabled;
        logisticsInputOffset = source.logisticsInputOffset;
        logisticsOutputOffset = source.logisticsOutputOffset;
        logisticsSecondaryInputOffset = source.logisticsSecondaryInputOffset;
        logisticsSecondaryOutputOffset = source.logisticsSecondaryOutputOffset;
        logisticsPreferSecondaryOutput = source.logisticsPreferSecondaryOutput;
        conveyorSplitterCursor = source.conveyorSplitterCursor;
        manualInputRemainingSeconds = source.manualInputRemainingSeconds;
    }

    /**
     * Supplies a normalized environmental input (0 = no usable flow, 1 = rated flow).
     * Only the server-side world sampler should call this; it is not player configuration.
     */
    public void setEnvironmentalInput(double strength) {
        if (!Double.isFinite(strength) || strength < 0.0 || strength > 1.0) {
            throw new IllegalArgumentException("Environmental source strength must be between 0 and 1.");
        }
        sourceStrength = strength;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            stopOutput();
            overloaded = false;
            manualInputRemainingSeconds = 0.0f;
            robotArmRevolutionProgress = 0.0;
            applyKineticState(null);
        }
    }

    /**
     * Adds a short manual-drive pulse. Repeated interactions extend the crank run,
     * but the timer is bounded so one interaction cannot create permanent power.
     */
    public boolean pulseManualInput() {
        if (!enabled || !"hand_crank".equals(machineId)) {
            return false;
        }
        manualInputRemainingSeconds = Math.min(1.5f, manualInputRemainingSeconds + 0.45f);
        return true;
    }

    /**
     * Configures the arm's pickup and drop positions along its facing axis.
     * Offsets are measured in blocks, must be non-zero, distinct, and within reach.
     */
    public void setRobotArmPositions(int pickupOffset, int dropOffset) {
        if (!"robot_arm".equals(machineId)) {
            throw new IllegalStateException("Robot arm positions can only be set on a robot_arm.");
        }
        if (pickupOffset == 0 || dropOffset == 0 || pickupOffset == dropOffset
                || pickupOffset < -8 || pickupOffset > 8 || dropOffset < -8 || dropOffset > 8) {
            throw new IllegalArgumentException(
                    "Robot arm offsets must be distinct non-zero values within eight blocks.");
        }
        robotArmPickupOffset = pickupOffset;
        robotArmDropOffset = dropOffset;
    }

    /** Configures the Deployer's adjacent pickup and placement endpoints. */
    public void setDeployerRoute(int pickupOffset, int dropOffset) {
        if (!"deployer_arm".equals(machineId)) {
            throw new IllegalStateException("Deployer routes can only be set on a deployer_arm.");
        }
        if (pickupOffset == 0 || dropOffset == 0 || pickupOffset == dropOffset
                || pickupOffset < -8 || pickupOffset > 8 || dropOffset < -8 || dropOffset > 8) {
            throw new IllegalArgumentException(
                    "Deployer offsets must be distinct non-zero values within eight blocks.");
        }
        deployerPickupOffset = pickupOffset;
        deployerDropOffset = dropOffset;
    }

    public int getDeployerPickupOffset() { return deployerPickupOffset; }
    public int getDeployerDropOffset() { return deployerDropOffset; }

    /** Configures a bounded whitelist or blacklist applied only to Deployer pickup. */
    public void setDeployerFilter(boolean whitelist, String commaSeparatedItemIds) {
        if (!"deployer_arm".equals(machineId)) {
            throw new IllegalStateException("Deployer filters can only be set on a deployer_arm.");
        }
        String source = commaSeparatedItemIds == null ? "" : commaSeparatedItemIds.trim();
        Set<String> ids = new TreeSet<>();
        if (!source.isEmpty()) {
            for (String token : source.split(",")) {
                String id = token.trim();
                if (id.isEmpty() || !id.matches("[A-Za-z0-9_:.\\-/]+")) {
                    throw new IllegalArgumentException("Invalid item ID in Deployer filter: " + id);
                }
                ids.add(id);
                if (ids.size() > 32) {
                    throw new IllegalArgumentException("Deployer filters support at most 32 item IDs.");
                }
            }
        }
        deployerFilterWhitelist = whitelist;
        deployerFilterItemIds = String.join(",", ids);
    }

    /** Empty whitelist rejects every pickup; empty blacklist accepts every pickup. */
    public boolean acceptsDeployerPickup(String itemId) {
        if (!"deployer_arm".equals(machineId) || itemId == null || itemId.isBlank()) return false;
        boolean listed = getDeployerFilterIds().contains(itemId);
        return deployerFilterWhitelist ? listed : !listed;
    }

    private Set<String> getDeployerFilterIds() {
        String source = getDeployerFilterItemIds();
        if (!Objects.equals(source, deployerFilterCacheSource)) {
            deployerFilterCache = parseFilterIds(source);
            deployerFilterCacheSource = source;
        }
        return deployerFilterCache;
    }

    public boolean isDeployerFilterWhitelist() { return deployerFilterWhitelist; }

    /** Returns the canonical number of configured Deployer pickup filter entries. */
    public int getDeployerFilterEntryCount() {
        return getDeployerFilterIds().size();
    }

    /** True when pickup filtering is restrictive; an empty blacklist is unrestricted. */
    public boolean isDeployerPickupRestricted() {
        return deployerFilterWhitelist || !getDeployerFilterIds().isEmpty();
    }

    public String getDeployerFilterItemIds() {
        return deployerFilterItemIds == null ? "" : deployerFilterItemIds;
    }

    public int getRobotArmPickupOffset() { return robotArmPickupOffset; }
    public int getRobotArmDropOffset() { return robotArmDropOffset; }

    /**
     * Configures a bounded item-ID filter for Robot Arm pickup.
     * IDs are comma-separated; whitelist mode accepts only listed items, blacklist
     * mode rejects listed items. An empty whitelist accepts nothing; an empty
     * blacklist accepts everything.
     */
    public void setRobotArmFilter(boolean whitelist, String commaSeparatedItemIds) {
        if (!"robot_arm".equals(machineId)) {
            throw new IllegalStateException("Robot arm filters can only be set on a robot_arm.");
        }
        String source = commaSeparatedItemIds == null ? "" : commaSeparatedItemIds.trim();
        Set<String> ids = new TreeSet<>();
        if (!source.isEmpty()) {
            for (String token : source.split(",")) {
                String id = token.trim();
                if (id.isEmpty() || !id.matches("[A-Za-z0-9_:.\\-/]+")) {
                    throw new IllegalArgumentException("Invalid item ID in Robot Arm filter: " + id);
                }
                ids.add(id);
                if (ids.size() > 32) {
                    throw new IllegalArgumentException("Robot Arm filters support at most 32 item IDs.");
                }
            }
        }
        robotArmFilterWhitelist = whitelist;
        robotArmFilterItemIds = String.join(",", ids);
    }

    public boolean acceptsRobotArmPickup(String itemId) {
        if (!"robot_arm".equals(machineId) || itemId == null || itemId.isBlank()) return false;
        boolean listed = getRobotArmFilterIds().contains(itemId);
        return robotArmFilterWhitelist ? listed : !listed;
    }

    private Set<String> getRobotArmFilterIds() {
        String source = getRobotArmFilterItemIds();
        if (!Objects.equals(source, robotArmFilterCacheSource)) {
            robotArmFilterCache = parseFilterIds(source);
            robotArmFilterCacheSource = source;
        }
        return robotArmFilterCache;
    }

    public boolean isRobotArmFilterWhitelist() { return robotArmFilterWhitelist; }
    public String getRobotArmFilterItemIds() { return robotArmFilterItemIds == null ? "" : robotArmFilterItemIds; }

    /** Configures a passive Funnel/Tunnel pickup filter with at most 32 item IDs. */
    public void setLogisticsFilter(boolean whitelist, String commaSeparatedItemIds) {
        if (!"funnel".equals(machineId) && !"tunnel".equals(machineId)) {
            throw new IllegalStateException("Logistics filters can only be set on a funnel or tunnel.");
        }
        String source = commaSeparatedItemIds == null ? "" : commaSeparatedItemIds.trim();
        Set<String> ids = new TreeSet<>();
        if (!source.isEmpty()) {
            for (String token : source.split(",")) {
                String id = token.trim();
                if (id.isEmpty() || !id.matches("[A-Za-z0-9_:.\\-/]+")) {
                    throw new IllegalArgumentException("Invalid item ID in logistics filter: " + id);
                }
                ids.add(id);
                if (ids.size() > 32) {
                    throw new IllegalArgumentException("Logistics filters support at most 32 item IDs.");
                }
            }
        }
        logisticsFilterWhitelist = whitelist;
        logisticsFilterItemIds = String.join(",", ids);
    }

    /** Empty whitelist rejects all pickups; empty blacklist accepts all pickups. */
    public boolean acceptsLogisticsPickup(String itemId) {
        if ((!"funnel".equals(machineId) && !"tunnel".equals(machineId))
                || itemId == null || itemId.isBlank()) return false;
        boolean listed = getLogisticsFilterIds().contains(itemId);
        return logisticsFilterWhitelist ? listed : !listed;
    }

    private Set<String> getLogisticsFilterIds() {
        String source = getLogisticsFilterItemIds();
        if (!Objects.equals(source, logisticsFilterCacheSource)) {
            logisticsFilterCache = parseFilterIds(source);
            logisticsFilterCacheSource = source;
        }
        return logisticsFilterCache;
    }

    private static Set<String> parseFilterIds(String source) {
        if (source == null || source.isBlank()) return Set.of();
        return Set.copyOf(Arrays.asList(source.split(",")));
    }

    /** Controls which side of the passive logistics buffer may transfer items. */
    public void setLogisticsTransferModes(boolean insertionEnabled, boolean extractionEnabled) {
        if (!"funnel".equals(machineId) && !"tunnel".equals(machineId)) {
            throw new IllegalStateException("Transfer modes can only be set on a funnel or tunnel.");
        }
        logisticsInsertionEnabled = insertionEnabled;
        logisticsExtractionEnabled = extractionEnabled;
    }

    public boolean isLogisticsInsertionEnabled() { return logisticsInsertionEnabled; }
    public boolean isLogisticsExtractionEnabled() { return logisticsExtractionEnabled; }

    /**
     * Configures passive Funnel/Tunnel pickup and output endpoints along the facing axis.
     * Each endpoint must be 1–8 blocks away; both endpoints must be distinct.
     */
    public void setLogisticsRouteOffsets(int inputOffset, int outputOffset) {
        setLogisticsRouteOffsets(inputOffset, 0, outputOffset, 0);
    }

    /**
     * Configures up to two prioritized input endpoints and two prioritized outputs.
     * A secondary offset of zero disables that endpoint. The first usable endpoint
     * wins; a blocked primary output falls through to the secondary output.
     */
    public void setLogisticsRouteOffsets(
            int inputOffset, int secondaryInputOffset,
            int outputOffset, int secondaryOutputOffset) {
        if (!"funnel".equals(machineId) && !"tunnel".equals(machineId)) {
            throw new IllegalStateException("Route offsets can only be set on a funnel or tunnel.");
        }
        if (inputOffset == 0 || outputOffset == 0
                || !isValidLogisticsRouteOffset(inputOffset)
                || !isValidLogisticsRouteOffset(outputOffset)
                || !isValidLogisticsRouteOffset(secondaryInputOffset)
                || !isValidLogisticsRouteOffset(secondaryOutputOffset)
                || (secondaryInputOffset != 0 && secondaryInputOffset == inputOffset)
                || (secondaryOutputOffset != 0 && secondaryOutputOffset == outputOffset)
                || inputOffset == outputOffset
                || (secondaryInputOffset != 0 && secondaryInputOffset == outputOffset)
                || (secondaryOutputOffset != 0 && secondaryOutputOffset == inputOffset)
                || (secondaryInputOffset != 0 && secondaryInputOffset == secondaryOutputOffset)) {
            throw new IllegalArgumentException(
                    "Route endpoints must be distinct offsets within -8..-1 or 1..8; secondary zero disables a route.");
        }
        logisticsInputOffset = inputOffset;
        logisticsSecondaryInputOffset = secondaryInputOffset;
        logisticsOutputOffset = outputOffset;
        logisticsSecondaryOutputOffset = secondaryOutputOffset;
    }

    private static boolean isValidLogisticsRouteOffset(int offset) {
        return offset == 0 || (offset >= -8 && offset <= 8);
    }

    public int getLogisticsInputOffset() { return logisticsInputOffset; }
    public int getLogisticsOutputOffset() { return logisticsOutputOffset; }
    public int getLogisticsSecondaryInputOffset() { return logisticsSecondaryInputOffset; }
    public int getLogisticsSecondaryOutputOffset() { return logisticsSecondaryOutputOffset; }

    public boolean isLogisticsSecondaryOutputPreferred() {
        return logisticsPreferSecondaryOutput && logisticsSecondaryOutputOffset != 0;
    }

    /** Advances the output start point after one buffered transfer attempt. */
    public void advanceLogisticsOutputPriority() {
        if (logisticsSecondaryOutputOffset != 0) {
            logisticsPreferSecondaryOutput = !logisticsPreferSecondaryOutput;
        } else {
            logisticsPreferSecondaryOutput = false;
        }
    }

    /** Changes output preference only after a successful extraction from a non-empty buffer. */
    public void recordLogisticsOutputTransfer(boolean bufferHadItems, boolean transferSucceeded) {
        if (logisticsExtractionEnabled && bufferHadItems && transferSucceeded) {
            advanceLogisticsOutputPriority();
        }
    }

    /**
     * Records one splitter transfer outcome. The cursor is persisted with this
     * machine and advances only after a successful transfer.
     */
    public void recordConveyorSplitterTransfer(boolean transferSucceeded, int outputCount) {
        if (!"conveyor_belt".equals(machineId)) {
            throw new IllegalStateException("Splitter state is only supported by conveyor_belt machines.");
        }
        if (outputCount <= 0) {
            conveyorSplitterCursor = 0;
            return;
        }
        conveyorSplitterCursor = Math.floorMod(conveyorSplitterCursor, outputCount);
        if (transferSucceeded) {
            conveyorSplitterCursor = ConveyorPortTopology.nextCursorAfterSuccessfulTransfer(
                    conveyorSplitterCursor, outputCount);
        }
    }

    /**
     * Records a splitter transfer against the canonical unique output set.
     * This overload keeps cursor advancement consistent with selection when a
     * discovered graph contains duplicate edges.
     */
    public void recordConveyorSplitterTransfer(
            boolean transferSucceeded, List<ConveyorRouteGraph.Node> connectedOutputs) {
        if (!"conveyor_belt".equals(machineId)) {
            throw new IllegalStateException("Splitter state is only supported by conveyor_belt machines.");
        }
        List<ConveyorRouteGraph.Node> orderedOutputs =
                ConveyorPortTopology.orderedOutputs(connectedOutputs);
        recordConveyorSplitterTransfer(transferSucceeded, orderedOutputs.size());
    }

    /**
     * Records a transfer only when the successful destination is still the
     * output selected by the current cursor. A stale or mismatched destination
     * cannot consume another output's turn.
     */
    public boolean recordConveyorSplitterTransfer(
            boolean transferSucceeded,
            List<ConveyorRouteGraph.Node> connectedOutputs,
            ConveyorRouteGraph.Node transferredOutput) {
        if (!"conveyor_belt".equals(machineId)) {
            throw new IllegalStateException("Splitter state is only supported by conveyor_belt machines.");
        }
        if (connectedOutputs == null || connectedOutputs.isEmpty()) {
            conveyorSplitterCursor = 0;
            return false;
        }
        if (!transferSucceeded || transferredOutput == null) {
            return false;
        }
        List<ConveyorRouteGraph.Node> orderedOutputs =
                ConveyorPortTopology.orderedOutputs(connectedOutputs);
        ConveyorRouteGraph.Node selectedOutput = selectConveyorSplitterOutput(orderedOutputs);
        if (!transferredOutput.equals(selectedOutput)) {
            return false;
        }
        recordConveyorSplitterTransfer(true, orderedOutputs.size());
        return true;
    }

    /**
     * Selects the next connected splitter output using this machine's persisted cursor.
     * The caller must report the transfer result through
     * {@link #recordConveyorSplitterTransfer(boolean, int)}.
     */
    public ConveyorRouteGraph.Node selectConveyorSplitterOutput(
            List<ConveyorRouteGraph.Node> connectedOutputs) {
        if (!"conveyor_belt".equals(machineId)) {
            throw new IllegalStateException("Splitter state is only supported by conveyor_belt machines.");
        }
        if (connectedOutputs == null || connectedOutputs.isEmpty()) {
            return null;
        }
        List<ConveyorRouteGraph.Node> orderedOutputs = ConveyorPortTopology.orderedOutputs(connectedOutputs);
        if (orderedOutputs.isEmpty()) return null;
        conveyorSplitterCursor = Math.floorMod(conveyorSplitterCursor, orderedOutputs.size());
        return ConveyorPortTopology.selectOutput(orderedOutputs, conveyorSplitterCursor);
    }

    public int getConveyorSplitterCursor() {
        return conveyorSplitterCursor;
    }

    public boolean isLogisticsFilterWhitelist() { return logisticsFilterWhitelist; }
    public String getLogisticsFilterItemIds() {
        return logisticsFilterItemIds == null ? "" : logisticsFilterItemIds;
    }

    public float getManualInputRemainingSeconds() {
        return manualInputRemainingSeconds;
    }

    /**
     * Limits world reads to four samples per second per machine.
     * The accumulator is transient; it is not part of the persisted machine state.
     */
    public boolean shouldSampleEnvironmentalInput(float deltaSeconds) {
        if (!Float.isFinite(deltaSeconds) || deltaSeconds <= 0.0f) {
            return false;
        }
        environmentalSampleAccumulatorSeconds += Math.min(deltaSeconds, 1.0f);
        if (environmentalSampleAccumulatorSeconds < 0.25f) {
            return false;
        }
        environmentalSampleAccumulatorSeconds %= 0.25f;
        return true;
    }

    /** Backwards-compatible conveyor transfer cadence. */
    public boolean shouldTransferConveyor(float deltaSeconds) {
        return shouldTransferPoweredLogistics(deltaSeconds);
    }

    /** Limits powered logistics machines to four native item moves per second. */
    public boolean shouldTransferPoweredLogistics(float deltaSeconds) {
        if (!enabled || !kineticPowered || overloaded || kineticOverloaded
                || !Double.isFinite(kineticRpm) || kineticRpm <= 0.0
                || !Double.isFinite(kineticTorqueNm) || kineticTorqueNm <= 0.0
                || (kineticDirection != -1 && kineticDirection != 1)
                || !Float.isFinite(deltaSeconds) || deltaSeconds <= 0.0f) {
            return false;
        }
        conveyorTransferAccumulatorSeconds += Math.min(deltaSeconds, 1.0f);
        if (conveyorTransferAccumulatorSeconds < 0.25f) return false;
        conveyorTransferAccumulatorSeconds %= 0.25f;
        return true;
    }

    /** Advances only when a valid environmental source is present. */
    public void advance(float deltaSeconds) {
        if (!Float.isFinite(deltaSeconds) || deltaSeconds <= 0.0f) {
            return;
        }

        if ("steam_engine".equals(machineId)) {
            if (!enabled) {
                stopOutput();
                applyKineticState(null);
            }
            return;
        }

        if (!Double.isFinite(sourceStrength) || sourceStrength < 0.0 || sourceStrength > 1.0) {
            sourceStrength = 0.0;
        }

        if ("hand_crank".equals(machineId)) {
            manualInputRemainingSeconds = Math.max(0.0f, manualInputRemainingSeconds - deltaSeconds);
        }
        double activeSourceStrength = "hand_crank".equals(machineId)
                ? (manualInputRemainingSeconds > 0.0f ? 1.0 : 0.0)
                : sourceStrength;
        if (!enabled || activeSourceStrength <= 0.0) {
            stopOutput();
            overloaded = false;
            if (!enabled) {
                manualInputRemainingSeconds = 0.0f;
                applyKineticState(null);
            }
            return;
        }

        KineticMachineCatalog.MachineProfile profile = PROFILES.get(machineId);
        if (profile == null || !profile.generator()) {
            stopOutput();
            overloaded = false;
            return;
        }

        runtimeTicks++;
        runtimeSeconds += deltaSeconds;
        outputRpm = profile.defaultRpm() * activeSourceStrength;
        outputTorqueNm = profile.defaultTorqueNm() * activeSourceStrength;
        outputDirection = 1;
        overloaded = outputRpm > profile.maxRpm() || outputTorqueNm > profile.maxTorqueNm();
        if (overloaded) {
            stopOutput();
        }
    }

    /**
     * Runs one robot-arm pick/place operation per shaft revolution.
     * Fractional revolution progress is preserved across ticks and RPM changes.
     */
    public boolean shouldTransferRobotArm(float deltaSeconds) {
        if (!Float.isFinite(deltaSeconds) || deltaSeconds <= 0.0f) {
            return false;
        }
        if (!enabled || !kineticPowered || overloaded || kineticOverloaded
                || !Double.isFinite(kineticRpm) || kineticRpm <= 0.0
                || !Double.isFinite(kineticTorqueNm) || kineticTorqueNm <= 0.0
                || (kineticDirection != -1 && kineticDirection != 1)) {
            // A stopped or invalid drive cannot retain a partially completed physical cycle.
            robotArmRevolutionProgress = 0.0;
            return false;
        }
        double elapsed = Math.min(deltaSeconds, 1.0f);
        robotArmRevolutionProgress += kineticRpm * elapsed / 60.0;
        if (!Double.isFinite(robotArmRevolutionProgress) || robotArmRevolutionProgress < 0.0) {
            robotArmRevolutionProgress = 0.0;
            return false;
        }
        if (robotArmRevolutionProgress + 1.0e-9 < 1.0) return false;
        // One server tick may execute at most one physical pick/place operation.
        // Discard any excess whole revolutions rather than issuing a burst next tick.
        robotArmRevolutionProgress = 0.0;
        return true;
    }

    /** Limits passive funnel/tunnel item routing to four transfers per second. */
    public boolean shouldTransferPassiveLogistics(float deltaSeconds) {
        if (!enabled || !Float.isFinite(deltaSeconds) || deltaSeconds <= 0.0f) {
            return false;
        }
        conveyorTransferAccumulatorSeconds += Math.min(deltaSeconds, 1.0f);
        if (conveyorTransferAccumulatorSeconds < 0.25f) return false;
        conveyorTransferAccumulatorSeconds %= 0.25f;
        return true;
    }

    /**
     * Applies the output of the coupled boiler/steam-engine controller.
     * The steam engine is a generator, so its output is persisted in the same
     * fields consumed by KineticNetworkRuntime on its next graph refresh.
     */
    public void applySteamEngineOutput(KineticNetwork.KineticState state) {
        if (!"steam_engine".equals(machineId)) {
            throw new IllegalStateException("Steam output can only be applied to a steam_engine machine.");
        }
        if (state == null || !enabled || !state.powered()) {
            stopOutput();
            overloaded = state != null && state.overloaded();
            applyKineticState(null);
            return;
        }

        KineticMachineCatalog.MachineProfile profile = PROFILES.get(machineId);
        if (!Double.isFinite(state.rpm()) || !Double.isFinite(state.torqueNm())
                || state.rpm() <= 0.0 || state.torqueNm() <= 0.0
                || state.rpm() > profile.maxRpm()
                || state.torqueNm() > profile.maxTorqueNm()
                || (state.direction() != -1 && state.direction() != 1)) {
            stopOutput();
            overloaded = true;
            applyKineticState(new KineticNetwork.KineticState(0, 0, 0, false, true));
            return;
        }

        outputRpm = state.rpm();
        outputTorqueNm = state.torqueNm();
        outputDirection = state.direction();
        overloaded = false;
    }

    /** Applies the latest graph state; these values are recalculated and not persisted. */
    public void applyKineticState(KineticNetwork.KineticState state) {
        if (state == null) {
            kineticRpm = 0.0;
            kineticTorqueNm = 0.0;
            kineticDirection = 0;
            kineticPowered = false;
            kineticOverloaded = false;
            return;
        }
        kineticRpm = state.rpm();
        kineticTorqueNm = state.torqueNm();
        kineticDirection = state.direction();
        kineticPowered = state.powered();
        kineticOverloaded = state.overloaded();
    }

    private void stopOutput() {
        outputRpm = 0.0;
        outputTorqueNm = 0.0;
        outputDirection = 1;
    }

    public String getMachineId() { return machineId; }
    public boolean isEnabled() { return enabled; }
    public double getSourceStrength() { return sourceStrength; }
    public long getRuntimeTicks() { return runtimeTicks; }
    public double getRuntimeSeconds() { return runtimeSeconds; }
    public double getOutputRpm() { return outputRpm; }
    public double getOutputTorqueNm() { return outputTorqueNm; }
    public int getOutputDirection() { return outputDirection; }
    public boolean isOverloaded() { return overloaded || kineticOverloaded; }
    public double getKineticRpm() { return kineticRpm; }
    public double getKineticTorqueNm() { return kineticTorqueNm; }
    public int getKineticDirection() { return kineticDirection; }
    public boolean isKineticPowered() { return kineticPowered; }

    @Nullable
    @Override
    public Component<ChunkStore> clone() {
        return new MachineRuntimeComponent(this);
    }
}
