package Server;

import Utils.Pair;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

// Server class to manage client connections and games
public class Server {
    // Fields
    private final int port;
    private final String address;
    private ServerSocketChannel serverSocket;
    public static Database database;
    public static PlayerQueue playerQueue;
    public static List<ClientHandler> players;
    private static List<Pair<Thread, Game>> matches;
    private final ReentrantLock queueLock;
    static ReentrantLock playersLock;
    private final ReentrantLock matchesLock;

    // Constructor to initialize the Server object
    public Server(String address, int port) {
        // Initialize the server fields
        this.port = port;
        this.address = address;
        database = new Database("../database/data.csv");
        players = new LinkedList<>();
        matches = new LinkedList<>();
        playersLock = new ReentrantLock();
        this.queueLock = new ReentrantLock();
        this.matchesLock = new ReentrantLock();
        playerQueue = new PlayerQueue(queueLock);

        // Periodic task to change tokens
        Timer timer = new Timer(true);
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                changeTokens();
            }
        }, 300000, 300000);
    }

    // Token change method
    private void changeTokens() {
        String token;
        playersLock.lock();
        for (ClientHandler client : players) {
            token = UUID.randomUUID().toString();
            database.updateToken(client.getPlayer().getUsername(), token);
            client.getPlayer().setToken(token);
            client.sendMessage("NEW_TOKEN_" + token);
        }
        playersLock.unlock();
    }

    // Start the server
    private void start() {
        // Add a shutdown hook to stop the server
        Runtime.getRuntime().addShutdownHook(new Thread(this::stop));
        try {
            // Open a server socket and bind it to the port
            serverSocket = ServerSocketChannel.open();
            serverSocket.bind(new InetSocketAddress(address, port));
            System.out.println("Server started on port " + port);
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
            System.exit(1);
        }
    }

    // Run the server
    private void run() {
        // Set the connection and match threads
        setConnectionThread();
        setMatchesThread();
    }

    // Stop the server
    private void stop() {
        // Shutdown the player queue and interrupt all game threads
        playerQueue.shutdown();

        // Disconnect all clients and save the database
        for (ClientHandler client : players) {
            client.disconnectClient();
        }

        database.save("../database/data.csv");
        System.out.println("Server stopped");
        try {
            // Close the server socket
            serverSocket.close();
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }

    // Thread for accepting client connections
    private void setConnectionThread() {
        Thread connectThread = new Thread(() -> {
            while (true) {
                try {
                    // Accept a client connection
                    SocketChannel clientSocket = serverSocket.accept();
                    System.out.println("Client connected: " + clientSocket.getRemoteAddress());
                    // Start a new client handler thread
                    Runnable newClientHandlerRunnable = () -> {
                        ClientHandler clientHandler = new ClientHandler(clientSocket);
                        try {
                            while (true) {
                                // Receive and handle messages from the client
                                String message = clientHandler.receiveMessage();
                                System.out.println("Received message: " + message);
                                if (!clientHandler.handleMessage(message)) break;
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
                    };
                    // Start the client handler thread
                    new Thread(newClientHandlerRunnable).start();
                } catch (IOException e) {
                    System.out.println("Server error: " + e.getMessage());
                }
            }
        });
        // Start the connection thread
        connectThread.start();
    }

    // Thread for managing match-making
    private void setMatchesThread() {
        Thread matchThread = new Thread(() -> {
            while (true) {
                // Lock the player queue and wait for players
                queueLock.lock();
                matchesLock.lock();
                try {
                    // Wait for players to join the queue
                    playerQueue.getQueueCondition().await();
                    // Find and start casual matches
                    List<ClientHandler> casualPlayers = playerQueue.getMatchPlayers(false);
                    if (!casualPlayers.isEmpty()) {
                        System.out.println("Match found: " + casualPlayers.get(0).getPlayer().getUsername() + " vs " + casualPlayers.get(1).getPlayer().getUsername());
                        Game game = new Game(2, casualPlayers);
                        Thread gameThread = new Thread(game);
                        matches.add(new Pair<>(gameThread, game));
                        gameThread.start();
                    }
                    // Find and start ranked matches
                    List<ClientHandler> rankedPlayers = playerQueue.getMatchPlayers(true);
                    if (!rankedPlayers.isEmpty()) {
                        System.out.println("Match found: " + rankedPlayers.get(0).getPlayer().getUsername() + " vs " + rankedPlayers.get(1).getPlayer().getUsername());
                        Game game = new Game(2, rankedPlayers, true);
                        Thread gameThread = new Thread(game);
                        matches.add(new Pair<>(gameThread, game));
                        gameThread.start();
                    }
                } catch (InterruptedException e) {
                    System.out.println("Server error: " + e.getMessage());
                } finally {
                    // Release the locks
                    queueLock.unlock();
                    matchesLock.unlock();
                }
            }
        });
        // Start the match-making thread
        matchThread.start();
    }

    // Main method to start the server
    public static void main(String[] args) {
        int port;
        String address;
        if (args.length != 2) {
            port = 8080;
            address = "localhost";
        } else {
            address = args[0];
            port = Integer.parseInt(args[1]);
        }

        Server server = new Server(address, port);
        server.start();
        server.run();
    }
}