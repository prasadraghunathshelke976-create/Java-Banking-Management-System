package com.example.bank.service;

import com.example.bank.model.Account;
import com.example.bank.model.Transaction;
import com.example.bank.storage.BankingStorage;

import java.io.IOException;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Registration, login, and account balance operations. */
public final class AccountService {
    private static final int MINIMUM_PASSWORD_LENGTH = 8;
    private final BankingStorage storage;
    private final PasswordHasher passwordHasher;
    private final SecureRandom secureRandom = new SecureRandom();

    public AccountService(BankingStorage storage, PasswordHasher passwordHasher) {
        this.storage = Objects.requireNonNull(storage);
        this.passwordHasher = Objects.requireNonNull(passwordHasher);
    }

    public synchronized Account register(String name, char[] password, char[] confirmation,
                                         BigDecimal initialDeposit) throws IOException {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Enter the account holder name.");
        }
        validateNewPassword(password);
        if (confirmation == null || confirmation.length == 0) {
            throw new IllegalArgumentException("Confirm the password.");
        }
        if (!java.util.Arrays.equals(password, confirmation)) {
            throw new IllegalArgumentException("Password and confirmation do not match.");
        }
        if (initialDeposit == null || initialDeposit.signum() < 0) {
            throw new IllegalArgumentException("Initial deposit must be a valid non-negative amount.");
        }

