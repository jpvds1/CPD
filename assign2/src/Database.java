import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Database {
    String url = "jdbc:mysql://localhost:3306/";
    Connection conn = null;

    public Database() {
        try {
            conn = DriverManager.getConnection(url);
        } catch (SQLException e) {
            System.out.println("Database connection failed: " + e.getMessage());
        }
    }

    private Player login(String username, String password, String token) {
        return new Player();
    }

    private Player register(String username, String password, String token) {
        return new Player();
    }

    private Player reconnect(String token) {
        return new Player();
    }
}
