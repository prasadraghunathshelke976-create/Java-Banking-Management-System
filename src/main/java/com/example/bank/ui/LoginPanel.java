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
import java.util.Arrays;
import java.util.function.Consumer;

/** Account-number and password login form. */
public final class LoginPanel extends JPanel {
    private final AccountService accountService;
    private final Consumer<Account> onLogin;
    private final JTextField accountNumberField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JLabel status = new JLabel(" ");

    public LoginPanel(AccountService accountService, Consumer<Account> onLogin) {
        this.accountService = accountService;
        this.onLogin = onLogin;
        setLayout(new GridBagLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 229, 237)),
                BorderFactory.createEmptyBorder(20, 26, 20, 26)));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 8, 8, 8);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        JLabel heading = new JLabel("Log in to your account");
        heading.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        add(heading, c);
        c.gridwidth = 1; c.gridy++;
        add(new JLabel("Account number (10 digits)"), c);
        c.gridx = 1; add(accountNumberField, c);
        c.gridx = 0; c.gridy++;
        add(new JLabel("Password"), c);
        c.gridx = 1; add(passwordField, c);
        c.gridx = 0; c.gridy++; c.gridwidth = 2;
        JButton loginButton = new JButton("Log in");
        loginButton.addActionListener(event -> login());
        add(loginButton, c);
        c.gridy++;
        status.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        add(status, c);
    }

    public void setAccountNumber(String accountNumber) {
        accountNumberField.setText(accountNumber);
    }

    public void setStatus(String message, boolean success) {
        status.setForeground(success ? new Color(37, 113, 79) : new Color(166, 52, 52));
        status.setText(message);
    }

    private void login() {
        char[] password = passwordField.getPassword();
        try {
            Account account = accountService.login(accountNumberField.getText(), password);
            passwordField.setText("");
            setStatus(" ", true);
            onLogin.accept(account);
        } catch (IllegalArgumentException | IOException exception) {
            setStatus(exception instanceof IOException
                    ? "Could not read account data. Check the local data file."
                    : exception.getMessage(), false);
        } finally {
            Arrays.fill(password, '\0');
        }
    }
}
