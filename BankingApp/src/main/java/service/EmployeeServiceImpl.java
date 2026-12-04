package service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import dao.EmployeeDAO;
import dao.postgres.EmployeeDAOImpl;
import exception.DataAccessException;
import exception.ValidationException;
import model.ActionType;
import model.BankAccount;
import model.Employee;
import model.NoteCategory;
import model.Transaction;

public class EmployeeServiceImpl implements EmployeeService {
    private final EmployeeDAO employeeDAO;
    private final BankAccountService bankAccountService;
    private final AccountNoteService accountNoteService;
    private final ActivityLogService activityLogService;

    public EmployeeServiceImpl(EmployeeDAO employeeDAO,
            BankAccountService bankAccountService, AccountNoteService accountNoteService,
            ActivityLogService activityLogService) {
        this.employeeDAO = employeeDAO;
        this.bankAccountService = bankAccountService;
        this.accountNoteService = accountNoteService;
        this.activityLogService = activityLogService;
    }

    public EmployeeServiceImpl() {
        this(new EmployeeDAOImpl(), new BankAccountServiceImpl(),
                new AccountNoteServiceImpl(), new ActivityLogServiceImpl());
    }

    @Override
    public boolean registerEmployee(Employee employee) {
        validate(employee);
        return employeeDAO.insertIntoEmployees(employee);
    }

    @Override
    public Employee selectEmployeeByLoginAndPassword(String login, String password) {
        requireNonBlank(login, "Login");
        requireNonBlank(password, "Password");
        return employeeDAO.selectEmployeeByLoginAndPassword(login, password);
    }

    @Override
    public OperationResult<Boolean> transferFunds(AuthContext ctx, int fromAccountId, int toAccountId,
                                                   BigDecimal amount, String note) {
        requireKnownEmployee(ctx);
        String cleanNote = AccountNoteServiceImpl.validateNoteText(note);
        boolean transferred = bankAccountService.transferForEmployee(
                ctx, fromAccountId, toAccountId, amount);
        List<String> warnings = new ArrayList<>();
        try {
            OperationResult<?> noteResult = accountNoteService.addNote(ctx, fromAccountId,
                    NoteCategory.WIRE_TRANSFER, cleanNote, null, List.of());
            warnings.addAll(noteResult.warnings());
        } catch (DataAccessException e) {
            warnings.add(AccountNoteService.NOTE_WARNING);
        }
        if (!activityLogService.record(ctx, ActionType.WIRE_TRANSFER, fromAccountId, null,
                "Transferred " + amount + " from account " + fromAccountId + " to account " + toAccountId)) {
            warnings.add(ActivityLogService.LOG_WARNING);
        }
        return new OperationResult<>(transferred, warnings);
    }

    @Override
    public OperationResult<Void> changeAccountStatus(AuthContext ctx, int accountId, String status, String note) {
        requireKnownEmployee(ctx);
        if (status == null || !Set.of("active", "frozen", "closed").contains(status.toLowerCase())) {
            throw new ValidationException("Status must be one of [active, frozen, closed]");
        }
        String cleanNote = AccountNoteServiceImpl.validateNoteText(note);
        bankAccountService.changeAccountStatus(ctx, accountId, status);
        List<String> warnings = new ArrayList<>();
        try {
            OperationResult<?> noteResult = accountNoteService.addNote(ctx, accountId,
                    NoteCategory.GENERAL, cleanNote, null, List.of());
            warnings.addAll(noteResult.warnings());
        } catch (DataAccessException e) {
            warnings.add(AccountNoteService.NOTE_WARNING);
        }
        ActionType action = switch (status.toLowerCase()) {
            case "frozen" -> ActionType.FREEZE_ACCOUNT;
            case "active" -> ActionType.UNFREEZE_ACCOUNT;
            case "closed" -> ActionType.CLOSE_ACCOUNT;
            default -> throw new ValidationException("Unsupported account status: " + status);
        };
        if (!activityLogService.record(ctx, action, accountId, null,
                "Changed account " + accountId + " status to " + status.toLowerCase())) {
            warnings.add(ActivityLogService.LOG_WARNING);
        }
        return new OperationResult<>(null, warnings);
    }

    @Override
    public OperationResult<List<BankAccount>> getCustomerAccounts(AuthContext ctx, int customerId) {
        requireKnownEmployee(ctx);
        List<BankAccount> accounts = bankAccountService.getCustomerAccountsByCustomerId(ctx, customerId);
        List<String> warnings = new ArrayList<>();
        if (!activityLogService.recordCustomerAccountView(ctx, customerId)) {
            warnings.add(ActivityLogService.LOG_WARNING);
        }
        return new OperationResult<>(accounts, warnings);
    }

    @Override
    public OperationResult<List<Transaction>> getAccountTransactions(AuthContext ctx, int accountId) {
        requireKnownEmployee(ctx);
        List<Transaction> transactions = bankAccountService.getAccountTransactions(ctx, accountId);
        BankAccount account = bankAccountService.getAccountByAccountId(ctx, accountId);
        List<String> warnings = new ArrayList<>();
        if (!activityLogService.record(ctx, ActionType.VIEW_ACCOUNT_TRANSACTIONS, accountId,
                account.getCustomer_id(), "Viewed transactions for account " + accountId)) {
            warnings.add(ActivityLogService.LOG_WARNING);
        }
        return new OperationResult<>(transactions, warnings);
    }

    private void requireKnownEmployee(AuthContext ctx) {
        Permissions.requireEmployee(ctx);
        if (employeeDAO.selectEmployeeById(ctx.userId()) == null) {
            throw new ValidationException("Employee not found.");
        }
    }

    private void validate(Employee employee) {
        if (employee == null) {
            throw new ValidationException("Employee must not be null");
        }
        requireNonBlank(employee.getLogin(), "Login");
        requireNonBlank(employee.getPassword(), "Password");
        requireNonBlank(employee.getFirst_name(), "First name");
        requireNonBlank(employee.getLast_name(), "Last name");
        requireNonBlank(employee.getPhone(), "Phone");
        requireNonBlank(employee.getEmail(), "Email");

        if (!employee.getEmail().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new ValidationException("Email must be valid");
        }
        if (!employee.getPhone().matches("\\d{10}")) {
            throw new ValidationException("Phone number must be 10 digits");
        }
        if (employee.getPassword().length() < 8) {
            throw new ValidationException("Password must be at least 8 characters");
        }
        if (employee.getLogin().length() < 5) {
            throw new ValidationException("Login must be at least 5 characters");
        }
    }

    private void requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " must not be blank");
        }
    }
}
