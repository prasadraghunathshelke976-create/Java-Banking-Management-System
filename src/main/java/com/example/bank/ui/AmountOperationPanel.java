package com.example.bank.ui;

import com.example.bank.model.Account;
import com.example.bank.service.AccountService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.function.Consumer;

/** Separate deposit or withdrawal form. */
public final class AmountOperationPanel extends JPanel {
    private final AccountService accountService;
    private final boolean deposit;
    private final Consumer<Account> onUpdated;
    private final Runnable onBack;
    private final JLabel accountLabel = new JLabel(" ");
    private final JLabel status = new JLabel(" ");
    private final JTextField amountField = new JTextField(20);
    private Account account;

    public AmountOperationPanel(AccountService accountService, boolean deposit,
                                Consumer<Account> onUpdated, Runnable onBack) {
        this.accountService = Objects.requireNonNull(accountService);
        this.deposit = deposit;
        this.onUpdated = Objects.requireNonNull(onUpdated);
        this.onBack = Objects.requireNonNull(onBack);
        setLayout(new GridBagLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 229, 237)),
                BorderFactory.createEmptyBorder(24, 30, 24, 30)));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(9, 9, 9, 9);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        JLabel title = new JLabel(deposit ? "Deposit money" : "Withdraw money");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        title.setForeground(new Color(30, 58, 90));
        add(title, c);
        c.gridwidth = 1; c.gridy++;
        add(new JLabel("Account"), c);
        c.gridx = 1; add(accountLabel, c);
        c.gridx = 0; c.gridy++;
        add(new JLabel("Amount"), c);
        c.gridx = 1; add(amountField, c);
        c.gridx = 0; c.gridy++; c.gridwidth = 2;
        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        JButton submit = new JButton(deposit ? "Confirm deposit" : "Confirm withdrawal");
        submit.addActionListener(event -> submit());
        JButton back = new JButton("Back to dashboard");
        back.addActionListener(event -> onBack.run());
        buttons.add(submit);
        buttons.add(back);
        add(buttons, c);
        c.gridy++;
        add(status, c);
    }

    public void showAccount(Account account) {
        this.account = Objects.requireNonNull(account);
        accountLabel.setText(account.getAccountNumber());
        amountField.setText("");
        setStatus(" ", true);
    }

    private void submit() {
        if (account == null) {
            setStatus("Please log in again.", false);
            return;
        }
        BigDecimal amount;
        try {
            amount = parseAmount(amountField.getText());
            if (!deposit) {
                Account latest = accountService.getAccount(account.getAccountNumber());
                if (amount.compareTo(latest.getBalance()) > 0) {
                    throw new IllegalArgumentException("Insufficient balance for this withdrawal.");
                }
                int choice = JOptionPane.showConfirmDialog(this,
                        "Withdraw " + amount.toPlainString() + " from account " + account.getAccountNumber() + "?",
                        "Confirm withdrawal", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
                if (choice != JOptionPane.YES_OPTION) {
                    setStatus("Withdrawal cancelled.", true);
                    return;
                }
            }
            Account updated = deposit
                    ? accountService.deposit(account.getAccountNumber(), amount)
                    : accountService.withdraw(account.getAccountNumber(), amount);
            account = updated;
            amountField.setText("");
            setStatus(deposit ? "Deposit completed successfully." : "Withdrawal completed successfully.", true);
            onUpdated.accept(updated);
        } catch (IllegalArgumentException | IOException exception) {
            setStatus(exception instanceof IOException
                    ? "Could not fully save this balance update. No success was reported."
                    : exception.getMessage(), false);
        }
    }

    private BigDecimal parseAmount(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Enter an amount greater than zero.");
        }
        try {
            return new BigDecimal(text.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Enter a valid amount, such as 25.50.");
        }
    }

    private void setStatus(String message, boolean success) {
        status.setForeground(success ? new Color(37, 113, 79) : new Color(166, 52, 52));
        status.setText(message);
    }
}
