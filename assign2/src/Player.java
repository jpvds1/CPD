import java.nio.channels.SocketChannel;

public class Player {
    private String username;
    private int rank;
    private String token;
    private SocketChannel socketChannel;

    public Player(String username, int rank, String token, SocketChannel socketChannel) {
        this.username = username;
        this.rank = rank;
        this.token = token;
        this.socketChannel = socketChannel;
    }

    public SocketChannel getSocketChannel() {
        return socketChannel;
    }
    public String getUsername() {
        return username;
    }
    public int getRank() {
        return rank;
    }
    public String getToken() {
        return token;
    }
    public void setToken(String token) {
        this.token = token;
    }
    public void setRank(int rank) {
        this.rank = rank;
    }
}
