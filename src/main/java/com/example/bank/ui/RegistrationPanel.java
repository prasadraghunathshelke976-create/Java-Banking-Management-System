package com.example.bank.ui;

import com.example.bank.model.Account;
import com.example.bank.service.AccountService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.function.Consumer;

/** New account registration form. */
public final class RegistrationPanel extends JPanel {
    private final AccountService accountService;
    private final Consumer<Account> onRegistered;
    private final JTextField nameField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JPasswordField confirmationField = new JPasswordField(22);
    private final JTextField depositField = new JTextField("0.00", 22);
    private final JLabel status = new JLabel(" ");

    public RegistrationPanel(AccountService accountService, Consumer<Account> onRegistered) {
        this.accountService = accountService;
        this.onRegistered = onRegistered;
        setLayout(new GridBagLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 229, 237)),
                BorderFactory.createEmptyBorder(12, 26, 12, 26)));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 8, 5, 8);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        JLabel heading = new JLabel("Create an account");
        heading.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        add(heading, c);
        c.gridwidth = 1; c.gridy++;
        add(new JLabel("Account holder name"), c);
        c.gridx = 1; add(nameField, c);
        c.gridx = 0; c.gridy++;
        add(new JLabel("Password (8+ characters)"), c);
        c.gridx = 1; add(passwordField, c);
        c.gridx = 0; c.gridy++;
        add(new JLabel("Confirm password"), c);
        c.gridx = 1; add(confirmationField, c);
        c.gridx = 0; c.gridy++;
        add(new JLabel("Initial deposit"), c);
        c.gridx = 1; add(depositField, c);
        c.gridx = 0; c.gridy++; c.gridwidth = 2;
        JButton registerButton = new JButton("Register account");
        registerButton.addActionListener(event -> register());
        add(registerButton, c);
        c.gridy++;
        status.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        add(status, c);
    }

    private void register() {
        char[] password = passwordField.getPassword();
        char[] confirmation = confirmationField.getPassword();
        try {
            String amountText = depositField.getText().trim();
            if (amountText.isEmpty()) {
                throw new IllegalArgumentException("Enter an initial deposit (use 0 if none).");
            }
            BigDecimal amount;
            try {
                amount = new BigDecimal(amountText);
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Initial deposit must be a valid amount, such as 0 or 25.50.");
            }
            if (amount.signum() < 0) {
                throw new IllegalArgumentException("Initial deposit cannot be negative.");
            }
            Account account = accountService.register(nameField.getText(), password, confirmation, amount);
            passwordField.setText("");
            confirmationField.setText("");
            setStatus("Account registered successfully. Your account number is "
                    + account.getAccountNumber() + ".", true);
            onRegistered.accept(account);
        } catch (IllegalArgumentException | IOException exception) {
            setStatus(exception instanceof IOException
                    ? "Could not save account data. Check folder permissions and disk space."
                    : exception.getMessage(), false);
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
        }
    }

    private void setStatus(String message, boolean success) {
        status.setForeground(success ? new Color(37, 113, 79) : new Color(166, 52, 52));
        status.setText(message);
    }
}
