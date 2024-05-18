package Server;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.sql.SQLException;
import java.util.LinkedList;
import java.util.Queue;
import java.util.List;
import java.util.UUID;

// Handles the communication between the server and a single client
public class ClientHandler {
    private final SocketChannel clientSocket; // SocketChannel associated with the client
    private final ByteBuffer buffer; // Buffer for reading/writing data
    private Player player; // Player object representing the client
    private Queue<String> gameMessages; // Queue to store game messages

    // Constructor to initialize the ClientHandler object
    public ClientHandler(SocketChannel clientSocket) {
        this.clientSocket = clientSocket;
        this.buffer = ByteBuffer.allocate(1024);
        this.player = null;
        this.gameMessages = new LinkedList<>();
    }

    // Client communication methods

    // Sends a message to the client
    public void sendMessage(String message) {
        try {
            clientSocket.write(ByteBuffer.wrap(message.getBytes()));
            System.out.println("Sent message: " + message);
        } catch (IOException e) {
            System.out.println("Client error: " + e.getMessage());
        }
    }

    // Receives a message from the client
    public String receiveMessage() {
        buffer.clear();
        int bytesRead;
        try {
            bytesRead = clientSocket.read(buffer);
            if (bytesRead == -1) {
                return null;
            }
        } catch (IOException e) {
            System.out.println("Client error: " + e.getMessage());
            return null;
        }
        buffer.flip();
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        String message = new String(bytes);
        if (message.equals("exit")) {
            return null;
        }
        return message;
    }

    // Disconnection methods

    // Disconnects the client and removes the player from the servers list
    public void disconnectClient() {
        Server.playersLock.lock();
        try {
            Server.players.removeIf(player -> player.getSocketChannel().equals(clientSocket));
            clientSocket.close();
        } catch (IOException e) {
            System.out.println("Client error: " + e.getMessage());
        } finally {
            Server.playersLock.unlock();
        }
    }

    // Handler methods

    // Handles the login process
    private Boolean handleLogin() {
        String username;
        String password;

        sendMessage("USERNAME_REQUEST");

        username = receiveValidUsername();

        while (true) {
            password = receiveMessage();
            if (password == null) return false;

            // Check if user is already logged in
            Server.playersLock.lock();
            for (ClientHandler client : Server.players) {
                if (client.getPlayer().getUsername().equals(username)) {
                    sendMessage("ALREADY_LOGGED");
                    return true;
                }
            }
            Server.playersLock.unlock();

            // Check if username and password are valid
            if (Server.database.authenticate(username, password)) {
                sendMessage("LOGIN_SUCCESS");
                this.player = createPlayer(username);

                break;
            } else {
                sendMessage("PASSWORD_INVALID");
            }
        }

        return true;
    }

    // Handles the registration process
    private boolean handleRegister() {
        sendMessage("USERNAME_REQUEST");

        String username = receiveNewUsername();
        if (username == null) return false;

        String password = receiveMessage();
        if (password == null) return false;

        // Register the in the database user and send the token
        String token = UUID.randomUUID().toString();
        Server.database.register(username, password, token);
        sendMessage("REGISTER_SUCCESS");
        sendMessage(token);

        this.player = new Player(username, 100, token);

        Server.playersLock.lock();
        Server.players.add(this);
        Server.playersLock.unlock();

        return true;
    }

