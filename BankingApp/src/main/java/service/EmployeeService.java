package service;

import java.math.BigDecimal;

import model.Employee;

public interface EmployeeService {
    boolean registerEmployee(Employee employee);
    Employee selectEmployeeByLoginAndPassword(String login, String password);
    boolean transferFunds(int employeeId, int fromAccountId, int toAccountId, BigDecimal amount);
    void freezeCustomerAccount(int customerId);
    void activateCustomerAccount(int customerId);
    void closeCustomerAccount(int customerId);
}