package dao.postgres;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import dao.EmployeeDAO;
import dao.util.ConnectionUtil;
import model.Employee;

public class EmployeeDAOImpl implements EmployeeDAO{
    
    private static final String SELECT_EMPLOYEE_BY_ID = """
        SELECT * FROM employees WHERE employee_id = ?;
    """;

    private static final String SELECT_ALL_EMPLOYEES = """
        SELECT * FROM employees;
    """;

    private static final String INSERT_EMPLOYEE_BY_ID = """
        INSERT INTO employees (employee_id, person_id) VALUES (?, ?);
    """;

    private static final String INSERT_PERSON_BY_EMPLOYEE_ID = """
        INSERT INTO persons (person_id, first_name, last_name, phone, email, login, password) VALUES (?, ?, ?, ?, ?, ?, ?);
    """;

    private static final String UPDATE_EMPLOYEE_BY_ID = """
        UPDATE employees SET person_id = ? WHERE employee_id = ?; 
    """;

    private static final String UPDATE_PERSON_BY_EMPLOYEE_ID = """
        UPDATE persons SET first_name = ?, last_name = ?, phone = ?, email = ?, login = ?, password = ? WHERE person_id = ?;
    """;

    private static final String DELETE_EMPLOYEE_BY_ID = """
        DELETE FROM employees WHERE employee_id = ?;
    """;

    @Override
    public Employee selectEmployeeById(int id) {
        PreparedStatement ps = null;
        Employee employee = null;

        try (Connection conn = ConnectionUtil.getConnection()) {
            ps = SqlHelper.prepareStatement(conn, SELECT_EMPLOYEE_BY_ID, id); 

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                employee = createEmployeeByResultSet(rs);
            }
        } catch (SQLException sqle) {
            sqle.printStackTrace();
        }

        return employee;
    }

    @Override
    public List<Employee> selectAllEmployees() {
        PreparedStatement ps = null;
        List<Employee> employees = new ArrayList<>();

        try (Connection conn = ConnectionUtil.getConnection()) {
            ps = SqlHelper.prepareStatement(conn, SELECT_ALL_EMPLOYEES);

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                employees.add(createEmployeeByResultSet(rs));
            }
        } catch (SQLException sqle) {
            sqle.printStackTrace();
        }
        return employees;
    }
    
    @Override
    public Boolean insertIntoEmployees(Employee emp) {
        try (Connection conn = ConnectionUtil.getConnection();
        ) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = SqlHelper.prepareStatement(
                conn, INSERT_EMPLOYEE_BY_ID,
                emp.getEmployee_id(), emp.getPerson_id());
                 PreparedStatement ps2 = SqlHelper.prepareStatement(
                    conn, INSERT_PERSON_BY_EMPLOYEE_ID,
                    emp.getPerson_id(), emp.getFirst_name(),
                    emp.getLast_name(), emp.getPhone(),
                    emp.getEmail(), emp.getLogin(),
                    emp.getPassword())) { 

                int employeeRowsAffected = ps.executeUpdate();
                int personRowsAffected = ps2.executeUpdate();

                if (personRowsAffected == 0 || employeeRowsAffected == 0) {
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

    @Override
    public Boolean updateEmployeeById(Employee emp, int id) {
        try (Connection conn = ConnectionUtil.getConnection();
        ) {  
            conn.setAutoCommit(false);
            try (
                PreparedStatement ps = SqlHelper.prepareStatement(
                    conn, UPDATE_EMPLOYEE_BY_ID,
                    emp.getPerson_id(), id); 
                PreparedStatement ps2 = SqlHelper.prepareStatement(
                    conn, UPDATE_PERSON_BY_EMPLOYEE_ID, 
                    emp.getFirst_name(), emp.getLast_name(),
                    emp.getPhone(), emp.getEmail(),
                    emp.getLogin(), emp.getPassword(),
                    emp.getPerson_id())) {
                
                int employeeRowsAffected = ps.executeUpdate();
                int personRowsAffected = ps2.executeUpdate();

                if (personRowsAffected == 0 || employeeRowsAffected == 0) {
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
    public Boolean deleteEmployeeById(int id) {
        try (Connection conn = ConnectionUtil.getConnection();
            PreparedStatement ps = SqlHelper.prepareStatement(conn, DELETE_EMPLOYEE_BY_ID, id)
        ) {

            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException sqle) {
            sqle.printStackTrace();
        }

        return true;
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
            rs.getString("password")
        );
    }

}