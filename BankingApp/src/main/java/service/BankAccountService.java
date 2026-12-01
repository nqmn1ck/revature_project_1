package service;

import java.math.BigDecimal;
import java.util.List;

import model.BankAccount;
import model.Transaction;

public interface BankAccountService {
    BankAccount openAccount(BankAccount account, int customerId);
    List<BankAccount> getCustomerAccounts(int customerId);
    BankAccount getAccount(int accountId);
    void closeAccount(int accountId);
    void deposit(int accountId, BigDecimal amount);
    void withdraw(int accountId, BigDecimal amount);
    Transaction transfer(int fromAccountId, int toAccountId, BigDecimal amount);
    List<Transaction> getAccountTransactions(int accountId);
}
