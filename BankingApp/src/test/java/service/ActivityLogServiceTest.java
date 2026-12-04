package service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dao.LogFilter;
import exception.ValidationException;
import exception.UnauthorizedException;
import model.ActionType;
import model.ActivityLog;

class ActivityLogServiceTest {

    private static final AuthContext EMPLOYEE = new AuthContext(12, Role.EMPLOYEE);

    private InMemoryActivityLogDao logDao;
    private ActivityLogService service;

    @BeforeEach
    void setUp() {
        logDao = new InMemoryActivityLogDao();
        service = new ActivityLogServiceImpl(logDao);
    }

    @Test
    void customerCannotWriteEmployeeAuditEvents() {
        assertThrows(UnauthorizedException.class, () -> service.record(
                new AuthContext(3, Role.CUSTOMER), ActionType.FREEZE_ACCOUNT, 31, null, "Fake log"));
        assertTrue(logDao.logs.isEmpty());
    }

    @Test
    void recordPersistsLogWithTimestampAndReturnsTrue() {
        Instant before = Instant.now();

        assertTrue(service.record(EMPLOYEE, ActionType.FREEZE_ACCOUNT, 31, null, "Frozen"));

        ActivityLog log = logDao.logs.get(0);
        assertEquals("log-1", log.getId());
        assertEquals(EMPLOYEE.userId(), log.getEmployeeId());
        assertEquals(ActionType.FREEZE_ACCOUNT, log.getActionType());
        assertEquals(31, log.getAccountId());
        assertNull(log.getCustomerId());
        assertEquals("Frozen", log.getDetails());
        assertFalse(log.getTimestamp().isBefore(before));
    }

    @Test
    void recordReturnsFalseWhenDaoCannotSave() {
        logDao.failOnSave = true;

        assertFalse(service.record(EMPLOYEE, ActionType.CREATE_NOTE, 31, null, "Note added"));
        assertTrue(logDao.logs.isEmpty());
    }

    @Test
    void customerAccountViewRequiresEmployeeAndRecordsCustomer() {
        assertTrue(service.recordCustomerAccountView(EMPLOYEE, 55));

        ActivityLog log = logDao.logs.get(0);
        assertEquals(ActionType.VIEW_CUSTOMER_ACCOUNTS, log.getActionType());
        assertNull(log.getAccountId());
        assertEquals(55, log.getCustomerId());
        assertEquals("Viewed accounts for customer 55", log.getDetails());
        assertThrows(UnauthorizedException.class, () -> service.recordCustomerAccountView(
                new AuthContext(3, Role.CUSTOMER), 55));
    }

    @Test
    void searchesLogsAndRejectsReversedDateRange() {
        service.record(EMPLOYEE, ActionType.FREEZE_ACCOUNT, 31, null, "Frozen");
        service.record(EMPLOYEE, ActionType.UNFREEZE_ACCOUNT, 31, null, "Unfrozen");
        service.record(EMPLOYEE, ActionType.CREATE_NOTE, 32, null, "Note");

        assertEquals(2, service.getLogsForAccount(EMPLOYEE, 31).size());
        assertEquals(1, service.searchLogs(EMPLOYEE,
                new LogFilter(31, EMPLOYEE.userId(), ActionType.FREEZE_ACCOUNT, null, null)).size());
        assertThrows(ValidationException.class, () -> service.searchLogs(EMPLOYEE,
                new LogFilter(null, null, null,
                        Instant.parse("2025-01-02T00:00:00Z"),
                        Instant.parse("2025-01-01T00:00:00Z"))));
        assertThrows(UnauthorizedException.class, () -> service.getLogsForAccount(
                new AuthContext(3, Role.CUSTOMER), 31));
    }
}
