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
import java.util.Objects;
import java.util.function.Consumer;

/** Profile display, holder-name update, and current-password-protected password change. */
public final class ProfilePanel extends JPanel {
    private final AccountService accountService;
    private final Consumer<Account> onUpdated;
    private final Runnable onBack;
    private final JLabel nameValue = new JLabel(" ");
    private final JLabel numberValue = new JLabel(" ");
    private final JTextField newNameField = new JTextField(20);
    private final JPasswordField currentPasswordField = new JPasswordField(20);
    private final JPasswordField newPasswordField = new JPasswordField(20);
    private final JPasswordField confirmationField = new JPasswordField(20);
    private final JLabel status = new JLabel(" ");
    private Account account;

    public ProfilePanel(AccountService accountService, Consumer<Account> onUpdated, Runnable onBack) {
        this.accountService = Objects.requireNonNull(accountService);
        this.onUpdated = Objects.requireNonNull(onUpdated);
        this.onBack = Objects.requireNonNull(onBack);
        setLayout(new GridBagLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 229, 237)),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 8, 5, 8);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        JLabel title = new JLabel("My profile");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 21));
        title.setForeground(new Color(30, 58, 90));
        add(title, c);
        c.gridwidth = 1; c.gridy++;
        add(new JLabel("Account holder"), c);
        c.gridx = 1; add(nameValue, c);
        c.gridx = 0; c.gridy++;
        add(new JLabel("Account number"), c);
        c.gridx = 1; add(numberValue, c);

        c.gridx = 0; c.gridy++; c.gridwidth = 2;
        add(sectionTitle("Update account holder name"), c);
        c.gridwidth = 1; c.gridy++;
        add(new JLabel("New name"), c);
        c.gridx = 1; add(newNameField, c);
        c.gridx = 0; c.gridy++; c.gridwidth = 2;
        JButton nameButton = new JButton("Save name");
        nameButton.addActionListener(event -> updateName());
        add(nameButton, c);

        c.gridy++;
        add(sectionTitle("Change password"), c);
        c.gridwidth = 1; c.gridy++;
        add(new JLabel("Current password"), c);
        c.gridx = 1; add(currentPasswordField, c);
        c.gridx = 0; c.gridy++;
        add(new JLabel("New password (8+ characters)"), c);
        c.gridx = 1; add(newPasswordField, c);
        c.gridx = 0; c.gridy++;
        add(new JLabel("Confirm new password"), c);
        c.gridx = 1; add(confirmationField, c);
        c.gridx = 0; c.gridy++; c.gridwidth = 2;
        JButton passwordButton = new JButton("Change password");
        passwordButton.addActionListener(event -> changePassword());
        add(passwordButton, c);
        c.gridy++;
        add(status, c);
        c.gridy++;
        JButton back = new JButton("Back to dashboard");
        back.addActionListener(event -> onBack.run());
        add(back, c);
    }

    public void showAccount(Account account) {
        this.account = Objects.requireNonNull(account);
        nameValue.setText(account.getAccountHolderName());
        numberValue.setText(account.getAccountNumber());
        newNameField.setText("");
        clearPasswordFields();
        setStatus("Profile updates are saved to your local account file.", true);
    }

    private JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        label.setForeground(new Color(45, 69, 95));
        return label;
    }

    private void updateName() {
        if (account == null) {
            setStatus("Please log in again.", false);
            return;
        }
        try {
            account = accountService.updateAccountHolderName(account.getAccountNumber(), newNameField.getText());
            nameValue.setText(account.getAccountHolderName());
            newNameField.setText("");
            setStatus("Account holder name updated successfully.", true);
            onUpdated.accept(account);
        } catch (IllegalArgumentException | IOException exception) {
            setStatus(exception instanceof IOException
                    ? "Could not save the profile update. No success was reported."
                    : exception.getMessage(), false);
        }
    }

    private void changePassword() {
        if (account == null) {
            setStatus("Please log in again.", false);
            clearPasswordFields();
            return;
        }
        char[] currentPassword = currentPasswordField.getPassword();
        char[] newPassword = newPasswordField.getPassword();
        char[] confirmation = confirmationField.getPassword();
        try {
            account = accountService.changePassword(account.getAccountNumber(), currentPassword,
                    newPassword, confirmation);
            setStatus("Password changed successfully.", true);
            onUpdated.accept(account);
        } catch (IllegalArgumentException | IOException exception) {
            setStatus(exception instanceof IOException
                    ? "Could not save the password update. No success was reported."
                    : exception.getMessage(), false);
        } finally {
            Arrays.fill(currentPassword, '\0');
            Arrays.fill(newPassword, '\0');
            Arrays.fill(confirmation, '\0');
            clearPasswordFields();
        }
    }

    private void clearPasswordFields() {
        currentPasswordField.setText("");
        newPasswordField.setText("");
        confirmationField.setText("");
    }

    private void setStatus(String message, boolean success) {
        status.setForeground(success ? new Color(37, 113, 79) : new Color(166, 52, 52));
        status.setText(message);
    }
}
