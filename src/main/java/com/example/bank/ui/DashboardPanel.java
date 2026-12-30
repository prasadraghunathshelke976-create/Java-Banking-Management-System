package com.example.bank.ui;

import com.example.bank.model.Account;
import com.example.bank.service.AccountService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.util.Objects;

/** Clean account overview and navigation to banking actions. */
public final class DashboardPanel extends JPanel {
    private final AccountService accountService;
    private final Runnable onDeposit;
    private final Runnable onWithdrawal;
    private final Runnable onTransfer;
    private final Runnable onHistory;
    private final Runnable onProfile;
    private final Runnable onLogout;
    private final JLabel nameValue = new JLabel(" ");
    private final JLabel numberValue = new JLabel(" ");
    private final JLabel balanceValue = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel status = new JLabel(" ", SwingConstants.CENTER);
    private Account account;

    public DashboardPanel(AccountService accountService, Runnable onDeposit, Runnable onWithdrawal,
                          Runnable onTransfer, Runnable onHistory, Runnable onProfile, Runnable onLogout) {
        this.accountService = Objects.requireNonNull(accountService);
        this.onDeposit = Objects.requireNonNull(onDeposit);
        this.onWithdrawal = Objects.requireNonNull(onWithdrawal);
        this.onTransfer = Objects.requireNonNull(onTransfer);
        this.onHistory = Objects.requireNonNull(onHistory);
        this.onProfile = Objects.requireNonNull(onProfile);
        this.onLogout = Objects.requireNonNull(onLogout);
        setLayout(new BorderLayout(18, 18));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 229, 237)),
                BorderFactory.createEmptyBorder(24, 30, 24, 30)));

        JLabel heading = new JLabel("Your banking dashboard");
        heading.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        heading.setForeground(new Color(30, 58, 90));
        add(heading, BorderLayout.NORTH);

        JPanel details = new JPanel(new GridLayout(3, 2, 12, 14));
        details.setOpaque(false);
        details.add(new JLabel("Account holder"));
        details.add(nameValue);
        details.add(new JLabel("Account number"));
        details.add(numberValue);
        details.add(new JLabel("Available balance"));
        balanceValue.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        balanceValue.setForeground(new Color(37, 93, 72));
        details.add(balanceValue);

        JPanel body = new JPanel(new BorderLayout(12, 22));
        body.setOpaque(false);
        body.add(details, BorderLayout.NORTH);
        JPanel actions = new JPanel(new GridLayout(2, 3, 12, 12));
        actions.setOpaque(false);
        actions.add(actionButton("Deposit", onDeposit));
        actions.add(actionButton("Withdraw", onWithdrawal));
        actions.add(actionButton("Transfer money", onTransfer));
        actions.add(actionButton("Transaction history", onHistory));
        actions.add(actionButton("My profile", onProfile));
        actions.add(actionButton("Refresh balance", this::refreshBalance));
        body.add(actions, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(10, 0));
        footer.setOpaque(false);
        status.setForeground(new Color(78, 91, 106));
        footer.add(status, BorderLayout.CENTER);
        JButton logout = actionButton("Log out", this::logout);
        footer.add(logout, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);
    }

    public void showAccount(Account account) {
        this.account = Objects.requireNonNull(account);
        nameValue.setText(account.getAccountHolderName());
        numberValue.setText(account.getAccountNumber());
        balanceValue.setText(account.getBalance().toPlainString());
        refreshBalance();
    }

    public void setAccount(Account account) {
        this.account = Objects.requireNonNull(account);
        nameValue.setText(account.getAccountHolderName());
        numberValue.setText(account.getAccountNumber());
        balanceValue.setText(account.getBalance().toPlainString());
    }

    public void logout() {
        account = null;
        nameValue.setText(" ");
        numberValue.setText(" ");
        balanceValue.setText(" ");
        setStatus(" ", true);
        onLogout.run();
    }

    private void refreshBalance() {
        if (account == null) {
            setStatus("Please log in to view your account.", false);
            return;
        }
        try {
            setAccount(accountService.getAccount(account.getAccountNumber()));
            setStatus("Balance is up to date.", true);
        } catch (IllegalArgumentException | IOException exception) {
            setStatus(exception instanceof IOException
                    ? "Could not load the latest balance from the account file."
                    : exception.getMessage(), false);
        }
    }

    private JButton actionButton(String text, Runnable action) {
        JButton button = new JButton(text);
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        button.setPreferredSize(new java.awt.Dimension(150, 42));
        button.addActionListener(event -> action.run());
        return button;
    }

    private void setStatus(String text, boolean success) {
        status.setForeground(success ? new Color(37, 113, 79) : new Color(166, 52, 52));
        status.setText(text);
    }
}
