package model;

import java.math.BigDecimal;

public class BankAccount {
    private int account_id; 
    private int customer_id;
    private BigDecimal balance;
    private int account_type_id;
    private String status;


    public BankAccount(
        int account_id, int customer_id,
        BigDecimal balance, int account_type_id,
        String status
    ) {
        this.account_id = account_id;
        this.customer_id = customer_id;
        this.balance = balance;
        this.account_type_id = account_type_id;
        this.status = status;
    }

    public int getAccount_id() {
        return account_id;
    }

    public void setAccount_id(int account_id) {
        this.account_id = account_id;
    }

    public int getCustomer_id() {
        return customer_id;
    }

    public void setCustomer_id(int customer_id) {
        this.customer_id = customer_id;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public int getAccount_type_id() {
        return this.account_type_id;
    }

    public void setAccount_type_id(int account_type_id) {
        this.account_type_id = account_type_id;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
