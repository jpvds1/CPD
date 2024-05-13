import java.net.Socket;
import java.nio.channels.SocketChannel;
import java.util.List;

public class Game implements Runnable{
    private List<SocketChannel> userSockets;

    public Game(int players, List<SocketChannel> userSockets) {
        this.userSockets = userSockets;
    }

    public void start() {
// Code to start the game
        System.out.println("Starting game with " + userSockets.size() + " players");

    }

    @Override
    public void run() {
        start();
    }
}
