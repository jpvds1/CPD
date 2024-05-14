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
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class Server {

    int port;
    private ServerSocketChannel serverSocket;
    private ExecutorService executorServiceAuth;

    private ExecutorService executorServiceMatch;

    public static Database database;

    public static Queue<ClientHandler> casualQueue;

    public static Queue<ClientHandler> rankedQueue;

    public static List<ClientHandler> players;

    private final ReentrantLock queueLock;

    private final Condition casualQueueCondition;

    private final Condition  rankedQueueCondition;


    public Server(int port) {
        this.port = port;
        this.executorServiceAuth = Executors.newCachedThreadPool();
        this.executorServiceMatch = Executors.newCachedThreadPool();
        database = new Database("../database/data.txt");
        this.casualQueue = new LinkedList<>();
        this.rankedQueue = new LinkedList<>();
        this.players = new LinkedList<>();
        this.queueLock = new ReentrantLock();
        this.casualQueueCondition = queueLock.newCondition();
        this.rankedQueueCondition = queueLock.newCondition();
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
                queueLock.lock();
                try {
                    while (casualQueue.size() < 2 && rankedQueue.size() < 2) {
                        casualQueueCondition.await();
                        rankedQueueCondition.await();
                    }

                    if (casualQueue.size() >= 2) {
                        ClientHandler client1 = casualQueue.poll();
                        ClientHandler client2 = casualQueue.poll();
                        System.out.println("Match found: " + client1.getPlayer().getUsername() + " vs " + client2.getPlayer().getUsername());
                        executorServiceMatch.execute(new Game(2, List.of(client1, client2)));
                    }
                    if (rankedQueue.size() >= 2) {
                        ClientHandler client1 = rankedQueue.poll();
                        ClientHandler client2 = rankedQueue.poll();
                        System.out.println("Match found: " + client1.getPlayer().getUsername() + " vs " + client2.getPlayer().getUsername());
                        executorServiceMatch.execute(new Game(2, List.of(client1, client2)));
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
        try {
            executorServiceAuth.shutdown();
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