package dao.postgres;

import dao.BankAccountDAO;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import dao.util.ConnectionUtil;
import exception.AccountTypeNotFoundException;
import exception.DataAccessException;
import model.BankAccount;

public class BankAccountDAOImpl implements BankAccountDAO {

    private static final String SELECT_ACCOUNTS_BY_CUSTOMER_ID = """
        SELECT * FROM bank.bank_accounts WHERE customer_id=?
    """;

    private static final String SELECT_ACCOUNT_BY_ID = """
        SELECT * FROM bank.bank_accounts WHERE account_id=?
    """;

    private static final String SELECT_ALL_ACCOUNTS = """
        SELECT * FROM bank.bank_accounts
    """;
    
    private static final String INSERT_ACCOUNT_BY_ID = """
        INSERT INTO bank.bank_accounts (customer_id, balance, account_type_id, status)
        VALUES(?,?,?,?)
    """;
    
    private static final String UPDATE_ACCOUNT_STATUS= """
        UPDATE bank.bank_accounts SET status=? WHERE account_id=?
    """;

    private static final String UPDATE_ACCOUNT_BALANCE = """
    UPDATE bank.bank_accounts SET balance = balance + ?
    WHERE account_id = ? AND balance + ? >= 0
    """;

    private static final String DELETE_ACCOUNT_BY_ID = """
        DELETE FROM bank.bank_accounts WHERE account_id=?
    """;

    private static final String SELECT_ACCOUNT_TYPE_BY_ID = """
        SELECT type_name FROM bank.account_types
        WHERE type_id = ?;
    """;

    @Override    
    public List<BankAccount> selectBankAccountsByCustomerId(int id) {
        List<BankAccount> bankAccounts = new ArrayList<>();

        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = SqlHelper.prepareStatement(conn, SELECT_ACCOUNTS_BY_CUSTOMER_ID, id);
            ResultSet rs = ps.executeQuery()
        ) {
            while (rs.next()) {
                bankAccounts.add(createBankAccountByResultSet(rs));
            }
            return bankAccounts;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error selecting bank account by ID", sqle);
        }
    }

    @Override
    public BankAccount selectBankAccountByAccountId(int id) {
        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = SqlHelper.prepareStatement(conn, SELECT_ACCOUNT_BY_ID, id);
            ResultSet rs = ps.executeQuery()
        ) {
            return rs.next() ? createBankAccountByResultSet(rs) : null;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error selecting bank account by ID", sqle);
        }
    }

    @Override
    public BankAccount selectBankAccountByAccountId(Connection conn, int id) {
        try (PreparedStatement ps = SqlHelper.prepareStatement(conn, SELECT_ACCOUNT_BY_ID, id);
            ResultSet rs = ps.executeQuery()
        ) {
            return rs.next() ? createBankAccountByResultSet(rs) : null;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error selecting bank account by ID", sqle);
        }
    }

    @Override
    public List<BankAccount> selectAllBankAccounts() {
        List<BankAccount> bankAccounts = new ArrayList<>();

        try (Connection conn = ConnectionUtil.getConnection();
            Statement stmt = conn.createStatement()) {
            stmt.execute(SELECT_ALL_ACCOUNTS);
            try (ResultSet rs = stmt.getResultSet()) {
                while (rs.next()) {
                    bankAccounts.add (
                        createBankAccountByResultSet(rs)
                    );
                }
            }
            return bankAccounts;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error selecting all bank accounts", sqle);
        }
    }

    @Override    
    public boolean insertIntoBankAccounts(BankAccount bankAccount) {
        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = SqlHelper.prepareStatement(
                conn, INSERT_ACCOUNT_BY_ID, bankAccount.getCustomer_id(),
                bankAccount.getBalance(), bankAccount.getAccount_type_id(), bankAccount.getStatus())
        ) {
            return ps.executeUpdate() > 0;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error inserting into bank accounts", sqle);
        }
    }

    @Override
    public boolean adjustBankAccountBalance(BankAccount bankAccount, BigDecimal delta) {
        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = SqlHelper.prepareStatement(
                conn, UPDATE_ACCOUNT_BALANCE, delta, bankAccount.getAccount_id(), delta)
        ) {
            return ps.executeUpdate() > 0;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error updating bank account balance", sqle);
        }
    }

    @Override
    public boolean adjustBankAccountBalance(Connection conn, BankAccount bankAccount, BigDecimal delta) {
        try (PreparedStatement ps = SqlHelper.prepareStatement(
                conn, UPDATE_ACCOUNT_BALANCE, delta, bankAccount.getAccount_id(), delta)
        ) {
            return ps.executeUpdate() > 0;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error updating bank account balance", sqle);
        }
    }

    @Override
    public boolean updateBankAccountStatus(BankAccount bankAccount, String status) {
        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = SqlHelper.prepareStatement(conn, UPDATE_ACCOUNT_STATUS, status, bankAccount.getAccount_id())
        ) {
            return ps.executeUpdate() > 0;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error updating bank account status", sqle);
        }
    }

    @Override
    public boolean deleteBankAccountByAccountId(int id) {

        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = SqlHelper.prepareStatement(conn, DELETE_ACCOUNT_BY_ID, id)
        ) {
            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error deleting bank account", sqle);
        }
    }

    @Override
    public String selectAccountTypeByTypeId(int account_type_id) {
        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = SqlHelper.prepareStatement(conn, SELECT_ACCOUNT_TYPE_BY_ID, account_type_id);
            ResultSet rs = ps.executeQuery()
        ) {
            return rs.next() ? rs.getString("type_name") : null;
        } catch (SQLException e) {
            throw new AccountTypeNotFoundException("Account type id does not match", e);
        }
    }

    private BankAccount createBankAccountByResultSet(ResultSet rs) throws SQLException {
        return new BankAccount(
            rs.getInt("account_id"),
            rs.getInt("customer_id"),
            rs.getBigDecimal("balance"),
            rs.getInt("account_type_id"),
            rs.getString("status")
        );
    }
}