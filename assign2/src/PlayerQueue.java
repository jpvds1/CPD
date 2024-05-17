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
    private final ReentrantLock lastActiveTimeLock;
    private final Condition queueCondition;


    public PlayerQueue(ReentrantLock queueLock) {
        this.queueLock = queueLock;
        this.queueCondition = this.queueLock.newCondition();
        this.lastActiveTimeLock = new ReentrantLock();
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                signalMatchChecker();
            }
        }, 1000, 1000);
    }
    public synchronized void addPlayer(ClientHandler client, boolean isRanked) {
        queueLock.lock();
        lastActiveTimeLock.lock();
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
            lastActiveTime.put(client.getPlayer().getToken(), System.currentTimeMillis());
        } finally {
            queueLock.unlock();
            lastActiveTimeLock.unlock();
        }
    }
    public void replaceClient(ClientHandler oldClient, ClientHandler newClient) {
        for (int i = 0; i < rankedQueue.size(); i++) {
            if (rankedQueue.get(i).equals(oldClient)) {
                rankedQueue.set(i, newClient);
                return;
            }
        }
        for (int i = 0; i < casualQueue.size(); i++) {
            if (casualQueue.get(i).equals(oldClient)) {
                casualQueue.set(i, newClient);
                return;
            }
        }
    }
    private void signalMatchChecker() {
        queueLock.lock();
        try {
            queueCondition.signalAll();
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
    public synchronized List<ClientHandler> getMatchPlayers(boolean isRanked) {
        List<ClientHandler> players = new ArrayList<>();
        if (isRanked) {
            if(rankedQueue.size() >=2 ){
                boolean matchFound = false;
                ClientHandler player1;
                ClientHandler player2;
                long timeDiff;
                long currTime = System.currentTimeMillis();
                long relaxation;
                for (int i = 0; i < rankedQueue.size()-1; i++) {
                    player1 = rankedQueue.get(i);
                    timeDiff = currTime - joinTime.get(player1);
                    relaxation = timeDiff / 1000;
                    for (int j = i+1; j < rankedQueue.size(); j++) {
                        player2 = rankedQueue.get(j);
                        if (Math.abs(player1.getPlayer().getRank() - player2.getPlayer().getRank()) <= relaxation) {
                            rankedQueue.remove(player1);
                            rankedQueue.remove(player2);
                            lastActiveTime.remove(player1.getPlayer().getToken());
                            lastActiveTime.remove(player2.getPlayer().getToken());
                            players.add(player1);
                            players.add(player2);
                            matchFound = true;
                            break;
                        }
                    }
                    if (matchFound) break;
                }
            }
        } else {
            if(casualQueue.size() >= 2){
                players.add(casualQueue.poll());
                players.add(casualQueue.poll());
                lastActiveTime.remove(players.get(0).getPlayer().getToken());
                lastActiveTime.remove(players.get(1).getPlayer().getToken());
            }
        }
        return players;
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
