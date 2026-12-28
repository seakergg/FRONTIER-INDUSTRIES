package dev.seakergg.frontierindustries;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import dev.seakergg.frontierindustries.economy.EconomyConfig;
import dev.seakergg.frontierindustries.economy.EconomyService;
import dev.seakergg.frontierindustries.economy.commands.BalanceCommand;
import dev.seakergg.frontierindustries.economy.commands.EcoCommand;
import dev.seakergg.frontierindustries.economy.commands.PayCommand;

import javax.annotation.Nonnull;

/** Server-side entry point for FRONTIER INDUSTRIES. */
public final class FrontierIndustriesPlugin extends JavaPlugin {
    private EconomyService economyService;
    private EconomyConfig economyConfig;

    public FrontierIndustriesPlugin(@Nonnull JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        // Fail startup on unreadable or corrupt economy data/configuration.
        economyService = new EconomyService(getDataDirectory().resolve("economy.json"));
        economyConfig = EconomyConfig.loadOrCreate(getDataDirectory().resolve("economy-config.json"));
        getCommandRegistry().registerCommand(new BalanceCommand(economyService, economyConfig));
        getCommandRegistry().registerCommand(new PayCommand(economyService, economyConfig));
        getCommandRegistry().registerCommand(new EcoCommand(economyService, economyConfig));
        getLogger().atInfo().log("FRONTIER INDUSTRIES economy storage, configuration, and commands loaded.");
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
