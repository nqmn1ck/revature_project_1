package service;

import java.util.List;

import dao.NoteFilter;
import model.AccountNote;
import model.NoteCategory;

public interface AccountNoteService {

    public static final int MAX_NOTE_LENGTH = 2000;
    public static final String NOTE_WARNING =
            "The banking action succeeded, but its account note could not be saved. Please tell an administrator.";


    
    OperationResult<AccountNote> addNote(AuthContext ctx, int accountId, NoteCategory category,
                                                String text, Integer relatedTransactionId, List<String> tags);
    OperationResult<AccountNote> flagSuspiciousActivity(AuthContext ctx, int accountId, String text,
                                                               Integer relatedTransactionId);
    List<AccountNote> getNotesForAccount(AuthContext ctx, int accountId);
    List<AccountNote> searchNotes(AuthContext ctx, NoteFilter filter);
    List<Integer> getAccountsWithOpenFlags(AuthContext ctx);
    OperationResult<Void> resolveFlag(AuthContext ctx, String noteId);
    
}
