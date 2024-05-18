import java.io.IOException;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.util.*;

public class Game extends Thread {
    private static final int COLUMN_SIZE = 3;
    private static final int ROW_SIZE = 3;
    private List<ClientHandler> clients;
    private int turnsLeft;
    private Queue<Pair<Integer, Boolean>> board;
    private List<Integer> boardList;
    private boolean ranked;
    private int players;
    public Game(int players, List<ClientHandler> clients) {
        this(players, clients, false);
    }
    public Game(int players, List<ClientHandler> clients, boolean ranked) {
        this.players = players;
        this.clients = clients;
        this.turnsLeft = 50;
        this.ranked = ranked;
        this.board = new LinkedList<>();
        boardList = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            boardList.add(0);
        }
    }
    private void sendToAll(String message) {
        System.out.println("Sending message to all players: " + message);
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
        for (int i = 0; i < boardList.size(); i++) {
            boardString += boardList.get(i);
        }
        return boardString;
    }
    private int checkValidMove(String move) {
        move = move.substring(5);
        System.out.println("Checking move: " + move);
        int boardIndex = -1;
        Queue<Pair<Integer, Boolean>> boardCopy = new LinkedList<>(board);
        if (boardCopy.size() == 6) boardCopy.poll();
        try {
            int row = Integer.parseInt(move.substring(0, 1));
            int col = Integer.parseInt(move.substring(2, 3));

            System.out.println("col: " + col + " row: " + row);

            if (col < 1 || col > COLUMN_SIZE || row < 1 || row > ROW_SIZE) {
                return -1;
            }
            boardIndex = (col - 1) * ROW_SIZE + row - 1;
            for (Pair<Integer, Boolean> pair : boardCopy) {
                if (pair.getFirst() == boardIndex) {
                    return -1;
                }
            }
        } catch (NumberFormatException | IndexOutOfBoundsException e) {
            System.out.println("exception");
            return -1;
        }
        return boardIndex;
    }
    private boolean checkWinCondition() {
        int[][] winConditions = {
                {0, 1, 2}, {3, 4, 5}, {6, 7, 8}, // Horizontal
                {0, 3, 6}, {1, 4, 7}, {2, 5, 8}, // Vertical
                {0, 4, 8}, {2, 4, 6}             // Diagonal
        };

        for (int[] condition : winConditions) {
            int firstCell = condition[0];
            if (boardList.get(firstCell) != 0 &&
                    boardList.get(firstCell) == boardList.get(condition[1]) &&
                    boardList.get(firstCell) == boardList.get(condition[2])) {
                return true;
            }
        }
        return false;
    }
    private void askPlayAgain() {
        List<Boolean> gotAnswer = new ArrayList<Boolean>();
        String message;
        for (ClientHandler client : clients) {
            gotAnswer.add(false);
        }
        while (gotAnswer.contains(false)) {
            try {
                for (int i = 0; i < clients.size(); i++) {
                    if (!gotAnswer.get(i) && !clients.get(i).gameMessagesEmpty()) {
                        gotAnswer.set(i, true);

                        message = clients.get(i).getGameMessage();
                        if (message.equals("PLAY_AGAIN")) {
                            Server.playerQueue.addPlayer(clients.get(i), this.ranked);
                        } else if (message.equals("NO_PLAY_AGAIN")) {
                            continue;
                        } else {
                            System.out.println("Invalid message: " + message);
                        }
                    }
                }
                Thread.sleep(100);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
    public void start() {
        System.out.println("Starting game with " + clients.size() + " players");

        if (playersReady()) {
            System.out.println("All players are ready");
        }

        String boardString;
        int turn;
        String move;
        int moveInt;

        while (turnsLeft > 0) {
            boardString = boardToString();
            turn = turnsLeft % 2;

            clients.get(turn).sendMessage("Y" + boardString + turnsLeft);
            clients.get((turn + 1) % 2).sendMessage("N" + boardString + turnsLeft);

            while (true) {
                System.out.println("Player " + turn + "'s turn");
                move = receiveFromPlayer(clients.get(turn));
                System.out.println("Player " + turn + " made move " + move);
                moveInt = checkValidMove(move);
                if (moveInt < 0) {
                    clients.get(turn).sendMessage("INVALID_MOVE");
                } else {
                    if(board.size() == 6) {
                        boardList.set(board.poll().getFirst(), 0);
                    }
                    board.add(new Pair<Integer, Boolean>(moveInt, turn == 0));
                    boardList.set(moveInt, turn == 0 ? 1 : 2);
                    break;
                }
            }


            if (checkWinCondition()) {
                clients.get(turn).sendMessage("WIN");
                clients.get(turn).getPlayer().setRank(clients.get(turn).getPlayer().getRank() + 10);
                clients.get((turn + 1) % 2).sendMessage("LOSE");
                clients.get((turn + 1) % 2).getPlayer().setRank(clients.get((turn + 1) % 2).getPlayer().getRank() - 10);
                if (ranked) {
                    int rank;
                    rank = clients.get(turn).getPlayer().getRank() + 10;
                    clients.get(turn).getPlayer().setRank(rank);
                    clients.get(turn).sendMessage("RANK_" + rank);
                    rank = clients.get((turn + 1) % 2).getPlayer().getRank() - 10;
                    clients.get((turn + 1) % 2).getPlayer().setRank(rank);
                    clients.get((turn + 1) % 2).sendMessage("RANK_" + rank);
                }
                break;
            }

            turnsLeft--;
        }

        if (turnsLeft == 0) {
            sendToAll("DRAW");
        }

        askPlayAgain();
    }
    @Override
    public void run() {
        if (!Thread.currentThread().isInterrupted()) {
        start();
        }
    }
}