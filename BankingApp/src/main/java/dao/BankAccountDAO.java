package dao;
import model.BankAccount;
import java.util.List;

public interface BankAccountDAO {

    public BankAccount selectBankAccountByName(String name);
    public List<BankAccount> selectAllBankAccounts();

    public Boolean insertBankAccountByEmployeeName(String name);
    public Boolean updateBankAccountByEmployeeName(BankAccount BankAccount, String name);
    public Boolean deleteBankAccountByEmployeeName(String name);
}