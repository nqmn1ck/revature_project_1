package service;

import java.math.BigDecimal;
import java.util.List;

import model.BankAccount;
import model.Transaction;

public interface BankAccountService {
    BankAccount createBankAccount(BankAccount account);
    BankAccount getBankAccountById(int accountId);
    void updateBankAccount(int accountId, BankAccount account);
    void closeBankAccount(int accountId);
    void deposit(int accountId, BigDecimal amount);

    /**
     * @throws IllegalArgumentException if the withdrawal amount is greater than the account balance
     * @param accountId
     * @param amount
     */
    void withdraw(int accountId, BigDecimal amount);
    void transfer(int fromAccountId, int toAccountId, BigDecimal amount);
    List<Transaction> getTransactionHistory(int accountId);
}
