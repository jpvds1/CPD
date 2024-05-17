import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.sql.SQLException;
import java.util.LinkedList;
import java.util.Queue;
import java.util.List;

public class ClientHandler {
    private final SocketChannel clientSocket;
    private final ByteBuffer buffer;
    private Player player;
    private Queue<String> gameMessages;

    public ClientHandler(SocketChannel clientSocket) {
        this.clientSocket = clientSocket;
        this.buffer = ByteBuffer.allocate(1024);
        this.player = null;
        this.gameMessages = new LinkedList<>();
    }

    private void disconnectClient() {
        try {
            Server.players.removeIf(player -> player.getSocketChannel().equals(clientSocket));
            clientSocket.close();
        } catch (IOException e) {
            System.out.println("Client error: " + e.getMessage());
        }
    }

    public void sendMessage(String message) {
        try {
            clientSocket.write(ByteBuffer.wrap(message.getBytes()));
        } catch (IOException e) {
            System.out.println("Client error: " + e.getMessage());
        }
    }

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

    private Boolean handleLogin() throws IOException {
        String response;
        String username;
        String password;

        response = "USERNAME_REQUEST";
        clientSocket.write(ByteBuffer.wrap(response.getBytes()));

        while (true) {
            username = receiveMessage();
            if (username == null) return false;

            if (Server.database.usernameExists(username)) {
                response = "PASSWORD_REQUEST";
                sendMessage(response);
                break;
            } else {
                response = "USERNAME_INVALID";
                sendMessage(response);
            }
        }

        boolean reconnected = false;
        while (true) {
            password = receiveMessage();
            if (password == null) return false;

            //Check if user is already logged in
            for (ClientHandler client : Server.players) {
                if (client.getPlayer().getUsername().equals(username)) {
                    response = "ALREADY_LOGGED";
                    sendMessage(response);
                    return true;
                }
            }

            if (Server.database.authenticate(username, password)) {
                String token = Server.database.getToken(username);
                response = "LOGIN_SUCCESS";
                if (Server.playerQueue.isPlayerInQueue(token)) {
                    reconnected = true;
                }
                sendMessage(response);
                break;
            } else {
                response = "PASSWORD_INVALID";
                sendMessage(response);
            }
        }

        String token = Server.database.getToken(username);
        int rank = Server.database.getRank(username);

        this.player = new Player(username, rank, token, clientSocket);
        if (reconnected) {
            response = "RECONNECT";
            sendMessage(response);
        } else {
            response = "NO_RECONNECT";
            sendMessage(response);
        }
        Server.players.add(this);

        return true;
    }

    private boolean handleRegister() throws IOException {
        String response;
        String username;
        String password;

        response = "USERNAME_REQUEST";
        sendMessage(response);

        while (true) {
            username = receiveMessage();
            if (username == null) return false;

            if (Server.database.usernameExists(username)) {
                response = "USERNAME_INVALID";
                sendMessage(response);
            } else {
                response = "PASSWORD_REQUEST";
                sendMessage(response);
                break;
            }
        }

        password = receiveMessage();
        if (password == null) return false;

        String token = "token" + Server.players.size();
        Server.database.register(username, password, token);
        response = "REGISTER_SUCCESS";
        sendMessage(response);
        sendMessage(token);

        this.player = new Player(username, 100, token, clientSocket);

        Server.players.add(this);

        return true;
    }

    private boolean handleReconnect() throws IOException {
        Server.playerQueue.reconnectPlayer(this);
        sendMessage("RECONNECT_ACCEPTED");
        return true;
    }

    private void terminateSocket() throws IOException {
        this.clientSocket.close();
    }

    private boolean handleToken() throws IOException {
        String response;
        response = "TOKEN_ACKNOWLEDGE";
        sendMessage(response);

        String receivedMessage = receiveMessage();
        System.out.println("Received token: " + receivedMessage);

        if (receivedMessage == null) {
            return false;
        }

        String token = receivedMessage;

        System.out.println("Checking token");

        for (int i = 0; i < Server.players.size(); i++) {
            ClientHandler client = Server.players.get(i);
            if (client.getPlayer().getToken().equals(token)) {
                response = "TOKEN_SUCCESSFULL";
                sendMessage(response);

                this.player = client.getPlayer();
                this.gameMessages = client.gameMessages;
                client.sendMessage("TERMINATE");
                client.terminateSocket();
                Server.playerQueue.replaceClient(client, this);

                if (Server.playerQueue.isPlayerInQueue(token)) {
                    response = "RECONNECT_QUEUE";
                } else {
                    response = "RECONNECT";
                }

                System.out.println(this.clientSocket);
                System.out.println(client.clientSocket);

                sendMessage(response);

                System.out.println(Thread.currentThread().getName());
                return true;
            }
        }

        if (Server.database.tokenExists(token)) {
            List<String> userData = Server.database.getDatafromToken(token);

            this.player = new Player(userData.get(0), Server.database.getRank(userData.get(0)), token, clientSocket);
            System.out.println("Player created: " + this.player.getUsername() + " " + this.player.getRank() + " " + this.player.getToken());
            Server.players.add(this);

            response = "TOKEN_SUCCESSFULL";
            sendMessage(response);
            response = "RECONNECT";
            sendMessage(response);
            return true;
        } else {
            response = "TOKEN_INVALID";
            sendMessage(response);
            return true;
        }
    }

    public boolean gameMessagesEmpty() {
        return gameMessages.isEmpty();
    }

    public String getGameMessage() {
        return gameMessages.poll();
    }

    public Boolean handleMessage(String message) throws IOException, SQLException {
        String response;
        if (message == null) {
            return false;
        }
        if (message.startsWith("MOVE_")) {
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
            case "RECONNECT_REQUEST":
                return handleReconnect();
            case "AUTH":
                response = "AUTH_ACKNOWLEDGE";
                sendMessage(response);
                return true;
            case "CASUAL_REQUEST":
                Server.playerQueue.addPlayer(this, false); // Add to casual queue
                response = "CASUAL_ACKNOWLEDGE";
                sendMessage(response);
                return true;
            case "RANKED_REQUEST":
                Server.playerQueue.addPlayer(this, true); // Add to ranked queue
                response = "RANKED_ACKNOWLEDGE";
                sendMessage(response);
                return true;
            case "LEADERBOARD_REQUEST":
                response = "LEADERBOARD_ACKNOWLEDGE";
                sendMessage(response);
                return true;
            case "GAME_ACKNOWLEDGE":
                gameMessages.add(message);
                return true;
            case "PLAY_AGAIN":
                gameMessages.add(message);
                return true;
            case "NO_PLAY_AGAIN":
                gameMessages.add(message);
                return true;
            case "DISCONNECT":
                disconnectClient();
                return false;
            case "CLIENT_PING":
                response = "SERVER_PONG";
                sendMessage(response);
                return true;
            default:
                response = "Server response: " + message;
                sendMessage(response);
                return false;
        }
    }

    public SocketChannel getSocketChannel() {
        return clientSocket;
    }

    public Player getPlayer() {
        return player;
    }
}