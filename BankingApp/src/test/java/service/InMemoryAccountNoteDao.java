package service;

import dao.AccountNoteDao;
import dao.NoteFilter;
import exception.DataAccessException;
import model.AccountNote;
import model.FlagStatus;
import model.NoteCategory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Test double: a fake "MongoDB" that lives in a list. Set failOnSave to simulate an outage. */
class InMemoryAccountNoteDao implements AccountNoteDao {
    final List<AccountNote> notes = new ArrayList<>(); // oldest first
    boolean failOnSave = false;

    @Override
    public AccountNote save(AccountNote note) {
        if (failOnSave) throw new DataAccessException("Mongo is down");
        AccountNote saved = note.withId("note-" + (notes.size() + 1));
        notes.add(saved);
        return saved;
    }

    @Override
    public Optional<AccountNote> findById(String id) {
        return notes.stream().filter(n -> n.getId().equals(id)).findFirst();
    }

    @Override
    public List<AccountNote> search(NoteFilter f) {
        List<AccountNote> result = new ArrayList<>();
        for (int i = notes.size() - 1; i >= 0; i--) { // newest first
            AccountNote n = notes.get(i);
            if (f.accountId() != null && n.getAccountId() != f.accountId()) continue;
            if (f.category() != null && n.getCategory() != f.category()) continue;
            if (f.employeeId() != null && n.getEmployeeId() != f.employeeId()) continue;
            if (f.from() != null && n.getCreatedAt().isBefore(f.from())) continue;
            if (f.to() != null && n.getCreatedAt().isAfter(f.to())) continue;
            result.add(n);
        }
        return result;
    }

    @Override
    public List<Integer> findAccountIdsWithOpenFlags() {
        return notes.stream()
                .filter(n -> n.getCategory() == NoteCategory.SUSPICIOUS_ACTIVITY && n.getFlagStatus() == FlagStatus.OPEN)
                .map(AccountNote::getAccountId).distinct().sorted().toList();
    }

    @Override
    public boolean resolveFlag(String noteId, int resolvedBy, Instant when) {
        for (int i = 0; i < notes.size(); i++) {
            AccountNote n = notes.get(i);
            if (n.getId().equals(noteId) && n.getFlagStatus() == FlagStatus.OPEN) {
                notes.set(i, new AccountNote(n.getId(), n.getAccountId(), n.getEmployeeId(), n.getCategory(),
                        n.getText(), n.getCreatedAt(), n.getRelatedTransactionId(), n.getTags(),
                        FlagStatus.RESOLVED, resolvedBy, when));
                return true;
            }
        }
        return false;
    }
}
