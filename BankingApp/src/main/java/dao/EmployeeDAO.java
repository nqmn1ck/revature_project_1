package dao;
import java.util.List;
import model.Employee;

public interface EmployeeDAO {

    public Employee selectEmployeeById(int id);
    public List<Employee> selectAllEmployees();
    
    public Boolean insertIntoEmployees(Employee emp);
    public Boolean updateEmployeeById(Employee emp, int id);
    public Boolean deleteEmployeeById(int id);
}