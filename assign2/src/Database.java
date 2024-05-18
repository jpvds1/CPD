import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class Database {
    private List<userData> data;

    public Database(String filename) {
        data = new ArrayList<>();
        loadFromFile(filename);
    }

    private void loadFromFile(String filename) {
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = br.readLine()) != null) {
                // Assuming the data in the file is comma-separated
                String[] parts = line.split(",");
                data.add(new userData(parts[0], parts[1], Integer.parseInt(parts[2]), "NO_TOKEN"));
            }
        } catch (IOException e) {
            System.err.println("Error reading file: " + e.getMessage());
        }
    }

    public void printData() {
        for (userData row : data) {
            System.out.println(row);
        }
    }

    public boolean usernameExists(String username) {
        for (userData row : data) {
            if (row.getUsername().equals(username)) {
                return true;
            }
        }
        return false;
    }

    public boolean tokenExists(String token){
        for (userData row : data){
            if(row.getToken().equals(token)) return true;
        }
        return false;
    }

    public List<String> getDatafromToken(String token){
        for (userData row : data){
            if(row.getToken().equals(token)) return List.of(row.getUsername(), row.getPassword());
        }
        return List.of();
    }

    public boolean authenticate(String username, String password) {
        for (userData row : data) {
            if (row.getUsername().equals(username) && row.getPassword().equals(password)) {
                return true;
            }
        }
        return false;
    }

    public void register(String username, String password, String token) {
        data.add(new userData(username, password, 100, token));
    }

    public String getToken(String username) {
        for (userData row : data) {
            if (row.getUsername().equals(username)) {
                return row.getToken();
            }
        }
        return null;
    }

    public void save(String filename) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filename))) {
            for (userData row : data) {
                writer.write(row.getUsername() + "," + row.getPassword() + "," + row.getRank());
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("Error writing to file: " + e.getMessage());
        }
    }
    public int getRank(String username) {
        for (userData row : data) {
            if (row.getUsername().equals(username)) {
                return row.getRank();
            }
        }
        return 100;
    }

    public int getSize(){
        return data.size();
    }
    public class userData {
        public String username;
        public String password;
        public int rank;

        public String token;
        public userData(String username, String password, int rank, String token) {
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

        public String toString() {
            return username + ", " + password + ", " + rank + ", " + token;
        }
    }
    public String getLeaderBoard(){
        data.sort((a, b) -> b.rank - a.rank);
        StringBuilder leaderboard = new StringBuilder();
        int i = 0;
        for (userData row : data){
            leaderboard.append(row.username).append(": ").append(row.rank).append(",");
            i++;
            if(i == 10) break;
        }
        return leaderboard.toString();
    }
}
