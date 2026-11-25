package dao;
import java.util.List;
import model.Employee;

public interface EmployeeDAO {

    public Employee selectEmployeeByName(String name);
    public List<Employee> selectAllEmployees();
    
    public Boolean insertIntoEmployees(Employee emp);
    public Boolean updateEmployeeByName(String name, Employee emp);
    public Boolean deleteEmployeeByName(String name);
}