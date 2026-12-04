package service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

import dao.BankAccountDAO;
import dao.TransactionDAO;
import dao.postgres.BankAccountDAOImpl;
import dao.postgres.TransactionDAOImpl;
import dao.util.ConnectionUtil;
import exception.AccountNotFoundException;
import exception.AccountTypeNotFoundException;
import exception.DataAccessException;
import exception.InsufficientFundsException;
import exception.InvalidStatusException;
import exception.UnauthorizedException;
import exception.ValidationException;
import model.BankAccount;
import model.Transaction;

public class BankAccountServiceImpl implements BankAccountService {

    private static final DateTimeFormatter TIMESTAMP_FORMAT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final Set<String> VALID_STATUSES = Set.of("active", "frozen", "closed");

    private final BankAccountDAO bankAccountDAO;
    private final TransactionDAO transactionDAO;

    public BankAccountServiceImpl(BankAccountDAO bankAccountDAO, TransactionDAO transactionDAO) {
        this.bankAccountDAO = bankAccountDAO;
        this.transactionDAO = transactionDAO;
    }

    public BankAccountServiceImpl() {
        this(new BankAccountDAOImpl(), new TransactionDAOImpl());
    }

    @Override
    public boolean openCustomerAccount(AuthContext ctx, BankAccount account) {
        Permissions.requireCustomer(ctx);
        if (account == null) {
            throw new ValidationException("Account must not be null");
        }
        if (account.getCustomer_id() != ctx.userId()) {
            throw new UnauthorizedException("Customers may only open accounts for themselves.");
        }
        if (account.getBalance() == null || account.getBalance().signum() < 0) {
            throw new ValidationException("Opening balance must not be negative");
        }
        return bankAccountDAO.insertIntoBankAccounts(account);
    }

    @Override
    public List<BankAccount> getCustomerAccountsByCustomerId(AuthContext ctx, int customerId) {
        Permissions.requireAccountAccess(ctx, customerId);
        return bankAccountDAO.selectBankAccountsByCustomerId(customerId);
    }

    @Override
    public BankAccount getAccountByAccountId(AuthContext ctx, int accountId) {
        Permissions.requireAuthenticated(ctx);
        BankAccount account = bankAccountDAO.selectBankAccountByAccountId(accountId);
        if (account == null) {
            throw new AccountNotFoundException("Bank account not found: " + accountId);
        }
        Permissions.requireAccountAccess(ctx, account.getCustomer_id());
        return account;
    }

    @Override
    public void closeCustomerAccount(AuthContext ctx, int accountId) {
        Permissions.requireCustomer(ctx);
        BankAccount account = getAccountByAccountId(ctx, accountId);
        bankAccountDAO.updateBankAccountStatus(account, "closed");
    }

    @Override
    public void changeAccountStatus(AuthContext ctx, int accountId, String status) {
        Permissions.requireEmployee(ctx);
        if (status == null || !VALID_STATUSES.contains(status.toLowerCase())) {
            throw new ValidationException("Status must be one of " + VALID_STATUSES);
        }
        BankAccount account = getAccountByAccountId(ctx, accountId);
        bankAccountDAO.updateBankAccountStatus(account, status.toLowerCase());
    }

    @Override
    public void deposit(AuthContext ctx, int accountId, BigDecimal amount) {
        Permissions.requireCustomer(ctx);
        requirePositive(amount);
        validateAccount(getAccountByAccountId(ctx, accountId));
        applyAndLog(accountId, amount, "deposit");
    }

    @Override
    public void withdraw(AuthContext ctx, int accountId, BigDecimal amount) {
        Permissions.requireCustomer(ctx);
        requirePositive(amount);
        validateAccount(getAccountByAccountId(ctx, accountId));
        applyAndLog(accountId, amount.negate(), "withdrawal");
    }

    @Override
    public boolean transferForEmployee(AuthContext ctx, int fromAccountId, int toAccountId, BigDecimal amount) {
        Permissions.requireEmployee(ctx);
        return transferBetweenAccounts(ctx, fromAccountId, toAccountId, amount, ctx.userId());
    }

    @Override
    public boolean transfer(AuthContext ctx, int fromAccountId, int toAccountId, BigDecimal amount) {
        Permissions.requireCustomer(ctx);
        return transferBetweenAccounts(ctx, fromAccountId, toAccountId, amount, 0);
    }

