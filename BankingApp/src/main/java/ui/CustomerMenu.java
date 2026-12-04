package ui;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

import model.BankAccount;
import model.Customer;
import model.Transaction;
import service.AuthContext;
import service.BankAccountService;
import service.CustomerService;
import service.Role;

public class CustomerMenu extends BaseMenu {
    private final Customer customer;       // the logged-in customer, never typed by the user
    private final CustomerService customers;
    private final BankAccountService bank;
    private final AuthContext ctx;

    public CustomerMenu(Scanner scanner, Customer customer,
                        CustomerService customers, BankAccountService bank) {
        super(scanner);
        this.customer = customer;
        this.ctx = new AuthContext(customer.getCustomer_id(), Role.CUSTOMER);
        this.customers = customers;
        this.bank = bank;
    }

    @Override
    public void displayMenu() {
        System.out.println("\n===== CUSTOMER MENU =====");
        System.out.println("1. View accounts");
        System.out.println("2. Deposit");
        System.out.println("3. Withdraw");
        System.out.println("4. Transfer");
        System.out.println("5. Transaction history");
        System.out.println("6. Transaction history by date");
        System.out.println("7. Transaction history by type");
        System.out.println("8. Update profile");
        System.out.println("9. Open Account");
        System.out.println("10. Close Account");
        System.out.println("0. Logout");
        System.out.print("Select an option: ");
    }

    @Override
    protected void handleSelection(int choice) {
        switch (choice) {
            case 1 -> viewAccounts();
            case 2 -> bank.deposit(ctx, pickOwnAccount("Deposit into"), promptAmount("Amount"));
            case 3 -> bank.withdraw(ctx, pickOwnAccount("Withdraw from"), promptAmount("Amount"));
            case 4 -> transfer();
            case 5 -> history();
            case 6 -> historyByDate();
            case 7 -> historyByType();
            case 8 -> updateProfile();
            case 9 -> openAccount();
            case 10 -> closeAccount();
            case 0 -> System.out.println("Logged out.");
            default -> System.out.println("Invalid selection.");
        }
        if (choice >= 2 && choice <= 4) {
            System.out.println("Done.");
        }
    }

    private List<BankAccount> myAccounts() {
        return bank.getCustomerAccountsByCustomerId(ctx, customer.getCustomer_id());
    }

    private void viewAccounts() {
        List<BankAccount> accounts = myAccounts();
        if (accounts.isEmpty()) {
            System.out.println("You have no accounts.");
            return;
        }
        for (BankAccount a : accounts) {
            String accountType = bank.getAccountTypeByTypeId(ctx, a.getAccount_type_id()) ;
            System.out.printf("Account %d | balance %s | %s | %s%n",
                    a.getAccount_id(), a.getBalance(), accountType, a.getStatus());
        }
    }

    // Only lets the customer choose from their own accounts.
    private int pickOwnAccount(String label) {
        List<BankAccount> accounts = myAccounts();
        if (accounts.isEmpty()) {
            throw new exception.ValidationException("You have no accounts.");
        }
        viewAccounts();
        int id = promptInt(label + " (account id)");
        boolean owned = accounts.stream().anyMatch(a -> a.getAccount_id() == id);
        if (!owned) {
            throw new exception.ValidationException("That is not one of your accounts.");
        }
        boolean active = accounts.stream().anyMatch(a -> a.getStatus().toLowerCase().equals("active"));
        if (!active) {
            throw new exception.InvalidStatusException("Account is not active");
        }
        return id;
    }

    private void transfer() {
        int from = pickOwnAccount("Transfer from");
        int to = promptInt("Destination account id");
        BigDecimal amount = promptAmount("Amount");
        bank.transfer(ctx, from, to, amount);
    }

    private void history() {
        int id = pickOwnAccount("Show history for");
        List<Transaction> list = bank.getAccountTransactions(ctx, id);
        displayHistory(list);
    }

    private void historyByType() {
        int id = pickOwnAccount("Show history for");
        List<Transaction> list = bank.getAccountTransactions(ctx, id);
        String type = prompt("Enter transaction type: ");
        List<Transaction> filtered = list.stream()
        .filter(t -> t.getTransaction_type()
                .equalsIgnoreCase(type))
        .toList();

        displayHistory(filtered);
    }

    private void displayHistory(List<Transaction> list) {
        if (list.isEmpty()) {
            System.out.println("No transactions found.");
            return;
        }

        for (Transaction t : list) {
            System.out.printf("%s | %-12s | %10s | balance %s%n",
                    t.getDate(),
                    t.getTransaction_type(),
                    t.getAmount(),
                    t.getResulting_balance());
        }
    }
    private void historyByDate() {
        int id = pickOwnAccount("Show history for");
        String from = prompt("From date (yyyy-MM-dd)");
        String to = prompt("To date (yyyy-MM-dd)");
        
        try {
            LocalDate.parse(from);
            LocalDate.parse(to);
        } catch (DateTimeParseException e) {
            System.out.println("Date must look like 2026-12-03");
        }
        if (from.compareTo(to) > 0) {
            System.out.println("Start date must not be after end date");
        }
    
        boolean found = false;
        for (Transaction t : bank.getAccountTransactions(ctx, id)) {
            String day = t.getDate().substring(0, 10);   // "2026-12-03" from "2026-12-03 19:39:46"
            if (day.compareTo(from) >= 0 && day.compareTo(to) <= 0) {
                System.out.printf("%s | %-12s | %10s | balance %s%n",
                        t.getDate(), t.getTransaction_type(), t.getAmount(), t.getResulting_balance());
                found = true;
            }
        }
        if (!found) {
            System.out.println("No transactions in that range.");
        }
    }

    private void updateProfile() {
        Customer edit = customers.getCustomer(ctx, customer.getCustomer_id());  // start from stored values
        String first = prompt("First name [" + edit.getFirst_name() + "]");
        String last = prompt("Last name [" + edit.getLast_name() + "]");
        String phone = prompt("Phone [" + edit.getPhone() + "]");
        String email = prompt("Email [" + edit.getEmail() + "]");
        if (!first.isBlank()) edit.setFirst_name(first);
        if (!last.isBlank()) edit.setLast_name(last);
        if (!phone.isBlank()) edit.setPhone(phone);
        if (!email.isBlank()) edit.setEmail(email);
        customers.updateCustomer(ctx, customer.getCustomer_id(), edit);
        System.out.println("Profile updated.");
    }

    private void openAccount() {
        viewAccounts();
        int account_type_id = promptInt("Account Type [1 = Checking, 2 = Savings]");
        List<BankAccount> customerAccounts = bank.getCustomerAccountsByCustomerId(ctx, customer.getCustomer_id());
        for (BankAccount a : customerAccounts) {
            if (a.getAccount_type_id() == account_type_id) {
                System.out.println("Error: You can only have one account of each type.");
                return;
            }
        }
        BankAccount account = new BankAccount(
            0, customer.getCustomer_id(), new BigDecimal(0.00),
            account_type_id, "active"
        );
        bank.openCustomerAccount(ctx, account);
        System.out.println("Bank account aded.");
    }

    private void closeAccount() {
        List<BankAccount> accounts = myAccounts();
        if (accounts.isEmpty()) {
            throw new exception.ValidationException("You have no accounts.");
        }
        viewAccounts();
        int id = promptInt(" account id");
        boolean owned = accounts.stream().anyMatch(a -> a.getAccount_id() == id);
        if (!owned) {
            throw new exception.ValidationException("That is not one of your accounts.");
        }
        bank.closeCustomerAccount(ctx, id);
        System.out.println("Account has been closed.");
    }
}