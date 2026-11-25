package dao;
import java.util.List;
import model.Customer;

public interface CustomerDAO {

    public Customer selectCustomerByName(String name);
    public List<Customer> selectAllCustomers();
    
    public Boolean insertIntoCustomers(Customer cust);
    public Boolean updateCustomerByName(String name, Customer cust);
    public Boolean deleteCustomerByName(String name);
}
