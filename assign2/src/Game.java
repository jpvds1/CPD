import java.io.IOException;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.util.List;

public class Game implements Runnable{
    private List<ClientHandler> clients;

    public Game(int players, List<ClientHandler> clients) {
        this.clients = clients;
    }

    private void sendToAll(String message) {
        for (ClientHandler client : clients) {
            client.sendMessage(message);
        }
    }

    public boolean playersReady() {
        sendToAll("GAME_FOUND");
        return true;
    }

    public void start() {
        System.out.println("Starting game with " + clients.size() + " players");

        if (playersReady()) {
            System.out.println("All players are ready");
        }
    }

    @Override
    public void run() {
        start();
    }
}
