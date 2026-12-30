package dev.seakergg.frontierindustries;

import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import dev.seakergg.frontierindustries.economy.EconomyConfig;
import dev.seakergg.frontierindustries.economy.EconomyService;
import dev.seakergg.frontierindustries.economy.commands.BalanceCommand;
import dev.seakergg.frontierindustries.economy.commands.EcoCommand;
import dev.seakergg.frontierindustries.economy.commands.PayCommand;
import dev.seakergg.frontierindustries.mechanical.runtime.MachineRuntimeComponent;
import dev.seakergg.frontierindustries.mechanical.runtime.MachineRuntimeSystem;
import dev.seakergg.frontierindustries.mechanical.runtime.ChunkLoaderRuntime;
import dev.seakergg.frontierindustries.mechanical.runtime.ChunkLoaderBreakSystem;
import dev.seakergg.frontierindustries.mechanical.runtime.ManualCrankUseSystem;
import dev.seakergg.frontierindustries.mechanical.runtime.ShaftSegmentComponent;
import dev.seakergg.frontierindustries.mechanical.runtime.StaminaSettings;
import dev.seakergg.frontierindustries.mechanical.processing.MachineProcessingComponent;
import dev.seakergg.frontierindustries.mechanical.processing.MachineRecipeCatalog;
import dev.seakergg.frontierindustries.mechanical.processing.SteamBurnerComponent;
import dev.seakergg.frontierindustries.mechanical.processing.SteamPlantComponent;
import dev.seakergg.frontierindustries.mechanical.fluid.FluidStorageComponent;
import dev.seakergg.frontierindustries.mechanical.fluid.FluidCanisterUseSystem;
import dev.seakergg.frontierindustries.mechanical.fluid.WoodenBucketInfiniteSourceSystem;
import dev.seakergg.frontierindustries.mechanical.waystone.WaystoneRegistry;

import javax.annotation.Nonnull;
import java.util.concurrent.CompletionException;

/** Server-side entry point for FRONTIER INDUSTRIES. */
public final class FrontierIndustriesPlugin extends JavaPlugin {
    private EconomyService economyService;
    private EconomyConfig economyConfig;
    private StaminaSettings staminaSettings;
    private WaystoneRegistry waystoneRegistry;
    private final ChunkLoaderRuntime chunkLoaderRuntime = new ChunkLoaderRuntime();
    private ComponentType<ChunkStore, MachineRuntimeComponent> machineRuntimeComponentType;
    private ComponentType<ChunkStore, ShaftSegmentComponent> shaftSegmentComponentType;
    private ComponentType<ChunkStore, MachineProcessingComponent> machineProcessingComponentType;
    private ComponentType<ChunkStore, FluidStorageComponent> fluidStorageComponentType;
    private ComponentType<ChunkStore, SteamBurnerComponent> steamBurnerComponentType;
    private ComponentType<ChunkStore, SteamPlantComponent> steamPlantComponentType;

