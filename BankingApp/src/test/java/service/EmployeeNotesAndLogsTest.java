package service;

import dao.LogFilter;
import dao.NoteFilter;
import exception.UnauthorizedException;
import exception.ValidationException;
import model.ActionType;
import model.NoteCategory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmployeeNotesAndLogsTest {

    private static final AuthContext EMPLOYEE = new AuthContext(7, Role.EMPLOYEE);
    private static final AuthContext CUSTOMER = new AuthContext(3, Role.CUSTOMER);

    private InMemoryAccountNoteDao noteDao;
    private InMemoryActivityLogDao logDao;
    private FakeBankingGateway bank;
    private ActivityLogService logService;
    private NoteService noteService;
    private EmployeeAccountService employeeService;

    @BeforeEach
    void setUp() {
        noteDao = new InMemoryAccountNoteDao();
        logDao = new InMemoryActivityLogDao();
        bank = new FakeBankingGateway();
        logService = new ActivityLogService(logDao);
        noteService = new NoteService(noteDao, bank, logService);
        employeeService = new EmployeeAccountService(bank, noteService, logService);
    }

    // ---------- role permissions ----------

    @Test
    void customerCannotUseEmployeeOnlyFeatures() {
        assertThrows(UnauthorizedException.class,
                () -> noteService.addNote(CUSTOMER, 1001, NoteCategory.GENERAL, "hi", null, null));
        assertThrows(UnauthorizedException.class, () -> noteService.getNotesForAccount(CUSTOMER, 1001));
        assertThrows(UnauthorizedException.class, () -> logService.getLogsForAccount(CUSTOMER, 1001));
        assertThrows(UnauthorizedException.class, () -> employeeService.freezeAccount(CUSTOMER, 1001, "x"));
        assertThrows(UnauthorizedException.class,
                () -> employeeService.wireTransfer(CUSTOMER, 1001, 1002, BigDecimal.TEN, "Bob", "rent"));
        assertEquals(0, bank.transfers);
        assertEquals(0, bank.freezes);
    }

    // ---------- note rules ----------

    @Test
    void blankNoteAndUnknownAccountAreRejected() {
        assertThrows(ValidationException.class,
                () -> noteService.addNote(EMPLOYEE, 1001, NoteCategory.GENERAL, "   ", null, null));
        assertThrows(ValidationException.class,
                () -> noteService.addNote(EMPLOYEE, 9999, NoteCategory.GENERAL, "hello", null, null));
        assertTrue(noteDao.notes.isEmpty());
    }

    @Test
    void notesAreReturnedNewestFirstAndCanBeFiltered() {
        noteService.addNote(EMPLOYEE, 1001, NoteCategory.GENERAL, "first", null, null);
        noteService.addNote(EMPLOYEE, 1001, NoteCategory.CUSTOMER_CONTACT, "second", null, List.of(" Call ", "call"));

        var all = noteService.getNotesForAccount(EMPLOYEE, 1001);
        assertEquals("second", all.get(0).getText());
        assertEquals(List.of("call"), all.get(0).getTags()); // trimmed, lower-cased, de-duplicated

        var contact = noteService.searchNotes(EMPLOYEE,
                new NoteFilter(1001, NoteCategory.CUSTOMER_CONTACT, null, null, null));
        assertEquals(1, contact.size());
    }

    @Test
    void suspiciousFlagsAreListedUntilResolved() {
        var flagged = noteService.flagSuspiciousActivity(EMPLOYEE, 1001, "Odd login pattern", 55).value();
        assertEquals(List.of(1001), noteService.getAccountsWithOpenFlags(EMPLOYEE));

        noteService.resolveFlag(EMPLOYEE, flagged.getId());
        assertTrue(noteService.getAccountsWithOpenFlags(EMPLOYEE).isEmpty());
        assertEquals("Odd login pattern", noteDao.findById(flagged.getId()).get().getText()); // text untouched
        assertThrows(ValidationException.class, () -> noteService.resolveFlag(EMPLOYEE, flagged.getId()));
    }

    @Test
    void creatingANoteIsLogged() {
        noteService.addNote(EMPLOYEE, 1001, NoteCategory.GENERAL, "hello", null, null);
        var logs = logService.searchLogs(EMPLOYEE, new LogFilter(1001, 7, ActionType.CREATE_NOTE, null, null));
        assertEquals(1, logs.size());
    }

    // ---------- wire transfer: validation happens before money moves ----------

    @Test
    void wireTransferWithoutReasonIsRejectedAndNoMoneyMoves() {
        assertThrows(ValidationException.class,
                () -> employeeService.wireTransfer(EMPLOYEE, 1001, 1002, BigDecimal.TEN, "Bob", "  "));
        assertThrows(ValidationException.class,
                () -> employeeService.wireTransfer(EMPLOYEE, 1001, 1002, BigDecimal.TEN, "", "rent"));
        assertEquals(0, bank.transfers);
    }

    @Test
    void wireTransferWritesNoteAndLog() {
        var result = employeeService.wireTransfer(EMPLOYEE, 1001, 1002, new BigDecimal("250.00"), "Bob", "Rent");

        assertFalse(result.hasWarnings());
        assertTrue(result.value().noteSaved());
        var note = noteDao.notes.get(0);
        assertEquals(NoteCategory.WIRE_TRANSFER, note.getCategory());
        assertEquals(result.value().transactionId(), note.getRelatedTransactionId());
        assertTrue(note.getText().contains("Bob"));
        assertEquals(1, logService.searchLogs(EMPLOYEE,
                new LogFilter(1001, null, ActionType.WIRE_TRANSFER, null, null)).size());
    }

    // ---------- MongoDB failure scenarios (US-41) ----------

    @Test
    void wireTransferStandsEvenIfNoteCannotBeSaved() {
        noteDao.failOnSave = true;

        var result = employeeService.wireTransfer(EMPLOYEE, 1001, 1002, BigDecimal.TEN, "Bob", "Rent");

        assertEquals(1, bank.transfers);                 // the money move was NOT undone
        assertFalse(result.value().noteSaved());
        assertTrue(result.hasWarnings());
        assertTrue(result.warnings().get(0).contains("re-enter the note"));

        // the employee can re-enter the note once Mongo is back
        noteDao.failOnSave = false;
        noteService.addNote(EMPLOYEE, 1001, NoteCategory.WIRE_TRANSFER, "Re-entered", result.value().transactionId(), null);
        assertEquals(1, noteDao.notes.size());
    }

    @Test
    void wireTransferStandsEvenIfAuditLogCannotBeSaved() {
        logDao.failOnSave = true;

        var result = employeeService.wireTransfer(EMPLOYEE, 1001, 1002, BigDecimal.TEN, "Bob", "Rent");

        assertEquals(1, bank.transfers);
        assertTrue(result.value().noteSaved());
        assertTrue(result.warnings().contains(ActivityLogService.LOG_WARNING));
    }

    // ---------- freeze / unfreeze ----------

    @Test
    void freezeIsLoggedAndUnfreezeRequiresANote() {
        employeeService.freezeAccount(EMPLOYEE, 1001, "Card stolen");
        assertEquals(1, bank.freezes);

        assertThrows(ValidationException.class, () -> employeeService.unfreezeAccount(EMPLOYEE, 1001, " "));
        assertEquals(0, bank.unfreezes);                 // nothing changed without the note

        var result = employeeService.unfreezeAccount(EMPLOYEE, 1001, "Customer verified by phone");
        assertFalse(result.hasWarnings());
        assertEquals(1, bank.unfreezes);
        assertEquals(1, noteDao.notes.size());
    }

    @Test
    void unfreezeStandsEvenIfNoteCannotBeSaved() {
        noteDao.failOnSave = true;
        var result = employeeService.unfreezeAccount(EMPLOYEE, 1001, "Verified");
        assertEquals(1, bank.unfreezes);
        assertTrue(result.hasWarnings());
    }

    @Test
    void invalidDateRangeIsRejected() {
        var later = java.time.Instant.now();
        var earlier = later.minusSeconds(60);
        assertThrows(ValidationException.class, () -> noteService.searchNotes(EMPLOYEE,
                new NoteFilter(1001, null, null, later, earlier)));
    }
}
