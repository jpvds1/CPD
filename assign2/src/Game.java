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
        boolean readyClient1 = false;
        boolean readyClient2 = false;
        while (!readyClient1 || !readyClient2) {
            if (!clients.get(0).gameMessagesEmpty() && clients.get(0).getGameMessage().equals("GAME_ACKNOWLEDGE")) {
                readyClient1 = true;
            }
            if (!clients.get(1).gameMessagesEmpty() && clients.get(1).getGameMessage().equals("GAME_ACKNOWLEDGE")) {
                readyClient2 = true;
            }
        }
        System.out.println("Both players are ready");
        return true;
    }

    public void start() {
        System.out.println("Starting game with " + clients.size() + " players");

        if (playersReady()) {
            System.out.println("All players are ready");
        }

        while (true);
    }

    @Override
    public void run() {
        start();
    }
}
