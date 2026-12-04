package service;

import java.time.Instant;
import java.util.List;
import java.util.logging.Logger;

import dao.ActivityLogDAO;
import dao.LogFilter;
import dao.mongo.config.MongoDaoFactory;
import exception.DataAccessException;
import exception.ValidationException;
import model.ActionType;
import model.ActivityLog;


public class ActivityLogServiceImpl implements ActivityLogService {
    
    private static final Logger LOG = Logger.getLogger(ActivityLogService.class.getName());

    private final ActivityLogDAO activityLogDAO;

    public ActivityLogServiceImpl() {
        this(MongoDaoFactory.getInstance().activityLogDao());
    }

    public ActivityLogServiceImpl(ActivityLogDAO activityLogDAO) {
        this.activityLogDAO = activityLogDAO;
    }

    @Override
    public boolean record(AuthContext ctx, ActionType type, Integer accountId, Integer customerId, String details) {
        Permissions.requireEmployee(ctx);
        try {
            activityLogDAO.save(new ActivityLog(
                    null, ctx.userId(), type, accountId, customerId, Instant.now(), details));
            return true;
        } catch (DataAccessException e) {
            LOG.severe("Audit log write failed (" + type + ", employee " + ctx.userId() + "): " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean recordCustomerAccountView(AuthContext ctx, int customerId) {
        Permissions.requireEmployee(ctx);
        return record(ctx, ActionType.VIEW_CUSTOMER_ACCOUNTS, null, customerId,
                "Viewed accounts for customer " + customerId);
    }

    @Override
    public List<ActivityLog> getLogsForAccount(AuthContext ctx, int accountId) {
        return searchLogs(ctx, LogFilter.forAccount(accountId));
    }

    @Override
    public List<ActivityLog> searchLogs(AuthContext ctx, LogFilter filter) {
        Permissions.requireEmployee(ctx);
        if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
            throw new ValidationException("The start date must be before the end date.");
        }
        return activityLogDAO.search(filter);
    }







    

    
    
}
