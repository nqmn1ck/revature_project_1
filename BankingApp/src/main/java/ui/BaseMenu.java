package ui;

import java.math.BigDecimal;
import java.util.InputMismatchException;
import java.util.Scanner;

import exception.AccountNotFoundException;
import exception.CustomerNotFoundException;
import exception.DataAccessException;
import exception.InsufficientFundsException;
import exception.InvalidStatusException;
import exception.ValidationException;

public abstract class BaseMenu {
    protected final Scanner scanner;

    public BaseMenu(Scanner scanner) {
        this.scanner = scanner;
    }

    protected int getIntInput() {
        try {
            int input = scanner.nextInt();
            scanner.nextLine();
            return input;
        } catch (InputMismatchException e) {
            System.out.println("Invalid input. Please enter a valid integer.");
            scanner.nextLine();
            return -1;
        }
    }

    protected String getStringInput() {
        return scanner.nextLine();
    }

    protected String prompt(String label) {
        System.out.print(label + ": ");
        return scanner.nextLine().trim();
    }

    protected int promptInt(String label) {
        System.out.print(label + ": ");
        return getIntInput();
    }

    // Never goes through double.
    protected BigDecimal promptAmount(String label) {
        System.out.print(label + ": ");
        try {
            return new BigDecimal(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Amount must be a number like 25.50");
        }
    }

    // Single place where service exceptions become user messages.
    protected void safely(Runnable action) {
        try {
            action.run();
        } catch (ValidationException | InsufficientFundsException
                 | AccountNotFoundException | InvalidStatusException
                 | CustomerNotFoundException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (DataAccessException e) {
            e.printStackTrace();   // or a logger
            System.out.println("Something went wrong with the database. Please try again.");
        }
    }

    // Shared loop so each menu only writes displayMenu and handleSelection.
    public void run() {
        int choice;
        do {
            displayMenu();
            choice = getIntInput();
            final int selected = choice;
            safely(() -> handleSelection(selected));
        } while (choice != 0);
    }

    public abstract void displayMenu();
    protected abstract void handleSelection(int choice);
}