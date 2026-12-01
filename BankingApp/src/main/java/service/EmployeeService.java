package service;

import java.util.List;

import model.Customer;
import model.Employee;
import model.Transaction;

public interface EmployeeService {
    Employee authenticatedEmployee(String login, String password);
    Customer findCustomerById(int customerId);
    List<Transaction> getCustomerTransactions(int customerId);
    Transaction transferFunds(int fromAccountId, int toAccountId, double amount);
    void freezeCustomerAccount(int customerId);
    void unfreezeCustomerAccount(int customerId);
}
