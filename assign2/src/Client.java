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
import java.util.Scanner;
import java.io.BufferedReader;
import java.io.FileReader;

public class Client {
    private String serverAddress;
    private int serverPort;
    private SocketChannel socketChannel;
    private Queue<String> messages;
    private GUI gui;
    private boolean alreadyQueued;
    public Client(String serverAddress, int serverPort) {
        this.serverAddress = serverAddress;
        this.serverPort = serverPort;
        this.messages = new LinkedList<>();
        this.gui = new GUI();
        this.alreadyQueued = false;
    }
    private String loadFromFile(String filename) {
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            return br.readLine();
        } catch (IOException e) {
            System.err.println("Error reading file: " + e.getMessage());
            return "";
        }
    }
    private void connect() throws IOException {
        socketChannel = SocketChannel.open();
        socketChannel.connect(new InetSocketAddress(serverAddress, serverPort));
        System.out.println("Connected to server");
    }
    private void send(String message) throws IOException {
        byte[] messageBytes = message.getBytes();
        ByteBuffer buffer = ByteBuffer.wrap(messageBytes);
        socketChannel.write(buffer);
        buffer.clear();
        System.out.println("Sent message to server: " + message);
    }
    private boolean handleMessageCases(String message) throws IOException {
        String response = "";
        if (message == null) {
            return false;
        }
        if (message.startsWith("NEW_TOKEN_")) {
            String token = message.substring(10);
            Path filePath = Paths.get("token.txt");
            try {
                Files.write(filePath, token.getBytes(StandardCharsets.UTF_8));
                System.out.println("Replaced token.");
            } catch (IOException e) {
                System.err.println("An error occurred: " + e.getMessage());
            }
            return true;
        }
        switch (message) {
            case "TERMINATE":
                System.out.println("Server terminated connection");
                this.socketChannel.close();
                System.exit(0);
            case "TIMED_OUT":
                System.out.println("Disconnected by server");
                this.disconnect();
                return true;
            case "SERVER_PING":
                response = "CLIENT_PONG";
                this.send(response);
                return true;
            default:
                return false;
        }
    }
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
        String message = new String(bytes);
        System.out.println("Received message from server: " + message);
        if (handleMessageCases(message)) {
            return null;
        }
        return message;
    }
    private String receive() throws IOException {
        while (messages.isEmpty()) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
        return messages.poll();
    }
    private void receiveThread() {
        Thread receiveThread = new Thread(() -> {
            while (true) {
                try {
                    String message = receiveMessage();
                    if (message == null) {
                        continue;
                    }
                    messages.add(message);
                } catch (IOException e) {
                    System.out.println("Error: " + e.getMessage());
                    break;
                }
            }
        });
        receiveThread.start();
    }
    private void disconnect() throws IOException {
        send("DISCONNECT");
        if (socketChannel != null && socketChannel.isOpen()) {
            socketChannel.close();
        }
        System.out.println("Disconnected from server");
        System.exit(0);
    }
    private Boolean login() throws IOException {
        send("LOGIN");
        String receivedMessage = receive();
        if (receivedMessage == null || !receivedMessage.equals("USERNAME_REQUEST")) {
            System.out.println("Login failed");
            return false;
        }
        String message;
        while(true) {
            System.out.println("Enter your username:");
            message = gui.getUserInput();
            send(message);
            receivedMessage = receive();
            if (receivedMessage == null) {
                System.out.println("Unexpected Error.");
                return false;
            }
            else if (receivedMessage.equals("USERNAME_INVALID")) {
                System.out.println("Invalid username. Please try again.");
            }
            else if (receivedMessage.equals("USERNAME_IN_USE")) {
                System.out.println("Username already logged in.");
            }
            else if (receivedMessage.equals("PASSWORD_REQUEST")) {
                System.out.println("Username accepted.");
                break;
            }
        }
        while(true) {
            System.out.println("Enter your password:");
            message = gui.getUserInput();
            send(message);
            receivedMessage = receive();
            if (receivedMessage == null) {
                System.out.println("Unexpected Error.");
                return false;
            }
            else if (receivedMessage.equals("PASSWORD_INVALID")) {
                System.out.println("Invalid password. Please try again.");
            }
            else if (receivedMessage.equals("LOGIN_SUCCESS")) {
                System.out.println("Login successful.");
                return true;
            }
            else if(receivedMessage.equals("ALREADY_LOGGED")){
                System.out.println("Selected user is already logged in");
                return login();
            }
        }
    }
    private Boolean register() throws IOException {
        send("REGISTER");
        String receivedMessage = receive();
        if (receivedMessage == null || !receivedMessage.equals("USERNAME_REQUEST")) {
            System.out.println("Registration failed");
            return false;
        }
        String username;
        String password;
        while (true) {
            System.out.println("Enter your username:");
            username = gui.getUserInput();
            if (username.length() < 3) {
                System.out.println("Username must be at least 3 characters long.");
                continue;
            }
            send(username);
            receivedMessage = receive();

            if (receivedMessage.equals("USERNAME_INVALID")) {
                System.out.println("Username already in use. Please try again.");
            } else if (receivedMessage.equals("PASSWORD_REQUEST")) {
                System.out.println("Username accepted.");
                break;
            } else {
                System.out.println("Unexpected Error.");
                return false;
            }
        }
        while (true) {
            System.out.println("Enter your password:");
            password = gui.getUserInput();
            if (password.length() < 8) {
                System.out.println("Password must be at least 8 characters long.");
                continue;
            }
            send(password);
            receivedMessage = receive();

            if (receivedMessage.equals("REGISTER_SUCCESS")) {
                System.out.println("Registration successful.");
                receivedMessage = receive();

                Path filePath = Paths.get("token.txt");
                try {
                    Files.write(filePath, receivedMessage.getBytes(StandardCharsets.UTF_8));
                    System.out.println("Token file created successfully.");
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
    private boolean check_reconnect() throws IOException {
        String message = receive();
        switch (message) {
            case "RECONNECT":
                this.alreadyQueued = false;
                break;
            case "RECONNECT_QUEUE":
                this.alreadyQueued = true;
                break;
            default:
                System.out.println("Unexpected Error.");
                return false;
        }
        return true;
    }
    private Boolean tokenLogin() throws IOException {

        String token = loadFromFile("token.txt");
        if(token.isEmpty()){
            send("NO_TOKEN");
            return false;
        }

        send("TOKEN");
        String receivedMessage = receive();
        if(receivedMessage == null || !receivedMessage.equals("TOKEN_ACKNOWLEDGE")){
            System.out.println("Token Failed");
            return false;
        }

        send(token);

        receivedMessage = receive();
        if (receivedMessage == null) {
            System.out.println("Unexpected Error.");
            return false;
        }
        if(receivedMessage.equals("TOKEN_INVALID")){
            System.out.println("Token failed");
            return false;
        }
        if(receivedMessage.equals("TOKEN_SUCCESSFULL")){
            System.out.println("Token successful");
            return true;
        }

        System.out.println("Unexpected Error.");
        return false;
    }
    private Boolean authenticate() throws IOException {
        send("AUTH");
        String receivedMessage = receive();
        if (receivedMessage == null || !receivedMessage.equals("AUTH_ACKNOWLEDGE")) {
            System.out.println("Authentication failed");
            return false;
        }

        if(tokenLogin()) {
            check_reconnect();
            return true;
        };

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
    private void playAgain() throws IOException, InterruptedException {
        int choice = gui.playAgain();

        switch (choice) {
            case 1:
                send("PLAY_AGAIN");
                waitingForGame();
                break;
            case 2:
                send("NO_PLAY_AGAIN");
                break;
            case 3:
                disconnect();
                break;
        }
    }
    private void gameLoop() throws IOException, InterruptedException {
        String receivedMessage;
        String board;
        int turnsleft;

        System.out.println("GameMessages: " + messages);

        while (true) {
            receivedMessage = receive();
            System.out.println("Received message: " + receivedMessage);
            if (receivedMessage == null) {
                System.out.println("Unexpected Error.");
                break;
            }

            if (receivedMessage.equals("INVALID_MOVE")) {
                System.out.println("Invalid move. Please try again.");
                send("MOVE_" + gui.getUserInput());
                continue;
            } else if (receivedMessage.equals("WIN")) {
                System.out.println("You win!");
                break;
            } else if (receivedMessage.equals("LOSE")) {
                System.out.println("You lose!");
                break;
            } else if (receivedMessage.equals("DRAW")) {
                System.out.println("It's a draw!");
                break;
            }

            board = receivedMessage.substring(1, 10);
            turnsleft = Integer.parseInt(receivedMessage.substring(10));

            System.out.println("Board: " + board);
            System.out.println("Turns left: " + turnsleft);

            if (receivedMessage.startsWith("Y")) {
                System.out.println("Your turn (col,row) (" + turnsleft + " turns left)");
                gui.drawBoard(board);
                System.out.println("Enter your move:");
                send("MOVE_" + gui.getUserInput());
            } else if (receivedMessage.startsWith("N")) {
                System.out.println("Opponent's turn (" + turnsleft + " turns left)");
                gui.drawBoard(board);
            }
        }
    }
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
    private void casualGame() throws IOException, InterruptedException {
        System.out.println("Casual game queue");
        send("CASUAL_REQUEST");
        String receivedMessage = receive();
        if (receivedMessage  != null && receivedMessage.equals("CASUAL_ACCEPTED")) {
            System.out.println("Casual game queue");
        }
        waitingForGame();
        playAgain();
    }
    private void rankedGame() throws IOException, InterruptedException {
        send("RANKED_REQUEST");

        String receivedMessage = receive();
        if (receivedMessage != null && receivedMessage.equals("RANKED_ACCEPTED")) {
            System.out.println("Ranked game queue");
        }

        waitingForGame();

        receivedMessage = receive();
        if (receivedMessage != null && receivedMessage.startsWith("RANK_")) {
            gui.displayRank(receivedMessage.substring(5));
        } else {
            System.out.println("Unexpected Error.");
        }

        playAgain();
    }
    private void leaderboard() throws IOException {
        send("LEADERBOARD_REQUEST");
        String receivedMessage = receive();
        gui.displayLeaderboard(receivedMessage);
    }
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
    public static void main(String[] args) {
        String  serverAddress;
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

            if (client.authenticate()) {
                if (client.alreadyQueued) {
                    client.waitingForGame();
                }
            }

            while (true) {
                if (!client.joinGame()) {
                    break;
                }
            }

            client.disconnect();
        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (InterruptedException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}