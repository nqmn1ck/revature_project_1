# Banking Management System

**Developed by:** Avity Ngonyani and Nicholas Myrick

## Project Overview

The Banking Management System is a Java-based, console-driven application designed to simulate banking operations for customers and bank employees.

The application allows customers to register, authenticate, manage bank accounts, perform financial transactions, and review their transaction history. Bank employees have access to additional functionality, including customer account lookup, wire transfers, account status management, internal account notes, and activity logs.

The application utilizes two databases with distinct responsibilities:

- **PostgreSQL:** Stores core banking data, including customers, employees, bank accounts, and financial transactions.
- **MongoDB:** Stores employee-authored account notes and activity logs.

The project implements a layered architecture and the Data Access Object (DAO) design pattern to separate business logic from database operations.

## Features

### Customer Features

- **Registration:** Register as a new customer.
- **Authentication:** Log in using customer credentials.
- **Account Management:** Open checking and savings accounts.
- **Account Overview:** View associated bank accounts, balances, and account statuses.
- **Deposits:** Deposit money into bank accounts.
- **Withdrawals:** Withdraw money while preventing overdrafts.
- **Fund Transfers:** Transfer money between personal accounts or to another customer's account.
- **Transaction History:** View account transactions, including amounts, dates, transaction types, and resulting balances.
- **Transaction Filtering:** Filter transaction history by transaction type or date.
- **Account Closure:** Close eligible bank accounts.
- **Account Status Notifications:** Receive a clear message when attempting to perform operations on a frozen account.

### Employee Features

- **Employee Authentication:** Log in using employee credentials.
- **Customer Lookup:** Search for customers and view their accounts, balances, and transaction history.
- **Wire Transfers:** Initiate wire transfers on behalf of customers.
- **Transfer Documentation:** Provide a required note explaining the reason for a wire transfer and at whose request it was made.
- **Account Management:** Freeze and unfreeze customer accounts.
- **Audit Documentation:** Freezing, unfreezing, or closing an account requires an employee note; employee account and transaction views, transfers, and status changes are activity-logged. Failures to save MongoDB notes or logs are reported as warnings and do not undo completed PostgreSQL operations.
- **Account Notes:** Create and view internal notes associated with customer accounts.
- **Note Categorization:** Categorize notes as general, wire transfer, suspicious activity, or customer contact.
- **Suspicious Activity:** Flag suspicious activity on accounts, optionally associating notes with specific transactions.
- **Note Filtering:** Filter account notes by category, author, or date range.
- **Suspicious Activity Review:** View accounts with open suspicious-activity flags.
- **Activity Logs:** Automatically record significant employee actions, including wire transfers, account status changes, note creation, and customer account access.
- **Activity History:** View and filter account activity logs by employee, action type, or date range.

## Technologies Used

| Technology | Purpose |
|---|---|
| Java | Application development |
| Maven or Gradle | Build and dependency management |
| PostgreSQL | Relational banking data storage |
| JDBC | PostgreSQL database connectivity |
| MongoDB | Account notes and activity log storage |
| MongoDB Java Driver | MongoDB database connectivity |
| JUnit | Unit testing |
| Git | Version control |
| GitHub | Source code hosting and collaboration |
