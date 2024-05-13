import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.sql.SQLException;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.*;

public class Server {

    int port;
    private ServerSocketChannel serverSocket;
    private ExecutorService executorServiceAuth;

    private ExecutorService executorServiceMatch;

    private static Database database;

    private static Queue<Player> casualQueue;

    private static Queue<Player> rankedQueue;

    private static List<Player> players;


    public Server(int port) {
        this.port = port;
        this.executorServiceAuth = Executors.newCachedThreadPool();
        this.executorServiceMatch = Executors.newCachedThreadPool();
        database = new Database("../database/data.txt");
        this.casualQueue = new ConcurrentLinkedQueue<>();
        this.rankedQueue = new ConcurrentLinkedQueue<>();
        this.players = new CopyOnWriteArrayList<>();
    }

    private void start() {
        try {
            serverSocket = ServerSocketChannel.open();
            serverSocket.bind(new InetSocketAddress(port));
            System.out.println("Server started on port " + port);
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }

    private void run() {
        Thread connectThread = new Thread(() -> {
            while (true) {
                try {
                    SocketChannel clientSocket = serverSocket.accept();
                    System.out.println("Client connected: " + clientSocket.getRemoteAddress());
                    executorServiceAuth.execute(new ClientHandler(clientSocket));
                } catch (IOException e) {
                    System.out.println("Server error: " + e.getMessage());
                }
            }
        });

        Thread matchThread = new Thread(() -> {
            while (true) {
                if (casualQueue.size() >= 2) {
                    Player player1 = casualQueue.poll();
                    Player player2 = casualQueue.poll();
                    System.out.println("Match found: " + player1.getUsername() + " vs " + player2.getUsername());
                    executorServiceMatch.execute(new Game(2, List.of(player1.getSocketChannel(), player2.getSocketChannel())));
                }
                if (rankedQueue.size() >= 2) {
                    Player player1 = rankedQueue.poll();
                    Player player2 = rankedQueue.poll();
                    System.out.println("Match found: " + player1.getUsername() + " vs " + player2.getUsername());
                }
            }
        });

        connectThread.start();
        matchThread.start();
    }

    private void stop() {
        try {
            executorServiceAuth.shutdown();
            serverSocket.close();
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }

    private static class ClientHandler implements Runnable {
        private final SocketChannel clientSocket;
        private final ByteBuffer buffer;

        public ClientHandler(SocketChannel clientSocket) {
            this.clientSocket = clientSocket;
            this.buffer = ByteBuffer.allocate(1024);
        }

        private void disconnectClient() {
            try {
                players.removeIf(player -> player.getSocketChannel().equals(clientSocket));
                clientSocket.close();
            } catch (IOException e) {
                System.out.println("Client error: " + e.getMessage());
            }
        }

        private String receiveMessage() {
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

            while(true) {
                username = receiveMessage();
                if (username == null) return false;

                if(database.usernameExists(username)) {
                    response = "PASSWORD_REQUEST";
                    clientSocket.write(ByteBuffer.wrap(response.getBytes()));
                    break;
                } else {
                    response = "USERNAME_INVALID";
                    clientSocket.write(ByteBuffer.wrap(response.getBytes()));
                }
            }

            while(true) {
                password = receiveMessage();
                if (password == null) return false;

                if(database.authenticate(username, password)) {
                    response = "LOGIN_SUCCESS";
                    clientSocket.write(ByteBuffer.wrap(response.getBytes()));
                    break;
                } else {
                    response = "PASSWORD_INVALID";
                    clientSocket.write(ByteBuffer.wrap(response.getBytes()));
                }
            }

            String token = database.getToken(username);

            players.add(new Player(username, 100, token, clientSocket));

            return true;
        }

        private boolean handleRegister() throws IOException {
            String response;
            String username;
            String password;

            response = "USERNAME_REQUEST";
            clientSocket.write(ByteBuffer.wrap(response.getBytes()));

            while(true) {
                username = receiveMessage();
                if (username == null) return false;

                if(database.usernameExists(username)) {
                    response = "USERNAME_INVALID";
                    clientSocket.write(ByteBuffer.wrap(response.getBytes()));
                } else {
                    response = "PASSWORD_REQUEST";
                    clientSocket.write(ByteBuffer.wrap(response.getBytes()));
                    break;
                }
            }

            password = receiveMessage();
            if (password == null) return false;

            String token = "token" + players.size();
            database.register(username, password, token);
            response = "REGISTER_SUCCESS";
            clientSocket.write(ByteBuffer.wrap(response.getBytes()));

            players.add(new Player(username, 100, token, clientSocket));

            return true;
        }

        private Boolean handleMessage(String message) throws IOException, SQLException {
            String response;
            switch (message) {
                case "LOGIN":
                    return handleLogin();
                case "REGISTER":
                    return handleRegister();
                case "AUTH":
                    response = "AUTH_ACKNOWLEDGE";
                    clientSocket.write(ByteBuffer.wrap(response.getBytes()));
                    return true;
                case "CASUAL_REQUEST":
                    casualQueue.add(players.stream().filter(player -> player.getSocketChannel().equals(clientSocket)).findFirst().get());
                    response = "CASUAL_ACKNOWLEDGE";
                    clientSocket.write(ByteBuffer.wrap(response.getBytes()));
                    return true;
                case "RANKED_REQUEST":
                    rankedQueue.add(players.stream().filter(player -> player.getSocketChannel().equals(clientSocket)).findFirst().get());
                    response = "RANKED_ACKNOWLEDGE";
                    clientSocket.write(ByteBuffer.wrap(response.getBytes()));
                    return true;
                case "LEADERBOARD_REQUEST":
                    response = "LEADERBOARD_ACKNOWLEDGE";
                    clientSocket.write(ByteBuffer.wrap(response.getBytes()));
                    return true;
                case "DISCONNECT":
                    disconnectClient();
                    return false;
                case "CLIENT_PING":
                    response = "SERVER_PONG";
                    clientSocket.write(ByteBuffer.wrap(response.getBytes()));
                    return true;
                default:
                    response = "Server response: " + message;
                    clientSocket.write(ByteBuffer.wrap(response.getBytes()));
                    return false;
            }
        }

        @Override
        public void run() {
            try {
                while (true) {
                    String message = receiveMessage();
                    System.out.println("Received message: " + message);

                    if (!handleMessage(message)) break;
                }
            } catch (IOException e) {
                System.out.println("Client error: " + e.getMessage());
            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
            } finally {
                try {
                    clientSocket.close();
                } catch (IOException e) {
                    System.out.println("Client error: " + e.getMessage());
                }
            }
        }
    }

    public static void main(String[] args) {
        int port;
        if (args.length != 1) {
            port = 8080;
        } else {
            port = Integer.parseInt(args[0]);
        }

        Server server = new Server(port);
        server.start();
        server.run();
    }
}