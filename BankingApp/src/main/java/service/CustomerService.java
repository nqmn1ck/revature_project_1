package service;

import model.Customer;

public interface CustomerService {
    Customer registerCustomer(Customer customer);
    Customer authenticateCustomer(String login, String password);
    Customer getCustomerProfile(int customerId);
    void updateCustomerProfile(Customer customer);
}
