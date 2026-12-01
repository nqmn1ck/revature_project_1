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
}
