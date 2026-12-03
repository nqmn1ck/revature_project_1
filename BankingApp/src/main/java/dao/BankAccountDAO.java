package dao;
import model.BankAccount;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;

public interface BankAccountDAO {
    public List<BankAccount> selectBankAccountsByCustomerId(int id);

    public BankAccount selectBankAccountByAccountId(int id);
    public BankAccount selectBankAccountByAccountId(Connection conn,int id);

    public List<BankAccount> selectAllBankAccounts();
    public boolean insertIntoBankAccounts(BankAccount bankAccount);

    public boolean adjustBankAccountBalance(BankAccount bankAccount, BigDecimal delta);
    public boolean adjustBankAccountBalance(Connection conn, BankAccount bankAccount, BigDecimal delta);

    public String selectAccountTypeByTypeId(int account_type_id);

    public boolean updateBankAccountStatus(BankAccount bankAccount, String status);
    public boolean deleteBankAccountByAccountId(int id);
}