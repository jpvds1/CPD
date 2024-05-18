package Server;

import Utils.Pair;

import java.util.*;

// Game class to manage a game of tic-tac-toe
public class Game implements Runnable {
    // Constants
    private static final int TURNS_LIMIT = 50;
    private static final int BOARD_SIZE = 9;
    private static final int COLUMN_SIZE = 3;
    private static final int ROW_SIZE = 3;

    // Instance variables
    private final List<ClientHandler> clients; // List of clients playing the game
    private int turnsLeft; // Number of turns left in the game
    private final Queue<Pair<Integer, Boolean>> board; // Queue to store the moves made by the players
    private final List<Integer> boardList; // List to store the state of the board
    private final boolean ranked; // Boolean to determine if the game is ranked
    private final int players; // Number of players in the game

    // Constructor to initialize the Game object for a casual game
    public Game(int players, List<ClientHandler> clients) {
        this(players, clients, false);
    }

    // Constructor to initialize the Game object
    public Game(int players, List<ClientHandler> clients, boolean ranked) {
        this.players = players;
        this.clients = clients;
        this.turnsLeft = TURNS_LIMIT;
        this.ranked = ranked;
        this.board = new LinkedList<>();
        boardList = new ArrayList<>(Collections.nCopies(BOARD_SIZE, 0));
    }

    // Public methods

    // Method to start the game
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
                    if (board.size() == 6) {
                        boardList.set(board.poll().getFirst(), 0);
                    }
                    board.add(new Pair<Integer, Boolean>(moveInt, turn == 0));
                    boardList.set(moveInt, turn == 0 ? 1 : 2);
                    break;
                }
            }


            if (checkWinCondition()) {
                clients.get(turn).sendMessage("WIN");
                clients.get((turn + 1) % 2).sendMessage("LOSE");
                if (ranked) {
                    int rank;
                    rank = clients.get(turn).getPlayer().getRank() + 10;
                    clients.get(turn).getPlayer().setRank(rank);
                    Server.database.updateRank(clients.get(turn).getPlayer().getUsername(), rank);
                    clients.get(turn).sendMessage("RANK_" + rank);
                    rank = clients.get((turn + 1) % 2).getPlayer().getRank() - 10;
                    clients.get((turn + 1) % 2).getPlayer().setRank(rank);
                    Server.database.updateRank(clients.get((turn + 1) % 2).getPlayer().getUsername(), rank);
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

    // Method required to implement the Runnable interface
    @Override
    public void run() {
        if (!Thread.currentThread().isInterrupted()) {
            start();
        }
    }

    // Private methods

    // Method to send a message to all players
    private void sendToAll(String message) {
        System.out.println("Sending message to all players: " + message);
        for (ClientHandler client : clients) {
            client.sendMessage(message);
        }
    }

    // Method to receive a message from all players
    private void receiveFromAll(String message) {
        // Create a list to keep track of which players are ready
        List<Boolean> ready = new ArrayList<Boolean>();
        for (int i = 0; i < clients.size(); i++) {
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

    // Method to receive a message from a player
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

    // Method to check if all players are ready
    public boolean playersReady() {
        sendToAll("GAME_FOUND");

        receiveFromAll("GAME_ACKNOWLEDGE");

        System.out.println("Both players are ready");
        return true;
    }

    // Method to convert the board to a string
    private String boardToString() {
        StringBuilder boardString = new StringBuilder();
        for (Integer i : boardList) {
            boardString.append(i);
        }
        return boardString.toString();
    }

    // Method to check if a move is valid
    private int checkValidMove(String move) {
        move = move.substring(5);
        System.out.println("Checking move: " + move);
        int boardIndex = -1;

        // Create a copy of the board
        Queue<Pair<Integer, Boolean>> boardCopy = new LinkedList<>(board);

        // Remove the oldest move if the board is full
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

    // Method to check if a player has won
    private boolean checkWinCondition() {
        int[][] winConditions = {
                {0, 1, 2}, {3, 4, 5}, {6, 7, 8}, // Horizontal
                {0, 3, 6}, {1, 4, 7}, {2, 5, 8}, // Vertical
                {0, 4, 8}, {2, 4, 6}             // Diagonal
        };

        for (int[] condition : winConditions) {
            int firstCell = condition[0];
            if (boardList.get(firstCell) != 0 &&
                    boardList.get(firstCell).equals(boardList.get(condition[1])) &&
                    boardList.get(firstCell).equals(boardList.get(condition[2]))) {
                return true;
            }
        }
        return false;
    }

    // Method to ask players if they want to play again
    private void askPlayAgain() {
        List<Boolean> gotAnswer = new ArrayList<Boolean>();
        String message;
        for (int i = 0; i < clients.size(); i++) {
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

}