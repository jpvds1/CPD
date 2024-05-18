import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

import static java.lang.Thread.sleep;

public class Server {
    int port;
    private ServerSocketChannel serverSocket;
    public static Database database;
    public static PlayerQueue playerQueue;
    public static List<ClientHandler> players;
    private final ReentrantLock queueLock;
    private static List<Pair<Thread, Game>> matches;
    private final Timer timer;
    public Server(int port) {
        this.port = port;
        database = new Database("../database/data.csv");
        players = new LinkedList<>();
        this.queueLock = new ReentrantLock();
        playerQueue = new PlayerQueue(queueLock);
        matches = new LinkedList<>();
        timer = new Timer(true);
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                changeTokens();
            }
        }, 300000, 300000);
    }
    private void changeTokens() {
        String token;
        for (ClientHandler client : players) {
            token = UUID.randomUUID().toString();
            database.updateToken(client.getPlayer().getUsername(), token);
            client.getPlayer().setToken(token);
            client.sendMessage("NEW_TOKEN_" + token);
        }
    }
    private void start() {
        Runtime.getRuntime().addShutdownHook(new Thread(this::stop));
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
                    Runnable newClientHandlerRunnable = () -> {
                        ClientHandler clientHandler = new ClientHandler(clientSocket);
                        try {
                            while (true) {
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
                    new Thread(newClientHandlerRunnable).start();
                } catch (IOException e) {
                    System.out.println("Server error: " + e.getMessage());
                }
            }
        });

        Thread matchThread = new Thread(() -> {
            while (true) {
                queueLock.lock();
                try {


                    playerQueue.getQueueCondition().await();

                    List<ClientHandler> casualPlayers = playerQueue.getMatchPlayers(false);
                    if (!casualPlayers.isEmpty()) {
                        System.out.println("Match found: " + casualPlayers.get(0).getPlayer().getUsername() + " vs " + casualPlayers.get(1).getPlayer().getUsername());
                        Game game = new Game(2, casualPlayers);
                        Thread gameThread = new Thread(game);
                        matches.add(new Pair<>(gameThread, game));
                        gameThread.start();
                    }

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
                    queueLock.unlock();
                }
            }
        });

        connectThread.start();
        matchThread.start();
    }
    private void stop() {
        playerQueue.shutdown();
        for (Pair<Thread, Game> match : matches) {
            match.getFirst().interrupt();
        }
        for (ClientHandler client : players) {
            client.disconnectClient();
        }
        database.save("../database/data.csv");
        System.out.println("Server stopped");
        try {
            serverSocket.close();
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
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