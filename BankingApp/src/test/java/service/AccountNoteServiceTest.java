package service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import exception.ValidationException;
import exception.UnauthorizedException;
import model.AccountNote;
import model.ActionType;
import model.BankAccount;
import model.FlagStatus;
import model.NoteCategory;

class AccountNoteServiceTest {

    private static final int ACCOUNT_ID = 42;
    private static final AuthContext EMPLOYEE = new AuthContext(7, Role.EMPLOYEE);

    private InMemoryAccountNoteDao noteDao;
    private InMemoryActivityLogDao logDao;
    private AccountNoteService service;

    @BeforeEach
    void setUp() {
        noteDao = new InMemoryAccountNoteDao();
        logDao = new InMemoryActivityLogDao();
        service = new AccountNoteServiceImpl(noteDao, new StubBankAccountService(),
                new ActivityLogServiceImpl(logDao));
    }

    @Test
    void addNoteTrimsTextNormalizesTagsAndRecordsActivity() {
        OperationResult<AccountNote> result = service.addNote(EMPLOYEE, ACCOUNT_ID, NoteCategory.GENERAL,
                "  Follow up with customer  ", 19, Arrays.asList("  URGENT ", "urgent", "", null, "Review"));

        assertFalse(result.hasWarnings());
        AccountNote note = result.value();
        assertEquals("note-1", note.getId());
        assertEquals(ACCOUNT_ID, note.getAccountId());
        assertEquals(EMPLOYEE.userId(), note.getEmployeeId());
        assertEquals("Follow up with customer", note.getText());
        assertEquals(19, note.getRelatedTransactionId());
        assertEquals(List.of("urgent", "review"), note.getTags());
        assertNull(note.getFlagStatus());
        assertEquals(1, logDao.logs.size());
        assertEquals(ActionType.CREATE_NOTE, logDao.logs.get(0).getActionType());
        assertEquals(ACCOUNT_ID, logDao.logs.get(0).getAccountId());
    }

    @Test
    void flagSuspiciousActivityCreatesOpenFlagAndLogsFlagAction() {
        AccountNote note = service.flagSuspiciousActivity(EMPLOYEE, ACCOUNT_ID, "Unusual transfer", 23).value();

        assertEquals(NoteCategory.SUSPICIOUS_ACTIVITY, note.getCategory());
        assertEquals(FlagStatus.OPEN, note.getFlagStatus());
        assertEquals(List.of(), note.getTags());
        assertEquals(ActionType.FLAG_SUSPICIOUS_ACTIVITY, logDao.logs.get(0).getActionType());
        assertEquals(List.of(ACCOUNT_ID), service.getAccountsWithOpenFlags(EMPLOYEE));
    }

    @Test
    void resolvingFlagUpdatesFlagAndRecordsResolution() {
        AccountNote note = service.flagSuspiciousActivity(EMPLOYEE, ACCOUNT_ID, "Review this", null).value();

        OperationResult<Void> result = service.resolveFlag(EMPLOYEE, note.getId());

        assertFalse(result.hasWarnings());
        AccountNote resolved = noteDao.findById(note.getId()).orElseThrow();
        assertEquals(FlagStatus.RESOLVED, resolved.getFlagStatus());
        assertEquals(EMPLOYEE.userId(), resolved.getResolvedByEmployeeId());
        assertNotNull(resolved.getResolvedAt());
        assertEquals(List.of(), service.getAccountsWithOpenFlags(EMPLOYEE));
        assertEquals(ActionType.RESOLVE_FLAG, logDao.logs.get(1).getActionType());
    }

    @Test
    void auditFailureReturnsWarningWithoutDiscardingSavedNote() {
        logDao.failOnSave = true;

        OperationResult<AccountNote> result = service.addNote(EMPLOYEE, ACCOUNT_ID, NoteCategory.GENERAL,
                "Saved despite audit outage", null, null);

        assertEquals(1, noteDao.notes.size());
        assertEquals(List.of(ActivityLogService.LOG_WARNING), result.warnings());
    }

    @Test
    void rejectsInvalidInputAndUnauthorizedUsers() {
        AuthContext customer = new AuthContext(8, Role.CUSTOMER);

        assertThrows(UnauthorizedException.class,
                () -> service.addNote(customer, ACCOUNT_ID, NoteCategory.GENERAL, "Note", null, null));
        assertThrows(ValidationException.class,
                () -> service.addNote(EMPLOYEE, ACCOUNT_ID, null, "Note", null, null));
        assertThrows(ValidationException.class,
                () -> service.addNote(EMPLOYEE, ACCOUNT_ID, NoteCategory.GENERAL, "  ", null, null));
        assertThrows(ValidationException.class,
                () -> service.addNote(EMPLOYEE, ACCOUNT_ID, NoteCategory.GENERAL,
                        "x".repeat(AccountNoteService.MAX_NOTE_LENGTH + 1), null, null));
        assertThrows(ValidationException.class,
                () -> service.addNote(EMPLOYEE, 99, NoteCategory.GENERAL, "Note", null, null));
        assertTrue(noteDao.notes.isEmpty());
    }

    @Test
    void searchesNotesAndRejectsReversedDateRange() {
        service.addNote(EMPLOYEE, ACCOUNT_ID, NoteCategory.GENERAL, "One", null, null);
        service.addNote(EMPLOYEE, ACCOUNT_ID, NoteCategory.CUSTOMER_CONTACT, "Two", null, null);

        assertEquals(2, service.getNotesForAccount(EMPLOYEE, ACCOUNT_ID).size());
        assertEquals(1, service.searchNotes(EMPLOYEE,
                new dao.NoteFilter(ACCOUNT_ID, NoteCategory.CUSTOMER_CONTACT, null, null, null)).size());
        assertThrows(ValidationException.class, () -> service.searchNotes(EMPLOYEE,
                new dao.NoteFilter(null, null, null,
                        java.time.Instant.parse("2025-01-02T00:00:00Z"),
                        java.time.Instant.parse("2025-01-01T00:00:00Z"))));
        assertThrows(UnauthorizedException.class, () -> service.getNotesForAccount(
                new AuthContext(8, Role.CUSTOMER), ACCOUNT_ID));
    }

    private static final class StubBankAccountService implements BankAccountService {
        @Override public BankAccount getAccountByAccountId(AuthContext ctx, int accountId) {
            return accountId == ACCOUNT_ID ? new BankAccount(accountId, 1, BigDecimal.ZERO, 1, "active") : null;
        }
        @Override public String getAccountTypeByTypeId(AuthContext ctx, int accountTypeId) { return "checking"; }
        @Override public boolean openCustomerAccount(AuthContext ctx, BankAccount account) { return false; }
        @Override public List<BankAccount> getCustomerAccountsByCustomerId(AuthContext ctx, int customerId) {
            return List.of();
        }
        @Override public void closeCustomerAccount(AuthContext ctx, int accountId) { }
        @Override public void changeAccountStatus(AuthContext ctx, int accountId, String status) { }
        @Override public void deposit(AuthContext ctx, int accountId, BigDecimal amount) { }
        @Override public void withdraw(AuthContext ctx, int accountId, BigDecimal amount) { }
        @Override public boolean transfer(AuthContext ctx, int fromAccountId, int toAccountId,
                                          BigDecimal amount) { return false; }
        @Override public boolean transferForEmployee(AuthContext ctx, int fromAccountId, int toAccountId,
                                                     BigDecimal amount) { return false; }
        @Override public List<model.Transaction> getAccountTransactions(AuthContext ctx, int accountId) {
            return List.of();
        }
    }
}
