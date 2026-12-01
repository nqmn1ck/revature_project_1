package service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import dao.AccountNoteDao;
import dao.NoteFilter;
import exception.ValidationException;
import model.AccountNote;
import model.ActionType;
import model.FlagStatus;
import model.NoteCategory;

/** Employee-only rules for account notes. Customers can never reach this data (US-34). */
public class NoteService {

    public static final int MAX_NOTE_LENGTH = 2000;

    private final AccountNoteDao noteDao;
    private final BankingGateway banking;
    private final ActivityLogService logService;

    public NoteService(AccountNoteDao noteDao, BankingGateway banking, ActivityLogService logService) {
        this.noteDao = noteDao;
        this.banking = banking;
        this.logService = logService;
    }

    /** Shared by every workflow that REQUIRES a note. Returns the trimmed text. */
    public static String validateNoteText(String text) {
        if (text == null || text.isBlank()) {
            throw new ValidationException("A note is required and cannot be blank.");
        }
        String trimmed = text.trim();
        if (trimmed.length() > MAX_NOTE_LENGTH) {
            throw new ValidationException("Notes are limited to " + MAX_NOTE_LENGTH + " characters.");
        }
        return trimmed;
    }

    /**
     * Adds a note. If the MongoDB write fails a DataAccessException is thrown, so the
     * employee sees the error and can simply re-enter the note.
     * A SUSPICIOUS_ACTIVITY note is stored as an OPEN flag.
     */
    public OperationResult<AccountNote> addNote(AuthContext ctx, int accountId, NoteCategory category,
                                                String text, Integer relatedTransactionId, List<String> tags) {
        Permissions.requireEmployee(ctx);
        if (category == null) {
            throw new ValidationException("A note category is required.");
        }
        String cleanText = validateNoteText(text);
        requireAccount(accountId);

        AccountNote saved = noteDao.save(AccountNote.create(
                accountId, ctx.userId(), category, cleanText, relatedTransactionId, normalizeTags(tags)));

        ActionType action = category == NoteCategory.SUSPICIOUS_ACTIVITY
                ? ActionType.FLAG_SUSPICIOUS_ACTIVITY : ActionType.CREATE_NOTE;
        List<String> warnings = new ArrayList<>();
        if (!logService.record(ctx.userId(), action, accountId, null,
                "Note " + saved.getId() + " (" + category + ")")) {
            warnings.add(ActivityLogService.LOG_WARNING);
        }
        return new OperationResult<>(saved, warnings);
    }

    public OperationResult<AccountNote> flagSuspiciousActivity(AuthContext ctx, int accountId, String text,
                                                               Integer relatedTransactionId) {
        return addNote(ctx, accountId, NoteCategory.SUSPICIOUS_ACTIVITY, text, relatedTransactionId, List.of());
    }

    public List<AccountNote> getNotesForAccount(AuthContext ctx, int accountId) {
        return searchNotes(ctx, NoteFilter.forAccount(accountId));
    }

    public List<AccountNote> searchNotes(AuthContext ctx, NoteFilter filter) {
        Permissions.requireEmployee(ctx);
        if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
            throw new ValidationException("The start date must be before the end date.");
        }
        return noteDao.search(filter);
    }

    public List<Integer> getAccountsWithOpenFlags(AuthContext ctx) {
        Permissions.requireEmployee(ctx);
        return noteDao.findAccountIdsWithOpenFlags();
    }

    public OperationResult<Void> resolveFlag(AuthContext ctx, String noteId) {
        Permissions.requireEmployee(ctx);
        AccountNote note = noteDao.findById(noteId)
                .orElseThrow(() -> new ValidationException("No note found with id " + noteId + "."));
        if (note.getFlagStatus() != FlagStatus.OPEN) {
            throw new ValidationException("That note is not an open suspicious-activity flag.");
        }
        if (!noteDao.resolveFlag(noteId, ctx.userId(), Instant.now())) {
            throw new ValidationException("The flag was already resolved.");
        }
        List<String> warnings = new ArrayList<>();
        if (!logService.record(ctx.userId(), ActionType.RESOLVE_FLAG, note.getAccountId(), null,
                "Resolved flag " + noteId)) {
            warnings.add(ActivityLogService.LOG_WARNING);
        }
        return new OperationResult<>(null, warnings);
    }

    private void requireAccount(int accountId) {
        if (accountId <= 0 || !banking.accountExists(accountId)) {
            throw new ValidationException("Account " + accountId + " does not exist.");
        }
    }

    private static List<String> normalizeTags(List<String> tags) {
        if (tags == null) return List.of();
        return tags.stream()
                .filter(t -> t != null && !t.isBlank())
                .map(t -> t.trim().toLowerCase())
                .distinct()
                .toList();
    }
}
