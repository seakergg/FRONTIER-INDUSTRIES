package dev.seakergg.frontierindustries.economy.commands;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import dev.seakergg.frontierindustries.economy.EconomyConfig;
import dev.seakergg.frontierindustries.economy.EconomyService;

import javax.annotation.Nonnull;
import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;

/** Displays the executing player's current wallet balance. */
public final class BalanceCommand extends AbstractAsyncCommand {
    private final EconomyService economyService;
    private final EconomyConfig economyConfig;

    public BalanceCommand(EconomyService economyService) {
        this(economyService, EconomyConfig.defaults());
    }

    public BalanceCommand(EconomyService economyService, EconomyConfig economyConfig) {
        super("balance", "Displays your FRONTIER INDUSTRIES wallet balance.");
        this.economyService = economyService;
        this.economyConfig = economyConfig;
        addAliases("bal");
    }

    @Override
    protected CompletableFuture<Void> executeAsync(@Nonnull CommandContext context) {
        if (!context.isPlayer()) {
            context.sendMessage(Message.raw("This command can only be used by a player."));
            return CompletableFuture.completedFuture(null);
        }

        PlayerRef player = context.senderAs(PlayerRef.class);
        BigDecimal balance = economyService.balanceOf(player.getUuid());
        context.sendMessage(Message.raw("Balance: " + balance.setScale(2).toPlainString()
                + " " + economyConfig.currencyName()));
        return CompletableFuture.completedFuture(null);
    }
}
