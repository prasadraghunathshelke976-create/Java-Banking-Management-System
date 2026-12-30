package com.example.bank.storage;

import com.example.bank.model.Account;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Loads and saves account records in a UTF-8, tab-separated local file. */
public final class AccountStorage {
    private final Path file;

    public AccountStorage(Path file) {
        this.file = file.toAbsolutePath().normalize();
    }

    public synchronized List<Account> loadAccounts() throws IOException {
        if (!Files.exists(file)) {
            return new ArrayList<>();
        }
        List<Account> accounts = new ArrayList<>();
        Set<String> accountNumbers = new HashSet<>();
        int lineNumber = 0;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            lineNumber++;
            if (line.isBlank()) {
                continue;
            }
            try {
                String[] fields = line.split("\\t", -1);
                if (fields.length != 4) {
                    throw new IllegalArgumentException("Expected four fields.");
                }
                String number = fields[0];
                String name = decode(fields[1]);
                String passwordHash = decode(fields[2]);
                BigDecimal balance = new BigDecimal(fields[3]);
                if (!accountNumbers.add(number)) {
                    throw new IllegalArgumentException("Duplicate account number.");
                }
                accounts.add(new Account(number, name, passwordHash, balance));
            } catch (RuntimeException exception) {
                throw new IOException("Invalid account data at line " + lineNumber + " in " + file, exception);
            }
        }
        return accounts;
    }

    public synchronized Account findByAccountNumber(String accountNumber) throws IOException {
        return loadAccounts().stream()
                .filter(account -> account.getAccountNumber().equals(accountNumber))
                .findFirst().orElse(null);
    }

    public synchronized void saveAccounts(List<Account> accounts) throws IOException {
        writeSnapshot(serializeAccounts(accounts));
    }

    public synchronized byte[] serializeAccounts(List<Account> accounts) throws IOException {
        List<String> lines = new ArrayList<>(accounts.size());
        Set<String> accountNumbers = new HashSet<>();
        for (Account account : accounts) {
            if (!accountNumbers.add(account.getAccountNumber())) {
                throw new IOException("Duplicate account number: " + account.getAccountNumber());
            }
            lines.add(account.getAccountNumber() + "\t" + encode(account.getAccountHolderName()) + "\t"
                    + encode(account.getPasswordHash()) + "\t" + account.getBalance().toPlainString());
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

    private String encode(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private String decode(String value) {
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    }
}
