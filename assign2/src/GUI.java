import java.beans.Expression;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class GUI {
    private Scanner scanner;

    public GUI() {
        this.scanner = new Scanner(System.in);
    }

    public int startMenu() {
        System.out.println(
                "Welcome to tic tac toe!\n" +
                        "1 - Login\n" +
                        "2 - Register\n" +
                        "3 - Exit"
        );
        return getUserChoice(3);
    }

    public int mainMenu() {
        System.out.println(
                "Main Menu\n" +
                        "1. Casual Game\n" +
                        "2. Ranked Game\n" +
                        "3. Leaderboard\n" +
                        "4. Exit"
        );
        return getUserChoice(4);
    }

    public int reconnectMenu() {
        System.out.println(
            "Reconnect?:\n" +
                    "1. Yes\n" +
                    "2. No"  
        );
        return getUserChoice(2);
    }

    private int getUserChoice(int maxChoice) {
        int choice;
        while (true) {
            System.out.print("Enter your choice: ");
            try {
                while (!scanner.hasNextInt()) {
                    System.out.println("Invalid choice. Please enter an integer.");
                    scanner.next();
                }
                choice = scanner.nextInt();
                if (choice < 1 || choice > maxChoice) {
                    System.out.println("Invalid choice. Please try again.");
                    continue;
                }
                return choice;
            } catch (NoSuchElementException e) {
                System.out.println("Invalid choice. Please try again.");
                scanner.next();
            }
        }
    }

    public String getUserInput() {
        String input = "";
        while (input.isEmpty()) {
            input = scanner.nextLine();
        }
        return input;
    }

    public void drawBoard(String board) {
        System.out.println(board.substring(0, 3));
        System.out.println(board.substring(3, 6));
        System.out.println(board.substring(6, 9));
    }

    public int playAgain() {
        System.out.println("Play again?\n1. Yes\n2. No\n3. Exit");
        return getUserChoice(3);
    }

    public void loginMenu() {
        System.out.println("Login\nEnter your username: ");
    }

    public void registerMenu() {
        System.out.println("Register\nEnter your username: ");
    }

    public void game() {
        System.out.println("Game stuff");
    }

    public void endGame() {
        System.out.println("Game over");
    }

    public void leaderboard() {
        System.out.println("Leaderboard");
    }
}
