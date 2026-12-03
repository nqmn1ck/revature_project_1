package dao.postgres;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import dao.TransactionDAO;
import dao.util.ConnectionUtil;
import exception.DataAccessException;
import model.Transaction;

public class TransactionDAOImpl implements TransactionDAO {

    private static final String SELECT_TRANSACTION_BY_ID = """
    SELECT * FROM bank.transactions WHERE transaction_id = ?
    """;

    private static final String SELECT_ALL_TRANSACTIONS_BY_ACCOUNT_ID = """
    SELECT * FROM bank.transactions WHERE account_id = ?
    """;

    private static final String INSERT_TRANSACTION_BY_ACCOUNT_ID = """
    INSERT INTO bank.transactions
    (account_id, initiated_by_employee_id, amount, date, transaction_type, resulting_balance)
    VALUES (?, ?, ?, ?, ?, ?)
    """;

    private static final String UPDATE_TRANSACTION_BY_ID = """
    UPDATE bank.transactions SET account_id = ?, initiated_by_employee_id = ?, amount = ?, date = ?, transaction_type = ?, resulting_balance = ? WHERE transaction_id = ?
    """;

    private static final String DELETE_TRANSACTION_BY_ID = """
    DELETE FROM bank.transactions WHERE transaction_id = ?
    """;
    
    @Override
    public Transaction selectTransactionById(int id) {
        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = SqlHelper.prepareStatement(conn, SELECT_TRANSACTION_BY_ID, id);
            ResultSet rs = ps.executeQuery();) {
            return rs.next() ? createTransactionByResultSet(rs) : null;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error selecting transaction by ID", sqle);
        }
    }

    @Override
    public List<Transaction> selectAllTransactionsByAccountId(int id) {
        List<Transaction> transactions = new ArrayList<>();

        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = SqlHelper.prepareStatement(conn, SELECT_ALL_TRANSACTIONS_BY_ACCOUNT_ID, id);
            ResultSet rs = ps.executeQuery();) {
            while (rs.next()) {
                transactions.add(createTransactionByResultSet(rs));
            }
            return transactions;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error selecting all transactions by account ID", sqle);
        }
    }

    @Override
    public boolean insertIntoTransactionsByAccountId(Transaction emp, int id) {
        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = SqlHelper.prepareStatement(
                conn, INSERT_TRANSACTION_BY_ACCOUNT_ID,
                emp.getAccount_id(), emp.getInitiated_by_employee_id(), emp.getAmount(),
                emp.getDate(), emp.getTransaction_type(), emp.getResulting_balance()))
            {
            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error inserting transaction by account ID", sqle);
        }
    }

    @Override
    public boolean insertIntoTransactionsByAccountId(Connection conn, Transaction emp, int id) {
        try (PreparedStatement ps = SqlHelper.prepareStatement(
                conn, INSERT_TRANSACTION_BY_ACCOUNT_ID,
                emp.getAccount_id(), emp.getInitiated_by_employee_id(), emp.getAmount(),
                emp.getDate(), emp.getTransaction_type(), emp.getResulting_balance()))
            {
            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error inserting transaction by account ID", sqle);
        }
    }

    @Override
    public boolean updateTransactionById(Transaction emp, int id) {
        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = SqlHelper.prepareStatement(
                conn, UPDATE_TRANSACTION_BY_ID, emp.getAccount_id(),
                emp.getInitiated_by_employee_id(), emp.getAmount(), emp.getDate(),
                emp.getTransaction_type(), emp.getResulting_balance(), id)) {
            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error updating transaction by ID", sqle);
        }
    }

    @Override
    public boolean deleteTransactionById(int id) {
        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = SqlHelper.prepareStatement(conn, DELETE_TRANSACTION_BY_ID, id)) {
            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error deleting transaction by ID", sqle);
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