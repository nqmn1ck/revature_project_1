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
import exception.ValidationException;
import model.Employee;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock EmployeeDAO employeeDAO;
    @Mock BankAccountService bankAccountService;

    private EmployeeServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new EmployeeServiceImpl(employeeDAO, bankAccountService);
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
    void transferPassesEmployeeIdThrough() {
        when(employeeDAO.selectEmployeeById(3)).thenReturn(valid());
        when(bankAccountService.transfer(1, 2, BigDecimal.TEN, 3)).thenReturn(true);

        assertTrue(service.transferFunds(3, 1, 2, BigDecimal.TEN));
        verify(bankAccountService).transfer(1, 2, BigDecimal.TEN, 3);
    }

    @Test
    void transferByUnknownEmployeeRejected() {
        when(employeeDAO.selectEmployeeById(3)).thenReturn(null);

        assertThrows(ValidationException.class,
                () -> service.transferFunds(3, 1, 2, BigDecimal.TEN));
        verifyNoInteractions(bankAccountService);
    }
}