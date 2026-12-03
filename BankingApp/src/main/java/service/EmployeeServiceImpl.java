package service;

import java.math.BigDecimal;

import dao.EmployeeDAO;
import dao.postgres.EmployeeDAOImpl;
import exception.ValidationException;
import model.BankAccount;
import model.Employee;

public class EmployeeServiceImpl implements EmployeeService {
    private final EmployeeDAO employeeDAO;
    private final BankAccountService bankAccountService;

    public EmployeeServiceImpl(EmployeeDAO employeeDAO,
        BankAccountService bankAccountService) {
        this.employeeDAO = employeeDAO;
        this.bankAccountService = bankAccountService;
    }

    public EmployeeServiceImpl() {
        this(new EmployeeDAOImpl(), new BankAccountServiceImpl());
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
    public boolean transferFunds(int employeeId, int fromAccountId, int toAccountId, BigDecimal amount) {
        if (employeeDAO.selectEmployeeById(employeeId) == null) {
            throw new ValidationException("Emplyee not found");
        }
        return bankAccountService.transfer(fromAccountId, toAccountId, amount, employeeId);
    }

    @Override
    public void freezeCustomerAccount(int customerId) {
        for (BankAccount a : bankAccountService.getCustomerAccountsByCustomerId(customerId)) {
            bankAccountService.changeAccountStatus(customerId, "frozen");
        }
    }

    @Override
    public void activateCustomerAccount(int customerId) {
        bankAccountService.changeAccountStatus(customerId, "active");
    }

    @Override
    public void closeCustomerAccount(int customerId) {
        bankAccountService.changeAccountStatus(customerId, "closed");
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
