

public class Database {
    String url = "jdbc:mysql://localhost:3306/";
    Connection conn = null;

    public Database() {
        try (conn = DriverManager.getConnection(url)) {
        } catch (SQLException e) {
            System.out.println("Datebase connection failed: " + e.getMessage());
        }
    }

    private Client login(String username, String password, String token) {
    }

    private Client register(String username, String password, String token) {
    }

    private Client reconnect(String token) {
    }
}