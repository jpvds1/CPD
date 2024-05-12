public class GUI {
    public GUI() {}

    public void startMenu() {
        System.out.println(
                "Welcome to the game!\n" +
                "1. Login\n" +
                "2. Register\n" +
                "3. Exit\n"
        );
    }

    public void mainMenu() {
        System.out.println(
                "Main Menu\n" +
                "1. Casual Game\n" +
                "2. Ranked Game\n" +
                "3. Leaderboard\n"
        );
    }

    public void loginMenu() {
        System.out.println(
                "Login\n" +
                "Enter your username: "
        );
    }

    public void registerMenu() {
        System.out.println(
                "Register\n" +
                "Enter your username: "
        );
    }

    public void game() {
        System.out.println(
                "Game stuff"
        );
    }

    public void endGame() {
        System.out.println(
                "Game over"
        );
    }

    public void leaderboard() {
        System.out.println(
                "Leaderboard"
        );
    }
}