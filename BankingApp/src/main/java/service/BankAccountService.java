package service;

import java.math.BigDecimal;
import java.util.List;

import model.BankAccount;
import model.Transaction;

public interface BankAccountService {
    boolean openCustomerAccount(BankAccount account);
    List<BankAccount> getCustomerAccountsByCustomerId(int customerId);
    BankAccount getAccountByAccountId(int accountId);
    String getAccountTypeByTypeId(int account_type_id);
    void changeAccountStatus(int accountId, String status);
    void deposit(int accountId, BigDecimal amount);
    void withdraw(int accountId, BigDecimal amount);
    boolean transfer(int fromAccountId, int toAccountId, BigDecimal amount);
    boolean transfer(int fromAccountId, int toAccountId, BigDecimal amount, int employeeId);
    List<Transaction> getAccountTransactions(int accountId);
}