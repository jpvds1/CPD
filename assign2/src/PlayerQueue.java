import java.util.*;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class PlayerQueue {
    private static final long TIMEOUT = 60000; // 60 seconds
    private final LinkedList<ClientHandler> casualQueue = new LinkedList<>();
    private final LinkedList<ClientHandler> rankedQueue = new LinkedList<>();
    private final Map<String, Long> lastActiveTime = new HashMap<>();
    private final Timer timer = new Timer(true);

    private final ReentrantLock queueLock;

    private final Condition queueCondition;


    public PlayerQueue(ReentrantLock queueLock) {
        this.queueLock = queueLock;
        this.queueCondition = this.queueLock.newCondition();
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                removeInactivePlayers();
            }
        }, 60000, 60000);
    }

    public synchronized void addPlayer(ClientHandler client, boolean isRanked) {
        queueLock.lock();
        Player player = client.getPlayer();
        boolean replace = false;
        if(lastActiveTime.containsKey(player.getToken())){
            replace = true;
        }
        try {
            if (isRanked) {
                if(replace){
                    ListIterator<ClientHandler> iterator = rankedQueue.listIterator();
                    while (iterator.hasNext()) {
                        ClientHandler currentClient = iterator.next();
                        if (currentClient.getPlayer().getToken().equals(player.getToken())) {
                            iterator.set(client);
                        }
                    }
                } else {
                    rankedQueue.add(client);
                }
            } else {
                if(replace){
                    ListIterator<ClientHandler> iterator = casualQueue.listIterator();
                    while (iterator.hasNext()) {
                        ClientHandler currentClient = iterator.next();
                        if (currentClient.getPlayer().getToken().equals(player.getToken())) {
                            iterator.set(client);
                        }
                    }
                } else {
                    casualQueue.add(client);
                }
            }
            if (rankedQueue.size() >= 2 || casualQueue.size() >= 2) {
                queueCondition.signalAll();
            }
            lastActiveTime.put(player.getToken(), System.currentTimeMillis());
        } finally {
            queueLock.unlock();
        }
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
            System.out.println("Player reconnected: " + playerToken);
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

    public synchronized boolean isCasualMatchReady() {
        return casualQueue.size() >= 2;
    }

    public synchronized boolean isRankedMatchReady() {
        return rankedQueue.size() >= 2;
    }

    public synchronized List<ClientHandler> getMatchPlayers(boolean isRanked) {
        if (isRanked) {
            return List.of(rankedQueue.poll(), rankedQueue.poll());
        } else {
            return List.of(casualQueue.poll(), casualQueue.poll());
        }
    }

    public Condition getQueueCondition() {
        return queueCondition;
    }

    public boolean isPlayerInQueue(String token){
        return lastActiveTime.containsKey(token);
    }


    public void shutdown() {
        timer.cancel();
    }
}
