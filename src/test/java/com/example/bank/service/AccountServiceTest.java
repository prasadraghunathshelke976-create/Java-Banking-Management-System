package com.example.bank.service;

import com.example.bank.model.Account;
import com.example.bank.model.Transaction;
import com.example.bank.storage.AccountStorage;
import com.example.bank.storage.BankingStorage;
import com.example.bank.ui.DashboardPanel;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.concurrent.atomic.AtomicBoolean;

/** Dependency-free checks for registration, login, hashing, and persistence. */
public final class AccountServiceTest {
    private AccountServiceTest() {
    }

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("banking-system-test-");
        Path file = directory.resolve("accounts.dat");
        try {
            PasswordHasher hasher = new PasswordHasher();
            BankingStorage bankingStorage = new BankingStorage(directory);
            bankingStorage.initialize();
            AccountService service = new AccountService(bankingStorage, hasher);
            char[] password = "test-pass-21".toCharArray();
            char[] matching = "test-pass-21".toCharArray();
            Account first = service.register("Alex Example", password, matching, new BigDecimal("125.50"));
            check(first.getAccountNumber().matches("[0-9]{10}"), "account number should be ten digits");
            check(!first.getPasswordHash().contains("test-pass-21"), "hash must not contain the plain-text password");
            check(hasher.verify(password, first.getPasswordHash()), "password hash should verify");
            check(!first.getPasswordHash().equals(hasher.hash(password)), "same password should receive a fresh salt");
            check(!hasher.verify("incorrect".toCharArray(), first.getPasswordHash()), "incorrect password should fail");
            check(Files.readString(file, StandardCharsets.UTF_8).indexOf("test-pass-21") < 0,
                    "stored account record must not contain the plain-text password");

            Account second = service.register("Sam Example", password, matching, BigDecimal.ZERO);
            check(!first.getAccountNumber().equals(second.getAccountNumber()), "generated account numbers should be unique");

            Account afterDeposit = service.deposit(first.getAccountNumber(), new BigDecimal("25.50"));
            check(afterDeposit.getBalance().compareTo(new BigDecimal("151.00")) == 0,
                    "successful deposit should update the balance");
            expectFailure(() -> service.deposit(first.getAccountNumber(), BigDecimal.ZERO),
                    "zero deposit should fail");
            expectFailure(() -> service.deposit(first.getAccountNumber(), new BigDecimal("-1")),
                    "negative deposit should fail");
            Account afterWithdrawal = service.withdraw(first.getAccountNumber(), new BigDecimal("51.00"));
            check(afterWithdrawal.getBalance().compareTo(new BigDecimal("100.00")) == 0,
                    "successful withdrawal should update the balance");
            expectFailure(() -> service.withdraw(first.getAccountNumber(), BigDecimal.ZERO),
                    "zero withdrawal should fail");
            expectFailure(() -> service.withdraw(first.getAccountNumber(), new BigDecimal("100.01")),
                    "withdrawal greater than balance should fail");
            check(service.getAccount(second.getAccountNumber()).getBalance().compareTo(BigDecimal.ZERO) == 0,
                    "updating one account should preserve other account balances");

            expectFailure(() -> service.validateTransfer(first.getAccountNumber(), "9999999999", BigDecimal.ONE),
                    "unknown recipient should fail");
            expectFailure(() -> service.validateTransfer(first.getAccountNumber(), first.getAccountNumber(), BigDecimal.ONE),
                    "transfer to own account should fail");
            expectFailure(() -> service.validateTransfer(first.getAccountNumber(), second.getAccountNumber(), BigDecimal.ZERO),
                    "zero transfer should fail");
            expectFailure(() -> service.validateTransfer(first.getAccountNumber(), second.getAccountNumber(), new BigDecimal("-1")),
                    "negative transfer should fail");
            expectFailure(() -> service.validateTransfer(first.getAccountNumber(), second.getAccountNumber(), new BigDecimal("100.01")),
                    "transfer above available balance should fail");
            Transaction transfer = service.transfer(first.getAccountNumber(), second.getAccountNumber(), new BigDecimal("40.00"));
            check(transfer.getType() == Transaction.Type.TRANSFER, "successful transfer should have a transfer record");
            check(service.getAccount(first.getAccountNumber()).getBalance().compareTo(new BigDecimal("60.00")) == 0,
                    "sender should be debited by the transfer");
            check(service.getAccount(second.getAccountNumber()).getBalance().compareTo(new BigDecimal("40.00")) == 0,
                    "recipient should be credited by the transfer");
            var senderHistory = service.getTransactionHistory(first.getAccountNumber());
            check(senderHistory.size() == 3,
                    "sender history should include deposit, withdrawal, and transfer");
            check(senderHistory.get(0).getType() == Transaction.Type.TRANSFER
                            && senderHistory.get(1).getType() == Transaction.Type.WITHDRAWAL
                            && senderHistory.get(2).getType() == Transaction.Type.DEPOSIT,
                    "transaction history should be newest first");
            check(TransactionHistoryFilter.filter(senderHistory, senderHistory.get(0).getTransactionId(), null).size() == 1,
                    "history search should find a matching transaction ID");
            check(TransactionHistoryFilter.filter(senderHistory, "", Transaction.Type.DEPOSIT).size() == 1,
                    "history type filter should show only deposits");
            check(TransactionHistoryFilter.filter(senderHistory, "no-such-id", Transaction.Type.TRANSFER).isEmpty(),
                    "history should return no rows when search and type do not match");
            check(senderHistory.size() == 3, "history filtering must not mutate the source records");
            check(service.getTransactionHistory(second.getAccountNumber()).size() == 1,
                    "recipient history should include the incoming transfer");

            BankingStorage restartedStorage = new BankingStorage(directory);
            restartedStorage.initialize();
            AccountService restartedService = new AccountService(restartedStorage, new PasswordHasher());
            Account loggedIn = restartedService.login(first.getAccountNumber(), password);
            check(loggedIn.getAccountHolderName().equals("Alex Example"), "saved account should load after restart");
            check(loggedIn.getBalance().compareTo(new BigDecimal("60.00")) == 0,
                    "updated balance should persist exactly after restart");
            check(restartedService.getAccount(second.getAccountNumber()).getBalance().compareTo(new BigDecimal("40.00")) == 0,
                    "recipient balance should persist after restart");
            check(restartedService.getTransactionHistory(first.getAccountNumber()).size() == 3,
                    "transaction history should persist after restart");
            expectFailure(() -> restartedService.login("123", password),
                    "invalid-format account number should fail");
            expectFailure(() -> restartedService.login(first.getAccountNumber(), "wrong".toCharArray()),
                    "incorrect credentials should fail");

            AtomicBoolean logoutCalled = new AtomicBoolean(false);
            DashboardPanel dashboard = new DashboardPanel(restartedService, () -> { }, () -> { }, () -> { },
                    () -> { }, () -> { }, () -> logoutCalled.set(true));
            dashboard.showAccount(loggedIn);
            dashboard.logout();
            check(logoutCalled.get(), "dashboard logout should return through its logout callback");
            Account renamed = restartedService.updateAccountHolderName(first.getAccountNumber(), "Alex Updated");
            check(renamed.getAccountHolderName().equals("Alex Updated"), "profile name should update");
            check(renamed.getBalance().compareTo(new BigDecimal("60.00")) == 0,
                    "profile update should preserve balance");
            check(restartedService.getAccount(second.getAccountNumber()).getAccountHolderName().equals("Sam Example"),
                    "profile update should preserve other accounts");
            expectFailure(() -> restartedService.changePassword(first.getAccountNumber(), "incorrect-current".toCharArray(),
                            "next-password-21".toCharArray(), "next-password-21".toCharArray()),
                    "password update should require the correct current password");
            expectFailure(() -> restartedService.changePassword(first.getAccountNumber(), password,
                            "short".toCharArray(), "short".toCharArray()),
                    "short new password should fail");
            expectFailure(() -> restartedService.changePassword(first.getAccountNumber(), password,
                            "next-password-21".toCharArray(), "not-the-same".toCharArray()),
                    "password confirmation mismatch should fail");
            char[] newPassword = "next-password-21".toCharArray();
            Account changedPasswordAccount = restartedService.changePassword(first.getAccountNumber(), password,
                    newPassword, newPassword);
            check(changedPasswordAccount.getBalance().compareTo(new BigDecimal("60.00")) == 0,
                    "password update should preserve balance");
            expectFailure(() -> restartedService.login(first.getAccountNumber(), password),
                    "old password should stop working after a password change");
            expectFailure(() -> restartedService.register("Short Password", "tiny".toCharArray(),
                            "tiny".toCharArray(), BigDecimal.ZERO),
                    "registration should enforce the password length rule");

            BankingStorage profileRestartStorage = new BankingStorage(directory);
            profileRestartStorage.initialize();
            AccountService profileRestartService = new AccountService(profileRestartStorage, new PasswordHasher());
            Account persistedProfile = profileRestartService.login(first.getAccountNumber(), newPassword);
            check(persistedProfile.getAccountHolderName().equals("Alex Updated"),
                    "profile name should persist after restart");
            Account loggedInAgain = profileRestartService.login(first.getAccountNumber(), newPassword);
            check(loggedInAgain.getBalance().compareTo(new BigDecimal("60.00")) == 0,
                    "account should log in again with its persisted balance after logout");
            expectFailure(() -> service.register("Name", password, "different".toCharArray(), BigDecimal.ZERO),
                    "mismatched confirmation should fail");
            expectFailure(() -> service.register("Name", password, matching, new BigDecimal("-1")),
                    "negative initial deposit should fail");
            expectFailure(() -> service.register("  ", password, matching, BigDecimal.ZERO),
                    "blank name should fail");

            verifyFailedSaveRecovery(directory.resolve("failure"), password);
            verifyFailedTransactionSaveRecovery(directory.resolve("transaction-failure"), password);
            verifyCorruptedFilesRejected(directory.resolve("corrupted-data"));

            System.out.println("All Phase 1-5 banking checks passed.");
        } finally {
            try (var paths = Files.walk(directory)) {
                paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try { Files.deleteIfExists(path); } catch (IOException exception) { throw new RuntimeException(exception); }
                });
            }
        }
    }

    private static void verifyFailedSaveRecovery(Path directory, char[] password) throws Exception {
        Files.createDirectories(directory);
        BankingStorage bankingStorage = new BankingStorage(directory);
        bankingStorage.initialize();
        AccountService service = new AccountService(bankingStorage, new PasswordHasher());
        Account account = service.register("Recovery Example", password, password, new BigDecimal("10.00"));
        Account recipient = service.register("Recovery Recipient", password, password, BigDecimal.ZERO);
        Path blockedTemporaryFile = directory.resolve("accounts.dat.tmp");
        Files.createDirectory(blockedTemporaryFile);
        try {
            expectIOException(() -> service.transfer(account.getAccountNumber(), recipient.getAccountNumber(), BigDecimal.ONE),
                    "failed transfer save must not be reported as successful");
            check(Files.exists(directory.resolve("pending-changes.dat")),
                    "failed multi-file save should retain its recovery journal");
            AccountStorage directStorage = new AccountStorage(directory.resolve("accounts.dat"));
            Account beforeRecovery = directStorage
                    .findByAccountNumber(account.getAccountNumber());
            Account recipientBeforeRecovery = directStorage.findByAccountNumber(recipient.getAccountNumber());
            check(beforeRecovery.getBalance().compareTo(new BigDecimal("10.00")) == 0
                            && recipientBeforeRecovery.getBalance().compareTo(BigDecimal.ZERO) == 0,
                    "account file should remain unchanged when its snapshot write fails");
        } finally {
            Files.deleteIfExists(blockedTemporaryFile);
        }
        bankingStorage.initialize();
        check(service.getAccount(account.getAccountNumber()).getBalance().compareTo(new BigDecimal("9.00")) == 0
                        && service.getAccount(recipient.getAccountNumber()).getBalance().compareTo(BigDecimal.ONE) == 0,
                "both transfer balances should recover after the file problem is removed");
        check(service.getTransactionHistory(account.getAccountNumber()).size() == 1,
                "recovery should persist the matching transfer record too");
    }

    private static void verifyFailedTransactionSaveRecovery(Path directory, char[] password) throws Exception {
        Files.createDirectories(directory);
        BankingStorage bankingStorage = new BankingStorage(directory);
        bankingStorage.initialize();
        AccountService service = new AccountService(bankingStorage, new PasswordHasher());
        Account account = service.register("Log Recovery Sender", password, password, new BigDecimal("10.00"));
        Account recipient = service.register("Log Recovery Recipient", password, password, BigDecimal.ZERO);
        Path blockedTemporaryFile = directory.resolve("transactions.dat.tmp");
        Files.createDirectory(blockedTemporaryFile);
        try {
            expectIOException(() -> service.transfer(account.getAccountNumber(), recipient.getAccountNumber(), BigDecimal.ONE),
                    "failed transaction-file save must not be reported as a successful transfer");
            check(Files.exists(directory.resolve("pending-changes.dat")),
                    "failed transaction-file save should retain its recovery journal");
        } finally {
            Files.deleteIfExists(blockedTemporaryFile);
        }
        bankingStorage.initialize();
        check(service.getAccount(account.getAccountNumber()).getBalance().compareTo(new BigDecimal("9.00")) == 0
                        && service.getAccount(recipient.getAccountNumber()).getBalance().compareTo(BigDecimal.ONE) == 0,
                "recovery should retain both transfer balance updates");
        check(service.getTransactionHistory(account.getAccountNumber()).size() == 1
                        && service.getTransactionHistory(recipient.getAccountNumber()).size() == 1,
                "transaction-file recovery should persist the transfer in both account histories");
    }

    private static void verifyCorruptedFilesRejected(Path directory) throws Exception {
        Path accountDirectory = directory.resolve("accounts");
        Files.createDirectories(accountDirectory);
        Files.writeString(accountDirectory.resolve("accounts.dat"), "not-a-valid-account-record\n", StandardCharsets.UTF_8);
        expectIOException(() -> new BankingStorage(accountDirectory).initialize(),
                "corrupted account records should be rejected without being overwritten");

        Path transactionDirectory = directory.resolve("transactions");
        Files.createDirectories(transactionDirectory);
        Files.writeString(transactionDirectory.resolve("transactions.dat"), "not-a-valid-transaction-record\n",
                StandardCharsets.UTF_8);
        expectIOException(() -> new BankingStorage(transactionDirectory).initialize(),
                "corrupted transaction records should be rejected without being overwritten");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void expectFailure(CheckedAction action, String message) throws Exception {
        try {
            action.run();
            throw new AssertionError(message);
        } catch (IllegalArgumentException expected) {
            // Expected validation or authentication failure.
        }
    }

    private static void expectIOException(CheckedAction action, String message) throws Exception {
        try {
            action.run();
            throw new AssertionError(message);
        } catch (IOException expected) {
            // Expected persistence failure.
        }
    }

    @FunctionalInterface
    private interface CheckedAction {
        void run() throws Exception;
    }
}
