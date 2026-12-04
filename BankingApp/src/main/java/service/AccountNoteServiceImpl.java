package service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import dao.AccountNoteDAO;
import dao.NoteFilter;
import dao.mongo.config.MongoDaoFactory;
import exception.ValidationException;
import model.AccountNote;
import model.ActionType;
import model.FlagStatus;
import model.NoteCategory;

public class AccountNoteServiceImpl implements AccountNoteService {

    private final AccountNoteDAO accountNoteDAO;
    private final BankAccountService bankAccountService;
    private final ActivityLogService activityLogService;

    public AccountNoteServiceImpl() {
        this(MongoDaoFactory.getInstance());
    }

    private AccountNoteServiceImpl(MongoDaoFactory mongoDaoFactory) {
        this(mongoDaoFactory.accountNoteDao(), new BankAccountServiceImpl(),
                new ActivityLogServiceImpl(mongoDaoFactory.activityLogDao()));
    }

    public AccountNoteServiceImpl(AccountNoteDAO accountNoteDAO, BankAccountService bankAccountService,
                                  ActivityLogService activityLogService) {
        this.accountNoteDAO = accountNoteDAO;
        this.bankAccountService = bankAccountService;
        this.activityLogService = activityLogService;
    }
    
    @Override
    public OperationResult<AccountNote> addNote(AuthContext ctx, int accountId, NoteCategory category,
                                                String text, Integer relatedTransactionId, List<String> tags) {
        Permissions.requireEmployee(ctx);
        if (category == null) {
            throw new ValidationException("A note category is required.");
        }
        String cleanText = validateNoteText(text);
        requireAccount(ctx, accountId);

        AccountNote saved = accountNoteDAO.save(AccountNote.create(
                accountId, ctx.userId(), category, cleanText, relatedTransactionId, normalizeTags(tags)));

        ActionType action = category == NoteCategory.SUSPICIOUS_ACTIVITY
                ? ActionType.FLAG_SUSPICIOUS_ACTIVITY : ActionType.CREATE_NOTE;
        List<String> warnings = new ArrayList<>();
        if (!activityLogService.record(ctx, action, accountId, null,
                "Note " + saved.getId() + " (" + category + ")")) {
            warnings.add(ActivityLogService.LOG_WARNING);
        }
        return new OperationResult<>(saved, warnings);
    }

    @Override
    public OperationResult<AccountNote> flagSuspiciousActivity(AuthContext ctx, int accountId, String text,
                                                               Integer relatedTransactionId) {
        return addNote(ctx, accountId, NoteCategory.SUSPICIOUS_ACTIVITY, text, relatedTransactionId, List.of());
    }



    @Override
    public List<AccountNote> getNotesForAccount(AuthContext ctx, int accountId) {
        return searchNotes(ctx, NoteFilter.forAccount(accountId));
    }

    @Override
    public List<AccountNote> searchNotes(AuthContext ctx, NoteFilter filter) {
        Permissions.requireEmployee(ctx);
        if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
            throw new ValidationException("The start date must be before the end date.");
        }
        return accountNoteDAO.search(filter);
    }

    @Override
    public List<Integer> getAccountsWithOpenFlags(AuthContext ctx) {
        Permissions.requireEmployee(ctx);
        return accountNoteDAO.findAccountIdsWithOpenFlags();
    }

    @Override
    public OperationResult<Void> resolveFlag(AuthContext ctx, String noteId) {
        Permissions.requireEmployee(ctx);
        AccountNote note = accountNoteDAO.findById(noteId)
                .orElseThrow(() -> new ValidationException("No note found with id " + noteId + "."));
        if (note.getFlagStatus() != FlagStatus.OPEN) {
            throw new ValidationException("That note is not an open suspicious-activity flag.");
        }
        if (!accountNoteDAO.resolveFlag(noteId, ctx.userId(), Instant.now())) {
            throw new ValidationException("The flag was already resolved.");
        }
        List<String> warnings = new ArrayList<>();
        if (!activityLogService.record(ctx, ActionType.RESOLVE_FLAG, note.getAccountId(), null,
                "Resolved flag " + noteId)) {
            warnings.add(ActivityLogService.LOG_WARNING);
        }
        return new OperationResult<>(null, warnings);
    }

    private void requireAccount(AuthContext ctx, int accountId) {
        if (accountId <= 0 || bankAccountService.getAccountByAccountId(ctx, accountId) == null) {
            throw new ValidationException("Account " + accountId + " does not exist.");
        }
    }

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

    private static List<String> normalizeTags(List<String> tags) {
        if (tags == null) return List.of();
        return tags.stream()
                .filter(t -> t != null && !t.isBlank())
                .map(t -> t.trim().toLowerCase())
                .distinct()
                .toList();
    }

    


}
