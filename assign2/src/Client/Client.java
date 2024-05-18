package Client;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedList;
import java.util.Queue;
import java.io.BufferedReader;
import java.io.FileReader;

public class Client {
    private final String serverAddress;  // Server address
    private final int serverPort;        // Server port
    private SocketChannel socketChannel; // Socket channel for communication
    private final Queue<String> messages; // Queue to store received messages
    private final GUI gui;               // GUI object for user interaction
    private int alreadyQueued; // Flag to check if already queued for a game

    // Constructor
    public Client(String serverAddress, int serverPort) {
        this.serverAddress = serverAddress;
        this.serverPort = serverPort;
        this.messages = new LinkedList<>();
        this.gui = new GUI();
        this.alreadyQueued = 0;
    }

    // Connection Methods

    // Connect to the server
    private void connect() throws IOException {
        socketChannel = SocketChannel.open();
        socketChannel.connect(new InetSocketAddress(serverAddress, serverPort));
        System.out.println("Connected to server");
    }


    // Disconnect from the server
    private void disconnect() throws IOException {
        send("DISCONNECT");
        if (socketChannel != null && socketChannel.isOpen()) {
            socketChannel.close();
        }
        System.out.println("Disconnected from server");
        System.exit(0);
    }

    // Authentication Methods

    // Authenticate the user
    private Boolean authenticate() throws IOException {
        send("AUTH"); // Send authentication request to server
        String receivedMessage = receive();
        if (receivedMessage == null || !receivedMessage.equals("AUTH_ACKNOWLEDGE")) {
            System.out.println("Authentication failed");
            return false;
        }

        // Check if token is accepted
        if (tokenLogin()) {
            return check_reconnect(); // Check if user is already queued for a game
        }
        ;

        int choice = gui.startMenu();
        switch (choice) {
            case 1:
                return login();
            case 2:
                return register();
            case 3:
                disconnect();
                break;
        }
        return false;
    }

    // Login the user
    private Boolean login() throws IOException {
        send("LOGIN"); // Send login request to server
        String receivedMessage = receive();
        if (receivedMessage == null || !receivedMessage.equals("USERNAME_REQUEST")) { // Check if username request is received
            System.out.println("Login failed");
            return false;
        }

        // Get username from user
        String message;
        label:
        while (true) {
            System.out.println("Enter your username:");
            message = gui.getUserInput();
            send(message);
            receivedMessage = receive();

            switch (receivedMessage) {
                case "USERNAME_INVALID":  // Check if username is invalid
                    System.out.println("Invalid username. Please try again.");
                    break;
                case "USERNAME_IN_USE":  // Check if username is already in use
                    System.out.println("Username already logged in.");
                    break;
                case "PASSWORD_REQUEST":  // Check if password request is received
                    System.out.println("Username accepted.");
                    break label;
            }
        }

        // Get password from user
        while (true) {
            System.out.println("Enter your password:");
            message = gui.getUserInput();
            send(message);
            receivedMessage = receive();

            switch (receivedMessage) {
                case "PASSWORD_INVALID" ->  // Check if password is invalid
                        System.out.println("Invalid password. Please try again.");
                case "LOGIN_SUCCESS" -> {
                    System.out.println("Login successful.");
                    return true;  // Check if login is successful
                }
                case "ALREADY_LOGGED" -> {
                    System.out.println("Selected user is already logged in");
                    return login();  // Check if user is already logged in
                }
            }
        }
    }

    // Register the user
    private Boolean register() throws IOException {
        send("REGISTER"); // Send register request to server
        String receivedMessage = receive();
        if (receivedMessage == null || !receivedMessage.equals("USERNAME_REQUEST")) { // Check if username request is received
            System.out.println("Registration failed");
            return false;
        }

        String username;
        String password;

        // Get username from user
        while (true) {
            System.out.println("Enter your username:");
            username = gui.getUserInput();
            if (username.length() < 3) {
                System.out.println("Username must be at least 3 characters long.");
                continue;
            }
            send(username);
            receivedMessage = receive();

            if (receivedMessage.equals("USERNAME_INVALID")) { // Check if username is invalid
                System.out.println("Username already in use. Please try again.");
            } else if (receivedMessage.equals("PASSWORD_REQUEST")) { // Check if password request is received
                System.out.println("Username accepted.");
                break;
            } else {
                System.out.println("Unexpected Error.");
                return false;
            }
        }

        // Get password from user
        while (true) {
            System.out.println("Enter your password:");
            password = gui.getUserInput();
            if (password.length() < 8) {
                System.out.println("Password must be at least 8 characters long.");
                continue;
            }
            send(password);
            receivedMessage = receive();

            if (receivedMessage.equals("REGISTER_SUCCESS")) { // Check if registration is successful
                System.out.println("Registration successful.");

                // Save new token to file
                receivedMessage = receive();
                Path filePath = Paths.get("../Client/token.txt");
                try {
                    Files.writeString(filePath, receivedMessage);
                } catch (IOException e) {
                    System.err.println("An error occurred: " + e.getMessage());
                }
                return true;
            } else {
                System.out.println("Unexpected Error.");
                return false;
            }
        }
    }

