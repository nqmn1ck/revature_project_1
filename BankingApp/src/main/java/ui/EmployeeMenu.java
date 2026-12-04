package ui;

import java.util.List;
import java.util.Scanner;

import model.BankAccount;
import model.Employee;
import model.Transaction;
import service.AccountNoteService;
import service.ActivityLogService;
import service.AuthContext;
import service.EmployeeService;
import service.Role;

public class EmployeeMenu extends BaseMenu {
    private final AuthContext ctx;           // proves "employee" to the notes/log services
    private final EmployeeService employees;
    private final AccountNoteService notes;
    private final ActivityLogService logs;

    public EmployeeMenu(Scanner scanner, Employee employee, EmployeeService employees,
                        AccountNoteService notes, ActivityLogService logs) {
        super(scanner);
        this.ctx = new AuthContext(employee.getEmployee_id(), Role.EMPLOYEE);
        this.employees = employees;
        this.notes = notes;
        this.logs = logs;
    }

    @Override
    public void displayMenu() {
        System.out.println("\n===== EMPLOYEE MENU =====");
        System.out.println("1. View a customer's accounts");
        System.out.println("2. View account transactions");
        System.out.println("3. Transfer funds");
        System.out.println("4. Freeze account");
        System.out.println("5. Unfreeze account");
        System.out.println("6. Close account");
        System.out.println("7. Account notes");
        System.out.println("8. Activity logs");
        System.out.println("0. Logout");
        System.out.print("Select an option: ");
    }

    @Override
    protected void handleSelection(int choice) {
        switch (choice) {
            case 1 -> viewCustomerAccounts();
            case 2 -> viewTransactions();
            case 3 -> {
                int from = promptInt("From account id");
                int to = promptInt("To account id");
                var result = employees.transferFunds(ctx, from, to, promptAmount("Amount"),
                        prompt("Required note (reason and requesting customer)"));
                printWarnings(result);
                System.out.println("Transfer complete.");
            }
            case 4 -> changeStatus("frozen", "Reason for freezing");
            case 5 -> changeStatus("active", "Review outcome for unfreezing");
            case 6 -> changeStatus("closed", "Reason for closing");
            case 7 -> new AccountNotesMenu(scanner, ctx, notes).run();
            case 8 -> new ActivityLogMenu(scanner, ctx, logs).run();
            case 0 -> System.out.println("Logged out.");
            default -> System.out.println("Invalid selection.");
        }
    }

    private void viewCustomerAccounts() {
        int customerId = promptInt("Customer id");
        var result = employees.getCustomerAccounts(ctx, customerId);
        List<BankAccount> accounts = result.value();
        printWarnings(result);

        if (accounts.isEmpty()) {
            System.out.println("No accounts found.");
            return;
        }
        for (BankAccount a : accounts) {
            System.out.printf("Account %d | balance %s | %s%n",
                    a.getAccount_id(), a.getBalance(), a.getStatus());
        }
    }

    private void viewTransactions() {
        var result = employees.getAccountTransactions(ctx, promptInt("Account id"));
        List<Transaction> list = result.value();
        printWarnings(result);
        for (Transaction t : list) {
            System.out.printf("%s | %-12s | %10s | balance %s%n",
                    t.getDate(), t.getTransaction_type(), t.getAmount(), t.getResulting_balance());
        }
    }

    private void changeStatus(String status, String notePrompt) {
        var result = employees.changeAccountStatus(ctx, promptInt("Account id"), status, prompt(notePrompt));
        printWarnings(result);
        System.out.println("Account status updated.");
    }
}