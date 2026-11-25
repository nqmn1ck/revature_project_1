package dao;
import model.Transaction;
import java.util.List;

public interface TransactionDAO {
    
    public Transaction selectTransactionByTransactionId(int id);
    public List<Transaction> selectAllTransactionsByName(String name);
    
    public Boolean insertIntoTransactionsByName(Transaction emp, String name);
    public Boolean updateTransactionByTransactionId(int id, Transaction emp);
    public Boolean deleteTransactionByTransactionId(int id);
}
