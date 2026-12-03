package service;

import model.Customer;

public interface CustomerService {
    boolean registerCustomer(Customer customer);
    Customer selectCustomerByLoginAndPassword(String login, String password);
    Customer getCustomer(int customerId);
    boolean updateCustomer(int customerId,Customer customer);
    boolean deleteCustomer(int customerId);
}