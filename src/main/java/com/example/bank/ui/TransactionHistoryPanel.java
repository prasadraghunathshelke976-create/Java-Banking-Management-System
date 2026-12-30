package com.example.bank.ui;

import com.example.bank.model.Account;
import com.example.bank.model.Transaction;
import com.example.bank.service.AccountService;
import com.example.bank.service.TransactionHistoryFilter;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/** Read-only, searchable transaction history for the active account. */
public final class TransactionHistoryPanel extends JPanel {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'").withZone(ZoneOffset.UTC);
    private final AccountService accountService;
    private final Runnable onBack;
    private final DefaultTableModel tableModel = new DefaultTableModel(new Object[]{
            "Transaction ID", "Date and time", "Type", "Direction", "Amount",
            "Balance before", "Balance after", "Other account"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private final JTextField searchField = new JTextField(22);
    private final JComboBox<String> typeFilter = new JComboBox<>(
            new String[]{"All", "Deposit", "Withdrawal", "Transfer"});
    private final JLabel message = new JLabel(" ", SwingConstants.CENTER);
    private Account account;
    private List<Transaction> accountTransactions = List.of();

    public TransactionHistoryPanel(AccountService accountService, Runnable onBack) {
        this.accountService = Objects.requireNonNull(accountService);
        this.onBack = Objects.requireNonNull(onBack);
        setLayout(new BorderLayout(12, 12));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 229, 237)),
                BorderFactory.createEmptyBorder(16, 20, 16, 20)));

        JLabel heading = new JLabel("Transaction history");
        heading.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 21));
        heading.setForeground(new Color(30, 58, 90));
        JPanel top = new JPanel(new BorderLayout(8, 10));
        top.setOpaque(false);
        top.add(heading, BorderLayout.NORTH);
        JPanel filters = new JPanel(new GridLayout(2, 2, 10, 6));
        filters.setOpaque(false);
        filters.add(new JLabel("Search transaction ID"));
        filters.add(searchField);
        filters.add(new JLabel("Transaction type"));
        filters.add(typeFilter);
        top.add(filters, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(24);
        add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        bottom.setOpaque(false);
        message.setForeground(new Color(78, 91, 106));
        bottom.add(message, BorderLayout.CENTER);
        JButton backButton = new JButton("Back to dashboard");
        backButton.addActionListener(event -> onBack.run());
        bottom.add(backButton, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { applyFilters(); }
            @Override public void removeUpdate(DocumentEvent event) { applyFilters(); }
            @Override public void changedUpdate(DocumentEvent event) { applyFilters(); }
        });
        typeFilter.addActionListener(event -> applyFilters());
    }

    public void showAccount(Account account) {
        this.account = Objects.requireNonNull(account);
        searchField.setText("");
        typeFilter.setSelectedIndex(0);
        try {
            accountTransactions = accountService.getTransactionHistory(account.getAccountNumber());
            applyFilters();
        } catch (IOException | IllegalArgumentException exception) {
            accountTransactions = List.of();
            tableModel.setRowCount(0);
            table.setVisible(false);
            setMessage(exception instanceof IOException
                    ? "Transaction history could not be loaded. Check the local data file."
                    : exception.getMessage(), false);
        }
    }

    private void applyFilters() {
        if (account == null) {
            return;
        }
        Transaction.Type selectedType = switch ((String) typeFilter.getSelectedItem()) {
            case "Deposit" -> Transaction.Type.DEPOSIT;
            case "Withdrawal" -> Transaction.Type.WITHDRAWAL;
            case "Transfer" -> Transaction.Type.TRANSFER;
            default -> null;
        };
        List<Transaction> filtered = TransactionHistoryFilter.filter(accountTransactions,
                searchField.getText(), selectedType);
        tableModel.setRowCount(0);
        for (Transaction transaction : filtered) {
            tableModel.addRow(rowFor(transaction));
        }
        table.setVisible(!filtered.isEmpty());
        if (filtered.isEmpty()) {
            setMessage(accountTransactions.isEmpty()
                    ? "There are no transactions for this account yet."
                    : "No transactions match the current search and type filter.", true);
        } else {
            setMessage("Showing " + filtered.size() + " of " + accountTransactions.size() + " transaction(s).", true);
        }
    }

    private Object[] rowFor(Transaction transaction) {
        String direction;
        String otherAccount = "N/A";
        BigDecimal balanceBefore;
        BigDecimal balanceAfter;
        switch (transaction.getType()) {
            case DEPOSIT -> {
                direction = "Credit";
                balanceBefore = transaction.getBalanceBefore();
                balanceAfter = transaction.getBalanceAfter();
            }
            case WITHDRAWAL -> {
                direction = "Debit";
                balanceBefore = transaction.getBalanceBefore();
                balanceAfter = transaction.getBalanceAfter();
            }
            case TRANSFER -> {
                boolean sent = transaction.getAccountNumber().equals(account.getAccountNumber());
                direction = sent ? "Sent" : "Received";
                otherAccount = sent ? transaction.getRelatedAccountNumber() : transaction.getAccountNumber();
                balanceBefore = sent ? transaction.getBalanceBefore() : transaction.getRelatedBalanceBefore();
                balanceAfter = sent ? transaction.getBalanceAfter() : transaction.getRelatedBalanceAfter();
            }
            default -> throw new IllegalStateException("Unknown transaction type.");
        }
        return new Object[]{transaction.getTransactionId(), TIME_FORMAT.format(transaction.getTimestamp()),
                transaction.getType().name(), direction, transaction.getAmount().toPlainString(),
                balanceBefore.toPlainString(), balanceAfter.toPlainString(), otherAccount};
    }

    private void setMessage(String text, boolean normal) {
        message.setForeground(normal ? new Color(78, 91, 106) : new Color(166, 52, 52));
        message.setText(text);
    }
}
