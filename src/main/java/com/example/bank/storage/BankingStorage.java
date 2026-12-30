package com.example.bank.storage;

import com.example.bank.model.Account;
import com.example.bank.model.Transaction;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/** Coordinates account and transaction files with a recoverable write-ahead snapshot. */
public final class BankingStorage {
    private final AccountStorage accountStorage;
    private final TransactionStorage transactionStorage;
    private final PendingChangesStorage pendingStorage;

    public BankingStorage(Path dataDirectory) {
        this(new AccountStorage(dataDirectory.resolve("accounts.dat")),
                new TransactionStorage(dataDirectory.resolve("transactions.dat")),
                new PendingChangesStorage(dataDirectory.resolve("pending-changes.dat")));
    }

    public BankingStorage(AccountStorage accountStorage, TransactionStorage transactionStorage,
                          PendingChangesStorage pendingStorage) {
        this.accountStorage = Objects.requireNonNull(accountStorage);
        this.transactionStorage = Objects.requireNonNull(transactionStorage);
        this.pendingStorage = Objects.requireNonNull(pendingStorage);
    }

    public synchronized void initialize() throws IOException {
        recoverPendingChanges();
        accountStorage.loadAccounts();
        transactionStorage.loadTransactions();
    }

    public synchronized List<Account> loadAccounts() throws IOException {
        recoverPendingChanges();
        return accountStorage.loadAccounts();
    }

    public synchronized List<Transaction> loadTransactions() throws IOException {
        recoverPendingChanges();
        return transactionStorage.loadTransactions();
    }

    public synchronized void save(List<Account> accounts, List<Transaction> transactions) throws IOException {
        recoverPendingChanges();
        byte[] accountSnapshot = accountStorage.serializeAccounts(accounts);
        byte[] transactionSnapshot = transactionStorage.serializeTransactions(transactions);
        pendingStorage.save(accountSnapshot, transactionSnapshot);
        recoverPendingChanges();
    }

    private void recoverPendingChanges() throws IOException {
        if (!pendingStorage.exists()) {
            return;
        }
        PendingChangesStorage.Snapshot snapshot = pendingStorage.load();
        accountStorage.writeSnapshot(snapshot.accounts());
        transactionStorage.writeSnapshot(snapshot.transactions());
        pendingStorage.clear();
    }
}
