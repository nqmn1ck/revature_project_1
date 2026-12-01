package service;

import dao.ActivityLogDao;
import dao.LogFilter;
import exception.DataAccessException;
import exception.ValidationException;
import model.ActionType;
import model.ActivityLog;

import java.time.Instant;
import java.util.List;
import java.util.logging.Logger;

public class ActivityLogService {

    public static final String LOG_WARNING =
            "The action succeeded, but its audit-log entry could not be saved. Please tell an administrator.";
    private static final Logger LOG = Logger.getLogger(ActivityLogService.class.getName());

    private final ActivityLogDao logDao;

    public ActivityLogService(ActivityLogDao logDao) {
        this.logDao = logDao;
    }

    /**
     * Writes an audit entry. NEVER throws: an audit failure must not undo or block the
     * action it describes. Returns false so the caller can warn the employee.
     */
    public boolean record(int employeeId, ActionType type, Integer accountId, Integer customerId, String details) {
        try {
            logDao.save(new ActivityLog(null, employeeId, type, accountId, customerId, Instant.now(), details));
            return true;
        } catch (DataAccessException e) {
            LOG.severe("Audit log write failed (" + type + ", employee " + employeeId + "): " + e.getMessage());
            return false;
        }
    }

    /** Call after an employee looks up a customer's accounts (US-35). */
    public boolean recordCustomerAccountView(AuthContext ctx, int customerId) {
        Permissions.requireEmployee(ctx);
        return record(ctx.userId(), ActionType.VIEW_CUSTOMER_ACCOUNTS, null, customerId,
                "Viewed accounts for customer " + customerId);
    }

    /** All log entries for one account, newest first (US-36). */
    public List<ActivityLog> getLogsForAccount(AuthContext ctx, int accountId) {
        return searchLogs(ctx, LogFilter.forAccount(accountId));
    }

    /** Filter by employee, action type and/or date range (US-37). */
    public List<ActivityLog> searchLogs(AuthContext ctx, LogFilter filter) {
        Permissions.requireEmployee(ctx);
        if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
            throw new ValidationException("The start date must be before the end date.");
        }
        return logDao.search(filter);
    }
}
