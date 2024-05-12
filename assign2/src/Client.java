import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;

public class Client {
    private String serverAddress;
    private int serverPort;
    private SocketChannel socketChannel;
    public Client(String serverAddress, int serverPort) {
        this.serverAddress = serverAddress;
        this.serverPort = serverPort;
    }

    void connect() throws IOException {
        socketChannel = SocketChannel.open();
        socketChannel.connect(new InetSocketAddress(serverAddress, serverPort));
        System.out.println("Connected to server");
    }

    public void send(String message) throws IOException {
        byte[] messageBytes = message.getBytes();
        ByteBuffer buffer = ByteBuffer.wrap(messageBytes);
        socketChannel.write(buffer);
        buffer.clear();
        System.out.println("Sent message to server: " + message);
    }

    public String receive() throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(1024);
        int bytesRead = socketChannel.read(buffer);
        if (bytesRead == -1) {
            return null;
        }
        buffer.flip();
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        String message = new String(bytes);
        System.out.println("Received message from server: " + message);
        return message;
    }

    public void disconnect() throws IOException {
        if (socketChannel != null && socketChannel.isOpen()) {
            socketChannel.close();
        }
        System.out.println("Disconnected from server");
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

            String receivedMessage;
            while (true) {
                client.send("Hello from client");

                receivedMessage = client.receive();
                if (receivedMessage != null && receivedMessage.equals("exit")) {
                    break;
                }

                Thread.sleep(1000);
            }

            client.receive();
            client.disconnect();
        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (InterruptedException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}