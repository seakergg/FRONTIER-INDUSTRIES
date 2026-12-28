package dev.seakergg.frontierindustries.economy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.*;

/**
 * Server-agnostic economy service. The default constructor is in-memory;
 * the Path constructor enables crash-safe JSON persistence.
 *
 * Persistent mutations are written to a temporary file and atomically moved
 * into place before the in-memory state is changed.
 */
public final class EconomyService {
    private static final int STORAGE_SCHEMA_VERSION = 1;
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Map<UUID, BigDecimal> balances = new HashMap<>();
    private final List<Transaction> ledger = new ArrayList<>();
    private final Path storageFile;
    private long nextId = 1L;

    /** Creates a non-persistent service, primarily useful for isolated tests. */
    public EconomyService() {
        this.storageFile = null;
    }

    /** Opens or creates a persistent economy store at the supplied file. */
    public EconomyService(Path storageFile) {
        this.storageFile = Objects.requireNonNull(storageFile, "storageFile").toAbsolutePath();
        load();
    }

    public synchronized BigDecimal balanceOf(UUID playerId) {
        return balances.getOrDefault(Objects.requireNonNull(playerId), ZERO);
    }

    public synchronized Transaction deposit(UUID playerId, BigDecimal amount, String note) {
        Objects.requireNonNull(playerId, "playerId");
        BigDecimal value = positiveAmount(amount);
        Map<UUID, BigDecimal> updated = new HashMap<>(balances);
        updated.put(playerId, balanceOf(playerId).add(value));
        Transaction tx = newTransaction(TransactionType.DEPOSIT, null, playerId, value, note);
        commit(updated, tx);
        return tx;
    }

    public synchronized Transaction withdraw(UUID playerId, BigDecimal amount, String note) {
        Objects.requireNonNull(playerId, "playerId");
        BigDecimal value = positiveAmount(amount);
        BigDecimal current = balanceOf(playerId);
        if (current.compareTo(value) < 0) throw new InsufficientFundsException();
        Map<UUID, BigDecimal> updated = new HashMap<>(balances);
        updated.put(playerId, current.subtract(value));
        Transaction tx = newTransaction(TransactionType.WITHDRAWAL, playerId, null, value, note);
        commit(updated, tx);
        return tx;
    }

    public synchronized Transaction transfer(UUID from, UUID to, BigDecimal amount, String note) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (from.equals(to)) throw new IllegalArgumentException("Cannot transfer to yourself.");
        BigDecimal value = positiveAmount(amount);
        BigDecimal sender = balanceOf(from);
        if (sender.compareTo(value) < 0) throw new InsufficientFundsException();

