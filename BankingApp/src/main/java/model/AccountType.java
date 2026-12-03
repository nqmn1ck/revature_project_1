package model;

public enum AccountType {
    CHECKING(1, "Checking"),
    SAVINGS(2, "Savings");

    private final int type_id;
    private final String type_name;

    AccountType(int type_id, String type_name) {
        this.type_id = type_id;
        this.type_name = type_name;
    }

    public int getType_id() {
        return this.type_id;
    }

    public String getType_name() {
        return this.type_name;
    }

    public static AccountType fromId(int id) {
        for (AccountType type : AccountType.values()) {
            if (type.getType_id() == id) {
                return type;
            }
        }
        throw new IllegalArgumentException("Invalid account type ID: " + id);
    }

}
