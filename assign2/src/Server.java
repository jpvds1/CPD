import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Server {

    int port;
    private ServerSocketChannel serverSocket;
    private ExecutorService executorService;

    public Server(int port) {
        this.port = port;
        this.executorService = Executors.newCachedThreadPool();
    }

    public void start() {
        try {
            serverSocket = ServerSocketChannel.open();
            serverSocket.bind(new InetSocketAddress(port));
            System.out.println("Server started on port " + port);
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }

    public void run() {
        Thread connectThread = new Thread(() -> {
            while (true) {
                try {
                    SocketChannel clientSocket = serverSocket.accept();
                    System.out.println("Client connected: " + clientSocket.getRemoteAddress());
                    executorService.execute(new ClientHandler(clientSocket));
                } catch (IOException e) {
                    System.out.println("Server error: " + e.getMessage());
                }
            }
        });

        connectThread.start();
    }

    public void stop() {
        try {
            executorService.shutdown();
            serverSocket.close();
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }

    private static class ClientHandler implements Runnable {
        private SocketChannel clientSocket;
        private ByteBuffer buffer;

        public ClientHandler(SocketChannel clientSocket) {
            this.clientSocket = clientSocket;
            this.buffer = ByteBuffer.allocate(1024);
        }

        @Override
        public void run() {
            try {
                while (true) {
                    buffer.clear();
                    int bytesRead = clientSocket.read(buffer);
                    if (bytesRead == -1) {
                        break;
                    }

                    buffer.flip();
                    byte[] bytes = new byte[buffer.remaining()];
                    buffer.get(bytes);

                    String message = new String(bytes);
                    System.out.println("Received message: " + message);

                    String response = "Server response: " + message;
                    clientSocket.write(ByteBuffer.wrap(response.getBytes()));
                }
            } catch (IOException e) {
                System.out.println("Client error: " + e.getMessage());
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