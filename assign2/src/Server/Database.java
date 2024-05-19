package Server;

import java.io.*;
import java.util.*;

// Database class manages user data and authentication
public class Database {
    private final Set<String> usernames; // Set of usernames
    private final Set<String> tokens; // Set of tokens
    private final Map<String, UserData> tokenToUserData; // Map of tokens to user data
    private final List<UserData> data; // List of user data

    // Constructor to initialize the Database object
    public Database(String filename) {
        usernames = new HashSet<>();
        tokens = new HashSet<>();
        tokenToUserData = new HashMap<>();
        data = new ArrayList<>();
        loadFromFile(filename);
    }

    // Load user data from a file
    private void loadFromFile(String filename) {
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                UserData user = new UserData(parts[0], parts[1], Integer.parseInt(parts[2]), "NO_TOKEN");
                data.add(user);
                usernames.add(parts[0]);
                tokens.add("NO_TOKEN");
                tokenToUserData.put("NO_TOKEN", user);
            }
        } catch (IOException e) {
            System.err.println("Error reading file: " + e.getMessage());
        }
    }

    // Save user data to a file
    public void save(String filename) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filename))) {
            for (UserData row : data) {
                writer.write(row.getUsername() + "," + row.getPassword() + "," + row.getRank());
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("Error writing to file: " + e.getMessage());
        }
    }

    // Authenticate a user with a username and password
    public boolean authenticate(String username, String password) {
        for (UserData row : data) {
            if (row.getUsername().equals(username) && row.getPassword().equals(password)) {
                return true;
            }
        }
        return false;
    }

    // Check if a username exists
    public boolean usernameExists(String username) {
        return usernames.contains(username);
    }

    // Check if a token exists
    public boolean tokenExists(String token) {
        return tokens.contains(token);
    }

    // Retrieve user data from a token
    public List<String> getDatafromToken(String token) {
        UserData user = tokenToUserData.get(token);
        if (user != null) {
            return List.of(user.getUsername(), user.getPassword());
        }
        return Collections.emptyList();
    }

    // Retrieve the rank of a user
    public int getRank(String username) {
        for (UserData row : data) {
            if (row.getUsername().equals(username)) {
                return row.getRank();
            }
        }
        return 100;
    }

    // Retrieve the leaderboard of the top 10 users + the user's rank
    public String getLeaderBoard() {
        PriorityQueue<UserData> pq = new PriorityQueue<>((a, b) -> b.getRank() - a.getRank());
        pq.addAll(data);
        StringBuilder leaderboard = new StringBuilder();
        int count = 0;
        while (!pq.isEmpty() && count < 10) {
            UserData user = pq.poll();
            leaderboard.append(user.getUsername()).append(": ").append(user.getRank()).append(",");
            count++;
        }
        return leaderboard.toString();
    }

    // Register a new user with a username, password, and token
    public void register(String username, String password, String token) {
        UserData user = new UserData(username, password, 100, token);
        data.add(user);
        usernames.add(username);
        tokens.add(token);
        tokenToUserData.put(token, user);
    }

    // Update the token of a user
    public void updateToken(String username, String newToken) {
        for (UserData user : data) {
            if (user.getUsername().equals(username)) {
                String oldToken = user.getToken();
                user.setToken(newToken);
                tokens.remove(oldToken);
                tokens.add(newToken);
                tokenToUserData.remove(oldToken);
                tokenToUserData.put(newToken, user);
                return;
            }
        }
    }

    // Update the rank of a user
    public void updateRank(String username, int newRank) {
        for (UserData user : data) {
            if (user.getUsername().equals(username)) {
                user.rank = newRank;
                return;
            }
        }
    }

    // UserData class representing the users information
    public static class UserData {
        public String username;
        public String password;
        public int rank;
        public String token;

        // Constructor to initialize the UserData object
        public UserData(String username, String password, int rank, String token) {
            this.username = username;
            this.password = password;
            this.rank = rank;
            this.token = token;
        }

        // Getters
        public String getUsername() {
            return username;
        }

        public String getPassword() {
            return password;
        }

        public int getRank() {
            return rank;
        }

        public String getToken() {
            return token;
        }

        // Setters
        public void setToken(String token) {
            this.token = token;
        }

        // Override toString method
        public String toString() {
            return username + ", " + password + ", " + rank + ", " + token;
        }
    }
}
