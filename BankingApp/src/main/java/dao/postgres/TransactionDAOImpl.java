package dao.postgres;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import dao.TransactionDAO;
import dao.util.ConnectionUtil;
import model.Transaction;

public class TransactionDAOImpl implements TransactionDAO {

    private static final String SELECT_TRANSACTION_BY_ID = """
    SELECT * FROM transactions WHERE transaction_id = ?
    """;

    private static final String SELECT_ALL_TRANSACTIONS_BY_NAME = """
    SELECT * FROM transactions WHERE name = ?
    """;

    private static final String INSERT_TRANSACTION_BY_NAME = """
    INSERT INTO transactions (transaction_id, name, amount, date) VALUES (?, ?, ?, ?)
    """;

    private static final String UPDATE_TRANSACTION_BY_ID = """
    UPDATE transactions SET name = ?, amount = ?, date = ? WHERE transaction_id = ?
    """;

    private static final String DELETE_TRANSACTION_BY_ID = """
    DELETE FROM transactions WHERE transaction_id = ?
    """;
    
    @Override
    public Transaction selectTransactionById(int id) {
        PreparedStatement ps = null;
        Transaction transaction = null;

        try (Connection conn = ConnectionUtil.getConnection()) {
            ps = SqlHelper.prepareStatement(conn, SELECT_TRANSACTION_BY_ID, id);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                transaction = createTransactionByResultSet(rs);
            }
        } catch (SQLException sqle) {
            sqle.printStackTrace();
        }
        return transaction;
    }

    @Override
    public List<Transaction> selectAllTransactionsByAccountId(int id) {
        PreparedStatement ps = null;
        List<Transaction> transactions = new ArrayList<>();

        try (Connection conn = ConnectionUtil.getConnection()) {
            ps = SqlHelper.prepareStatement(conn, SELECT_ALL_TRANSACTIONS_BY_NAME, id);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                transactions.add(createTransactionByResultSet(rs));
            }
        } catch (SQLException sqle) {
            sqle.printStackTrace();
        }

        return transactions;
    }

    @Override
    public boolean insertIntoTransactionsByAccountId(Transaction emp, int id) {
        PreparedStatement ps = null;

        try (Connection conn = ConnectionUtil.getConnection()) {
            ps = SqlHelper.prepareStatement(conn, INSERT_TRANSACTION_BY_NAME, emp.getTransaction_id(), emp.getAccount_id(), emp.getInitiated_by_employee_id(), emp.getAmount(), emp.getDate(), emp.getTransaction_type(), emp.getResulting_balance());
            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException sqle) {
            sqle.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean updateTransactionById(Transaction emp, int id) {
        PreparedStatement ps = null;

        try (Connection conn = ConnectionUtil.getConnection()) {
            ps = SqlHelper.prepareStatement(conn, UPDATE_TRANSACTION_BY_ID, emp.getAccount_id(), emp.getInitiated_by_employee_id(), emp.getAmount(), emp.getDate(), emp.getTransaction_type(), emp.getResulting_balance(), id);
            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException sqle) {
            sqle.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean deleteTransactionById(int id) {
        PreparedStatement ps = null;

        try (Connection conn = ConnectionUtil.getConnection()) {
            ps = SqlHelper.prepareStatement(conn, DELETE_TRANSACTION_BY_ID, id);
            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException sqle) {
            sqle.printStackTrace();
            return false;
        }
    }

    private Transaction createTransactionByResultSet(ResultSet rs) throws SQLException {
        Transaction transaction = new Transaction(
            rs.getInt("transaction_id"),
            rs.getInt("account_id"),
            rs.getInt("initiated_by_employee_id"),
            rs.getBigDecimal("amount"),
            rs.getString("date"),
            rs.getString("transaction_type"),
            rs.getBigDecimal("resulting_balance")
        );
        return transaction;
    }
}