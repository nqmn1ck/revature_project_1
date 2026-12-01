package dao;
import model.BankAccount;

import java.math.BigDecimal;
import java.util.List;

public interface BankAccountDAO {
    public BankAccount selectBankAccountById(int id);
    public List<BankAccount> selectAllBankAccounts();
    public Boolean insertIntoBankAccounts(BankAccount bankAccount);
    public Boolean updateBankAccountBalance(BankAccount bankAccount, BigDecimal newBalance);
    public Boolean updateBankAccountStatus(BankAccount bankAccount, String status);
    public Boolean deleteBankAccountByAccountId(int id);
}