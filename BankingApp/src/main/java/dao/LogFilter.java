package dao;

import java.time.Instant;

import model.ActionType;


public record LogFilter(Integer accountId, Integer employeeId, ActionType actionType,
                        Instant from, Instant to) {
    public static LogFilter forAccount(int accountId) {
        return new LogFilter(accountId, null, null, null, null);
    }
}
