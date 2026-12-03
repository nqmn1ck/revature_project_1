package dao;

import java.time.Instant;

import model.NoteCategory;

public record NoteFilter(Integer accountId, NoteCategory category, Integer employeeId,
                         Instant from, Instant to) {
    public static NoteFilter forAccount(int accountId) {
        return new NoteFilter(accountId, null, null, null, null);
    }
}