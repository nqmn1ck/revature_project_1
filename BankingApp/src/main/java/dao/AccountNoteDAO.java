package dao;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import model.AccountNote;


public interface AccountNoteDAO{
    AccountNote save(AccountNote note);
    Optional<AccountNote> findById(String id);
    List<AccountNote> search(NoteFilter filter);
    List<Integer> findAccountIdsWithOpenFlags();
    boolean resolveFlag(String noteId, int resolvedByEmployeeId, Instant resolvedAt);
}