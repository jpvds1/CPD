import java.util.Scanner;

public class GUI {
    public GUI() {}

    public int startMenu() {
        System.out.println(
                "1 - Login" +
                "\n2 - Register" +
                "\n3 - Exit"
        );
        Scanner scanner = new Scanner(System.in);
        int choice = scanner.nextInt();
        while (choice < 1 || choice > 3) {
            System.out.println("Invalid choice. Please try again.");
            choice = scanner.nextInt();
        }
        return choice;
    }

    public int mainMenu() {
        System.out.println(
                "Main Menu\n" +
                "1. Casual Game\n" +
                "2. Ranked Game\n" +
                "3. Leaderboard\n" +
                "4. Exit"
        );
        Scanner scanner = new Scanner(System.in);
        int choice = scanner.nextInt();
        while (choice < 1 || choice > 4) {
            System.out.println("Invalid choice. Please try again.");
            choice = scanner.nextInt();
        }
        return choice;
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