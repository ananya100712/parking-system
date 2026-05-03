import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * DBConnection
 * Centralised helper to obtain a MySQL connection.
 *
 * Update URL, USER and PASSWORD to match your MySQL setup.
 */
public class DBConnection {

    // ---- UPDATE THESE VALUES TO MATCH YOUR MYSQL SETUP ----
    private static final String URL =
            "jdbc:mysql://localhost:3306/parking_system?useSSL=false&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASSWORD = "";   // <-- change if needed
    // --------------------------------------------------------

    /**
     * Returns a fresh Connection object.
     * The caller is responsible for closing it (try-with-resources is ideal).
     */
    public static Connection getConnection() throws SQLException {
        try {
            // Load the MySQL JDBC driver (required for older containers).
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC Driver not found. "
                    + "Place mysql-connector-j-*.jar in WEB-INF/lib/", e);
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
