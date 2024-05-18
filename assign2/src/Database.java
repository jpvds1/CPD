import java.io.*;
import java.util.*;

public class Database {
    private final Set<String> usernames;
    private final Set<String> tokens;
    private final Map<String, UserData> tokenToUserData;
    private final List<UserData> data;
    public Database(String filename) {
        usernames = new HashSet<>();
        tokens = new HashSet<>();
        tokenToUserData = new HashMap<>();
        data = new ArrayList<>();
        loadFromFile(filename);
    }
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
    public void printData() {
        for (UserData row : data) {
            System.out.println(row);
        }
    }
    public boolean usernameExists(String username) {
        return usernames.contains(username);
    }
    public boolean tokenExists(String token){
        return tokens.contains(token);
    }
    public List<String> getDatafromToken(String token){
        UserData user = tokenToUserData.get(token);
        if (user != null) {
            return List.of(user.getUsername(), user.getPassword());
        }
        return Collections.emptyList();
    }
    public boolean authenticate(String username, String password) {
        for (UserData row : data) {
            if (row.getUsername().equals(username) && row.getPassword().equals(password)) {
                return true;
            }
        }
        return false;
    }
    public void register(String username, String password, String token) {
        UserData user = new UserData(username, password, 100, token);
        data.add(user);
        usernames.add(username);
        tokens.add(token);
        tokenToUserData.put(token, user);
    }
    public String getToken(String username) {
        for (UserData row : data) {
            if (row.getUsername().equals(username)) {
                return row.getToken();
            }
        }
        return null;
    }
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
    public int getRank(String username) {
        for (UserData row : data) {
            if (row.getUsername().equals(username)) {
                return row.getRank();
            }
        }
        return 100;
    }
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

    public static class UserData {
        public String username;
        public String password;
        public int rank;
        public String token;
        public UserData(String username, String password, int rank, String token) {
            this.username = username;
            this.password = password;
            this.rank = rank;
            this.token = token;
        }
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
        public void setToken(String token) {
            this.token = token;
        }
        public String toString() {
            return username + ", " + password + ", " + rank + ", " + token;
        }
    }
}
