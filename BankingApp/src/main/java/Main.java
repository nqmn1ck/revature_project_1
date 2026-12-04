import java.util.Scanner;

import dao.mongo.config.MongoDaoFactory;
import dao.postgres.EmployeeDAOImpl;
import service.*;
import ui.MainMenu;

public class Main {
    public static void main(String[] args) {
        try (MongoDaoFactory mongo = MongoDaoFactory.getInstance();
             Scanner scanner = new Scanner(System.in)) {
            mongo.initialize();
            BankAccountService bank = new BankAccountServiceImpl();
            CustomerService customers = new CustomerServiceImpl();
            ActivityLogService logs = new ActivityLogServiceImpl(mongo.activityLogDao());
            AccountNoteService notes = new AccountNoteServiceImpl(
                    mongo.accountNoteDao(), bank, logs);
            EmployeeService employees = new EmployeeServiceImpl(
                    new EmployeeDAOImpl(), bank, notes, logs);
            new MainMenu(scanner, customers, employees, bank, notes, logs).run();
        }
    }
}