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

    private Client login(String username, String password, String token) {
        return new Client();
    }

    private Client register(String username, String password, String token) {
        return new Client();
    }

    private Client reconnect(String token) {
        return new Client();
    }
}
