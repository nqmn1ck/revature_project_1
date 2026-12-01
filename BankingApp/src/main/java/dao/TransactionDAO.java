package dao;
import model.Transaction;
import java.util.List;

public interface TransactionDAO {
    
    public Transaction selectTransactionById(int id);
    public List<Transaction> selectAllTransactionsByAccountId(int id);

    public boolean insertIntoTransactionsByAccountId(Transaction emp, int id);
    public boolean updateTransactionById(Transaction emp, int id);
    public boolean deleteTransactionById(int id);
}