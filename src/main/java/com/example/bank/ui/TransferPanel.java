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

/** Recipient and amount form with a confirmation before committing a transfer. */
public final class TransferPanel extends JPanel {
    private final AccountService accountService;
    private final Consumer<Account> onUpdated;
    private final Runnable onBack;
    private final JLabel senderLabel = new JLabel(" ");
    private final JTextField recipientField = new JTextField(20);
    private final JTextField amountField = new JTextField(20);
    private final JLabel status = new JLabel(" ");
    private Account sender;

    public TransferPanel(AccountService accountService, Consumer<Account> onUpdated, Runnable onBack) {
        this.accountService = Objects.requireNonNull(accountService);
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
        JLabel title = new JLabel("Transfer money");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        title.setForeground(new Color(30, 58, 90));
        add(title, c);
        c.gridwidth = 1; c.gridy++;
        add(new JLabel("From account"), c);
        c.gridx = 1; add(senderLabel, c);
        c.gridx = 0; c.gridy++;
        add(new JLabel("Recipient account number"), c);
        c.gridx = 1; add(recipientField, c);
        c.gridx = 0; c.gridy++;
        add(new JLabel("Amount"), c);
        c.gridx = 1; add(amountField, c);
        c.gridx = 0; c.gridy++; c.gridwidth = 2;
        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        JButton transferButton = new JButton("Review transfer");
        transferButton.addActionListener(event -> transfer());
        JButton back = new JButton("Back to dashboard");
        back.addActionListener(event -> onBack.run());
        buttons.add(transferButton);
        buttons.add(back);
        add(buttons, c);
        c.gridy++;
        add(status, c);
    }

    public void showAccount(Account account) {
        sender = Objects.requireNonNull(account);
        senderLabel.setText(account.getAccountNumber());
        recipientField.setText("");
        amountField.setText("");
        setStatus("Review the recipient and amount before confirming.", true);
    }

    private void transfer() {
        if (sender == null) {
            setStatus("Please log in again.", false);
            return;
        }
        String recipient = recipientField.getText().trim();
        BigDecimal amount;
        try {
            amount = parseAmount(amountField.getText());
            accountService.validateTransfer(sender.getAccountNumber(), recipient, amount);
        } catch (IllegalArgumentException | IOException exception) {
            setStatus(exception instanceof IOException
                    ? "Could not validate account data. Check the local data file."
                    : exception.getMessage(), false);
            return;
        }

        int choice = JOptionPane.showConfirmDialog(this,
                "Send " + amount.toPlainString() + " to account " + recipient + "?",
                "Confirm transfer", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            setStatus("Transfer cancelled.", true);
            return;
        }
        try {
            accountService.transfer(sender.getAccountNumber(), recipient, amount);
            sender = accountService.getAccount(sender.getAccountNumber());
            setStatus("Transfer completed successfully.", true);
            recipientField.setText("");
            amountField.setText("");
            onUpdated.accept(sender);
        } catch (IllegalArgumentException | IOException exception) {
            setStatus(exception instanceof IOException
                    ? "Transfer could not be fully saved. No success was reported."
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
