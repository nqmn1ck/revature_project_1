package dao;
import java.util.List;
import model.Employee;

public interface EmployeeDAO {

    public Employee selectEmployeeById(int id);
    public List<Employee> selectAllEmployees();
    
    public boolean insertIntoEmployees(Employee emp);
    public boolean updateEmployeeById(Employee emp, int id);
    public boolean deleteEmployeeById(int id);
    public Employee selectEmployeeByLoginAndPassword(String login, String password);
}