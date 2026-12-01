package model;

public class Employee extends Person {
    private int employee_id;
    private int person_id;

    public Employee(
        int employee_id, int person_id,
        String first_name, String last_name,
        String phone, String email, String login,
        String password
    ) {
        super(person_id, first_name, last_name, phone, email, login, password);
        this.employee_id = employee_id;
    }

    public int getEmployee_id() {
        return this.employee_id;
    }
    
    public void setEmployee_id(int employee_id) {
        this.employee_id = employee_id;
    }

    public int getPerson_id() {
        return this.person_id;
    }

    public void setPerson_id(int person_id) {
        this.person_id = person_id;
    }
}