    // Attempt login with token
    private Boolean tokenLogin() throws IOException {
        // Load token from file
        String token = loadFromFile("../Client/token.txt");
        if (token.isEmpty()) {
            send("NO_TOKEN");
            return false;
        }

        // Send token request to server
        send("TOKEN");
        String receivedMessage = receive();
        if (receivedMessage == null || !receivedMessage.equals("TOKEN_ACKNOWLEDGE")) {
            return false;
        }

        // Send token to server
        send(token);

        receivedMessage = receive();
        if (receivedMessage == null) {
            System.out.println("Unexpected Error.");
            return false;
        }
        if (receivedMessage.equals("TOKEN_INVALID")) { // Check if token is invalid
            return false;
        }
        if (receivedMessage.equals("TOKEN_SUCCESSFULL")) { // Check if token is successful
            return true;
        }

        System.out.println("Unexpected Error.");
        return false;
    }

    // Check if user is already queued for a game
    private boolean check_reconnect() {
        String message = receive();
        switch (message) {
            case "RECONNECT": // User reconnected but is not queued
                this.alreadyQueued = 0;
                break;
            case "RECONNECT_CASUAL": // User reconnected and is already queued for a casual game
                this.alreadyQueued = 1;
                break;
            case "RECONNECT_RANKED": // User reconnected and is already queued for a ranked game
                this.alreadyQueued = 2;
                break;
            default:
                System.out.println("Unexpected Error.");
                return false;
        }
        return true;
    }

    // Game Methods

    // Join a game/leaderboard
    private boolean joinGame() throws IOException, InterruptedException {
        int choice = gui.mainMenu();
        switch (choice) {
            case 1:
                casualGame();
                break;
            case 2:
                rankedGame();
                break;
            case 3:
                leaderboard();
                break;
            case 4:
                return false;
        }
        return true;
    }

    // Play a casual game
    private void casualGame() throws IOException, InterruptedException {
        send("CASUAL_REQUEST");

        String receivedMessage = receive();
        if (receivedMessage != null && receivedMessage.equals("CASUAL_ACKNOWLEDGE")) {
            System.out.println("Casual game queue");
        }

        do {
            waitingForGame();
        } while (playAgain());
    }

    // Play a ranked game
    private void rankedGame() throws IOException, InterruptedException {
        send("RANKED_REQUEST");

        String receivedMessage = receive();
        if (receivedMessage != null && receivedMessage.equals("RANKED_ACKNOWLEDGE")) {
            System.out.println("Ranked game queue");
        }

        do {
            waitingForGame();

            receivedMessage = receive();
            if (receivedMessage != null && receivedMessage.startsWith("RANK_")) {
                gui.displayRank(receivedMessage.substring(5));
            } else {
                System.out.println("Unexpected Error.");
            }
        } while (playAgain());
    }

    // Display leaderboard
    private void leaderboard() throws IOException {
        send("LEADERBOARD_REQUEST");
        String receivedMessage = receive();
        gui.displayLeaderboard(receivedMessage);
    }

    // Wait for game acknowledgment and reply
    private void waitingForGame() throws IOException, InterruptedException {
        String receivedMessage;
        while (true) {

            receivedMessage = receive();
            if (receivedMessage == null) {
                System.out.println("Unexpected Error.");
                return;
            }
            if (receivedMessage.equals("GAME_FOUND")) {
                System.out.println("Game found");
                send("GAME_ACKNOWLEDGE");
                gameLoop();
                break;
            }
        }
    }

