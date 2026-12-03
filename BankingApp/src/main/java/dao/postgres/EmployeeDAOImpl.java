package dao.postgres;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import dao.EmployeeDAO;
import dao.util.ConnectionUtil;
import dao.util.PasswordUtil;
import exception.DataAccessException;
import model.Employee;

public class EmployeeDAOImpl implements EmployeeDAO{
    
    private static final String SELECT_EMPLOYEE_BY_ID = """
    SELECT e.employee_id, e.person_id, p.first_name, p.last_name,
           p.phone, p.email, p.login
    FROM bank.employees e JOIN bank.persons p ON p.person_id = e.person_id
    WHERE e.employee_id = ?;
    """;

    private static final String SELECT_ALL_EMPLOYEES = """
    SELECT e.employee_id, e.person_id, p.first_name, p.last_name,
           p.phone, p.email, p.login
    FROM bank.employees e JOIN bank.persons p ON p.person_id = e.person_id;
    """;

    private static final String INSERT_EMPLOYEE = """
        INSERT INTO bank.employees (person_id) VALUES (?)
        RETURNING employee_id;
    """;

    private static final String INSERT_PERSON = """
        INSERT INTO bank.persons (first_name, last_name, phone, email, login, password)
        VALUES (?, ?, ?, ?, ?, ?)
        RETURNING person_id;
    """;

    private static final String UPDATE_PERSON_BY_EMPLOYEE_ID = """
        UPDATE bank.persons
        SET first_name = ?, last_name = ?, phone = ?, email = ?, login = ?, password = COALESCE(?, password)
        WHERE person_id = (SELECT person_id FROM bank.employees WHERE employee_id = ?);
    """;

    private static final String DELETE_EMPLOYEE = """
        DELETE FROM bank.employees WHERE employee_id = ?
        RETURNING person_id;
    """;

    private static final String DELETE_PERSON = """
        DELETE FROM bank.persons WHERE person_id = ?;
    """;

    private static final String SELECT_EMPLOYEE_BY_LOGIN = """
        SELECT e.employee_id, e.person_id, p.first_name, p.last_name,
               p.phone, p.email, p.login, p.password
        FROM bank.employees e JOIN bank.persons p ON p.person_id = e.person_id
        WHERE p.login = ?;
    """;

    @Override
    public Employee selectEmployeeById(int id) {
        try (Connection conn = ConnectionUtil.getConnection();
             PreparedStatement ps = SqlHelper.prepareStatement(conn, SELECT_EMPLOYEE_BY_ID, id);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? createEmployeeByResultSet(rs) : null;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error selecting employee by ID", sqle);
        }
    }

    @Override
    public List<Employee> selectAllEmployees() {
        List<Employee> employees = new ArrayList<>();

        try (Connection conn = ConnectionUtil.getConnection();
             PreparedStatement ps = SqlHelper.prepareStatement(conn, SELECT_ALL_EMPLOYEES);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                employees.add(createEmployeeByResultSet(rs));
            }
        } catch (SQLException sqle) {
            throw new DataAccessException("Error selecting all employees", sqle);
        }
        return employees;
    }
    
    @Override
    public boolean insertIntoEmployees(Employee emp) {
        try (Connection conn = ConnectionUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int personId;
                try (PreparedStatement ps = SqlHelper.prepareStatement(conn, INSERT_PERSON,
                        emp.getFirst_name(), emp.getLast_name(), emp.getPhone(),
                        emp.getEmail(), emp.getLogin(),
                        PasswordUtil.hashPassword(emp.getPassword()));
                     ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) { conn.rollback(); return false; }
                    personId = rs.getInt("person_id");
                }

                int employeeId;
                try (PreparedStatement ps = SqlHelper.prepareStatement(conn, INSERT_EMPLOYEE, personId);
                     ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) { conn.rollback(); return false; }
                    employeeId = rs.getInt("employee_id");
                }

                conn.commit();
                emp.setPerson_id(personId);
                emp.setEmployee_id(employeeId);
                return true;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException sqle) {
            throw new DataAccessException("Error inserting employee", sqle);
        }
    }

    @Override
    public boolean updateEmployeeById(Employee emp, int id) {
        String hashedPassword = emp.getPassword() == null || emp.getPassword().isBlank() ? null : PasswordUtil.hashPassword(emp.getPassword());
        try (Connection conn = ConnectionUtil.getConnection();
             PreparedStatement ps = SqlHelper.prepareStatement(conn, UPDATE_PERSON_BY_EMPLOYEE_ID,
                     emp.getFirst_name(), emp.getLast_name(), emp.getPhone(),
                     emp.getEmail(), emp.getLogin(), hashedPassword, id)) {
            return ps.executeUpdate() > 0;
        } catch (SQLException sqle) {
            throw new DataAccessException("Error updating employee by ID", sqle);
        }
    }

    public boolean deleteEmployeeById(int id) {
        try (Connection conn = ConnectionUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int personId;
                try (PreparedStatement ps = SqlHelper.prepareStatement(
                         conn, DELETE_EMPLOYEE, id);
                     ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) { conn.rollback(); return false; }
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
            throw new DataAccessException("Error deleting employee by ID", sqle);
        }
    }

    @Override
    public Employee selectEmployeeByLoginAndPassword(String login, String password) {
        try (Connection conn = ConnectionUtil.getConnection();
             PreparedStatement ps = SqlHelper.prepareStatement(
                conn, SELECT_EMPLOYEE_BY_LOGIN, login);
             ResultSet rs = ps.executeQuery()) {

            if (!rs.next()) {
                return null;
            }
            
            String hashedPassword = rs.getString("password");
            if (!PasswordUtil.verifyPassword(password, hashedPassword)) {
                return null;
            }
            return createEmployeeByResultSet(rs);
        } catch (SQLException sqle) {
            throw new DataAccessException("Error selecting employee by login and password", sqle);
        }
    }

    private Employee createEmployeeByResultSet(ResultSet rs) throws SQLException {
        return new Employee(
            rs.getInt("employee_id"),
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