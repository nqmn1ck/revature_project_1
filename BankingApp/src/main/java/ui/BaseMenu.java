package ui;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.InputMismatchException;
import java.util.Scanner;

import exception.AccountNotFoundException;
import exception.CustomerNotFoundException;
import exception.DataAccessException;
import exception.InsufficientFundsException;
import exception.InvalidStatusException;
import exception.UnauthorizedException;
import exception.ValidationException;
import service.OperationResult;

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

    // ---- optional-input helpers (used by the employee filter screens) ----

    /** Blank input returns null, meaning "don't filter on this". */
    protected Integer promptOptionalInt(String label) {
        String in = prompt(label + " (blank to skip)");
        if (in.isBlank()) return null;
        try {
            return Integer.parseInt(in);
        } catch (NumberFormatException e) {
            throw new ValidationException(label + " must be a whole number.");
        }
    }

    /** Blank input returns null. */
    protected LocalDate promptOptionalDate(String label) {
        String in = prompt(label + " as yyyy-MM-dd (blank to skip)");
        if (in.isBlank()) return null;
        try {
            return LocalDate.parse(in);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Dates must look like 2026-12-31.");
        }
    }

    /** Shows the enum's values as a numbered list and returns the one picked. */
    protected <E extends Enum<E>> E promptEnum(Class<E> type, String label, boolean optional) {
        E[] values = type.getEnumConstants();
        for (int i = 0; i < values.length; i++) {
            System.out.printf("  %d. %s%n", i + 1, values[i]);
        }
        String in = prompt(label + (optional ? " (blank for any)" : ""));
        if (in.isBlank()) {
            if (optional) return null;
            throw new ValidationException(label + " is required.");
        }
        try {
            int n = Integer.parseInt(in);
            if (n >= 1 && n <= values.length) return values[n - 1];
        } catch (NumberFormatException ignored) {
            // falls through to the error below
        }
        throw new ValidationException("Please choose a number from the list.");
    }

    protected Instant startOfDay(LocalDate d) {
        return d == null ? null : d.atStartOfDay(ZoneId.systemDefault()).toInstant();
    }

    /** Last millisecond of the given day, so "to" dates are inclusive. */
    protected Instant endOfDay(LocalDate d) {
        return d == null ? null : d.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().minusMillis(1);
    }

    /** Shows what failed AFTER the main action succeeded (e.g. the audit log write). */
    protected void printWarnings(OperationResult<?> result) {
        result.warnings().forEach(w -> System.out.println("WARNING: " + w));
    }

    // Single place where service exceptions become user messages.
    protected void safely(Runnable action) {
        try {
            action.run();
        } catch (ValidationException | InsufficientFundsException
                 | AccountNotFoundException | InvalidStatusException
                 | CustomerNotFoundException | UnauthorizedException e) {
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