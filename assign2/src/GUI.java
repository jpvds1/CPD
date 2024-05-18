import java.beans.Expression;
import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class GUI {
    private Scanner scanner;

    // Constructor to initialize the GUI object
    public GUI() {
        this.scanner = new Scanner(System.in);
    }

    // Menu related methods
    public int startMenu() {
        displayMenu("Welcome to tic tac toe!", "Login", "Register", "Exit");
        return getUserChoice(3);
    }

    public int mainMenu() {
        displayMenu("Main Menu", "Casual Game", "Ranked Game", "Leaderboard", "Exit");
        return getUserChoice(4);
    }

    public int playAgain() {
        displayMenu("Play again?", "Yes", "No", "Exit");
        return getUserChoice(3);
    }

    // User Input methods
    public String getUserInput() {
        String input = "";
        while (input.isEmpty()) {
            input = scanner.nextLine().trim();
        }
        return input;
    }

    private int getUserChoice(int maxChoice) {
        int choice;
        while (true) {
            System.out.print("Enter your choice: ");
            try {
                choice = scanner.nextInt();
                if (choice < 1 || choice > maxChoice) {
                    System.out.println("Invalid choice. Please try again.");
                    continue;
                }
                return choice;
            } catch (NoSuchElementException | IllegalStateException e) {
                System.out.println("Invalid choice. Please try again.");
                scanner.next();
            }
        }
    }

    // Display methods
    private void displayMenu(String title, String... options) {
        System.out.println(title);
        for (int i = 0; i < options.length; i++) {
            System.out.println((i + 1) + ". " + options[i]);
        }
    }

    public void drawBoard(String board) {
        System.out.println();
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                System.out.print(getCharFromInt(Character.getNumericValue(board.charAt(i * 3 + j))));
                if (j < 2) {
                    System.out.print(" | ");
                }
            }
            if (i < 2) {
                System.out.println("\n---------");
            }
        }
        System.out.println();
        System.out.println();
    }

    public void displayLeaderboard(String leaderboard) {
        List<String> rows = Arrays.asList(leaderboard.split(","));
        for (String row : rows) {
            System.out.println(row);
        }
        System.out.println("1. Main Menu");
        getUserChoice(1);
    }

    public void displayRank(String rank) {
        System.out.println("New rank: " + rank);
    }

    // Utility methods

    private char getCharFromInt(int i) {
        switch (i) {
            case 1:
                return 'X';
            case 2:
                return 'O';
            default:
                return ' ';
        }
    }
}
