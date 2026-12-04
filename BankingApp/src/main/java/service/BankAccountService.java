package service;

import java.math.BigDecimal;
import java.util.List;

import model.BankAccount;
import model.Transaction;

public interface BankAccountService {
    boolean openCustomerAccount(AuthContext ctx, BankAccount account);
    List<BankAccount> getCustomerAccountsByCustomerId(AuthContext ctx, int customerId);
    BankAccount getAccountByAccountId(AuthContext ctx, int accountId);
    String getAccountTypeByTypeId(AuthContext ctx, int accountTypeId);
    void closeCustomerAccount(AuthContext ctx, int accountId);
    void changeAccountStatus(AuthContext ctx, int accountId, String status);
    void deposit(AuthContext ctx, int accountId, BigDecimal amount);
    void withdraw(AuthContext ctx, int accountId, BigDecimal amount);
    boolean transfer(AuthContext ctx, int fromAccountId, int toAccountId, BigDecimal amount);
    boolean transferForEmployee(AuthContext ctx, int fromAccountId, int toAccountId, BigDecimal amount);
    List<Transaction> getAccountTransactions(AuthContext ctx, int accountId);
}