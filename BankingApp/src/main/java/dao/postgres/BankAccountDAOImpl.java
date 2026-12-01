package dao.postgres;

import dao.BankAccountDAO;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import dao.util.ConnectionUtil;
import model.BankAccount;

public class BankAccountDAOImpl implements BankAccountDAO {

    private static final String SELECT_ACCOUNT_BY_ID = """
        SELECT * FROM bank.bank_accounts WHERE account_id = ?
    """;

    private static final String SELECT_ALL_ACCOUNTS = """
        SELECT * FROM bank.bank_accounts
    """;
    
    private static final String INSERT_ACCOUNT_BY_ID = """
        INSERT INTO bank.bank_accounts VALUES(NULL,?,?,?,?)
    """;
    
    private static final String UPDATE_ACCOUNT_STATUS= """
        UPDATE bank.bank_accounts SET status=? WHERE account_id=?
    """;

    private static final String UPDATE_ACCOUNT_BALANCE = """
    UPDATE bank.bank_accounts SET balance=? WHERE account_id=?
    """;

    private static final String DELETE_ACCOUNT_BY_ID = """
        DELETE FROM bank.bank_accounts WHERE account_id=?
    """;

    @Override    
    public BankAccount selectBankAccountById(int id) {
        BankAccount account = null;

        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = conn.prepareStatement(SELECT_ACCOUNT_BY_ID);
        ) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    account = createBankAccountByResultSet(rs);
                }
            }
        } catch (SQLException sqle) {
            sqle.printStackTrace();
        }

        return account;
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
        } catch (SQLException sqle) {
            sqle.printStackTrace();
        }

        return bankAccounts;
    }

    @Override    
    public Boolean insertIntoBankAccounts(BankAccount bankAccount) {

        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = conn.prepareStatement(INSERT_ACCOUNT_BY_ID)
        ) {
            ps.setInt(1, bankAccount.getCustomer_id());
            ps.setBigDecimal(2, bankAccount.getBalance());
            ps.setInt(3, bankAccount.getAccount_type_id());
            ps.setString(4, bankAccount.getStatus());
            ps.setInt(5, bankAccount.getCustomer_id());

            ps.executeUpdate();
        } catch (SQLException sqle) {
            sqle.printStackTrace();
            return false;
        }

        return true;
    }

    @Override
    public Boolean updateBankAccountBalance(BankAccount bankAccount, BigDecimal newBalance) {

        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = conn.prepareStatement(UPDATE_ACCOUNT_BALANCE)
        ) {
            ps.setBigDecimal(1, newBalance);
            ps.setInt(2, bankAccount.getAccount_id());

            ps.executeUpdate();
        } catch (SQLException sqle) {
            sqle.printStackTrace();
            return false;
        }

        return true;
    }

    @Override
    public Boolean updateBankAccountStatus(BankAccount bankAccount, String status) {

        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = conn.prepareStatement(UPDATE_ACCOUNT_STATUS)
        ) {
            ps.setString(1, status);
            ps.setInt(2, bankAccount.getAccount_id());

            ps.executeUpdate();
        } catch (SQLException sqle) {
            sqle.printStackTrace();
            return false;
        }

        return true;
    }

    @Override
    public Boolean deleteBankAccountByAccountId(int id) {

        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = conn.prepareStatement(DELETE_ACCOUNT_BY_ID)
        ) {
            ps.setInt(1, id);

            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException sqle) {
            sqle.printStackTrace();
            return false;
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