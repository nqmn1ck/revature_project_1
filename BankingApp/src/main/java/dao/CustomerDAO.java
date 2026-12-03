package dao;
import java.util.List;
import model.Customer;

public interface CustomerDAO {

    public Customer selectCustomerById(int id);
    public Customer selectCustomerByLoginAndPassword(String login, String password);
    public List<Customer> selectAllCustomers();
    
    public boolean insertIntoCustomers(Customer cust);
    public boolean updateCustomerById(Customer cust, int id);
    public boolean deleteCustomerById(int id);
}