package ui;

import java.util.Scanner;

import model.Customer;
import model.Employee;
import service.AccountNoteService;
import service.ActivityLogService;
import service.BankAccountService;
import service.CustomerService;
import service.EmployeeService;

public class MainMenu extends BaseMenu {
    private final CustomerService customers;
    private final EmployeeService employees;
    private final BankAccountService bank;
    private final AccountNoteService notes;
    private final ActivityLogService logs;

    public MainMenu(Scanner scanner, CustomerService customers, EmployeeService employees,
                    BankAccountService bank, AccountNoteService notes, ActivityLogService logs) {
        super(scanner);
        this.customers = customers;
        this.employees = employees;
        this.bank = bank;
        this.notes = notes;
        this.logs = logs;
    }

    @Override
    public void displayMenu() {
        System.out.println("\n===== BANKING APPLICATION =====");
        System.out.println("1. Customer Login");
        System.out.println("2. Customer Registration");
        System.out.println("3. Employee Login");
        System.out.println("0. Exit");
        System.out.print("Select an option: ");
    }

    @Override
    protected void handleSelection(int choice) {
        switch (choice) {
            case 1 -> customerLogin();
            case 2 -> registerCustomer();
            case 3 -> employeeLogin();
            case 0 -> System.out.println("Thank you for using our banking application!");
            default -> System.out.println("Invalid selection.");
        }
    }

    private void customerLogin() {
        String login = prompt("Login");
        String password = prompt("Password");
        Customer c = customers.selectCustomerByLoginAndPassword(login, password);
        if (c == null) {
            System.out.println("Invalid login or password.");
            return;
        }
        System.out.println("Welcome, " + c.getFirst_name() + "!");
        new CustomerMenu(scanner, c, customers, bank).run();
    }

    private void registerCustomer() {
        Customer c = new Customer(0, 0,
                prompt("First name"), prompt("Last name"), prompt("Phone (10 digits)"),
                prompt("Email"), prompt("Login (5+ chars)"), prompt("Password (8+ chars)"));
        if (customers.registerCustomer(c)) {
            System.out.println("Registered. You can now log in.");
        } else {
            System.out.println("Registration failed.");
        }
    }

    private void employeeLogin() {
        String login = prompt("Login");
        String password = prompt("Password");
        Employee e = employees.selectEmployeeByLoginAndPassword(login, password);
        if (e == null) {
            System.out.println("Invalid login or password.");
            return;
        }
        System.out.println("Welcome, " + e.getFirst_name() + "!");
        new EmployeeMenu(scanner, e, employees, bank, notes, logs).run();
    }
}