    private boolean transferBetweenAccounts(AuthContext ctx, int fromAccountId, int toAccountId,
                                            BigDecimal amount, int employeeId) {
        validateTransfer(ctx, fromAccountId, toAccountId, amount);

        try (Connection conn = ConnectionUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Touch the lower account id first so opposite transfers can't deadlock.
                if (fromAccountId < toAccountId) {
                    debit(conn, fromAccountId, amount);
                    credit(conn, toAccountId, amount);
                } else {
                    credit(conn, toAccountId, amount);
                    debit(conn, fromAccountId, amount);
                }

                // Read on conn so the balances include the uncommitted updates.
                BigDecimal fromNewBalance = loadOnConn(conn, fromAccountId).getBalance();
                BigDecimal toNewBalance = loadOnConn(conn, toAccountId).getBalance();
                String now = LocalDateTime.now().format(TIMESTAMP_FORMAT);

                transactionDAO.insertIntoTransactionsByAccountId(
                    conn,
                    new Transaction(0, fromAccountId, employeeId, amount.negate(), now, "transfer_out", fromNewBalance),
                    fromAccountId);
                transactionDAO.insertIntoTransactionsByAccountId(
                    conn,
                    new Transaction(0, toAccountId, employeeId, amount, now, "transfer_in", toNewBalance),
                    toAccountId);

                conn.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to process transfer", e);
        }
    }

    @Override
    public List<Transaction> getAccountTransactions(AuthContext ctx, int accountId) {
        getAccountByAccountId(ctx, accountId);
        return transactionDAO.selectAllTransactionsByAccountId(accountId);
    }

    @Override
    public String getAccountTypeByTypeId(AuthContext ctx, int accountTypeId) {
        Permissions.requireAuthenticated(ctx);
        String accountType = bankAccountDAO.selectAccountTypeByTypeId(accountTypeId);
        if (accountType == null) { throw new AccountTypeNotFoundException("Account type not found: " + accountTypeId); }
        return accountType;
    }

    private void applyAndLog(int accountId, BigDecimal delta, String type) {
        try (Connection conn = ConnectionUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                BankAccount account = loadOnConn(conn, accountId);
                if (!bankAccountDAO.adjustBankAccountBalance(conn, account, delta)) {
                    throw new InsufficientFundsException("Insufficient funds for " + type + ".");
                }
                BigDecimal newBalance = loadOnConn(conn, accountId).getBalance();
                String now = LocalDateTime.now().format(TIMESTAMP_FORMAT);
                transactionDAO.insertIntoTransactionsByAccountId(
                    conn,
                    new Transaction(0, accountId, 0, delta, now, type, newBalance),
                    accountId);
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to process " + type, e);
        }
    }

    private void debit(Connection conn, int accountId, BigDecimal amount) {
        BankAccount account = loadOnConn(conn, accountId);
        if (!bankAccountDAO.adjustBankAccountBalance(conn, account, amount.negate())) {
            throw new InsufficientFundsException("Insufficient funds for account " + accountId);
        }
    }

    private void credit(Connection conn, int accountId, BigDecimal amount) {
        BankAccount account = loadOnConn(conn, accountId);
        if (!bankAccountDAO.adjustBankAccountBalance(conn, account, amount)) {
            throw new AccountNotFoundException("Failed to credit account " + accountId);
        }
    }

    private BankAccount loadOnConn(Connection conn, int accountId) {
        BankAccount account = bankAccountDAO.selectBankAccountByAccountId(conn, accountId);
        if (account == null) {
            throw new AccountNotFoundException("Bank account not found: " + accountId);
        }
        return account;
    }

    private void validateTransfer(AuthContext ctx, int fromId, int toId, BigDecimal amount) {
        requirePositive(amount);
        if (fromId == toId) {
            throw new ValidationException("Cannot transfer to the same account");
        }
        if (amount.scale() > 4) {
            throw new ValidationException("Amount has too many decimal places");
        }

        BankAccount from = bankAccountDAO.selectBankAccountByAccountId(fromId);
        if (from == null) {
            throw new AccountNotFoundException("Bank account not found: " + fromId);
        }
        Permissions.requireAccountAccess(ctx, from.getCustomer_id());

        BankAccount to = bankAccountDAO.selectBankAccountByAccountId(toId);
        if (to == null) {
            throw new AccountNotFoundException("Bank account not found: " + toId);
        }
        validateAccount(from);
        validateAccount(to);

        if (from.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient funds for account " + fromId);
        }
    }

    private void validateAccount(BankAccount account) {
        if (account == null) {
            throw new AccountNotFoundException("Bank account not found.");
        }
        if (!"active".equalsIgnoreCase(account.getStatus())) {
            throw new InvalidStatusException("Account is not active.");
        }
    }

    private void requirePositive(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new ValidationException("Amount must be greater than zero");
        }
    }
}