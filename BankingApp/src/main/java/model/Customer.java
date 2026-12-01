package model;

public class Customer extends Person {
    private int customer_id;
    private int person_id;

    public Customer(
        int customer_id, int person_id,
        String first_name, String last_name,
        String phone, String email, String login,
        String password
    ) {
        super(person_id, first_name, last_name, phone, email, login, password);
        this.customer_id = customer_id;
    }

    public int getCustomer_id() {
        return this.customer_id;
    }

    public void setCustomer_id(int customer_id) {
        this.customer_id = customer_id;
    }

    public int getPerson_id() {
        return this.person_id;
    }

    public void setPerson_id(int person_id) {
        this.person_id = person_id;
    }
}
