package com.example.bank.ui;

import com.example.bank.model.Account;
import com.example.bank.service.AccountService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Insets;
import java.util.Objects;

/** Main window and navigation for the banking application. */
public final class MainFrame extends JFrame {
    private static final String LOGIN = "login";
    private static final String REGISTER = "register";
    private static final String DASHBOARD = "dashboard";
    private static final String DEPOSIT = "deposit";
    private static final String WITHDRAWAL = "withdrawal";
    private static final String TRANSFER = "transfer";
    private static final String HISTORY = "history";
    private static final String PROFILE = "profile";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final JPanel navigation = new JPanel();
    private final DashboardPanel dashboardPanel;
    private final AmountOperationPanel depositPanel;
    private final AmountOperationPanel withdrawalPanel;
    private final TransferPanel transferPanel;
    private final TransactionHistoryPanel historyPanel;
    private final ProfilePanel profilePanel;
    private Account activeAccount;

    public MainFrame(AccountService accountService) {
        super("Banking Management System");
        Objects.requireNonNull(accountService);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(860, 620);
        setMinimumSize(new java.awt.Dimension(680, 520));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(new Color(245, 247, 250));
        root.setBorder(BorderFactory.createEmptyBorder(22, 30, 24, 30));
        JLabel title = new JLabel("Banking Management System", SwingConstants.CENTER);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
        title.setForeground(new Color(30, 58, 90));
        root.add(title, BorderLayout.NORTH);

        LoginPanel loginPanel = new LoginPanel(accountService, this::showDashboard);
        RegistrationPanel registrationPanel = new RegistrationPanel(accountService, account -> {
            loginPanel.setAccountNumber(account.getAccountNumber());
            loginPanel.setStatus("Registration successful. Your account number is "
                    + account.getAccountNumber() + ". You can now log in.", true);
            showCard(LOGIN);
        });
        dashboardPanel = new DashboardPanel(accountService,
                () -> showOperation(DEPOSIT), () -> showOperation(WITHDRAWAL),
                this::showTransfer, this::showHistory, this::showProfile, this::logout);
        depositPanel = new AmountOperationPanel(accountService, true, this::accountUpdated,
                () -> showCard(DASHBOARD));
        withdrawalPanel = new AmountOperationPanel(accountService, false, this::accountUpdated,
                () -> showCard(DASHBOARD));
        transferPanel = new TransferPanel(accountService, this::accountUpdated, () -> showCard(DASHBOARD));
        historyPanel = new TransactionHistoryPanel(accountService, () -> showCard(DASHBOARD));
        profilePanel = new ProfilePanel(accountService, this::accountUpdated, () -> showCard(DASHBOARD));

        cards.add(loginPanel, LOGIN);
        cards.add(registrationPanel, REGISTER);
        cards.add(dashboardPanel, DASHBOARD);
        cards.add(depositPanel, DEPOSIT);
        cards.add(withdrawalPanel, WITHDRAWAL);
        cards.add(transferPanel, TRANSFER);
        cards.add(historyPanel, HISTORY);
        cards.add(profilePanel, PROFILE);
        root.add(cards, BorderLayout.CENTER);
        root.add(createNavigation(), BorderLayout.SOUTH);
        setContentPane(root);
        showCard(LOGIN);
    }

    private JPanel createNavigation() {
        navigation.setOpaque(false);
        JButton loginButton = new JButton("Login");
        JButton registerButton = new JButton("Register");
        for (JButton button : new JButton[]{loginButton, registerButton}) {
            button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            button.setMargin(new Insets(8, 18, 8, 18));
            navigation.add(button);
        }
        loginButton.addActionListener(event -> showCard(LOGIN));
        registerButton.addActionListener(event -> showCard(REGISTER));
        return navigation;
    }

    private void showDashboard(Account account) {
        activeAccount = account;
        dashboardPanel.showAccount(account);
        showCard(DASHBOARD);
    }

    private void accountUpdated(Account account) {
        activeAccount = account;
        dashboardPanel.setAccount(account);
    }

    private void showOperation(String card) {
        if (activeAccount == null) {
            showCard(LOGIN);
            return;
        }
        if (DEPOSIT.equals(card)) {
            depositPanel.showAccount(activeAccount);
        } else {
            withdrawalPanel.showAccount(activeAccount);
        }
        showCard(card);
    }

    private void showTransfer() {
        if (activeAccount == null) {
            showCard(LOGIN);
            return;
        }
        transferPanel.showAccount(activeAccount);
        showCard(TRANSFER);
    }

    private void showHistory() {
        if (activeAccount == null) {
            showCard(LOGIN);
            return;
        }
        historyPanel.showAccount(activeAccount);
        showCard(HISTORY);
    }

    private void showProfile() {
        if (activeAccount == null) {
            showCard(LOGIN);
            return;
        }
        profilePanel.showAccount(activeAccount);
        showCard(PROFILE);
    }

    private void logout() {
        activeAccount = null;
        showCard(LOGIN);
    }

    private void showCard(String name) {
        cardLayout.show(cards, name);
        navigation.setVisible(LOGIN.equals(name) || REGISTER.equals(name));
    }
}
