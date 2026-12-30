package com.example.bank.model;

import java.math.BigDecimal;
import java.util.Objects;

/** Immutable account data. The passwordHash value is a salted PBKDF2 encoding. */
public final class Account {
    private final String accountNumber;
    private final String accountHolderName;
    private final String passwordHash;
    private final BigDecimal balance;

    public Account(String accountNumber, String accountHolderName, String passwordHash, BigDecimal balance) {
        this.accountNumber = requireText(accountNumber, "accountNumber");
        if (!accountNumber.matches("[0-9]{10}")) {
            throw new IllegalArgumentException("Account number must contain ten digits.");
        }
        this.accountHolderName = requireText(accountHolderName, "accountHolderName");
        this.passwordHash = requireText(passwordHash, "passwordHash");
        this.balance = Objects.requireNonNull(balance, "balance");
        if (balance.signum() < 0) {
            throw new IllegalArgumentException("Balance cannot be negative.");
        }
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " cannot be blank.");
        }
        return value;
    }

    public String getAccountNumber() { return accountNumber; }
    public String getAccountHolderName() { return accountHolderName; }
    public String getPasswordHash() { return passwordHash; }
    public BigDecimal getBalance() { return balance; }

    public Account withBalance(BigDecimal updatedBalance) {
        return new Account(accountNumber, accountHolderName, passwordHash, updatedBalance);
    }

    public Account withAccountHolderName(String updatedName) {
        return new Account(accountNumber, updatedName, passwordHash, balance);
    }

    public Account withPasswordHash(String updatedPasswordHash) {
        return new Account(accountNumber, accountHolderName, updatedPasswordHash, balance);
    }
}
