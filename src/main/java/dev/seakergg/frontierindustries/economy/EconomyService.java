package dev.seakergg.frontierindustries.economy;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;
/**
 * Server-agnostic in-memory economy prototype. Mutations and ledger writes
 * are synchronized. Persistent storage is intentionally not claimed yet.
 */
public final class EconomyService {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private final Map<UUID, BigDecimal> balances = new HashMap<>();
    private final List<Transaction> ledger = new ArrayList<>();
    private long nextId = 1L;
    public synchronized BigDecimal balanceOf(UUID playerId) {
        return balances.getOrDefault(Objects.requireNonNull(playerId), ZERO);
    }
    public synchronized Transaction deposit(UUID playerId, BigDecimal amount, String note) {
        Objects.requireNonNull(playerId);
        BigDecimal value = positiveAmount(amount);
        balances.put(playerId, balanceOf(playerId).add(value));
        return record(TransactionType.DEPOSIT, null, playerId, value, note);
    }
    public synchronized Transaction withdraw(UUID playerId, BigDecimal amount, String note) {
        Objects.requireNonNull(playerId);
        BigDecimal value = positiveAmount(amount);
        BigDecimal current = balanceOf(playerId);
        if (current.compareTo(value) < 0) throw new InsufficientFundsException();
        balances.put(playerId, current.subtract(value));
        return record(TransactionType.WITHDRAWAL, playerId, null, value, note);
    }
    public synchronized Transaction transfer(UUID from, UUID to, BigDecimal amount, String note) {
        Objects.requireNonNull(from);
        Objects.requireNonNull(to);
        if (from.equals(to)) throw new IllegalArgumentException("Cannot transfer to yourself.");
        BigDecimal value = positiveAmount(amount);
        BigDecimal sender = balanceOf(from);
        if (sender.compareTo(value) < 0) throw new InsufficientFundsException();
        balances.put(from, sender.subtract(value));
        balances.put(to, balanceOf(to).add(value));
        return record(TransactionType.TRANSFER, from, to, value, note);
    }
    public synchronized List<Transaction> history() {
        return Collections.unmodifiableList(new ArrayList<>(ledger));
    }
    private Transaction record(TransactionType type, UUID from, UUID to, BigDecimal amount, String note) {
        Transaction tx = new Transaction(nextId++, type, from, to, amount, Instant.now(), note == null ? "" : note);
        ledger.add(tx);
        return tx;
    }
    private static BigDecimal positiveAmount(BigDecimal amount) {
        Objects.requireNonNull(amount);
        if (amount.stripTrailingZeros().scale() > 2) throw new IllegalArgumentException("Maximum precision is 2 decimals.");
        BigDecimal value = amount.setScale(2, RoundingMode.UNNECESSARY);
        if (value.compareTo(ZERO) <= 0) throw new IllegalArgumentException("Amount must be positive.");
        return value;
    }
    public enum TransactionType { DEPOSIT, WITHDRAWAL, TRANSFER }
    public record Transaction(long id, TransactionType type, UUID from, UUID to,
                              BigDecimal amount, Instant createdAt, String note) {}
    public static final class InsufficientFundsException extends IllegalStateException {
        public InsufficientFundsException() { super("Insufficient balance."); }
    }
}
