package service;
import java.util.List;

import dao.LogFilter;
import model.ActionType;
import model.ActivityLog;
public interface ActivityLogService {
    public static final String LOG_WARNING =
            "The action succeeded, but its audit-log entry could not be saved. Please tell an administrator.";

    boolean record(AuthContext ctx, ActionType type, Integer accountId, Integer customerId, String details);
    boolean recordCustomerAccountView(AuthContext ctx, int customerId);
    List<ActivityLog> getLogsForAccount(AuthContext ctx, int accountId);
    List<ActivityLog> searchLogs(AuthContext ctx, LogFilter filter);

}
