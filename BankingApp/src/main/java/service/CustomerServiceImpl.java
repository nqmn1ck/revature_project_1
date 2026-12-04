package service;

import dao.BankAccountDAO;
import dao.CustomerDAO;
import dao.postgres.BankAccountDAOImpl;
import dao.postgres.CustomerDAOImpl;
import exception.BankException;
import exception.CustomerNotFoundException;
import exception.UnauthorizedException;
import exception.ValidationException;
import model.Customer;

public class CustomerServiceImpl implements CustomerService {

    private final CustomerDAO customerDAO;
    private final BankAccountDAO bankAccountDAO;

    public CustomerServiceImpl(CustomerDAO customerDAO, BankAccountDAO bankAccountDAO) {
        this.customerDAO = customerDAO;
        this.bankAccountDAO = bankAccountDAO;
    }

    public CustomerServiceImpl() {
        this(new CustomerDAOImpl(), new BankAccountDAOImpl());
    }

    @Override
    public boolean registerCustomer(Customer customer) {
        validate(customer, true);
        return customerDAO.insertIntoCustomers(customer);
    }

    @Override
    public Customer selectCustomerByLoginAndPassword(String login, String password) {
        requireNonBlank(login, "Login");
        requireNonBlank(password, "Password");
        return customerDAO.selectCustomerByLoginAndPassword(login, password);
    }

    @Override
    public Customer getCustomer(AuthContext ctx, int customerId) {
        Permissions.requireCustomer(ctx);
        if (ctx.userId() != customerId) {
            throw new UnauthorizedException("Customers may only access their own profile.");
        }
        Customer cust = customerDAO.selectCustomerById(customerId);
        if (cust == null) {
            throw new CustomerNotFoundException("Customer not found");
        }
        return cust;
    }

    @Override
    public boolean updateCustomer(AuthContext ctx, int customerId, Customer customer) {
        Permissions.requireCustomer(ctx);
        if (ctx.userId() != customerId) {
            throw new UnauthorizedException("Customers may only update their own profile.");
        }
        validate(customer, false);
        getCustomer(ctx, customerId);
        boolean ok = customerDAO.updateCustomerById(customer, customerId);
        if (!ok) {
            throw new CustomerNotFoundException("Customer not found");
        }
        return true;
    }

    @Override
    public boolean deleteCustomer(AuthContext ctx, int customerId) {
        Permissions.requireCustomer(ctx);
        if (ctx.userId() != customerId) {
            throw new UnauthorizedException("Customers may only delete their own profile.");
        }
        getCustomer(ctx, customerId); // Ensure customer exists before deletion
        if (!bankAccountDAO.selectBankAccountsByCustomerId(customerId).isEmpty()) {
            throw new BankException("Cannot delete customer with existing bank accounts");
        }
        return customerDAO.deleteCustomerById(customerId);
    }

    private void validate(Customer customer, boolean requirePassword) {
        if (customer == null) {
            throw new ValidationException("Customer must not be null");
        }
        requireNonBlank(customer.getLogin(), "Login");
        requireNonBlank(customer.getFirst_name(), "First name");
        requireNonBlank(customer.getLast_name(), "Last name");
        requireNonBlank(customer.getPhone(), "Phone");
        requireNonBlank(customer.getEmail(), "Email");

        if (requirePassword) {
            requireNonBlank(customer.getPassword(), "Password");
        }

        if (!customer.getEmail().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new ValidationException("Email must be valid");
        }
        if (!customer.getPhone().matches("\\d{10}")) {
            throw new ValidationException("Phone number must be 10 digits");
        }
        if (customer.getLogin().length() < 5) {
            throw new ValidationException("Login must be at least 5 characters");
        }
        if (customer.getPassword() != null
            && !customer.getPassword().isBlank()
            && customer.getPassword().length() < 8) {
        throw new ValidationException(
                "Password must be at least 8 characters");
        }
    }

    private void requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " must not be blank");
        }
    }
}