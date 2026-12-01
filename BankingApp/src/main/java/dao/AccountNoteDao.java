package dao;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import model.AccountNote;


/** Storage operations for account notes. Implementations throw DataAccessException on failure. */
public interface AccountNoteDao {

    /** Inserts the note and returns a copy that includes the generated id. */
    AccountNote save(AccountNote note);

    Optional<AccountNote> findById(String id);

    /** Notes matching the filter, newest first. */
    List<AccountNote> search(NoteFilter filter);

    /** Distinct account ids that have at least one OPEN suspicious-activity flag. */
    List<Integer> findAccountIdsWithOpenFlags();

    /**
     * Marks an OPEN flag as RESOLVED. This is the only update notes allow.
     * @return true if an open flag was resolved, false if there was nothing to resolve
     */
    boolean resolveFlag(String noteId, int resolvedByEmployeeId, Instant resolvedAt);
}
