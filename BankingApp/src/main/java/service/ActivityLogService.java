package service;
import java.util.List;

import dao.LogFilter;
import model.ActionType;
import model.ActivityLog;
public interface ActivityLogService {
    boolean record(int employeeId, ActionType type, Integer accountId, Integer customerId, String details);
    boolean recordCustomerAccountView(AuthContext ctx, int customerId);
    List<ActivityLog> getLogsForAccount(AuthContext ctx, int accountId);
    List<ActivityLog> searchLogs(AuthContext ctx, LogFilter filter);

}