    public FrontierIndustriesPlugin(@Nonnull JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        // Fail startup on unreadable or corrupt economy data/configuration.
        economyService = new EconomyService(getDataDirectory().resolve("economy.json"));
        economyConfig = EconomyConfig.loadOrCreate(getDataDirectory().resolve("economy-config.json"));
        staminaSettings = StaminaSettings.loadOrCreate(getDataDirectory().resolve("stamina-config.json"));
        waystoneRegistry = new WaystoneRegistry(getDataDirectory().resolve("waystones.json"));
        shaftSegmentComponentType = getChunkStoreRegistry().registerComponent(
                ShaftSegmentComponent.class,
                ShaftSegmentComponent.COMPONENT_ID,
                ShaftSegmentComponent.CODEC);
        machineRuntimeComponentType = getChunkStoreRegistry().registerComponent(
                MachineRuntimeComponent.class,
                MachineRuntimeComponent.COMPONENT_ID,
                MachineRuntimeComponent.CODEC);
        machineProcessingComponentType = getChunkStoreRegistry().registerComponent(
                MachineProcessingComponent.class,
                MachineProcessingComponent.COMPONENT_ID,
                MachineProcessingComponent.CODEC);
        fluidStorageComponentType = getChunkStoreRegistry().registerComponent(
                FluidStorageComponent.class,
                FluidStorageComponent.COMPONENT_ID,
                FluidStorageComponent.CODEC);
        steamBurnerComponentType = getChunkStoreRegistry().registerComponent(
                SteamBurnerComponent.class,
                SteamBurnerComponent.COMPONENT_ID,
                SteamBurnerComponent.CODEC);
        steamPlantComponentType = getChunkStoreRegistry().registerComponent(
                SteamPlantComponent.class,
                SteamPlantComponent.COMPONENT_ID,
                SteamPlantComponent.CODEC);
        getCommandRegistry().registerCommand(new BalanceCommand(economyService, economyConfig));
        getCommandRegistry().registerCommand(new PayCommand(economyService, economyConfig));
        getCommandRegistry().registerCommand(new EcoCommand(economyService, economyConfig));
        getEventRegistry().registerAsync(PlayerConnectEvent.class, eventFuture ->
                eventFuture.thenApply(event -> {
                    try {
                        economyService.initializePlayer(event.getPlayerRef().getUuid(),
                                economyConfig.startingBalance(),
                                "First-join starting balance");
                    } catch (EconomyService.EconomyStorageException ex) {
                        getLogger().atInfo().log("Could not initialize wallet for "
                                + event.getPlayerRef().getUsername() + ": " + ex.getMessage());
                        throw new CompletionException("Could not initialize player economy data.", ex);
                    }
                    return event;
                }));
        getLogger().atInfo().log("FRONTIER INDUSTRIES economy, machine runtime, processing, fluid storage, steam burner, persistent steam plant, shaft components, and persistent Waystone registry registered.");
    }

    @Override
    protected void start() {
        MachineRecipeCatalog.ValidationReport recipeValidation = MachineRecipeCatalog.validateAssets();
        if (!recipeValidation.missingItemIds().isEmpty()) {
            getLogger().atInfo().log("WARNING: machine recipes disabled for unresolved Hytale item IDs: "
                    + String.join(", ", recipeValidation.missingItemIds()));
        }
        getLogger().atInfo().log("Machine recipes available: "
                + recipeValidation.availableRecipeIds().size() + "/" + MachineRecipeCatalog.RECIPES.size());
        getChunkStoreRegistry().registerSystem(new MachineRuntimeSystem(
                machineRuntimeComponentType, shaftSegmentComponentType,
                machineProcessingComponentType, fluidStorageComponentType,
                steamBurnerComponentType, steamPlantComponentType, chunkLoaderRuntime));
        getEntityStoreRegistry().registerSystem(new ManualCrankUseSystem(machineRuntimeComponentType, staminaSettings));
        getEntityStoreRegistry().registerSystem(new FluidCanisterUseSystem(fluidStorageComponentType));
        getEntityStoreRegistry().registerSystem(new WoodenBucketInfiniteSourceSystem());
        getEntityStoreRegistry().registerSystem(new ChunkLoaderBreakSystem(chunkLoaderRuntime));
        getLogger().atInfo().log("FRONTIER INDUSTRIES machine runtime, stamina-gated manual crank, fluid canister, and vanilla wooden bucket source systems started.");
    }

    @Override
    public void shutdown() {
        chunkLoaderRuntime.releaseAll();
        super.shutdown();
    }

    public WaystoneRegistry getWaystoneRegistry() {
        if (waystoneRegistry == null) {
            throw new IllegalStateException("Waystone registry is not initialized yet.");
        }
        return waystoneRegistry;
    }

    public EconomyService getEconomyService() {
        if (economyService == null) {
            throw new IllegalStateException("Economy service is not initialized yet.");
        }
        return economyService;
    }

    public EconomyConfig getEconomyConfig() {
        if (economyConfig == null) {
            throw new IllegalStateException("Economy config is not initialized yet.");
        }
        return economyConfig;
    }
}
