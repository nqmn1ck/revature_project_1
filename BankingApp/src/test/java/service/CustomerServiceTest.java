package service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import dao.BankAccountDAO;
import dao.CustomerDAO;
import exception.BankException;
import exception.CustomerNotFoundException;
import exception.ValidationException;
import model.BankAccount;
import model.Customer;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {
    private static final AuthContext CUSTOMER = new AuthContext(5, Role.CUSTOMER);

    @Mock CustomerDAO customerDAO;
    @Mock BankAccountDAO bankAccountDAO;

    private CustomerServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CustomerServiceImpl(customerDAO, bankAccountDAO);
    }

    private Customer valid() {
        return new Customer(0, 0, "Test", "User", "5551234567",
                "t@example.com", "login12345", "password123");
    }

    @Test
    void registerValidCustomerCallsDao() {
        when(customerDAO.insertIntoCustomers(any())).thenReturn(true);

        assertTrue(service.registerCustomer(valid()));
        verify(customerDAO).insertIntoCustomers(any());
    }

    @Test
    void registerInvalidInputNeverReachesDao() {
        Customer badEmail = valid(); badEmail.setEmail("nope");
        Customer badPhone = valid(); badPhone.setPhone("123");
        Customer badPass = valid();  badPass.setPassword("short");
        Customer badLogin = valid(); badLogin.setLogin("abc");

        assertThrows(ValidationException.class, () -> service.registerCustomer(badEmail));
        assertThrows(ValidationException.class, () -> service.registerCustomer(badPhone));
        assertThrows(ValidationException.class, () -> service.registerCustomer(badPass));
        assertThrows(ValidationException.class, () -> service.registerCustomer(badLogin));
        assertThrows(ValidationException.class, () -> service.registerCustomer(null));
        verifyNoInteractions(customerDAO);
    }

    @Test
    void loginRequiresNonBlankInput() {
        assertThrows(ValidationException.class,
                () -> service.selectCustomerByLoginAndPassword(" ", "password123"));
        assertThrows(ValidationException.class,
                () -> service.selectCustomerByLoginAndPassword("login12345", null));
        verifyNoInteractions(customerDAO);
    }

    @Test
    void loginDelegatesToDao() {
        Customer c = valid();
        when(customerDAO.selectCustomerByLoginAndPassword("login12345", "password123")).thenReturn(c);

        assertSame(c, service.selectCustomerByLoginAndPassword("login12345", "password123"));
    }

    @Test
    void getMissingCustomerThrows() {
        when(customerDAO.selectCustomerById(7)).thenReturn(null);

        assertThrows(CustomerNotFoundException.class,
                () -> service.getCustomer(new AuthContext(7, Role.CUSTOMER), 7));
    }

    @Test
    void updateUsesTheIdParameterNotTheObjectId() {
        Customer edit = valid();
        edit.setCustomer_id(999);   // object points at someone else
        lenient().when(customerDAO.selectCustomerById(5)).thenReturn(valid());
        lenient().when(customerDAO.updateCustomerById(any(), eq(5))).thenReturn(true);

        service.updateCustomer(CUSTOMER, 5, edit);

        verify(customerDAO).updateCustomerById(edit, 5);
        verify(customerDAO, never()).updateCustomerById(any(), eq(999));
    }

    @Test
    void updateMissingCustomerThrows() {
        // the mock returns null for an unstubbed select, so the customer "doesn't exist"
        assertThrows(CustomerNotFoundException.class,
                () -> service.updateCustomer(CUSTOMER, 5, valid()));
        verify(customerDAO, never()).updateCustomerById(any(), anyInt());
    }

    @Test
    void updateInvalidInputNeverReachesDao() {
        Customer bad = valid();
        bad.setEmail("nope");

        assertThrows(ValidationException.class, () -> service.updateCustomer(CUSTOMER, 5, bad));
        verifyNoInteractions(customerDAO);
    }

    @Test
    void deleteBlockedWhileAccountsExist() {
        when(customerDAO.selectCustomerById(5)).thenReturn(valid());
        when(bankAccountDAO.selectBankAccountsByCustomerId(5))
                .thenReturn(List.of(new BankAccount(1, 5, BigDecimal.ZERO, 1, "active")));

        assertThrows(BankException.class, () -> service.deleteCustomer(CUSTOMER, 5));
        verify(customerDAO, never()).deleteCustomerById(anyInt());
    }

    @Test
    void deleteWithNoAccountsCallsDao() {
        when(customerDAO.selectCustomerById(5)).thenReturn(valid());
        when(bankAccountDAO.selectBankAccountsByCustomerId(5)).thenReturn(List.of());
        when(customerDAO.deleteCustomerById(5)).thenReturn(true);

        assertTrue(service.deleteCustomer(CUSTOMER, 5));
    }

    @Test
    void customerCannotAccessAnotherCustomerProfile() {
        assertThrows(exception.UnauthorizedException.class, () -> service.getCustomer(CUSTOMER, 6));
        assertThrows(exception.UnauthorizedException.class,
                () -> service.updateCustomer(CUSTOMER, 6, valid()));
        assertThrows(exception.UnauthorizedException.class, () -> service.deleteCustomer(CUSTOMER, 6));
        verifyNoInteractions(customerDAO);
    }
}