        List<Account> accounts = storage.loadAccounts();
        String accountNumber;
        do {
            accountNumber = generateAccountNumber();
        } while (containsAccountNumber(accounts, accountNumber));
        Account account = new Account(accountNumber, name.trim(), passwordHasher.hash(password), initialDeposit);
        accounts.add(account);
        storage.save(accounts, storage.loadTransactions());
        return account;
    }

    public synchronized Account login(String accountNumber, char[] password) throws IOException {
        if (accountNumber == null || accountNumber.isBlank()) {
            throw new IllegalArgumentException("Enter your account number.");
        }
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Enter your password.");
        }
        String normalizedNumber = accountNumber.trim();
        if (!isValidAccountNumber(normalizedNumber)) {
            throw new IllegalArgumentException("Account number must contain ten digits.");
        }
        Account account = findAccount(storage.loadAccounts(), normalizedNumber);
        if (account == null || !passwordHasher.verify(password, account.getPasswordHash())) {
            throw new IllegalArgumentException("Account number or password is incorrect.");
        }
        return account;
    }

    public synchronized Account getAccount(String accountNumber) throws IOException {
        Account account = findAccount(storage.loadAccounts(), accountNumber);
        if (account == null) {
            throw new IllegalArgumentException("This account could not be found. Please log in again.");
        }
        return account;
    }

    public synchronized Account updateAccountHolderName(String accountNumber, String updatedName) throws IOException {
        if (updatedName == null || updatedName.isBlank()) {
            throw new IllegalArgumentException("Enter an account holder name.");
        }
        List<Account> accounts = storage.loadAccounts();
        Account current = requireAccount(accounts, normalizedAccountNumber(accountNumber));
        Account updated = current.withAccountHolderName(updatedName.trim());
        persistAccountUpdate(accounts, current, updated);
        return updated;
    }

    public synchronized Account changePassword(String accountNumber, char[] currentPassword,
                                               char[] newPassword, char[] confirmation) throws IOException {
        if (currentPassword == null || currentPassword.length == 0) {
            throw new IllegalArgumentException("Enter your current password.");
        }
        validateNewPassword(newPassword);
        if (confirmation == null || confirmation.length == 0) {
            throw new IllegalArgumentException("Confirm your new password.");
        }
        if (!java.util.Arrays.equals(newPassword, confirmation)) {
            throw new IllegalArgumentException("New password and confirmation do not match.");
        }
        List<Account> accounts = storage.loadAccounts();
        Account current = requireAccount(accounts, normalizedAccountNumber(accountNumber));
        if (!passwordHasher.verify(currentPassword, current.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        Account updated = current.withPasswordHash(passwordHasher.hash(newPassword));
        persistAccountUpdate(accounts, current, updated);
        return updated;
    }

    public synchronized Account deposit(String accountNumber, BigDecimal amount) throws IOException {
        validateTransactionAmount(amount);
        List<Account> accounts = storage.loadAccounts();
        Account current = requireAccount(accounts, accountNumber);
        Account updated = current.withBalance(current.getBalance().add(amount));
        Transaction transaction = new Transaction(UUID.randomUUID().toString(), Transaction.Type.DEPOSIT,
                amount, Instant.now(), current.getAccountNumber(), "", current.getBalance(), updated.getBalance(),
                null, null);
        persistBalanceChange(accounts, current, updated, transaction);
        return updated;
    }

    public synchronized Account withdraw(String accountNumber, BigDecimal amount) throws IOException {
        validateTransactionAmount(amount);
        List<Account> accounts = storage.loadAccounts();
        Account current = requireAccount(accounts, accountNumber);
        if (amount.compareTo(current.getBalance()) > 0) {
            throw new IllegalArgumentException("Insufficient balance for this withdrawal.");
        }
        Account updated = current.withBalance(current.getBalance().subtract(amount));
        Transaction transaction = new Transaction(UUID.randomUUID().toString(), Transaction.Type.WITHDRAWAL,
                amount, Instant.now(), current.getAccountNumber(), "", current.getBalance(), updated.getBalance(),
                null, null);
        persistBalanceChange(accounts, current, updated, transaction);
        return updated;
    }

    public synchronized void validateTransfer(String senderNumber, String recipientNumber,
                                              BigDecimal amount) throws IOException {
        validateTransactionAmount(amount);
        if (recipientNumber == null || recipientNumber.isBlank()) {
            throw new IllegalArgumentException("Enter the recipient account number.");
        }
        String sender = normalizedAccountNumber(senderNumber);
        String recipient = normalizedAccountNumber(recipientNumber);
        if (!isValidAccountNumber(sender) || !isValidAccountNumber(recipient)) {
            throw new IllegalArgumentException("Account numbers must contain ten digits.");
        }
        if (sender.equals(recipient)) {
            throw new IllegalArgumentException("You cannot transfer money to your own account.");
        }
        List<Account> accounts = storage.loadAccounts();
        Account source = requireAccount(accounts, sender);
        Account target = findAccount(accounts, recipient);
        if (target == null) {
            throw new IllegalArgumentException("The recipient account could not be found.");
        }
        if (amount.compareTo(source.getBalance()) > 0) {
            throw new IllegalArgumentException("Insufficient balance for this transfer.");
        }
    }

    public synchronized Transaction transfer(String senderNumber, String recipientNumber,
                                             BigDecimal amount) throws IOException {
        validateTransfer(senderNumber, recipientNumber, amount);
        String sender = normalizedAccountNumber(senderNumber);
        String recipient = normalizedAccountNumber(recipientNumber);
        List<Account> accounts = storage.loadAccounts();
        Account source = requireAccount(accounts, sender);
        Account target = requireAccount(accounts, recipient);
        Account updatedSource = source.withBalance(source.getBalance().subtract(amount));
        Account updatedTarget = target.withBalance(target.getBalance().add(amount));
        replaceAccount(accounts, source, updatedSource);
        replaceAccount(accounts, target, updatedTarget);
        Transaction transaction = new Transaction(UUID.randomUUID().toString(), Transaction.Type.TRANSFER,
                amount, Instant.now(), source.getAccountNumber(), target.getAccountNumber(),
                source.getBalance(), updatedSource.getBalance(), target.getBalance(), updatedTarget.getBalance());
        List<Transaction> transactions = storage.loadTransactions();
        transactions.add(transaction);
        storage.save(accounts, transactions);
        return transaction;
    }

    public synchronized List<Transaction> getTransactionHistory(String accountNumber) throws IOException {
        String normalized = normalizedAccountNumber(accountNumber);
        return storage.loadTransactions().stream()
                .filter(transaction -> transaction.getAccountNumber().equals(normalized)
                        || transaction.getRelatedAccountNumber().equals(normalized))
                .sorted(Comparator.comparing(Transaction::getTimestamp).reversed())
                .toList();
    }

    private void persistBalanceChange(List<Account> accounts, Account current, Account updated,
                                      Transaction transaction) throws IOException {
        replaceAccount(accounts, current, updated);
        List<Transaction> transactions = storage.loadTransactions();
        transactions.add(transaction);
        storage.save(accounts, transactions);
    }

    private void persistAccountUpdate(List<Account> accounts, Account current, Account updated) throws IOException {
        replaceAccount(accounts, current, updated);
        storage.save(accounts, storage.loadTransactions());
    }

    private void replaceAccount(List<Account> accounts, Account current, Account updated) {
        for (int index = 0; index < accounts.size(); index++) {
            if (accounts.get(index).getAccountNumber().equals(current.getAccountNumber())) {
                accounts.set(index, updated);
                return;
            }
        }
        throw new IllegalArgumentException("This account could not be found. Please log in again.");
    }

    private Account requireAccount(List<Account> accounts, String accountNumber) {
        Account account = findAccount(accounts, accountNumber);
        if (account == null) {
            throw new IllegalArgumentException("This account could not be found. Please log in again.");
        }
        return account;
    }

    private Account findAccount(List<Account> accounts, String accountNumber) {
        return accounts.stream().filter(account -> account.getAccountNumber().equals(accountNumber))
                .findFirst().orElse(null);
    }

    private String normalizedAccountNumber(String accountNumber) {
        return accountNumber == null ? "" : accountNumber.trim();
    }

    private boolean isValidAccountNumber(String accountNumber) {
        return accountNumber.matches("[0-9]{10}");
    }

    private void validateNewPassword(char[] password) {
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Enter a password.");
        }
        if (password.length < MINIMUM_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password must be at least eight characters long.");
        }
    }

    private void validateTransactionAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
    }

    private String generateAccountNumber() {
        long lowerBound = 1_000_000_000L;
        long range = 9_000_000_000L;
        return Long.toString(lowerBound + secureRandom.nextLong(range));
    }

    private boolean containsAccountNumber(List<Account> accounts, String number) {
        return accounts.stream().anyMatch(account -> account.getAccountNumber().equals(number));
    }
}
