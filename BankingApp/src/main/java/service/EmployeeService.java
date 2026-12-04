package service;

import java.math.BigDecimal;
import java.util.List;

import model.BankAccount;
import model.Employee;
import model.Transaction;

public interface EmployeeService {
    boolean registerEmployee(Employee employee);
    Employee selectEmployeeByLoginAndPassword(String login, String password);
    OperationResult<Boolean> transferFunds(AuthContext ctx, int fromAccountId, int toAccountId,
                                           BigDecimal amount, String note);
    OperationResult<Void> changeAccountStatus(AuthContext ctx, int accountId, String status, String note);
    OperationResult<List<BankAccount>> getCustomerAccounts(AuthContext ctx, int customerId);
    OperationResult<List<Transaction>> getAccountTransactions(AuthContext ctx, int accountId);
}