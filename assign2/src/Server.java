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

    public static Database database;

    public static Queue<Player> casualQueue;

    public static Queue<Player> rankedQueue;

    public static List<Player> players;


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