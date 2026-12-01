package dao.postgres;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import dao.CustomerDAO;
import dao.util.ConnectionUtil;
import model.Customer;

public class CustomerDAOImpl implements CustomerDAO {
    
    private static final String SELECT_CUSTOMER_BY_ID = """
        SELECT * FROM customers WHERE customer_id = ?;
    """;

    private static final String SELECT_ALL_CUSTOMERS = """
        SELECT * FROM customers;
    """;

    private static final String INSERT_CUSTOMER_BY_ID = """
        INSERT INTO customers (customer_id, person_id) VALUES (?, ?);
    """;

    private static final String INSERT_PERSON_BY_CUSTOMER_ID = """
        INSERT INTO persons (person_id, first_name, last_name, phone, email, login, password) VALUES (?, ?, ?, ?, ?, ?, ?);
    """;

    private static final String UPDATE_CUSTOMER_BY_ID = """
        UPDATE customers SET person_id = ? WHERE customer_id = ?; 
    """;

    private static final String UPDATE_PERSON_BY_CUSTOMER_ID = """
        UPDATE persons SET first_name = ?, last_name = ?, phone = ?, email = ?, login = ?, password = ? WHERE person_id = ?;
    """;

    private static final String DELETE_CUSTOMER_BY_ID = """
        DELETE FROM customers WHERE customer_id = ?;
    """;

    @Override
    public Customer selectCustomerById(int id) {
        PreparedStatement ps = null;
        Customer customer = null;

        try (Connection conn = ConnectionUtil.getConnection()) {
            ps = SqlHelper.prepareStatement(conn, SELECT_CUSTOMER_BY_ID, id);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                customer = createCustomerByResultSet(rs);
            }
        } catch (SQLException sqle) {
            sqle.printStackTrace();
        }

        return customer;
    }

    @Override
    public List<Customer> selectAllCustomers() {
        PreparedStatement ps = null;
        List<Customer> customers = new ArrayList<>();

        try (Connection conn = ConnectionUtil.getConnection()) {
            ps = SqlHelper.prepareStatement(conn, SELECT_ALL_CUSTOMERS);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                customers.add(createCustomerByResultSet(rs));
            }
        } catch (SQLException sqle) {
            sqle.printStackTrace();
        }
        return customers;
    }
    
    @Override
    public boolean insertIntoCustomers(Customer cust) {
        
        try (Connection conn = ConnectionUtil.getConnection();
        ) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = SqlHelper.prepareStatement(conn, INSERT_CUSTOMER_BY_ID, cust.getCustomer_id(), cust.getPerson_id());
                 PreparedStatement ps2 = SqlHelper.prepareStatement(conn, INSERT_PERSON_BY_CUSTOMER_ID, cust.getPerson_id(), cust.getFirst_name(), cust.getLast_name(), cust.getPhone(), cust.getEmail(), cust.getLogin(), cust.getPassword())) { 

                int customerRowsAffected = ps.executeUpdate();

                int personRowsAffected = ps2.executeUpdate();

                if (personRowsAffected == 0 || customerRowsAffected == 0) {
                    conn.rollback();
                    return false;
                }
                conn.commit();
                return true;
            } catch (SQLException sqle) {
                conn.rollback();
                throw sqle;
            }
        } catch (SQLException sqle) {
            sqle.printStackTrace();
            return false;
        }
    }
    public boolean updateCustomerById(Customer cust, int id) { 
        try (Connection conn = ConnectionUtil.getConnection();) {  
            conn.setAutoCommit(false);
            try (
                PreparedStatement ps = SqlHelper.prepareStatement(conn, UPDATE_CUSTOMER_BY_ID, cust.getPerson_id(), id);
                PreparedStatement ps2 = SqlHelper.prepareStatement(conn, UPDATE_PERSON_BY_CUSTOMER_ID, cust.getFirst_name(), cust.getLast_name(), cust.getPhone(), cust.getEmail(), cust.getLogin(), cust.getPassword(), cust.getPerson_id())) {
                
                int customerRowsAffected = ps.executeUpdate();
                int personRowsAffected = ps2.executeUpdate();

                if (personRowsAffected == 0 || customerRowsAffected == 0) {
                    return false;
                }
            conn.commit();
            return true;
            } catch (SQLException sqle) {
                conn.rollback();
                throw sqle;
            }

        } catch (SQLException sqle) {
            sqle.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean deleteCustomerById(int id) {
        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = SqlHelper.prepareStatement(conn, DELETE_CUSTOMER_BY_ID, id) 
        ) {

            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException sqle) {
            sqle.printStackTrace();
        }

        return true;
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
            rs.getString("password")
        );
    }
}