package com.example.bank.service;

import com.example.bank.model.Transaction;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Read-only transaction type and ID search filters for the history screen. */
public final class TransactionHistoryFilter {
    private TransactionHistoryFilter() { }

    /** A null type includes every kind of transaction. */
    public static List<Transaction> filter(List<Transaction> transactions, String transactionIdQuery,
                                           Transaction.Type type) {
        Objects.requireNonNull(transactions, "transactions");
        String query = transactionIdQuery == null ? "" : transactionIdQuery.trim().toLowerCase(Locale.ROOT);
        return transactions.stream()
                .filter(transaction -> type == null || transaction.getType() == type)
                .filter(transaction -> transaction.getTransactionId().toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }
}
