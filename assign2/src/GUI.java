public class GUI {
    public GUI();

    public startMenu() {
        System.out.println(
                "Welcome to the game!\n" +
                "1. Login\n" +
                "2. Register\n" +
                "3. Exit\n"
        );
    }

    public mainMenu() {
        System.out.println(
                "Main Menu\n" +
                "1. Casual Game\n" +
                "2. Ranked Game\n" +
                "3. Leaderboard\n"
        );
    }

    public loginMenu() {
        System.out.println(
                "Login\n" +
                "Enter your username: "
        );
    }

    public registerMenu() {
        System.out.println(
                "Register\n" +
                "Enter your username: "
        );
    }

    public game() {
        System.out.println(
                "Game stuff"
        );
    }

    public endGame() {
        System.out.println(
                "Game over"
        );
    }

    public leaderboard() {
        System.out.println(
                "Leaderboard"
        );
    }
}