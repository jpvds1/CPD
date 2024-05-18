package Server;

import java.util.*;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class PlayerQueue {
    // Member variables
    private final LinkedList<ClientHandler> casualQueue;  // Queue for casual players
    private final LinkedList<ClientHandler> rankedQueue;  // Queue for ranked players
    private final Map<String, Long> lastActiveTime;  // Tracks the last active time of players
    private final Map<ClientHandler, Long> joinTime;  // Tracks the time when players joined
    private final Timer timer;  // Timer for periodic task
    private final ReentrantLock queueLock;  // Lock for synchronizing access to queues
    private final ReentrantLock lastActiveTimeLock;  // Lock for synchronizing access to last active time
    private final ReentrantLock joinTimeLock;  // Lock for synchronizing access to join time
    private final Condition queueCondition;  // Condition variable for signaling when queues are ready

    // Constructor to initialize the PlayerQueue object
    public PlayerQueue(ReentrantLock queueLock) {
        casualQueue = new LinkedList<>();
        rankedQueue = new LinkedList<>();
        lastActiveTime = new HashMap<>();
        joinTime = new HashMap<>();
        this.queueLock = queueLock;
        this.queueCondition = this.queueLock.newCondition();
        this.lastActiveTimeLock = new ReentrantLock();
        this.joinTimeLock = new ReentrantLock();
        // Periodic task to signal the match checker
        timer = new Timer(true);
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                signalMatchChecker();
            }
        }, 1000, 1000);
    }
    // Public methods

    // Method to add a player to the queue
    public synchronized void addPlayer(ClientHandler client, boolean isRanked) {
        // Aquiring the locks for the queues, last active time, and join time
        queueLock.lock();
        lastActiveTimeLock.lock();
        joinTimeLock.lock();
        try {
            if (isRanked) {
                rankedQueue.add(client);
            } else {
                casualQueue.add(client);
            }
            joinTime.put(client, System.currentTimeMillis());
            // Signal the match checker if there are enough players
            if (rankedQueue.size() >= 2 || casualQueue.size() >= 2) {
                queueCondition.signalAll();
            }
            lastActiveTime.put(client.getPlayer().getToken(), System.currentTimeMillis());
        } finally {
            // Release the locks
            queueLock.unlock();
            lastActiveTimeLock.unlock();
            joinTimeLock.unlock();
        }
    }

    // Method to replace a client in the queue
    public void replaceClient(ClientHandler oldClient, ClientHandler newClient) {
        System.out.println("REPLACE CLIENT");
        // Aquiring the locks for the queues, last active time, and join time
        queueLock.lock();
        lastActiveTimeLock.lock();
        joinTimeLock.lock();
        System.out.println("REPLACE CLIENT LOCKS");
        try {
            // Replace the old client with the new client
            for (int i = 0; i < rankedQueue.size(); i++) {
                if (rankedQueue.get(i).equals(oldClient)) {
                    rankedQueue.set(i, newClient);
                    break;
                }
            }
            for (int i = 0; i < casualQueue.size(); i++) {
                if (casualQueue.get(i).equals(oldClient)) {
                    casualQueue.set(i, newClient);
                    break;
                }
            }
            System.out.println("TO REPLACE JOINTIME");
            for (Map.Entry<ClientHandler, Long> entry : joinTime.entrySet()) {
                if (entry.getKey().equals(oldClient)) {
                    System.out.println("Replacing client: " + oldClient.getPlayer().getUsername() + " with " + newClient.getPlayer().getUsername());
                    joinTime.put(newClient, entry.getValue());
                    joinTime.remove(oldClient);
                    break;
                }
            }
            lastActiveTime.put(newClient.getPlayer().getToken(), System.currentTimeMillis());
        } finally {
            // Release the locks
            queueLock.unlock();
            lastActiveTimeLock.unlock();
            joinTimeLock.unlock();
        }
    }

    // Method to get matching players from the queue
    public synchronized List<ClientHandler> getMatchPlayers(boolean isRanked) {
        List<ClientHandler> players = new ArrayList<>();

        // Aquiring the locks for the queues, last active time, and join time
        queueLock.lock();
        lastActiveTimeLock.lock();
        joinTimeLock.lock();
        try {
            if (isRanked) {
                // Find a match for ranked players
                if (rankedQueue.size() >= 2) {
                    boolean matchFound = false;
                    ClientHandler player1;
                    ClientHandler player2;
                    long timeDiff;
                    long currTime = System.currentTimeMillis();
                    long relaxation;
                    for (int i = 0; i < rankedQueue.size() - 1; i++) {
                        player1 = rankedQueue.get(i);

                        // Calculate the relaxation time based on the time difference
                        timeDiff = currTime - joinTime.get(player1);
                        relaxation = timeDiff / 1000;

                        for (int j = i + 1; j < rankedQueue.size(); j++) {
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
                // Find a match for casual players
                if (casualQueue.size() >= 2) {
                    players.add(casualQueue.poll());
                    players.add(casualQueue.poll());
                    lastActiveTime.remove(players.get(0).getPlayer().getToken());
                    lastActiveTime.remove(players.get(1).getPlayer().getToken());
                }
            }
            return players;
        } finally {
            // Release the lock
            queueLock.unlock();
            lastActiveTimeLock.unlock();
            joinTimeLock.unlock();
        }
    }

    // Getter for the queue condition
    public Condition getQueueCondition() {
        return queueCondition;
    }

    // Method to check if a player is in the queue
    public boolean isPlayerInQueue(String token) {
        // Aquiring the lock for the last active time
        lastActiveTimeLock.lock();
        try {
            return lastActiveTime.containsKey(token);
        } finally {
            // Release the lock
            lastActiveTimeLock.unlock();
        }
    }

    // Method to check if a player is in the ranked queue
    public boolean isPlayerInRankedQueue(String token) {
        // Aquiring the lock for the last active time
        queueLock.lock();
        try {
            for (ClientHandler client : rankedQueue) {
                if (client.getPlayer().getToken().equals(token)) {
                    return true;
                }
            }
            return false;
        } finally {
            // Release the lock
            queueLock.unlock();
        }
    }

    // Method to shut down the player queue
    public void shutdown() {
        timer.cancel();
    }
    // Private methods

    // Method to signal the match checker
    private void signalMatchChecker() {
        queueLock.lock();
        try {
            queueCondition.signalAll();
        } finally {
            queueLock.unlock();
        }
    }
}
