package ui;

import java.util.List;
import java.util.Scanner;

import model.BankAccount;
import model.Employee;
import model.Transaction;
import service.BankAccountService;
import service.EmployeeService;

public class EmployeeMenu extends BaseMenu {
    private final Employee employee;
    private final EmployeeService employees;
    private final BankAccountService bank;

    public EmployeeMenu(Scanner scanner, Employee employee,
                        EmployeeService employees, BankAccountService bank) {
        super(scanner);
        this.employee = employee;
        this.employees = employees;
        this.bank = bank;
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
                employees.transferFunds(employee.getEmployee_id(), from, to, promptAmount("Amount"));
                System.out.println("Transfer complete.");
            }
            case 4 -> { bank.changeAccountStatus(promptInt("Account id"), "frozen"); System.out.println("Frozen."); }
            case 5 -> { bank.changeAccountStatus(promptInt("Account id"), "active"); System.out.println("Unfrozen."); }
            case 6 -> { bank.changeAccountStatus(promptInt("Account_id"), "closed"); System.out.println("Closed."); }
            case 0 -> System.out.println("Logged out.");
            default -> System.out.println("Invalid selection.");
        }
    }

    private void viewCustomerAccounts() {
        List<BankAccount> accounts = bank.getCustomerAccountsByCustomerId(promptInt("Customer id"));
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
        List<Transaction> list = bank.getAccountTransactions(promptInt("Account id"));
        for (Transaction t : list) {
            System.out.printf("%s | %-12s | %10s | balance %s%n",
                    t.getDate(), t.getTransaction_type(), t.getAmount(), t.getResulting_balance());
        }
    }
}