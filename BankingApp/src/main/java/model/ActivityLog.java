package model;

import java.time.Instant;

public class ActivityLog {
    private final String id;          // null until saved
    private final int employeeId;
    private final ActionType actionType;
    private final Integer accountId;  // affected account (optional)
    private final Integer customerId; // affected customer (optional)
    private final Instant timestamp;
    private final String details;

    public ActivityLog(String id, int employeeId, ActionType actionType, Integer accountId,
                       Integer customerId, Instant timestamp, String details) {
        this.id = id;
        this.employeeId = employeeId;
        this.actionType = actionType;
        this.accountId = accountId;
        this.customerId = customerId;
        this.timestamp = timestamp;
        this.details = details;
    }

    public ActivityLog withId(String newId) {
        return new ActivityLog(newId, employeeId, actionType, accountId, customerId, timestamp, details);
    }

    public String getId() { return id; }
    public int getEmployeeId() { return employeeId; }
    public ActionType getActionType() { return actionType; }
    public Integer getAccountId() { return accountId; }
    public Integer getCustomerId() { return customerId; }
    public Instant getTimestamp() { return timestamp; }
    public String getDetails() { return details; }

    @Override
    public String toString() {
        return "[" + timestamp + "] employee " + employeeId + " | " + actionType
                + (accountId != null ? " | acct " + accountId : "")
                + (customerId != null ? " | customer " + customerId : "")
                + " | " + details;
    }
}
