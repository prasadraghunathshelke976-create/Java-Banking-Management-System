package com.example.bank.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/** A persisted deposit, withdrawal, or transfer record. */
public final class Transaction {
    public enum Type { DEPOSIT, WITHDRAWAL, TRANSFER }

    private final String transactionId;
    private final Type type;
    private final BigDecimal amount;
    private final Instant timestamp;
    private final String accountNumber;
    private final String relatedAccountNumber;
    private final BigDecimal balanceBefore;
    private final BigDecimal balanceAfter;
    private final BigDecimal relatedBalanceBefore;
    private final BigDecimal relatedBalanceAfter;

    public Transaction(String transactionId, Type type, BigDecimal amount, Instant timestamp,
                       String accountNumber, String relatedAccountNumber, BigDecimal balanceBefore,
                       BigDecimal balanceAfter, BigDecimal relatedBalanceBefore, BigDecimal relatedBalanceAfter) {
        this.transactionId = requireText(transactionId, "transactionId");
        this.type = Objects.requireNonNull(type, "type");
        this.amount = Objects.requireNonNull(amount, "amount");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Transaction amount must be greater than zero.");
        }
        this.timestamp = Objects.requireNonNull(timestamp, "timestamp");
        this.accountNumber = requireText(accountNumber, "accountNumber");
        this.relatedAccountNumber = relatedAccountNumber == null ? "" : relatedAccountNumber;
        this.balanceBefore = Objects.requireNonNull(balanceBefore, "balanceBefore");
        this.balanceAfter = Objects.requireNonNull(balanceAfter, "balanceAfter");
        this.relatedBalanceBefore = relatedBalanceBefore;
        this.relatedBalanceAfter = relatedBalanceAfter;
        if (balanceBefore.signum() < 0 || balanceAfter.signum() < 0
                || relatedBalanceBefore != null && relatedBalanceBefore.signum() < 0
                || relatedBalanceAfter != null && relatedBalanceAfter.signum() < 0) {
            throw new IllegalArgumentException("Transaction balances cannot be negative.");
        }
        if (type == Type.TRANSFER && (this.relatedAccountNumber.isBlank()
                || relatedBalanceBefore == null || relatedBalanceAfter == null)) {
            throw new IllegalArgumentException("A transfer must include both account balances.");
        }
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " cannot be blank.");
        }
        return value;
    }

    public String getTransactionId() { return transactionId; }
    public Type getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public Instant getTimestamp() { return timestamp; }
    public String getAccountNumber() { return accountNumber; }
    public String getRelatedAccountNumber() { return relatedAccountNumber; }
    public BigDecimal getBalanceBefore() { return balanceBefore; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public BigDecimal getRelatedBalanceBefore() { return relatedBalanceBefore; }
    public BigDecimal getRelatedBalanceAfter() { return relatedBalanceAfter; }
}
