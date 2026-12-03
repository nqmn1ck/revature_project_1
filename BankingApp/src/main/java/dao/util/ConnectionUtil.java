package dao.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConnectionUtil {
    public static Connection getConnection() throws SQLException {
        String url = System.getenv("CONN_URL");
        String user = System.getenv("CONN_NAME");
        String pass = System.getenv("CONN_PASS");
        return DriverManager.getConnection(url, user, pass);
    }

    public static void main(String[] args) {
        //try (Connection conn = getConnection()) {
        //    System.out.println("Connection successful!");
        //} catch (SQLException e) {
        //    System.out.println("Connection failed: " + e.getMessage());
        //}
    }
}