        Map<UUID, BigDecimal> updated = new HashMap<>(balances);
        updated.put(from, sender.subtract(value));
        updated.put(to, balanceOf(to).add(value));
        Transaction tx = newTransaction(TransactionType.TRANSFER, from, to, value, note);
        commit(updated, tx);
        return tx;
    }

    public synchronized List<Transaction> history() {
        return Collections.unmodifiableList(new ArrayList<>(ledger));
    }

    private Transaction newTransaction(TransactionType type, UUID from, UUID to,
                                        BigDecimal amount, String note) {
        return new Transaction(nextId, type, from, to, amount, Instant.now(),
                note == null ? "" : note);
    }

    private void commit(Map<UUID, BigDecimal> updatedBalances, Transaction transaction) {
        List<Transaction> updatedLedger = new ArrayList<>(ledger);
        updatedLedger.add(transaction);
        persist(updatedBalances, updatedLedger, nextId + 1);
        balances.clear();
        balances.putAll(updatedBalances);
        ledger.clear();
        ledger.addAll(updatedLedger);
        nextId++;
    }

    private void load() {
        if (!Files.exists(storageFile)) return;
        try {
            String json = Files.readString(storageFile, StandardCharsets.UTF_8);
            StorageSnapshot snapshot = GSON.fromJson(json, StorageSnapshot.class);
            if (snapshot == null || snapshot.schemaVersion != STORAGE_SCHEMA_VERSION
                    || snapshot.balances == null || snapshot.transactions == null
                    || snapshot.nextTransactionId < 1) {
                throw new EconomyStorageException("Unsupported or invalid economy storage file.");
            }

            Map<UUID, BigDecimal> loadedBalances = new HashMap<>();
            for (Map.Entry<String, String> entry : snapshot.balances.entrySet()) {
                UUID playerId = UUID.fromString(entry.getKey());
                BigDecimal balance = new BigDecimal(entry.getValue()).setScale(2, RoundingMode.UNNECESSARY);
                if (balance.signum() < 0) throw new EconomyStorageException("Negative stored balance.");
                loadedBalances.put(playerId, balance);
            }

            List<Transaction> loadedLedger = new ArrayList<>();
            long previousId = 0;
            for (TransactionData data : snapshot.transactions) {
                Transaction tx = data.toTransaction();
                if (tx.id() <= previousId) throw new EconomyStorageException("Transaction IDs are not ordered.");
                previousId = tx.id();
                loadedLedger.add(tx);
            }
            if (snapshot.nextTransactionId <= previousId) {
                throw new EconomyStorageException("Next transaction ID is invalid.");
            }

            balances.putAll(loadedBalances);
            ledger.addAll(loadedLedger);
            nextId = snapshot.nextTransactionId;
        } catch (IOException | JsonParseException | IllegalArgumentException ex) {
            if (ex instanceof EconomyStorageException storageException) throw storageException;
            throw new EconomyStorageException("Could not load economy storage: " + ex.getMessage(), ex);
        }
    }

    private void persist(Map<UUID, BigDecimal> currentBalances,
                         List<Transaction> currentLedger, long followingId) {
        if (storageFile == null) return;
        Path parent = storageFile.getParent();
        Path temporaryFile = null;
        try {
            if (parent != null) Files.createDirectories(parent);
            StorageSnapshot snapshot = new StorageSnapshot();
            snapshot.schemaVersion = STORAGE_SCHEMA_VERSION;
            snapshot.nextTransactionId = followingId;
            snapshot.balances = new TreeMap<>();
            currentBalances.forEach((id, amount) -> snapshot.balances.put(id.toString(), amount.toPlainString()));
            snapshot.transactions = currentLedger.stream().map(TransactionData::from).toList();

            byte[] bytes = GSON.toJson(snapshot).getBytes(StandardCharsets.UTF_8);
            temporaryFile = Files.createTempFile(parent, "frontier-economy-", ".tmp");
            Files.write(temporaryFile, bytes);
            try {
                Files.move(temporaryFile, storageFile, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporaryFile, storageFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new EconomyStorageException("Could not save economy data: " + ex.getMessage(), ex);
        } finally {
            if (temporaryFile != null) {
                try { Files.deleteIfExists(temporaryFile); } catch (IOException ignored) { }
            }
        }
    }

    private static BigDecimal positiveAmount(BigDecimal amount) {
        Objects.requireNonNull(amount, "amount");
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Maximum precision is 2 decimals.");
        }
        BigDecimal value = amount.setScale(2, RoundingMode.UNNECESSARY);
        if (value.compareTo(ZERO) <= 0) throw new IllegalArgumentException("Amount must be positive.");
        return value;
    }

    public enum TransactionType { DEPOSIT, WITHDRAWAL, TRANSFER }

    public record Transaction(long id, TransactionType type, UUID from, UUID to,
                              BigDecimal amount, Instant createdAt, String note) {}

    private static final class StorageSnapshot {
        int schemaVersion;
        long nextTransactionId;
        Map<String, String> balances;
        List<TransactionData> transactions;
    }

    private static final class TransactionData {
        long id;
        String type;
        String from;
        String to;
        String amount;
        String createdAt;
        String note;

        static TransactionData from(Transaction tx) {
            TransactionData data = new TransactionData();
            data.id = tx.id();
            data.type = tx.type().name();
            data.from = tx.from() == null ? null : tx.from().toString();
            data.to = tx.to() == null ? null : tx.to().toString();
            data.amount = tx.amount().toPlainString();
            data.createdAt = tx.createdAt().toString();
            data.note = tx.note();
            return data;
        }

        Transaction toTransaction() {
            return new Transaction(id, TransactionType.valueOf(type),
                    from == null ? null : UUID.fromString(from),
                    to == null ? null : UUID.fromString(to),
                    new BigDecimal(amount).setScale(2, RoundingMode.UNNECESSARY),
                    Instant.parse(createdAt), note == null ? "" : note);
        }
    }

    public static final class InsufficientFundsException extends IllegalStateException {
        public InsufficientFundsException() { super("Insufficient balance."); }
    }

    public static final class EconomyStorageException extends IllegalStateException {
        public EconomyStorageException(String message) { super(message); }
        public EconomyStorageException(String message, Throwable cause) { super(message, cause); }
    }
}
