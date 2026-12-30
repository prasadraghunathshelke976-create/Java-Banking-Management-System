# Java Banking Management System

A beginner-friendly desktop banking simulation built with Java 21 and Swing. It demonstrates account registration, authentication, file-based persistence, balance operations, transfers, transaction history, and profile management.

> **Educational project:** This application is a banking simulation. It does not handle real money and is not designed for production banking use.

## Features

- Register accounts with a generated 10-digit account number.
- Log in with a 10-digit account number and password (new passwords must be at least eight characters).
- View account details and current balance on the dashboard.
- Deposit and withdraw money with `BigDecimal` calculations.
- Transfer money to another registered account with a confirmation step.
- Browse transaction history, search by transaction ID, and filter by type.
- Update the account holder name and change the password after verifying the current password.
- Log out and log in again while retaining saved data.

## Technologies

- Java 21 standard library
- Java Swing
- Java file handling (`java.nio.file`)
- PBKDF2-HMAC-SHA-256 password hashing with a unique random salt
- No database, web technologies, or external dependencies

## Project structure

```text
src/main/java/com/example/bank/
  app/       Application entry point
  model/     Account and transaction models
  service/   Account rules, password hashing, and history filtering
  storage/   Account, transaction, and recovery-journal file handling
  ui/        Login, registration, dashboard, operation, profile, and history panels
src/test/java/com/example/bank/service/
  AccountServiceTest.java   Dependency-free checks for Phases 1-5
.vscode/
  launch.json               VS Code launch configuration
```

## Prerequisites

- JDK 21 installed and available as `java` and `javac` in PowerShell.
- For VS Code, install the **Extension Pack for Java**.

## Compile and run in PowerShell

Open PowerShell in the project folder and run:

```powershell
javac -d out (Get-ChildItem -Path src/main/java -Recurse -Filter *.java | ForEach-Object FullName)
java -cp out com.example.bank.app.BankingApplication
```

To run from VS Code, open this folder and run `BankingApplication.java`, or choose **Run Banking Management System** in Run and Debug.

## Run all checks

```powershell
javac -d out (Get-ChildItem -Path src/main/java -Recurse -Filter *.java | ForEach-Object FullName)
javac -cp out -d out (Get-ChildItem -Path src/test/java -Recurse -Filter *.java | ForEach-Object FullName)
java -cp out com.example.bank.service.AccountServiceTest
```

The checks create temporary data directories and remove them after completion.

## File-based data storage

- `data/accounts.dat` stores account number, account holder name, encoded password hash, and balance.
- `data/transactions.dat` stores transaction IDs, type, amount, UTC timestamp, related account numbers, and before/after balances.
- `data/pending-changes.dat` is a write-ahead snapshot used to finish a multi-file update after an interrupted or failed write.

The files are local to the folder from which the app is launched. Account and transaction snapshots are written through temporary files and moved into place. If a multi-file update cannot finish, the app keeps the pending snapshot and attempts recovery before using the files again. Corrupt records are reported as file errors and are not silently replaced.

## Security notes

Passwords are never written as plain text. The application derives password hashes with Java's PBKDF2-HMAC-SHA-256 implementation, a per-password random salt, and a stored iteration count. Password fields are not included in transaction records or logs. This is an educational desktop simulation; local files and the application are not hardened for real banking or hostile systems.

## Screenshots

Add screenshots here when available:

- Login and registration: `docs/screenshots/login-registration.png`
- Dashboard: `docs/screenshots/dashboard.png`
- Profile management: `docs/screenshots/profile.png`
- Transaction history: `docs/screenshots/transaction-history.png`
