import java.util.Scanner;

import service.*;
import ui.MainMenu;

public class Main {
    public static void main(String[] args) {
        BankAccountService bank = new BankAccountServiceImpl();
        CustomerService customers = new CustomerServiceImpl();
        EmployeeService employees = new EmployeeServiceImpl();

        try (Scanner scanner = new Scanner(System.in)) {
            new MainMenu(scanner, customers, employees, bank).run();
        }
    }
}