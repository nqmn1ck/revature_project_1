package service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import dao.BankAccountDAO;
import dao.TransactionDAO;
import dao.util.ConnectionUtil;
import exception.AccountNotFoundException;
import exception.InsufficientFundsException;
import exception.InvalidStatusException;
import exception.ValidationException;
import model.BankAccount;
import model.Transaction;

@ExtendWith(MockitoExtension.class)
class BankAccountServiceTest {

    private static final AuthContext CUSTOMER = new AuthContext(1, Role.CUSTOMER);
    private static final AuthContext OTHER_CUSTOMER = new AuthContext(2, Role.CUSTOMER);
    private static final AuthContext EMPLOYEE = new AuthContext(7, Role.EMPLOYEE);

    @Mock BankAccountDAO accountDAO;
    @Mock TransactionDAO transactionDAO;
    @Mock Connection conn;

    private MockedStatic<ConnectionUtil> connectionUtil;
    private BankAccountServiceImpl service;

    @BeforeEach
    void setUp() throws SQLException {
        connectionUtil = mockStatic(ConnectionUtil.class);
        connectionUtil.when(ConnectionUtil::getConnection).thenReturn(conn);
        service = new BankAccountServiceImpl(accountDAO, transactionDAO);
    }

    @AfterEach
    void tearDown() {
        connectionUtil.close();   // static mocks must be closed
    }

    private BankAccount account(int id, String balance, String status) {
        return new BankAccount(id, 1, new BigDecimal(balance), 1, status);
    }

    private BankAccount withId(int id) {
        return argThat(a -> a != null && a.getAccount_id() == id);
    }

    /** Stubs the reads and a successful balance update for an account. */
    private void stubActive(int id, String balance) {
        BankAccount acct = account(id, balance, "active");
        lenient().when(accountDAO.selectBankAccountByAccountId(id)).thenReturn(acct);
        lenient().when(accountDAO.selectBankAccountByAccountId(conn, id)).thenReturn(acct);
    }

    @Test
    void depositCommitsAndLogs() throws SQLException {
        stubActive(1, "100.00");
        when(accountDAO.adjustBankAccountBalance(eq(conn), any(), any())).thenReturn(true);

        service.deposit(CUSTOMER, 1, new BigDecimal("25.00"));

        verify(conn).setAutoCommit(false);
        verify(accountDAO).adjustBankAccountBalance(eq(conn), withId(1), eq(new BigDecimal("25.00")));
        verify(transactionDAO).insertIntoTransactionsByAccountId(eq(conn), any(Transaction.class), eq(1));
        verify(conn).commit();
        verify(conn, never()).rollback();
    }

    @Test
    void withdrawNegatesTheDelta() {
        stubActive(1, "100.00");
        when(accountDAO.adjustBankAccountBalance(eq(conn), any(), any())).thenReturn(true);

        service.withdraw(CUSTOMER, 1, new BigDecimal("30.00"));

        verify(accountDAO).adjustBankAccountBalance(eq(conn), withId(1), eq(new BigDecimal("-30.00")));
    }

    @Test
    void overdrawRollsBackAndSkipsLog() throws SQLException {
        stubActive(1, "10.00");
        when(accountDAO.adjustBankAccountBalance(eq(conn), any(), any())).thenReturn(false);

        assertThrows(InsufficientFundsException.class,
                () -> service.withdraw(CUSTOMER, 1, new BigDecimal("50.00")));

        verify(conn).rollback();
        verify(conn, never()).commit();
        verifyNoInteractions(transactionDAO);
    }

    @Test
    void invalidAmountNeverTouchesTheDao() {
        assertThrows(ValidationException.class, () -> service.deposit(CUSTOMER, 1, new BigDecimal("-5")));
        assertThrows(ValidationException.class, () -> service.withdraw(CUSTOMER, 1, BigDecimal.ZERO));
        assertThrows(ValidationException.class, () -> service.deposit(CUSTOMER, 1, null));
        verifyNoInteractions(accountDAO, transactionDAO);
    }

    @Test
    void frozenAccountRejectsDeposit() {
        when(accountDAO.selectBankAccountByAccountId(1)).thenReturn(account(1, "100.00", "frozen"));

        assertThrows(InvalidStatusException.class, () -> service.deposit(CUSTOMER, 1, BigDecimal.TEN));
        verify(accountDAO, never()).adjustBankAccountBalance(any(Connection.class), any(), any());
    }

    @Test
    void missingAccountRejected() {
        when(accountDAO.selectBankAccountByAccountId(99)).thenReturn(null);
        assertThrows(AccountNotFoundException.class, () -> service.deposit(CUSTOMER, 99, BigDecimal.TEN));
    }