    // Handles login with token
    private boolean handleToken() throws IOException {
        String response;
        sendMessage("TOKEN_ACKNOWLEDGE");

        String receivedMessage = receiveMessage();
        System.out.println("Received token: " + receivedMessage);

        if (receivedMessage == null) {
            return false;
        }

        System.out.println("Checking token");

        // Check if the token is already in use
        Server.playersLock.lock();
        for (int i = 0; i < Server.players.size(); i++) {
            ClientHandler client = Server.players.get(i);
            if (client.getPlayer().getToken().equals(receivedMessage)) {
                response = "TOKEN_SUCCESSFULL";
                sendMessage(response);

                // Replace the client with the current one
                this.player = client.getPlayer();
                this.gameMessages = client.gameMessages;
                client.sendMessage("TERMINATE");
                client.terminateSocket();
                Server.playerQueue.replaceClient(client, this);

                // Check if the player is in the queue
                if (Server.playerQueue.isPlayerInQueue(receivedMessage)) {
                    if (Server.playerQueue.isPlayerInRankedQueue(receivedMessage)) {
                        response = "RECONNECT_RANKED";
                    } else {
                        response = "RECONNECT_CASUAL";
                    }
                } else {
                    response = "RECONNECT";
                }

                sendMessage(response);
                Server.playersLock.unlock();
                return true;
            }
        }

        // Check if the token is valid
        if (Server.database.tokenExists(receivedMessage)) {
            // Get the user data from the token
            List<String> userData = Server.database.getDatafromToken(receivedMessage);

            this.player = new Player(userData.getFirst(), Server.database.getRank(userData.getFirst()), receivedMessage);
            System.out.println("Player created: " + this.player.getUsername() + " " + this.player.getRank() + " " + this.player.getToken());
            Server.players.add(this);

            response = "TOKEN_SUCCESSFULL";
            sendMessage(response);
            response = "RECONNECT";
        } else {
            response = "TOKEN_INVALID";
        }
        sendMessage(response);
        Server.playersLock.unlock();
        return true;
    }

    // Handles the client messages
    public Boolean handleMessage(String message) throws IOException, SQLException {
        if (message == null) {
            return false;
        }
        if (message.startsWith("MOVE_")) { // Game move
            gameMessages.add(message);
            return true;
        }
        switch (message) {
            case "NO_TOKEN":
                return true;
            case "LOGIN":
                return handleLogin();
            case "REGISTER":
                return handleRegister();
            case "TOKEN":
                return handleToken();
            case "AUTH":
                sendMessage("AUTH_ACKNOWLEDGE");
                return true;
            case "CASUAL_REQUEST":
                Server.playerQueue.addPlayer(this, false); // Add to casual queue
                sendMessage("CASUAL_ACKNOWLEDGE");
                return true;
            case "RANKED_REQUEST":
                Server.playerQueue.addPlayer(this, true); // Add to ranked queue
                sendMessage("RANKED_ACKNOWLEDGE");
                return true;
            case "LEADERBOARD_REQUEST":
                sendMessage(player.getUsername() + ": " + player.getRank() + "," + Server.database.getLeaderBoard());
                return true;
            case "GAME_ACKNOWLEDGE":
            case "PLAY_AGAIN":
            case "NO_PLAY_AGAIN":
                gameMessages.add(message);
                return true;
            case "DISCONNECT":
                disconnectClient();
                return false;
            case "CLIENT_PING":
                sendMessage("SERVER_PONG");
                return true;
            default:
                sendMessage("Server response: " + message);
                return false;
        }
    }

    // Utility methods

    // Receives a valid username from the client (checks if the username exists)
    private String receiveValidUsername() {
        while (true) {
            String username = receiveMessage();
            if (username == null) return null;

            if (Server.database.usernameExists(username)) {
                sendMessage("PASSWORD_REQUEST");
                return username;
            } else {
                sendMessage("USERNAME_INVALID");
            }
        }
    }

    // Receives a new username from the client (checks if the username is available)
    private String receiveNewUsername() {
        while (true) {
            String username = receiveMessage();
            if (username == null) return null;

            if (!Server.database.usernameExists(username) && username.length() > 3) {
                sendMessage("PASSWORD_REQUEST");
                return username;
            } else {
                sendMessage("USERNAME_INVALID");
            }
        }
    }

    // Creates a new player object and sends the token to the client
    private Player createPlayer(String username) {
        String token = UUID.randomUUID().toString();
        int rank = Server.database.getRank(username);
        Player player = new Player(username, rank, token);
        Server.playersLock.lock();
        Server.players.add(this);
        Server.playersLock.unlock();
        Server.database.updateToken(username, token);
        sendMessage("NEW_TOKEN_" + token);
        return player;
    }

    // Terminates the client socket
    private void terminateSocket() throws IOException {
        this.clientSocket.close();
    }

    // Getter methods
    public boolean gameMessagesEmpty() {
        return gameMessages.isEmpty();
    }

    public String getGameMessage() {
        return gameMessages.poll();
    }

    public SocketChannel getSocketChannel() {
        return clientSocket;
    }

    public Player getPlayer() {
        return player;
    }
}