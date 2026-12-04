package service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import dao.EmployeeDAO;
import exception.DataAccessException;
import exception.UnauthorizedException;
import exception.ValidationException;
import model.AccountNote;
import model.ActionType;
import model.Employee;
import model.NoteCategory;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock EmployeeDAO employeeDAO;
    @Mock BankAccountService bankAccountService;
    @Mock AccountNoteService accountNoteService;
    @Mock ActivityLogService activityLogService;

    private EmployeeServiceImpl service;
    private static final AuthContext EMPLOYEE = new AuthContext(3, Role.EMPLOYEE);

    @BeforeEach
    void setUp() {
        service = new EmployeeServiceImpl(
                employeeDAO, bankAccountService, accountNoteService, activityLogService);
    }

    private Employee valid() {
        return new Employee(0, 0, "Test", "Employee", "5557654321",
                "e@example.com", "emp12345", "password123");
    }

    @Test
    void registerValidEmployeeCallsDao() {
        when(employeeDAO.insertIntoEmployees(any())).thenReturn(true);

        assertTrue(service.registerEmployee(valid()));
        verify(employeeDAO).insertIntoEmployees(any());
    }

    @Test
    void registerInvalidInputNeverReachesDao() {
        Employee badEmail = valid(); badEmail.setEmail("nope");
        Employee badPhone = valid(); badPhone.setPhone("123");
        Employee badPass = valid();  badPass.setPassword("short");

        assertThrows(ValidationException.class, () -> service.registerEmployee(badEmail));
        assertThrows(ValidationException.class, () -> service.registerEmployee(badPhone));
        assertThrows(ValidationException.class, () -> service.registerEmployee(badPass));
        assertThrows(ValidationException.class, () -> service.registerEmployee(null));
        verifyNoInteractions(employeeDAO);
    }

    @Test
    void loginRequiresNonBlankInput() {
        assertThrows(ValidationException.class,
                () -> service.selectEmployeeByLoginAndPassword("", "password123"));
        verifyNoInteractions(employeeDAO);
    }

    @Test
    void loginDelegatesToDao() {
        Employee e = valid();
        when(employeeDAO.selectEmployeeByLoginAndPassword("emp12345", "password123")).thenReturn(e);

        assertSame(e, service.selectEmployeeByLoginAndPassword("emp12345", "password123"));
    }

    @Test
    void transferRequiresNoteAndRecordsActivity() {
        when(employeeDAO.selectEmployeeById(3)).thenReturn(valid());
        when(bankAccountService.transferForEmployee(EMPLOYEE, 1, 2, BigDecimal.TEN)).thenReturn(true);
        when(accountNoteService.addNote(EMPLOYEE, 1, NoteCategory.WIRE_TRANSFER,
                "Customer requested wire", null, java.util.List.of()))
                .thenReturn(new OperationResult<AccountNote>(null, java.util.List.of()));
        when(activityLogService.record(EMPLOYEE, ActionType.WIRE_TRANSFER, 1, null,
                "Transferred 10 from account 1 to account 2")).thenReturn(true);

        OperationResult<Boolean> result = service.transferFunds(
                EMPLOYEE, 1, 2, BigDecimal.TEN, " Customer requested wire ");

        assertTrue(result.value());
        assertFalse(result.hasWarnings());
        verify(bankAccountService).transferForEmployee(EMPLOYEE, 1, 2, BigDecimal.TEN);
        verify(accountNoteService).addNote(EMPLOYEE, 1, NoteCategory.WIRE_TRANSFER,
                "Customer requested wire", null, java.util.List.of());
    }

    @Test
    void transferByUnknownEmployeeRejected() {
        when(employeeDAO.selectEmployeeById(3)).thenReturn(null);

        assertThrows(ValidationException.class,
                () -> service.transferFunds(EMPLOYEE, 1, 2, BigDecimal.TEN, "Required note"));
        verifyNoInteractions(bankAccountService);
    }

    @Test
    void transferRejectsCustomerContextAndBlankNote() {
        assertThrows(UnauthorizedException.class, () -> service.transferFunds(
                new AuthContext(3, Role.CUSTOMER), 1, 2, BigDecimal.TEN, "note"));
        when(employeeDAO.selectEmployeeById(3)).thenReturn(valid());
        assertThrows(ValidationException.class, () -> service.transferFunds(
                EMPLOYEE, 1, 2, BigDecimal.TEN, " "));
        verifyNoInteractions(bankAccountService, accountNoteService, activityLogService);
    }

    @Test
    void noteFailureDoesNotHideSuccessfulTransfer() {
        when(employeeDAO.selectEmployeeById(3)).thenReturn(valid());
        when(bankAccountService.transferForEmployee(EMPLOYEE, 1, 2, BigDecimal.TEN)).thenReturn(true);
        when(accountNoteService.addNote(any(), anyInt(), any(), anyString(), any(), any()))
                .thenThrow(new DataAccessException("Mongo unavailable", null));
        when(activityLogService.record(any(), any(), any(), any(), anyString())).thenReturn(true);

        OperationResult<Boolean> result = service.transferFunds(
                EMPLOYEE, 1, 2, BigDecimal.TEN, "Customer requested wire");

        assertTrue(result.value());
        assertEquals(java.util.List.of(AccountNoteService.NOTE_WARNING), result.warnings());
        verify(activityLogService).record(any(), eq(ActionType.WIRE_TRANSFER), any(), any(), anyString());
    }

    @Test
    void statusChangeRequiresNoteAndRecordsBothAuditRecords() {
        when(employeeDAO.selectEmployeeById(3)).thenReturn(valid());
        when(accountNoteService.addNote(EMPLOYEE, 42, NoteCategory.GENERAL,
                "Suspected compromise", null, java.util.List.of()))
                .thenReturn(new OperationResult<AccountNote>(null, java.util.List.of()));
        when(activityLogService.record(EMPLOYEE, ActionType.FREEZE_ACCOUNT, 42, null,
                "Changed account 42 status to frozen")).thenReturn(true);

        OperationResult<Void> result = service.changeAccountStatus(
                EMPLOYEE, 42, "frozen", " Suspected compromise ");

        assertFalse(result.hasWarnings());
        verify(bankAccountService).changeAccountStatus(EMPLOYEE, 42, "frozen");
        verify(accountNoteService).addNote(EMPLOYEE, 42, NoteCategory.GENERAL,
                "Suspected compromise", null, java.util.List.of());
        verify(activityLogService).record(EMPLOYEE, ActionType.FREEZE_ACCOUNT, 42, null,
                "Changed account 42 status to frozen");
    }

    @Test
    void invalidStatusDoesNotChangeAccount() {
        when(employeeDAO.selectEmployeeById(3)).thenReturn(valid());

        assertThrows(ValidationException.class,
                () -> service.changeAccountStatus(EMPLOYEE, 42, "unknown", "Reason"));
        verifyNoInteractions(bankAccountService, accountNoteService, activityLogService);
    }
}