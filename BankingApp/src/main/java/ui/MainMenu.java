package ui;

import java.util.Scanner;

public class MainMenu extends BaseMenu {

    public MainMenu(Scanner scanner) {
        super(scanner);
    }
    
    public void run() {
        int choice;

        do {
            displayMenu();
            choice = getIntInput();
            handleSelection(choice);
        } while (choice != 0);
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

    public void handleSelection(int choice) {
        switch (choice) {
            case 1:
                // TODO
                break;
            case 2:
                // TODO
                break;
            case 3:
                // TODO
                break;
            case 0:
                System.out.println("Thank you for using our banking application!");
                break;
            default:
                System.out.println("Invalid selection.");
        }
    }
}