package ui;

import java.util.InputMismatchException;
import java.util.Scanner;

public abstract class BaseMenu {
    private Scanner scanner;

    public BaseMenu(Scanner scanner) {
        this.scanner = scanner;
    }

    protected int getIntInput() {
        int input = -1;
        try {
            input = scanner.nextInt();
            scanner.nextLine();
            return input;
        } catch (InputMismatchException e) {
            System.out.println("Invalid input. Please enter a valid integer.");
            scanner.nextLine();
        }
        return input;
    }

    protected String getStringInput() {
        return scanner.nextLine();
    }

    public abstract void displayMenu();
}
