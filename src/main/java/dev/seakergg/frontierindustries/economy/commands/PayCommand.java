package dev.seakergg.frontierindustries.economy.commands;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import dev.seakergg.frontierindustries.economy.EconomyConfig;
import dev.seakergg.frontierindustries.economy.EconomyService;

import javax.annotation.Nonnull;
import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;

/** Transfers credits to another player who is currently online. */
public final class PayCommand extends AbstractAsyncCommand {
    private final EconomyService economyService;
    private final EconomyConfig economyConfig;
    private final RequiredArg<PlayerRef> targetArg;
    private final RequiredArg<String> amountArg;

    public PayCommand(EconomyService economyService) {
        this(economyService, EconomyConfig.defaults());
    }

    public PayCommand(EconomyService economyService, EconomyConfig economyConfig) {
        super("pay", "Transfer credits to an online player.");
        this.economyService = economyService;
        this.economyConfig = economyConfig;
        this.targetArg = withRequiredArg("player", "The online player receiving the payment.", ArgTypes.PLAYER_REF);
        this.amountArg = withRequiredArg("amount", "Positive amount, up to two decimal places.", ArgTypes.STRING);
    }

    @Override
    protected CompletableFuture<Void> executeAsync(@Nonnull CommandContext context) {
        if (!context.isPlayer()) {
            context.sendMessage(Message.raw("This command can only be used by a player."));
            return CompletableFuture.completedFuture(null);
        }

        PlayerRef sender = context.senderAs(PlayerRef.class);
        PlayerRef target = targetArg.get(context);
        BigDecimal amount;

        try {
            amount = new BigDecimal(amountArg.get(context));
            if (amount.compareTo(economyConfig.maxTransferAmount()) > 0) {
                context.sendMessage(Message.raw("Payment exceeds the configured maximum of "
                        + economyConfig.maxTransferAmount().toPlainString() + " "
                        + economyConfig.currencyName() + "."));
                return CompletableFuture.completedFuture(null);
            }
            economyService.transfer(sender.getUuid(), target.getUuid(), amount,
                    "Player payment from " + sender.getUsername() + " to " + target.getUsername());
        } catch (NumberFormatException ex) {
            context.sendMessage(Message.raw("Invalid amount. Use a number such as 12 or 12.50."));
            return CompletableFuture.completedFuture(null);
        } catch (EconomyService.InsufficientFundsException ex) {
            context.sendMessage(Message.raw("Payment declined: your balance is too low."));
            return CompletableFuture.completedFuture(null);
        } catch (EconomyService.EconomyStorageException ex) {
            context.sendMessage(Message.raw("Payment could not be saved. No balance was changed."));
            return CompletableFuture.completedFuture(null);
        } catch (IllegalArgumentException ex) {
            context.sendMessage(Message.raw("Invalid payment: " + ex.getMessage()));
            return CompletableFuture.completedFuture(null);
        }

        String formatted = amount.setScale(2).toPlainString();
        String currency = economyConfig.currencyName();
        context.sendMessage(Message.raw("You paid " + target.getUsername() + " " + formatted + " " + currency + "."));
        target.sendMessage(Message.raw("You received " + formatted + " " + currency + " from " + sender.getUsername() + "."));
        return CompletableFuture.completedFuture(null);
    }
}
