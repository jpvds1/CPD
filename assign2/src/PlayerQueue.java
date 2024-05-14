import java.util.*;

public class PlayerQueue {
    private static final long TIMEOUT = 60000; // 60 seconds
    private final LinkedList<ClientHandler> casualQueue = new LinkedList<>();
    private final LinkedList<ClientHandler> rankedQueue = new LinkedList<>();
    private final Map<String, Long> lastActiveTime = new HashMap<>();
    private final Timer timer = new Timer(true);

    public PlayerQueue() {
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                removeInactivePlayers();
            }
        }, 60000, 60000);
    }

    public synchronized void addPlayer(ClientHandler client, boolean isRanked) {
        if (isRanked) {
            rankedQueue.add(client);
        } else {
            casualQueue.add(client);
        }
        lastActiveTime.put(client.getPlayer().getToken(), System.currentTimeMillis());
    }

    public synchronized void removePlayer(ClientHandler client, boolean isRanked) {
        if (isRanked) {
            rankedQueue.remove(client);
        } else {
            casualQueue.remove(client);
        }
        lastActiveTime.remove(client.getPlayer().getToken());
    }

    public synchronized void playerReconnected(String playerToken) {
        if (lastActiveTime.containsKey(playerToken)) {
            lastActiveTime.put(playerToken, System.currentTimeMillis());
        }
    }

    private synchronized void removeInactivePlayers() {
        long currentTime = System.currentTimeMillis();
        removeInactivePlayersFromQueue(casualQueue, currentTime);
        removeInactivePlayersFromQueue(rankedQueue, currentTime);
    }

    private void removeInactivePlayersFromQueue(LinkedList<ClientHandler> queue, long currentTime) {
        Iterator<ClientHandler> iterator = queue.iterator();
        while (iterator.hasNext()) {
            ClientHandler client = iterator.next();
            if (currentTime - lastActiveTime.getOrDefault(client.getPlayer().getToken(), 0L) > TIMEOUT) {
                iterator.remove();
                lastActiveTime.remove(client.getPlayer().getToken());
                System.out.println("Removed inactive player: " + client.getPlayer().getUsername());
            }
        }
    }

    public void shutdown() {
        timer.cancel();
    }
}
