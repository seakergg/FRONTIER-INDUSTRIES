package dev.seakergg.frontierindustries;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import dev.seakergg.frontierindustries.economy.EconomyService;
import dev.seakergg.frontierindustries.economy.commands.BalanceCommand;
import dev.seakergg.frontierindustries.economy.commands.EcoCommand;
import dev.seakergg.frontierindustries.economy.commands.PayCommand;

import javax.annotation.Nonnull;

/** Server-side entry point for FRONTIER INDUSTRIES. */
public final class FrontierIndustriesPlugin extends JavaPlugin {
    private EconomyService economyService;

    public FrontierIndustriesPlugin(@Nonnull JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        // Hytale provides a dedicated persistent directory for each plugin.
        // Fail startup on unreadable/corrupt data instead of silently resetting balances.
        economyService = new EconomyService(getDataDirectory().resolve("economy.json"));
        getCommandRegistry().registerCommand(new BalanceCommand(economyService));
        getCommandRegistry().registerCommand(new PayCommand(economyService));
        getCommandRegistry().registerCommand(new EcoCommand(economyService));
        getLogger().atInfo().log("FRONTIER INDUSTRIES economy storage and commands loaded.");
    }

    public EconomyService getEconomyService() {
        if (economyService == null) {
            throw new IllegalStateException("Economy service is not initialized yet.");
        }
        return economyService;
    }
}
