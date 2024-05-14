import java.io.IOException;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.util.*;

public class Game implements Runnable{
    private List<ClientHandler> clients;
    private int turnsLeft;
    private Queue<Pair<Integer, Boolean>> board;

    public Game(int players, List<ClientHandler> clients) {
        this.clients = clients;
        this.turnsLeft = 50;
        this.board = new LinkedList<>();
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
        List<Integer> boardList = new ArrayList<Integer>();
        for (int i = 0; i < 9; i++) {
            boardList.add(0);
        }
        for (Pair<Integer, Boolean> pair : board) {
            boardList.set(pair.getFirst(), pair.getSecond() ? 1 : 2);
        }
        String boardString = "";
        for (int i = 0; i < boardList.size(); i++) {
            boardString += boardList.get(i);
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
                System.out.println("Player " + turn + "'s turn");
                move = receiveFromPlayer(clients.get(turn));
                System.out.println("Player " + turn + " made move " + move);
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

            turnsLeft--;
        }
    }

    @Override
    public void run() {
        start();
    }
}

class Pair<T, U> {
    private final T first;
    private final U second;

    public Pair(T first, U second) {
        this.first = first;
        this.second = second;
    }

    public T getFirst() {
        return first;
    }

    public U getSecond() {
        return second;
    }

    @Override
    public String toString() {
        return "(" + first + ", " + second + ")";
    }
}
