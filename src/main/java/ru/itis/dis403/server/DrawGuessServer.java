package ru.itis.dis403.server;

import ru.itis.dis403.common.GameMessage;

import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.io.*;
import java.net.*;
import java.util.*;


public class DrawGuessServer extends JFrame {
    private ServerSocket serverSocket;
    private ArrayList<ClientHandler> clients = new ArrayList<>();
    private String currentWord = "";
    private String currentDrawer = "";
    private HashMap<String, Integer> scores = new HashMap<>();
    private int roundTime = 60;
    private Timer gameTimer;

    public DrawGuessServer() throws IOException {
        super("Сервер: Рисовалка");
        setSize(900, 700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        // Панель сервера
        ServerCanvas canvas = new ServerCanvas();
        add(canvas);

        // Запуск сервера
        serverSocket = new ServerSocket(5555);
        System.out.println("Сервер запущен на порту 5555");

        // Поток для принятия подключений
        new Thread(() -> {
            try {
                while (true) {
                    Socket clientSocket = serverSocket.accept();
                    System.out.println("Новое подключение: " + clientSocket);

                    ClientHandler handler = new ClientHandler(clientSocket, canvas);
                    clients.add(handler);
                    handler.start();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();

        setVisible(true);
    }

    // Внутренний класс для обработки клиента
    class ClientHandler extends Thread {
        private Socket socket;
        private ServerCanvas canvas;
        private BufferedReader in;
        private PrintWriter out;
        private String playerName;

        public ClientHandler(Socket socket, ServerCanvas canvas) throws IOException {
            this.socket = socket;
            this.canvas = canvas;
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);
        }

        public void run() {
            try {
                String message;
                while ((message = in.readLine()) != null) {
                    GameMessage msg = GameMessage.deserialize(message);
                    processMessage(msg);
                }
            } catch (IOException e) {
                System.out.println("Клиент отключился: " + playerName);
                clients.remove(this);
            }
        }

        private void processMessage(GameMessage msg) {
            switch (msg.getType()) {
                case GameMessage.TYPE_JOIN:
                    playerName = msg.getPlayer();
                    scores.put(playerName, 0);
                    broadcast(new GameMessage(GameMessage.TYPE_CHAT, "Сервер",
                            playerName + " присоединился к игре!"));

                    // Если первый игрок - делаем его рисующим
                    if (clients.size() == 1) {
                        currentDrawer = playerName;
                        startNewRound();
                    }
                    break;

                case GameMessage.TYPE_DRAW:
                    // Рассылаем рисунок всем
                    broadcast(msg);
                    canvas.addDrawingPoint(msg.getX1(), msg.getY1(), msg.getX2(), msg.getY2());
                    break;

                case GameMessage.TYPE_GUESS:
                    String guess = msg.getText();
                    if (guess.equalsIgnoreCase(currentWord) &&
                            !msg.getPlayer().equals(currentDrawer)) {
                        // Правильный ответ!
                        int currentScore = scores.get(msg.getPlayer());
                        scores.put(msg.getPlayer(), currentScore + 10);

                        broadcast(new GameMessage(GameMessage.TYPE_CHAT, "Сервер",
                                msg.getPlayer() + " угадал слово: " + currentWord + "! +10 очков"));

                        broadcast(new GameMessage(GameMessage.TYPE_SCORE,
                                msg.getPlayer(), String.valueOf(scores.get(msg.getPlayer()))));

                        // Следующий раунд
                        nextDrawer();
                        startNewRound();
                    } else {
                        // Просто сообщение в чат
                        broadcast(msg);
                    }
                    break;

                case GameMessage.TYPE_CLEAR:
                    canvas.clearCanvas();
                    broadcast(msg);
                    break;
            }
        }

        public void sendMessage(GameMessage msg) {
            out.println(msg.serialize());
        }
    }

    private void broadcast(GameMessage msg) {
        for (ClientHandler client : clients) {
            client.sendMessage(msg);
        }
    }

    private void startNewRound() {
        // Выбираем случайное слово
        String[] words = {"Кошка", "Собака", "Дом", "Машина", "Солнце",
                "Дерево", "Цветок", "Книга", "Телефон", "Море"};
        currentWord = words[(int)(Math.random() * words.length)];

        // Отправляем слово рисующему
        for (ClientHandler client : clients) {
            if (client.playerName.equals(currentDrawer)) {
                client.sendMessage(new GameMessage(GameMessage.TYPE_WORD,
                        "server", currentWord));
            }
        }

        broadcast(new GameMessage(GameMessage.TYPE_CHAT, "Сервер",
                "Новый раунд! " + currentDrawer + " рисует. Угадывайте!"));

        // Очищаем холст
        broadcast(new GameMessage(GameMessage.TYPE_CLEAR, "server"));

        // Запускаем таймер
        if (gameTimer != null) {
            gameTimer.stop();
        }

        roundTime = 60;
        gameTimer = new Timer(1000, e -> {
            roundTime--;
            if (roundTime <= 0) {
                broadcast(new GameMessage(GameMessage.TYPE_CHAT, "Сервер",
                        "Время вышло! Слово было: " + currentWord));
                nextDrawer();
                startNewRound();
            }
        });
        gameTimer.start();
    }

    private void nextDrawer() {
        if (clients.isEmpty()) return;

        int currentIndex = -1;
        for (int i = 0; i < clients.size(); i++) {
            if (clients.get(i).playerName.equals(currentDrawer)) {
                currentIndex = i;
                break;
            }
        }

        int nextIndex = (currentIndex + 1) % clients.size();
        currentDrawer = clients.get(nextIndex).playerName;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                new DrawGuessServer();
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }
}