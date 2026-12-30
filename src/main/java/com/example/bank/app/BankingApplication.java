package com.example.bank.app;

import com.example.bank.service.AccountService;
import com.example.bank.service.PasswordHasher;
import com.example.bank.storage.BankingStorage;
import com.example.bank.ui.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.io.IOException;
import java.nio.file.Path;

/** Starts the Java Swing banking application. */
public final class BankingApplication {
    private BankingApplication() {
    }

    public static void main(String[] args) {
        BankingStorage bankingStorage = new BankingStorage(Path.of("data"));
        try {
            bankingStorage.initialize();
        } catch (IOException exception) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                    "Account or transaction data could not be loaded or recovered.\n" + exception.getMessage(),
                    "Data file error", JOptionPane.ERROR_MESSAGE));
            return;
        }
        AccountService accountService = new AccountService(bankingStorage, new PasswordHasher());
        SwingUtilities.invokeLater(() -> new MainFrame(accountService).setVisible(true));
    }
}
