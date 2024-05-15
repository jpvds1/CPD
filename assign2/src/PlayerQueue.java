import java.util.*;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class PlayerQueue {
    private static final long TIMEOUT = 60000; // 60 seconds
    private final LinkedList<ClientHandler> casualQueue = new LinkedList<>();
    private final LinkedList<ClientHandler> rankedQueue = new LinkedList<>();
    private final Map<String, Long> lastActiveTime = new HashMap<>();
    private final Map<ClientHandler, Long> joinTime = new HashMap<>();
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
        try {
            if (isRanked) {
                rankedQueue.add(client);
            } else {
                casualQueue.add(client);
            }
            joinTime.put(client, System.currentTimeMillis());
            if (rankedQueue.size() >= 2 || casualQueue.size() >= 2) {
                queueCondition.signalAll();
            }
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
        int rankPlayer1 = rankedQueue.get(0).getPlayer().getRank();
        Long playerTime1 = joinTime.get(rankedQueue.get(0));
        Long timeDiff = System.currentTimeMillis() - playerTime1;
        ListIterator<ClientHandler> iterator = rankedQueue.listIterator();
        int i = 1;
        while (iterator.hasNext()) {
            if(i == 1){
                i++;
                continue;
            }
            ClientHandler currentClient = iterator.next();
            long relaxation = timeDiff / 1000;
            if (Math.abs(currentClient.getPlayer().getRank() - rankPlayer1) <= relaxation){
                return true;
            }
        }
        return false;
    }

    public synchronized List<ClientHandler> getMatchPlayers(boolean isRanked) {
        if (isRanked) {
            ClientHandler player1 = rankedQueue.poll();
            int rankPlayer1 = player1.getPlayer().getRank();
            Long playerTime1 = joinTime.get(player1);
            joinTime.remove(player1);
            Long timeDiff = System.currentTimeMillis() - playerTime1;
            ListIterator<ClientHandler> iterator = rankedQueue.listIterator();
            int i = 1;
            while (iterator.hasNext()) {
                if(i == 1){
                    i++;
                    continue;
                }
                ClientHandler currentClient = iterator.next();
                long relaxation = timeDiff / 3000;
                if (Math.abs(currentClient.getPlayer().getRank() - rankPlayer1) <= relaxation){
                    iterator.remove();
                    joinTime.remove(currentClient);
                    return List.of(player1, currentClient);
                }
            }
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

    public void reconnectPlayer(ClientHandler client){
        String playerToken = client.getPlayer().getToken();
        lastActiveTime.put(playerToken, System.currentTimeMillis());

        ListIterator<ClientHandler> iterator = rankedQueue.listIterator();
        while (iterator.hasNext()) {
            ClientHandler currentClient = iterator.next();
            if (currentClient.getPlayer().getToken().equals(playerToken)) {
                iterator.set(client);
                return;
            }
        }

        iterator = casualQueue.listIterator();
        while (iterator.hasNext()) {
            ClientHandler currentClient = iterator.next();
            if (currentClient.getPlayer().getToken().equals(playerToken)) {
                iterator.set(client);
                return;
            }
        }

        System.out.println("Player reconnected: " + playerToken);
    }
}
