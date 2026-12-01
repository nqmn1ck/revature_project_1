package service;

import dao.ActivityLogDao;
import dao.LogFilter;
import exception.DataAccessException;
import model.ActivityLog;

import java.util.ArrayList;
import java.util.List;

class InMemoryActivityLogDao implements ActivityLogDao {
    final List<ActivityLog> logs = new ArrayList<>();
    boolean failOnSave = false;

    @Override
    public ActivityLog save(ActivityLog entry) {
        if (failOnSave) throw new DataAccessException("Mongo is down");
        ActivityLog saved = entry.withId("log-" + (logs.size() + 1));
        logs.add(saved);
        return saved;
    }

    @Override
    public List<ActivityLog> search(LogFilter f) {
        List<ActivityLog> result = new ArrayList<>();
        for (int i = logs.size() - 1; i >= 0; i--) {
            ActivityLog l = logs.get(i);
            if (f.accountId() != null && !f.accountId().equals(l.getAccountId())) continue;
            if (f.employeeId() != null && l.getEmployeeId() != f.employeeId()) continue;
            if (f.actionType() != null && l.getActionType() != f.actionType()) continue;
            if (f.from() != null && l.getTimestamp().isBefore(f.from())) continue;
            if (f.to() != null && l.getTimestamp().isAfter(f.to())) continue;
            result.add(l);
        }
        return result;
    }
}