    // Game logic
    private void gameLoop() throws IOException {
        String receivedMessage;
        String board;
        int turnsLeft;

        while (true) {
            receivedMessage = receive();
            if (receivedMessage == null) {
                System.out.println("Unexpected Error.");
                break;
            }

            switch (receivedMessage) {
                case "INVALID_MOVE": // Move is invalid, ask for new move
                    System.out.println("Invalid move. Please try again.");
                    send("MOVE_" + gui.getUserInput());
                    continue;
                case "WIN": // Player wins
                    System.out.println("You win!");
                    return;
                case "LOSE": // Player loses
                    System.out.println("You lose!");
                    return;
                case "DRAW": // Game is a draw
                    System.out.println("It's a draw!");
                    return;
                default: // Update board, turns left and ask for move
                    board = receivedMessage.substring(1, 10);
                    turnsLeft = Integer.parseInt(receivedMessage.substring(10));

                    if (receivedMessage.startsWith("Y")) {
                        System.out.println("Your turn (col,row) (" + turnsLeft + " turns left)");
                        gui.drawBoard(board);
                        System.out.println("Enter your move:");
                        send("MOVE_" + gui.getUserInput());
                    } else if (receivedMessage.startsWith("N")) {
                        System.out.println("Opponent's turn (" + turnsLeft + " turns left)");
                        gui.drawBoard(board);
                    } else {
                        System.out.println("Unexpected Error.");
                        return;
                    }
            }
        }
    }

    // Play again, back to menu or exit
    private boolean playAgain() throws IOException, InterruptedException {
        int choice = gui.playAgain();

        switch (choice) {
            case 1:
                send("PLAY_AGAIN");
                return true;
            case 2:
                send("NO_PLAY_AGAIN");
                return false;
            case 3:
                disconnect();
        }
        return false;
    }

    // Specific reconnect to queue case method
    private void reconnectToQueue() throws IOException, InterruptedException {
        do {
            waitingForGame();
            if (alreadyQueued == 2) {
                String receivedMessage = receive();
                if (receivedMessage != null && receivedMessage.startsWith("RANK_")) {
                    gui.displayRank(receivedMessage.substring(5));
                } else {
                    System.out.println("Unexpected Error.");
                }
            }
        } while (playAgain());
    }

    // Communication Methods

    // Send message to server
    private void send(String message) throws IOException {
        ByteBuffer buffer = ByteBuffer.wrap(message.getBytes(StandardCharsets.UTF_8));
        socketChannel.write(buffer);
    }

    // Receive message from server and send to handler
    private String receiveMessage() throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(1024);
        int bytesRead = socketChannel.read(buffer);
        if (bytesRead == -1) {
            System.out.println("Connection closed by server");
            return null;
        }

        buffer.flip();
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        String message = new String(bytes, StandardCharsets.UTF_8);

        if (handleMessageCases(message)) {
            return null;
        }

        return message;
    }

    // Wait for message to be added to the queue
    private String receive() {
        while (this.messages.isEmpty()) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
        return messages.poll();
    }

    // A thread to receive messages
    private void receiveThread() {
        Thread receiveThread = new Thread(() -> {
            while (true) {
                try {
                    String message = receiveMessage();
                    if (message != null) { // Add message to queue
                        messages.add(message);
                    }
                } catch (IOException e) {
                    System.out.println("Error: " + e.getMessage());
                    break;
                }
            }
        });
        receiveThread.start();
    }

    // Handle special cases of messages
    private boolean handleMessageCases(String message) throws IOException {
        if (message == null) {
            return false;
        }

        String response;
        switch (message) {
            case "TERMINATE": // Server asks for termination
                System.out.println("Server terminated connection");
                socketChannel.close();
                System.exit(0);
                break;
            case "TIMED_OUT": // Server timed out
                System.out.println("Disconnected by server");
                disconnect();
                return true;
            case "SERVER_PING": // Server ping, client pong
                response = "CLIENT_PONG";
                send(response);
                return true;
            default:
                if (message.startsWith("NEW_TOKEN_")) { // Server sends new token, update token file
                    String token = message.substring(10);
                    Path filePath = Paths.get("../Client/token.txt");
                    try {
                        Files.writeString(filePath, token);
                    } catch (IOException e) {
                        System.err.println("An error occurred: " + e.getMessage());
                    }
                    return true;
                }
                return false;
        }
        return false;
    }

    // Utility Methods

    // Load token from file
    private String loadFromFile(String filename) {
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            return br.readLine();
        } catch (IOException e) {
            System.err.println("Error reading file: " + e.getMessage());
            return "";
        }
    }

    // Main Method
    public static void main(String[] args) {
        String serverAddress;
        int serverPort;

        if (args.length != 2) {
            serverAddress = "localhost";
            serverPort = 8080;
        } else {
            serverAddress = args[0];
            serverPort = Integer.parseInt(args[1]);
        }

        try {
            Client client = new Client(serverAddress, serverPort);
            client.connect();
            client.receiveThread();

            if (client.authenticate() && client.alreadyQueued != 0) {
                client.reconnectToQueue();
            }

            while (client.joinGame()) ;

            client.disconnect();
        } catch (IOException | InterruptedException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}