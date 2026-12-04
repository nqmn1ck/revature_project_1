package service;

import model.Customer;

public interface CustomerService {
    boolean registerCustomer(Customer customer);
    Customer selectCustomerByLoginAndPassword(String login, String password);
    Customer getCustomer(AuthContext ctx, int customerId);
    boolean updateCustomer(AuthContext ctx, int customerId, Customer customer);
    boolean deleteCustomer(AuthContext ctx, int customerId);
}