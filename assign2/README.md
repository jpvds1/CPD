# Tic Tac Toe Multiplayer Game

## Overview

This is a multiplayer Tic Tac Toe game that requires at least three terminals: one for the server and one for each player (2 players minimum). Follow the instructions below to compile and run the server and client programs.

## Compilation Instructions

1. Open a terminal and navigate to the `src` directory.
2. Run the following commands to compile the server and client programs:

    ```sh
    javac Server/Server.java Server/ClientHandler.java Server/Database.java Server/Game.java Server/Player.java Server/PlayerQueue.java Utils/Pair.java

    javac Client/Client.java Client/GUI.java
    ```

## Running the Server

1. Open a terminal intended to run the server.
2. From the `src` directory use the following command to start the server:

    ```sh
    java Server.Server
    ```

3. The user can specify two optional arguments: the hostname and the port. If no arguments are provided, the default values will be "localhost" and "8080". Example:

    ```sh
    java Server.Server localhost 8080
    ```

## Running the Client

1. Open a terminal for each player.
2. From the `src` directory use the following command to start the client:

    ```sh
    java Client.Client
    ```

3. The user can specify two optional arguments: the hostname and the port. If no argument is provided, the default values will be "localhost" and "8080". Example:

    ```sh
    java Client.Client localhost 8080
    ```

## Example Usage

### Starting the Server

```sh
java Server.Server
```

### Starting the Clients

```sh
java Client.Client
```

### Specifying Custom Host and Port for the Server

```sh
java Server.Server customHost 9090
```

### Specifying Custom Host and  Port for the Client

```sh
java Client.Client customHost 9090
```


## Notes

- Ensure that the server is running before starting the clients.
- Each player needs a separate terminal to run their client instance.
- The server and client must use the same port and hostname for communication.
- Ensure that all required files exist. (Client/token.txt, database/data.csv)
- Due to the use of tokens, in order to login or register into different users, the token file needs to be changed between authentications.

# Game Rules

Players exchange turns while placing their respective symbols into the board. 

A player wins after placing three symbols in a straight line, be it, vertically, horizontally, or diagonally.

After placing their 3rd symbol, every time they play, their oldest symbol will disappear from the board. A user can play on the same spot of the symbol that is bound to disappear at the end of the turn.

To keep games from going on forever, there is a limit of 50 turns, after which, the game will end in a draw.

Follow these instructions to set up and run your multiplayer Tic Tac Toe game. Enjoy playing!