    @Test
    void transferDebitsCreditsLogsBothSidesAndCommits() throws SQLException {
        stubActive(1, "100.00");
        stubActive(2, "50.00");
        when(accountDAO.adjustBankAccountBalance(eq(conn), any(), any())).thenReturn(true);

        assertTrue(service.transfer(CUSTOMER, 1, 2, new BigDecimal("40.00")));

        verify(accountDAO).adjustBankAccountBalance(eq(conn), withId(1), eq(new BigDecimal("-40.00")));
        verify(accountDAO).adjustBankAccountBalance(eq(conn), withId(2), eq(new BigDecimal("40.00")));
        verify(transactionDAO, times(2))
                .insertIntoTransactionsByAccountId(eq(conn), any(Transaction.class), anyInt());
        verify(conn).commit();
    }

    @Test
    void transferTouchesLowerAccountIdFirst() {
        stubActive(1, "100.00");
        stubActive(2, "50.00");
        when(accountDAO.adjustBankAccountBalance(eq(conn), any(), any())).thenReturn(true);

        // from = 2, to = 1: account 1 (the credit) must be updated first.
        service.transfer(CUSTOMER, 2, 1, new BigDecimal("10.00"));

        InOrder order = inOrder(accountDAO);
        order.verify(accountDAO).adjustBankAccountBalance(eq(conn), withId(1), any());
        order.verify(accountDAO).adjustBankAccountBalance(eq(conn), withId(2), any());
    }

    @Test
    void transferFailureOnCreditRollsBackWithoutLogging() throws SQLException {
        stubActive(1, "100.00");
        stubActive(2, "50.00");
        when(accountDAO.adjustBankAccountBalance(eq(conn), withId(1), any())).thenReturn(true);
        when(accountDAO.adjustBankAccountBalance(eq(conn), withId(2), any())).thenReturn(false);

        assertThrows(AccountNotFoundException.class,
                () -> service.transfer(CUSTOMER, 1, 2, new BigDecimal("10.00")));

        verify(conn).rollback();
        verify(conn, never()).commit();
        verifyNoInteractions(transactionDAO);
    }

    @Test
    void transferInsufficientFundsPreCheck() {
        stubActive(1, "5.00");
        stubActive(2, "50.00");

        assertThrows(InsufficientFundsException.class,
                () -> service.transfer(CUSTOMER, 1, 2, new BigDecimal("40.00")));
        verify(accountDAO, never()).adjustBankAccountBalance(any(Connection.class), any(), any());
    }

    @Test
    void transferValidationRules() {
        assertThrows(ValidationException.class,
                () -> service.transfer(CUSTOMER, 1, 1, BigDecimal.TEN));
        assertThrows(ValidationException.class,
                () -> service.transfer(CUSTOMER, 1, 2, new BigDecimal("-1")));
        assertThrows(ValidationException.class,
                () -> service.transfer(CUSTOMER, 1, 2, new BigDecimal("1.23456")));
    }

    @Test
    void logFailureRollsBackTheBalanceChanges() throws SQLException {
        stubActive(1, "100.00");
        stubActive(2, "50.00");
        when(accountDAO.adjustBankAccountBalance(eq(conn), any(), any())).thenReturn(true);
        doThrow(new exception.DataAccessException("boom", null))
                .when(transactionDAO).insertIntoTransactionsByAccountId(eq(conn), any(), anyInt());

        assertThrows(exception.DataAccessException.class,
                () -> service.transfer(CUSTOMER, 1, 2, new BigDecimal("10.00")));

        verify(conn).rollback();
        verify(conn, never()).commit();
    }

    @Test
    void customerCannotAccessAnotherCustomersAccountsOrChangeStatus() {
        when(accountDAO.selectBankAccountByAccountId(1)).thenReturn(account(1, "100.00", "active"));

        assertThrows(exception.UnauthorizedException.class,
                () -> service.getAccountByAccountId(OTHER_CUSTOMER, 1));
        assertThrows(exception.UnauthorizedException.class,
                () -> service.deposit(OTHER_CUSTOMER, 1, BigDecimal.TEN));
        assertThrows(exception.UnauthorizedException.class,
                () -> service.changeAccountStatus(CUSTOMER, 1, "frozen"));
        verifyNoInteractions(transactionDAO);
    }

    @Test
    void unauthenticatedAccountLookupFailsBeforeDaoAccess() {
        assertThrows(exception.UnauthorizedException.class,
                () -> service.getAccountByAccountId(null, 1));
        verifyNoInteractions(accountDAO);
    }

    @Test
    void customerCanOnlyOpenAnAccountForThemself() {
        BankAccount anotherCustomersAccount =
                new BankAccount(0, 2, BigDecimal.ZERO, 1, "active");

        assertThrows(exception.UnauthorizedException.class,
                () -> service.openCustomerAccount(CUSTOMER, anotherCustomersAccount));
        assertThrows(exception.UnauthorizedException.class,
                () -> service.openCustomerAccount(EMPLOYEE, anotherCustomersAccount));
        verifyNoInteractions(accountDAO);
    }
}