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

3. The user can specify one optional argument: the port. If no argument is provided, the default value will be "8080". Example:

    ```sh
    java Client.Client 8080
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

### Specifying Custom Port for the Client

```sh
java Client.Client 9090
```


## Notes

- Ensure that the server is running before starting the clients.
- Each player needs a separate terminal to run their client instance.
- The server and client must use the same port for communication.
- Ensure that all required files exist.

Follow these instructions to set up and run your multiplayer Tic Tac Toe game. Enjoy playing!