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
import java.math.RoundingMode;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Permission-protected administrative economy commands. */
public final class EcoCommand extends AbstractAsyncCommand {
    private static final String PERMISSION_PREFIX = "frontierindustries.economy.admin.";
    private static final int HISTORY_LIMIT = 20;
    private final EconomyConfig economyConfig;

    public EcoCommand(EconomyService economyService) {
        this(economyService, EconomyConfig.defaults());
    }

    public EcoCommand(EconomyService economyService, EconomyConfig economyConfig) {
        super("eco", "Administrative economy management.");
        this.economyConfig = economyConfig;
        requireNoPermission();
        addSubCommand(new GiveCommand(economyService, economyConfig));
        addSubCommand(new TakeCommand(economyService, economyConfig));
        addSubCommand(new SetCommand(economyService, economyConfig));
        addSubCommand(new HistoryCommand(economyService, economyConfig));
    }

    @Override
    protected CompletableFuture<Void> executeAsync(@Nonnull CommandContext context) {
        context.sendMessage(Message.raw("Usage: /eco give <player> <amount> | /eco take <player> <amount> | /eco set <player> <amount> | /eco history"));
        return Completabletable();
    }

    private static CompletableFuture<Void> Completabletable() {
        return CompletableFuture.completedFuture(null);
    }

    private abstract static class TargetAmountCommand extends AbstractAsyncCommand {
        protected final EconomyService economyService;
        private final EconomyConfig economyConfig;
        private final RequiredArg<PlayerRef> targetArg;
        private final RequiredArg<String> amountArg;
        private final String operation;

        protected TargetAmountCommand(EconomyService economyService, EconomyConfig economyConfig,
                                       String name, String description, String permission, String operation) {
            super(name, description);
            this.economyService = economyService;
            this.economyConfig = economyConfig;
            this.operation = operation;
            requirePermission(PERMISSION_PREFIX + permission);
            targetArg = withRequiredArg("player", "Target online player.", ArgTypes.PLAYER_REF);
            amountArg = withRequiredArg("amount", "Amount, up to two decimal places.", ArgTypes.STRING);
        }

        @Override
        protected final CompletableFuture<Void> executeAsync(@Nonnull CommandContext context) {
            PlayerRef target = targetArg.get(context);
            BigDecimal amount;
            try {
                amount = new BigDecimal(amountArg.get(context)).setScale(2, RoundingMode.UNNECESSARY);
                if (amount.signum() < 0 || (amount.signum() == 0 && !"set".equals(operation))) {
                    throw new IllegalArgumentException("Amount must be positive.");
                }
                if (amount.compareTo(economyConfig.maxAdminAdjustmentAmount()) > 0) {
                    throw new IllegalArgumentException("Amount exceeds the configured admin adjustment limit of "
                            + economyConfig.maxAdminAdjustmentAmount().toPlainString() + ".");
                }

                switch (operation) {
                    case "give" -> economyService.deposit(target.getUuid(), amount, "Admin give via /eco give");
                    case "take" -> economyService.withdraw(target.getUuid(), amount, "Admin take via /eco take");
                    case "set" -> {
                        BigDecimal current = economyService.balanceOf(target.getUuid());
                        int comparison = amount.compareTo(current);
                        if (comparison > 0) {
                            economyService.deposit(target.getUuid(), amount.subtract(current), "Admin balance set via /eco set");
                        } else if (comparison < 0) {
                            economyService.withdraw(target.getUuid(), current.subtract(amount), "Admin balance set via /eco set");
                        }
                    }
                    default -> throw new IllegalStateException("Unknown economy operation.");
                }
            } catch (NumberFormatException ex) {
                context.sendMessage(Message.raw("Invalid amount. Use a number such as 12 or 12.50."));
                return CompletableFuture.completedFuture(null);
            } catch (ArithmeticException | IllegalArgumentException ex) {
                context.sendMessage(Message.raw("Invalid amount: " + ex.getMessage()));
                return CompletableFuture.completedFuture(null);
            } catch (EconomyService.InsufficientFundsException ex) {
                context.sendMessage(Message.raw("Operation declined: target balance is too low."));
                return CompletableFuture.completedFuture(null);
            } catch (EconomyService.EconomyStorageException ex) {
                context.sendMessage(Message.raw("Operation could not be saved. No balance was changed."));
                return CompletableFuture.completedFuture(null);
            }

            String balance = economyService.balanceOf(target.getUuid()).setScale(2).toPlainString();
            String currency = economyConfig.currencyName();
            context.sendMessage(Message.raw("Updated " + target.getUsername() + ": " + balance + " " + currency + "."));
            target.sendMessage(Message.raw("Your wallet was updated by an administrator. New balance: "
                    + balance + " " + currency + "."));
            return CompletableFuture.completedFuture(null);
        }
    }

    private static final class GiveCommand extends TargetAmountCommand {
        private GiveCommand(EconomyService service, EconomyConfig config) {
            super(service, config, "give", "Add credits to a player's wallet.", "give", "give");
        }
    }

    private static final class TakeCommand extends TargetAmountCommand {
        private TakeCommand(EconomyService service, EconomyConfig config) {
            super(service, config, "take", "Remove credits from a player's wallet.", "take", "take");
        }
    }

    private static final class SetCommand extends TargetAmountCommand {
        private SetCommand(EconomyService service, EconomyConfig config) {
            super(service, config, "set", "Set a player's wallet balance.", "set", "set");
        }
    }

    private static final class HistoryCommand extends AbstractAsyncCommand {
        private final EconomyService economyService;
        private final EconomyConfig economyConfig;

        private HistoryCommand(EconomyService economyService, EconomyConfig economyConfig) {
            super("history", "Show the latest economy transactions.");
            this.economyService = economyService;
            this.economyConfig = economyConfig;
            requirePermission(PERMISSION_PREFIX + "history");
        }

        @Override
        protected CompletableFuture<Void> executeAsync(@Nonnull CommandContext context) {
            List<EconomyService.Transaction> history = economyService.history();
            if (history.isEmpty()) {
                context.sendMessage(Message.raw("The economy transaction history is empty."));
                return CompletableFuture.completedFuture(null);
            }

            int start = Math.max(0, history.size() - HISTORY_LIMIT);
            context.sendMessage(Message.raw("Latest economy transactions (" + (history.size() - start) + "):"));
            for (int i = start; i < history.size(); i++) {
                EconomyService.Transaction tx = history.get(i);
                String from = tx.from() == null ? "SYSTEM" : tx.from().toString();
                String to = tx.to() == null ? "SYSTEM" : tx.to().toString();
                context.sendMessage(Message.raw("#" + tx.id() + " " + tx.type()
                        + " " + tx.amount().setScale(2).toPlainString() + " " + economyConfig.currencyName()
                        + " | from=" + from + " | to=" + to + " | " + tx.createdAt()));
            }
            return CompletableFuture.completedFuture(null);
        }
    }
}
