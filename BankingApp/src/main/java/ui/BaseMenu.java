package ui;

import java.util.Scanner;

public abstract class BaseMenu {
    private Scanner scanner;

    public BaseMenu(Scanner scanner) {
        this.scanner = scanner;
    }

    protected int getIntInput() {
        int input = scanner.nextInt();
        scanner.nextLine();
        return input;
    }

    protected String getStringInput() {
        return scanner.nextLine();
    }

    public abstract void displayMenu();
}
