import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import dao.util.ConnectionUtil;
import dao.postgres.EmployeeDAOImpl;
import exception.CustomerNotFoundException;
import exception.InsufficientFundsException;
import exception.InvalidStatusException;
import exception.ValidationException;
import model.BankAccount;
import model.Customer;
import model.Employee;
import service.BankAccountService;
import service.BankAccountServiceImpl;
import service.AccountNoteService;
import service.ActivityLogService;
import service.AuthContext;
import service.CustomerService;
import service.CustomerServiceImpl;
import service.EmployeeService;
import service.EmployeeServiceImpl;
import service.OperationResult;
import service.Role;
import model.AccountNote;
import model.NoteCategory;

class BankingServiceTest {

    private static int accountTypeId;

    private BankAccountService bank;
    private CustomerService customers;
    private EmployeeService employees;

    private String suffix;
    private Customer customer;
    private AuthContext customerContext;
    private final AuthContext employeeContext = new AuthContext(1, Role.EMPLOYEE);
    private int a1;   // starts at 100.00
    private int a2;   // starts at 50.00

    // ---------- reference data ----------

    private static boolean hasEnvironmentValue(String name) {
        String value = System.getenv(name);
        return value != null && !value.isBlank();
    }

    @BeforeAll
    static void ensureAccountType() throws SQLException {
        assumeTrue(
                hasEnvironmentValue("CONN_URL")
                        && hasEnvironmentValue("CONN_NAME")
                        && hasEnvironmentValue("CONN_PASS"),
                "Set CONN_URL, CONN_NAME, and CONN_PASS to run PostgreSQL integration tests.");
        try (Connection conn = ConnectionUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT type_id FROM bank.account_types ORDER BY type_id LIMIT 1");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                accountTypeId = rs.getInt(1);
                return;
            }
        }
        try (Connection conn = ConnectionUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO bank.account_types (type_name) VALUES ('Checking') RETURNING type_id");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            accountTypeId = rs.getInt(1);
        }
    }

    // ---------- per-test setup ----------

    @BeforeEach
    void setUp() {
        bank = new BankAccountServiceImpl();
        customers = new CustomerServiceImpl();
        AccountNoteService notes = mock(AccountNoteService.class);
        ActivityLogService logs = mock(ActivityLogService.class);
        when(logs.record(any(), any(), any(), any(), anyString())).thenReturn(true);
        when(notes.addNote(any(), anyInt(), any(), anyString(), any(), any()))
                .thenReturn(new OperationResult<AccountNote>(null, List.of()));
        employees = new EmployeeServiceImpl(new EmployeeDAOImpl(), bank, notes, logs);

        suffix = String.valueOf(System.nanoTime() % 1_000_000_000L);

        customer = new Customer(0, 0, "Test", "Customer", "5551234567",
                "test" + suffix + "@example.com", "cust" + suffix, "password123");
        assertTrue(customers.registerCustomer(customer));
        customerContext = new AuthContext(customer.getCustomer_id(), Role.CUSTOMER);

        bank.openCustomerAccount(customerContext, new BankAccount(0, customer.getCustomer_id(),
                new BigDecimal("100.00"), accountTypeId, "active"));
        bank.openCustomerAccount(customerContext, new BankAccount(0, customer.getCustomer_id(),
                new BigDecimal("50.00"), accountTypeId, "active"));

        List<BankAccount> accounts =
                new ArrayList<>(bank.getCustomerAccountsByCustomerId(customerContext, customer.getCustomer_id()));
        accounts.sort(Comparator.comparingInt(BankAccount::getAccount_id));
        a1 = accounts.get(0).getAccount_id();
        a2 = accounts.get(1).getAccount_id();
    }

    // ---------- helpers ----------

    private void assertBalance(String expected, int accountId) {
        BigDecimal actual = bank.getAccountByAccountId(customerContext, accountId).getBalance();
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                "expected " + expected + " but was " + actual);
    }

    private int logCount(int accountId) {
        return bank.getAccountTransactions(customerContext, accountId).size();
    }

    // ---------- registration and login ----------

    @Nested
    class RegistrationAndLogin {

        @Test
        void registerSetsGeneratedIds() {
            assertTrue(customer.getCustomer_id() > 0);
            assertTrue(customer.getPerson_id() > 0);
        }

        @Test
        void loginWithCorrectCredentials() {
            assertNotNull(customers.selectCustomerByLoginAndPassword("cust" + suffix, "password123"));
        }

        @Test
        void loginWithWrongPasswordReturnsNull() {
            assertNull(customers.selectCustomerByLoginAndPassword("cust" + suffix, "wrongpass1"));
        }

        @Test
        void badEmailRejected() {
            assertThrows(ValidationException.class, () -> customers.registerCustomer(
                    new Customer(0, 0, "A", "B", "5551234567", "not-an-email", "login12345", "password123")));
        }

        @Test
        void shortPhoneRejected() {
            assertThrows(ValidationException.class, () -> customers.registerCustomer(
                    new Customer(0, 0, "A", "B", "123", "a@b.com", "login12345", "password123")));
        }

        @Test
        void shortPasswordRejected() {
            assertThrows(ValidationException.class, () -> customers.registerCustomer(
                    new Customer(0, 0, "A", "B", "5551234567", "a@b.com", "login12345", "short")));
        }
    }

    // ---------- deposit and withdraw ----------

    @Nested
    class DepositAndWithdraw {

        @Test
        void depositUpdatesBalanceAndLogs() {
            bank.deposit(customerContext, a1, new BigDecimal("25.50"));
            assertBalance("125.50", a1);
            assertEquals(1, logCount(a1));
        }

        @Test
        void withdrawUpdatesBalanceAndLogs() {
            bank.withdraw(customerContext, a1, new BigDecimal("30.00"));
            assertBalance("70.00", a1);
            assertEquals(1, logCount(a1));
        }

        @Test
        void negativeDepositRejected() {
            assertThrows(ValidationException.class, () -> bank.deposit(customerContext, a1, new BigDecimal("-5")));
            assertBalance("100.00", a1);
        }

        @Test
        void zeroWithdrawRejected() {
            assertThrows(ValidationException.class, () -> bank.withdraw(customerContext, a1, BigDecimal.ZERO));
        }

        @Test
        void nullAmountRejected() {
            assertThrows(ValidationException.class, () -> bank.deposit(customerContext, a1, null));
        }

        @Test
        void overdrawRejectedAndChangesNothing() {
            assertThrows(InsufficientFundsException.class,
                    () -> bank.withdraw(customerContext, a1, new BigDecimal("1000.00")));
            assertBalance("100.00", a1);
            assertEquals(0, logCount(a1));
        }

        @Test
        void frozenAccountRejectsDeposit() {
            bank.changeAccountStatus(employeeContext, a1, "frozen");
            assertThrows(InvalidStatusException.class,
                    () -> bank.deposit(customerContext, a1, new BigDecimal("5.00")));
            assertBalance("100.00", a1);
        }
    }

    // ---------- transfers ----------

    @Nested
    class Transfers {

        @Test
        void successfulTransferMovesMoneyAndLogsBothSides() {
            assertTrue(bank.transfer(customerContext, a1, a2, new BigDecimal("40.00")));
            assertBalance("60.00", a1);
            assertBalance("90.00", a2);
            assertEquals(1, logCount(a1));
            assertEquals(1, logCount(a2));
        }

        @Test
        void reverseDirectionTransferWorks() {
            // a2 has the higher id, so this exercises the other lock-ordering branch.
            assertTrue(bank.transfer(customerContext, a2, a1, new BigDecimal("10.00")));
            assertBalance("110.00", a1);
            assertBalance("40.00", a2);
        }

        @Test
        void insufficientFundsChangesNothing() {
            assertThrows(InsufficientFundsException.class,
                    () -> bank.transfer(customerContext, a1, a2, new BigDecimal("9999.00")));
            assertBalance("100.00", a1);
            assertBalance("50.00", a2);
            assertEquals(0, logCount(a1));
            assertEquals(0, logCount(a2));
        }

        @Test
        void sameAccountRejected() {
            assertThrows(ValidationException.class,
                    () -> bank.transfer(customerContext, a1, a1, new BigDecimal("1.00")));
        }

        @Test
        void negativeAmountRejected() {
            assertThrows(ValidationException.class,
                    () -> bank.transfer(customerContext, a1, a2, new BigDecimal("-1.00")));
            assertBalance("100.00", a1);
            assertBalance("50.00", a2);
        }

        @Test
        void tooManyDecimalPlacesRejected() {
            assertThrows(ValidationException.class,
                    () -> bank.transfer(customerContext, a1, a2, new BigDecimal("1.23456")));
        }

        @Test
        void transferIntoFrozenAccountRejected() {
            bank.changeAccountStatus(employeeContext, a2, "frozen");
            assertThrows(InvalidStatusException.class,
                    () -> bank.transfer(customerContext, a1, a2, new BigDecimal("5.00")));
            assertBalance("100.00", a1);
            assertBalance("50.00", a2);
            assertEquals(0, logCount(a1));
        }

        @Test
        void depositWorksAfterUnfreeze() {
            bank.changeAccountStatus(employeeContext, a2, "frozen");
            bank.changeAccountStatus(employeeContext, a2, "active");
            bank.deposit(customerContext, a2, new BigDecimal("5.00"));
            assertBalance("55.00", a2);
        }
    }

    // ---------- employee ----------

    @Nested
    class EmployeeActions {

        @Test
        void employeeTransferRecordsEmployeeId() {
            Employee emp = new Employee(0, 0, "Test", "Employee", "5557654321",
                    "emp" + suffix + "@example.com", "emp" + suffix, "password123");
            assertTrue(employees.registerEmployee(emp));
            assertTrue(emp.getEmployee_id() > 0);

            AuthContext empContext = new AuthContext(emp.getEmployee_id(), Role.EMPLOYEE);
            assertTrue(employees.transferFunds(empContext, a1, a2, new BigDecimal("5.00"), "Test wire transfer")
                    .value());

            assertTrue(bank.getAccountTransactions(customerContext, a1).stream()
                    .anyMatch(t -> t.getInitiated_by_employee_id() == emp.getEmployee_id()));
        }

        @Test
        void customerTransferLeavesEmployeeIdEmpty() {
            bank.transfer(customerContext, a1, a2, new BigDecimal("5.00"));
            assertTrue(bank.getAccountTransactions(customerContext, a1).stream()
                    .allMatch(t -> t.getInitiated_by_employee_id() == 0));
        }
    }

    // ---------- customer profile ----------

    @Nested
    class CustomerProfile {

        @Test
        void updatePersistsChanges() {
            Customer edit = customers.getCustomer(customerContext, customer.getCustomer_id());
            edit.setFirst_name("Updated");
            customers.updateCustomer(customerContext, customer.getCustomer_id(), edit);
            assertEquals("Updated", customers.getCustomer(customerContext, customer.getCustomer_id()).getFirst_name());
        }

        @Test
        void updateIgnoresIdOnObject() {
            Customer other = new Customer(0, 0, "Other", "Person", "5559876543",
                    "other" + suffix + "@example.com", "othr" + suffix, "password123");
            assertTrue(customers.registerCustomer(other));

            Customer edit = customers.getCustomer(customerContext, customer.getCustomer_id());
            edit.setFirst_name("Changed");
            edit.setCustomer_id(other.getCustomer_id());   // object points at someone else

            customers.updateCustomer(customerContext, customer.getCustomer_id(), edit);

            assertEquals("Changed", customers.getCustomer(customerContext, customer.getCustomer_id()).getFirst_name());
            assertEquals("Other", customers.getCustomer(
                    new AuthContext(other.getCustomer_id(), Role.CUSTOMER), other.getCustomer_id()).getFirst_name());
        }

        @Test
        void updateMissingCustomerThrows() {
            Customer edit = customers.getCustomer(customerContext, customer.getCustomer_id());
            assertThrows(CustomerNotFoundException.class,
                    () -> customers.updateCustomer(new AuthContext(999, Role.CUSTOMER), 999, edit));
        }

        // Uncomment once deleteCustomer exists on CustomerService.
        // @Test
        // void deleteBlockedWhileAccountsExist() {
        //     assertThrows(ValidationException.class,
        //             () -> customers.deleteCustomer(customer.getCustomer_id()));
        // }
    }
}