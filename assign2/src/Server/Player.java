package Server;

public class Player {
    private final String username; // Player's username
    private int rank;        // Player's rank
    private String token;    // Player's token for authentication

    // Constructor to initialize the Player object
    public Player(String username, int rank, String token) {
        this.username = username;
        this.rank = rank;
        this.token = token;
    }

    // Getter for the username
    public String getUsername() {
        return username;
    }

    // Getter for the rank
    public int getRank() {
        return rank;
    }

    // Getter for the token
    public String getToken() {
        return token;
    }

    // Setter for the token
    public void setToken(String token) {
        this.token = token;
    }

    // Setter for the rank
    public void setRank(int rank) {
        this.rank = rank;
    }
}
