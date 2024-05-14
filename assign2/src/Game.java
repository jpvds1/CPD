import java.io.IOException;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.util.ArrayList;
import java.util.List;

public class Game implements Runnable{
    private List<ClientHandler> clients;
    private int turnsLeft;
    private List<Integer> board;

    public Game(int players, List<ClientHandler> clients) {
        this.clients = clients;
        this.turnsLeft = 50;
        this.board = new ArrayList<Integer>();
        for (int i = 0; i < 9; i++) {
            board.add(0);
        }
    }

    private void sendToAll(String message) {
        for (ClientHandler client : clients) {
            client.sendMessage(message);
        }
    }

    private void receiveFromAll(String message) {
        List<Boolean> ready = new ArrayList<Boolean>();
        for (ClientHandler client : clients) {
            ready.add(false);
        }
        while (ready.contains(false)) {

            try {
                for (int i = 0; i < clients.size(); i++) {
                    if (!ready.get(i) && !clients.get(i).gameMessagesEmpty() && clients.get(i).getGameMessage().equals(message)) {
                        ready.set(i, true);
                    }
                }
                Thread.sleep(100);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private String receiveFromPlayer(ClientHandler client) {
        while (client.gameMessagesEmpty()) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        return client.getGameMessage();
    }

    public boolean playersReady() {
        sendToAll("GAME_FOUND");

        receiveFromAll("GAME_ACKNOWLEDGE");

        System.out.println("Both players are ready");
        return true;
    }

    private String boardToString() {
        String boardString = "";
        for (int i = 0; i < 9; i++) {
            boardString += board.get(i);
        }
        return boardString;
    }

    private boolean checkValidMove(String move) {
        return true;
    }

    private boolean checkWinCondition() {
        return false;
    }

    public void start() {
        System.out.println("Starting game with " + clients.size() + " players");

        if (playersReady()) {
            System.out.println("All players are ready");
        }

        String boardString;
        int turn;
        String move;

        while (turnsLeft > 0) {
            boardString = boardToString();
            turn = turnsLeft % 2;

            clients.get(turn).sendMessage("Y" + boardString);
            clients.get((turn + 1) % 2).sendMessage("N" + boardString);

            while (true) {
                move = receiveFromPlayer(clients.get(turn));
                if (checkValidMove(move)) {
                    //board mechanics
                    break;
                } else {
                    clients.get(turn).sendMessage("INVALID_MOVE");
                }
            }

            if (checkWinCondition()) {
                break;
            }
        }
    }

    @Override
    public void run() {
        start();
    }
}
