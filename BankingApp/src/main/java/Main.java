import java.util.Scanner;

import dao.mongo.config.MongoDaoFactory;
import service.*;
import ui.MainMenu;

public class Main {
    public static void main(String[] args) {
        BankAccountService bank = new BankAccountServiceImpl();
        CustomerService customers = new CustomerServiceImpl();
        EmployeeService employees = new EmployeeServiceImpl();

        try (MongoDaoFactory mongo = new MongoDaoFactory();
             Scanner scanner = new Scanner(System.in)) {
            mongo.initialize();
            ActivityLogService logs = new ActivityLogServiceImpl(mongo.activityLogDao());
            AccountNoteService notes = new AccountNoteServiceImpl(
                    mongo.accountNoteDao(), bank, logs);
            new MainMenu(scanner, customers, employees, bank, notes, logs).run();
        }
    }
}