package com.example.bank.storage;

import com.example.bank.model.Transaction;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Loads and saves transaction records in a separate UTF-8 file. */
public final class TransactionStorage {
    private final Path file;

    public TransactionStorage(Path file) {
        this.file = file.toAbsolutePath().normalize();
    }

    public synchronized List<Transaction> loadTransactions() throws IOException {
        if (!Files.exists(file)) {
            return new ArrayList<>();
        }
        List<Transaction> transactions = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        int lineNumber = 0;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            lineNumber++;
            if (line.isBlank()) {
                continue;
            }
            try {
                String[] fields = line.split("\\t", -1);
                if (fields.length != 10) {
                    throw new IllegalArgumentException("Expected ten fields.");
                }
                Transaction transaction = new Transaction(fields[0], Transaction.Type.valueOf(fields[1]),
                        new BigDecimal(fields[2]), Instant.parse(fields[3]), fields[4], fields[5],
                        new BigDecimal(fields[6]), new BigDecimal(fields[7]),
                        optionalDecimal(fields[8]), optionalDecimal(fields[9]));
                if (!ids.add(transaction.getTransactionId())) {
                    throw new IllegalArgumentException("Duplicate transaction ID.");
                }
                transactions.add(transaction);
            } catch (RuntimeException exception) {
                throw new IOException("Invalid transaction data at line " + lineNumber + " in " + file, exception);
            }
        }
        return transactions;
    }

    public synchronized byte[] serializeTransactions(List<Transaction> transactions) throws IOException {
        List<String> lines = new ArrayList<>(transactions.size());
        Set<String> ids = new HashSet<>();
        for (Transaction transaction : transactions) {
            if (!ids.add(transaction.getTransactionId())) {
                throw new IOException("Duplicate transaction ID: " + transaction.getTransactionId());
            }
            lines.add(String.join("\t", transaction.getTransactionId(), transaction.getType().name(),
                    transaction.getAmount().toPlainString(), transaction.getTimestamp().toString(),
                    transaction.getAccountNumber(), transaction.getRelatedAccountNumber(),
                    transaction.getBalanceBefore().toPlainString(), transaction.getBalanceAfter().toPlainString(),
                    decimalText(transaction.getRelatedBalanceBefore()), decimalText(transaction.getRelatedBalanceAfter())));
        }
        return String.join(System.lineSeparator(), lines).getBytes(StandardCharsets.UTF_8);
    }

    public synchronized void writeSnapshot(byte[] snapshot) throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(temporary, snapshot);
        try {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private BigDecimal optionalDecimal(String value) {
        return value.isEmpty() ? null : new BigDecimal(value);
    }

    private String decimalText(BigDecimal value) {
        return value == null ? "" : value.toPlainString();
    }
}
