package ui;

import java.util.List;
import java.util.Scanner;

import dao.LogFilter;
import model.ActionType;
import model.ActivityLog;
import service.ActivityLogService;
import service.AuthContext;

public class ActivityLogMenu extends BaseMenu {
    private final AuthContext ctx;
    private final ActivityLogService logs;

    public ActivityLogMenu(Scanner scanner, AuthContext ctx, ActivityLogService logs) {
        super(scanner);
        this.ctx = ctx;
        this.logs = logs;
    }

    @Override
    public void displayMenu() {
        System.out.println("\n===== ACTIVITY LOGS =====");
        System.out.println("1. View activity for an account");
        System.out.println("2. Search / filter activity");
        System.out.println("0. Back");
        System.out.print("Select an option: ");
    }

    @Override
    protected void handleSelection(int choice) {
        switch (choice) {
            case 1 -> printLogs(logs.getLogsForAccount(ctx, promptInt("Account id")));
            case 2 -> searchLogs();
            case 0 -> { /* back to the employee menu */ }
            default -> System.out.println("Invalid selection.");
        }
    }

    private void searchLogs() {
        System.out.println("Leave any filter blank to ignore it.");
        Integer accountId = promptOptionalInt("Account id");
        Integer employeeId = promptOptionalInt("Employee id");
        ActionType action = promptEnum(ActionType.class, "Action type", true);
        var from = startOfDay(promptOptionalDate("From"));
        var to = endOfDay(promptOptionalDate("To"));

        printLogs(logs.searchLogs(ctx, new LogFilter(accountId, employeeId, action, from, to)));
    }

    private void printLogs(List<ActivityLog> list) {
        if (list.isEmpty()) {
            System.out.println("No activity found.");
            return;
        }
        System.out.println("(newest first)");
        list.forEach(System.out::println);
    }
}