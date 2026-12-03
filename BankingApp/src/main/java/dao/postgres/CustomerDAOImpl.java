package dao.postgres;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import dao.CustomerDAO;
import dao.util.ConnectionUtil;
import dao.util.PasswordUtil;
import exception.DataAccessException;
import model.Customer;

public class CustomerDAOImpl implements CustomerDAO {

    private static final String SELECT_CUSTOMER_BY_ID = """
        SELECT c.customer_id, c.person_id, p.first_name, p.last_name,
               p.phone, p.email, p.login
        FROM bank.customers c JOIN bank.persons p ON p.person_id = c.person_id
        WHERE c.customer_id = ?;
    """;

    private static final String SELECT_ALL_CUSTOMERS = """
        SELECT c.customer_id, c.person_id, p.first_name, p.last_name,
               p.phone, p.email, p.login
        FROM bank.customers c JOIN bank.persons p ON p.person_id = c.person_id;
    """;

    private static final String SELECT_CUSTOMER_BY_LOGIN = """
        SELECT c.customer_id, c.person_id, p.first_name, p.last_name,
               p.phone, p.email, p.login, p.password
        FROM bank.customers c 
        JOIN bank.persons p ON p.person_id = c.person_id
        WHERE p.login = ?;
    """;

    private static final String INSERT_PERSON = """
        INSERT INTO bank.persons (first_name, last_name, phone, email, login, password)
        VALUES (?, ?, ?, ?, ?, ?)
        RETURNING person_id;
    """;

    private static final String INSERT_CUSTOMER = """
        INSERT INTO bank.customers (person_id) VALUES (?)
        RETURNING customer_id;
    """;

    // Resolves the person through the customer id, so it never trusts person_id on the object.
    private static final String UPDATE_PERSON_BY_CUSTOMER_ID = """
        UPDATE bank.persons
        SET first_name = ?, last_name = ?, phone = ?, email = ?, login = ?, password = COALESCE(?, password)
        WHERE person_id = (SELECT person_id FROM bank.customers WHERE customer_id = ?);
    """;

    private static final String DELETE_CUSTOMER_RETURNING_PERSON = """
        DELETE FROM bank.customers WHERE customer_id = ?
        RETURNING person_id;
    """;

    private static final String DELETE_PERSON = """
        DELETE FROM bank.persons WHERE person_id = ?;
    """;

    @Override
    public Customer selectCustomerById(int id) {
        try (Connection conn = ConnectionUtil.getConnection();
             PreparedStatement ps = SqlHelper.prepareStatement(conn, SELECT_CUSTOMER_BY_ID, id);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? createCustomerByResultSet(rs) : null;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error selecting customer by ID", sqle);
        }
    }

    @Override
    public List<Customer> selectAllCustomers() {
        List<Customer> customers = new ArrayList<>();
        try (Connection conn = ConnectionUtil.getConnection();
             PreparedStatement ps = SqlHelper.prepareStatement(conn, SELECT_ALL_CUSTOMERS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                customers.add(createCustomerByResultSet(rs));
            }
            return customers;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error selecting all customers", sqle);
        }
    }

    @Override
    public Customer selectCustomerByLoginAndPassword(String login, String password) {
        try (Connection conn = ConnectionUtil.getConnection();
             PreparedStatement ps = SqlHelper.prepareStatement(
                     conn, SELECT_CUSTOMER_BY_LOGIN, login);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            
            String hashedPassword = rs.getString("password");
            if (!PasswordUtil.verifyPassword(password, hashedPassword)) {
                return null;
            }
            return createCustomerByResultSet(rs);
        } catch (SQLException sqle) {
            throw new DataAccessException("Error selecting customer by login", sqle);
        }
    }

    @Override
    public boolean insertIntoCustomers(Customer cust) {
        try (Connection conn = ConnectionUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int personId;
                try (PreparedStatement ps = SqlHelper.prepareStatement(conn, INSERT_PERSON,
                        cust.getFirst_name(), cust.getLast_name(), cust.getPhone(),
                        cust.getEmail(), cust.getLogin(),
                        PasswordUtil.hashPassword(cust.getPassword()));
                     ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                    personId = rs.getInt("person_id");
                }

                int customerId;
                try (PreparedStatement ps = SqlHelper.prepareStatement(conn, INSERT_CUSTOMER, personId);
                     ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                    customerId = rs.getInt("customer_id");
                }

                conn.commit();
                cust.setPerson_id(personId);
                cust.setCustomer_id(customerId);
                return true;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException sqle) {
            throw new DataAccessException("Error inserting customer", sqle);
        }
    }

    @Override
    public boolean updateCustomerById(Customer cust, int id) {
        String hashedPassword = cust.getPassword() == null || cust.getPassword().isBlank() ? null : PasswordUtil.hashPassword(cust.getPassword());
        try (Connection conn = ConnectionUtil.getConnection();
             PreparedStatement ps = SqlHelper.prepareStatement(conn, UPDATE_PERSON_BY_CUSTOMER_ID,
                     cust.getFirst_name(), cust.getLast_name(), cust.getPhone(),
                     cust.getEmail(), cust.getLogin(), hashedPassword, id)) {
            return ps.executeUpdate() > 0;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error updating customer", sqle);
        }
    }

    @Override
    public boolean deleteCustomerById(int id) {
        try (Connection conn = ConnectionUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int personId;
                try (PreparedStatement ps = SqlHelper.prepareStatement(
                         conn, DELETE_CUSTOMER_RETURNING_PERSON, id);
                     ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;          // no such customer
                    }
                    personId = rs.getInt("person_id");
                }

                try (PreparedStatement ps = SqlHelper.prepareStatement(conn, DELETE_PERSON, personId)) {
                    ps.executeUpdate();
                }

                conn.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException sqle) {
            throw new DataAccessException("Error deleting customer by ID", sqle);
        }
    }

    private Customer createCustomerByResultSet(ResultSet rs) throws SQLException {
        return new Customer(
            rs.getInt("customer_id"),
            rs.getInt("person_id"),
            rs.getString("first_name"),
            rs.getString("last_name"),
            rs.getString("phone"),
            rs.getString("email"),
            rs.getString("login"),
            null
        );
    }
}