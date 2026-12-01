package model;

import java.math.BigDecimal;

public class Transaction {
    private int transaction_id;
    private int account_id;
    private int initiated_by_employee_id;
    private BigDecimal amount;
    private String date;
    private String transaction_type;
    private BigDecimal resulting_balance;

    public Transaction(
        int transaction_id, int account_id,
        int initiated_by_employee_id, BigDecimal amount,
        String date, String transaction_type,
        BigDecimal resulting_balance
    ) {
        this.transaction_id = transaction_id;
        this.account_id = account_id;
        this.initiated_by_employee_id = initiated_by_employee_id;
        this.amount = amount;
        this.date = date;
        this.transaction_type = transaction_type;
        this.resulting_balance = resulting_balance;
    }

    public int getTransaction_id() {
        return this.transaction_id;
    }

    public void setTransaction_id(int transaction_id) {
        this.transaction_id = transaction_id;
    }

    public int getAccount_id() {
        return this.account_id;
    }

    public void setAccount_id(int account_id) {
        this.account_id = account_id;
    }

    public int getInitiated_by_employee_id() {
        return this.initiated_by_employee_id;
    }

    public void setInitiated_by_employee_id(int initiated_by_employee_id) {
        this.initiated_by_employee_id = initiated_by_employee_id;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getTransaction_type() {
        return transaction_type;
    }

    public void setTransaction_type(String transaction_type) {
        this.transaction_type = transaction_type;
    }

    public BigDecimal getResulting_balance() {
        return resulting_balance;
    }

    public void setResulting_balance(BigDecimal resulting_balance) {
        this.resulting_balance = resulting_balance;
    }
}