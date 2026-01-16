package ru.itis.dis403.server;

import ru.itis.dis403.common.GameMessage;

import javax.swing.*;
import javax.swing.Timer;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;


public class DrawGuessServer extends JFrame {
    private ServerSocket serverSocket;
    private ArrayList<ClientHandler> clients = new ArrayList<>();
    private String currentWord = "";
    private String currentDrawer = "";
    private HashMap<String, Integer> scores = new HashMap<>();
    private int roundTime = 60;
    private Timer gameTimer;
    private JTextArea logArea;
    private GameDatabase database;

    public DrawGuessServer() throws IOException {
        super("Сервер Рисовалка");
        setSize(800, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        setupUI();

        database = new GameDatabase();

        serverSocket = new ServerSocket(5555);
        logArea.append("Сервер запущен на порту 5555\n");

        new Thread(() -> acceptConnections()).start();

        setVisible(true);
    }

    private void setupUI() {
        setLayout(new BorderLayout());

        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setBackground(Color.BLACK);
        logArea.setForeground(Color.GREEN);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));

        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Лог сервера"));

        JPanel controlPanel = new JPanel(new GridLayout(3, 1));

        JLabel infoLabel = new JLabel("Текущее слово: -", SwingConstants.CENTER);
        infoLabel.setFont(new Font("Arial", Font.BOLD, 16));

        JLabel drawerLabel = new JLabel("Рисующий: -", SwingConstants.CENTER);
        drawerLabel.setFont(new Font("Arial", Font.PLAIN, 14));

        JButton startButton = new JButton("Начать игру");
        startButton.addActionListener(e -> startGame());

        JButton winnersButton = new JButton("История победителей");
        winnersButton.addActionListener(e -> showWinnersHistory());

        controlPanel.add(infoLabel);
        controlPanel.add(drawerLabel);
        controlPanel.add(startButton);
        controlPanel.add(winnersButton);

        add(controlPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

    }

    private void acceptConnections() {
        try {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                logArea.append("Новое подключение: " + clientSocket + "\n");

                ClientHandler handler = new ClientHandler(clientSocket);
                clients.add(handler);
                handler.start();
            }
        } catch (IOException e) {
            logArea.append("Ошибка сервера: " + e.getMessage() + "\n");
        }
    }



    private void startGame() {
        if (clients.size() < 1) {
            logArea.append("Недостаточно игроков для начала игры!\n");
            return;
        }

        logArea.append("=== НАЧАЛО ИГРЫ ===\n");

        currentDrawer = clients.get(0).playerName;

        for (ClientHandler client : clients) {
            scores.put(client.playerName, 0);
            client.sendMessage(new GameMessage(GameMessage.TYPE_SCORE,
                    client.playerName, "0"));
        }

        startNewRound();
    }

    private void startNewRound() {
        for (ClientHandler client : clients) {
            Integer score = scores.get(client.playerName);
            if (score != null && score >= 40) {
                announceWinner(client.playerName);
                return;
            }
        }

        List<String> wordList = new ArrayList<>();

        try {
            File wordsFile = new File("words.txt");
            BufferedReader reader = new BufferedReader(new FileReader(wordsFile));
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim().toUpperCase();
                if (!line.isEmpty()){
                    wordList.add(line);
                }
            }
            reader.close();
        } catch (IOException e) {
            wordList = Arrays.asList(
                    "КОШКА", "СОБАКА", "ДОМ", "МАШИНА", "СОЛНЦЕ",
                    "ДЕРЕВО", "ЦВЕТОК", "КНИГА", "ТЕЛЕФОН", "МОРЕ",
                    "ШАР", "СТОЛ", "СТУЛ", "ОКНО", "ДВЕРЬ", "РУКА",
                    "НОГА", "ГОЛОВА", "ГЛАЗ", "НОС", "РОТ", "УХО"
            );
        }

        currentWord = wordList.get((int)(Math.random() * wordList.size()));

        logArea.append("Новый раунд! Слово: " + currentWord +
                ", Рисующий: " + currentDrawer + "\n");

        broadcast(new GameMessage(GameMessage.TYPE_CHAT, "SERVER",
                "=== НОВЫЙ РАУНД ===\n" + currentDrawer + " рисует. Угадывайте!"));

        for (ClientHandler client : clients) {
            if (client.playerName.equals(currentDrawer)) {
                client.sendMessage(new GameMessage(GameMessage.TYPE_WORD,
                        "SERVER", currentWord));
                logArea.append("Отправлено слово игроку " + currentDrawer + "\n");
            } else {
                client.sendMessage(new GameMessage(GameMessage.TYPE_CHAT,
                        "SERVER", currentDrawer + " рисует. Угадывайте!"));
            }
        }

        broadcast(new GameMessage(GameMessage.TYPE_CLEAR, "SERVER"));

        if (gameTimer != null) {
            gameTimer.stop();
        }

        roundTime = 60;
        gameTimer = new Timer(1000, e -> {
            roundTime--;

            broadcast(new GameMessage(GameMessage.TYPE_TIME_UPDATE,
                    "SERVER", String.valueOf(roundTime)));

            if (roundTime <= 0) {
                logArea.append("Время вышло! Слово было: " + currentWord + "\n");

                broadcast(new GameMessage(GameMessage.TYPE_CHAT, "SERVER",
                        "Время вышло! Слово было: " + currentWord));

                nextDrawer();
                startNewRound();
            }
        });
        gameTimer.start();
    }

    private void announceWinner(String winnerName) {
        if (gameTimer != null) {
            gameTimer.stop();
        }

        if (database != null) {
            database.saveWinner(winnerName, scores.get(winnerName));
        }

        logArea.append("==================================\n");
        logArea.append("ИГРА ОКОНЧЕНА!\n");
        logArea.append("ПОБЕДИТЕЛЬ: " + winnerName + " с " + scores.get(winnerName) + " очками!\n");

        broadcast(new GameMessage(GameMessage.TYPE_CHAT, "SERVER", "================================="));
        broadcast(new GameMessage(GameMessage.TYPE_CHAT, "SERVER","ИГРА ОКОНЧЕНА!"));
        broadcast(new GameMessage(GameMessage.TYPE_CHAT, "SERVER","ПОБЕДИТЕЛЬ: " + winnerName + " с " + scores.get(winnerName) + " очками!"));
        broadcast(new GameMessage(GameMessage.TYPE_GAME_END, "SERVER", winnerName));

        showFinalResults();

    }

    private void showFinalResults() {
        logArea.append("\n=== ФИНАЛЬНЫЕ РЕЗУЛЬТАТЫ ===\n");
        broadcast(new GameMessage(GameMessage.TYPE_CHAT, "SERVER", "=== ФИНАЛЬНЫЕ РЕЗУЛЬТАТЫ ==="));

        List<Map.Entry<String, Integer>> sortedScores = new ArrayList<>(scores.entrySet());
        sortedScores.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        int place = 1;
        for (Map.Entry<String, Integer> entry : sortedScores) {
            logArea.append(place + ". " + entry.getKey() + ": " + entry.getValue() + " очков\n");

            broadcast(new GameMessage(GameMessage.TYPE_CHAT, "SERVER",
                    place + ". " + entry.getKey() + ": " + entry.getValue() + " очков"));
            place++;
        }

        logArea.append("==============================\n");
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

        if (currentIndex == -1) {
            currentDrawer = clients.get(0).playerName;
        } else {
            int nextIndex = (currentIndex + 1) % clients.size();
            currentDrawer = clients.get(nextIndex).playerName;
        }

        logArea.append("Следующий рисующий: " + currentDrawer + "\n");
    }

    private void broadcast(GameMessage msg) {
        for (ClientHandler client : clients) {
            client.sendMessage(msg);
        }
    }

    class ClientHandler extends Thread {
        private Socket socket;
        private BufferedReader in;
        private PrintWriter out;
        public String playerName;

        public ClientHandler(Socket socket) throws IOException {
            this.socket = socket;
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
                logArea.append("Клиент отключился: " +
                        (playerName != null ? playerName : "unknown") + "\n");
                clients.remove(this);

                if (playerName != null && playerName.equals(currentDrawer)) {
                    nextDrawer();
                    startNewRound();
                }
            }
        }

        private void processMessage(GameMessage msg) {
            switch (msg.getType()) {
                case GameMessage.TYPE_JOIN:
                    playerName = msg.getPlayer();
                    logArea.append("Игрок присоединился: " + playerName + "\n");

                    sendMessage(new GameMessage(GameMessage.TYPE_CHAT, "SERVER",
                            "Добро пожаловать, " + playerName + "!"));

                    broadcast(new GameMessage(GameMessage.TYPE_CHAT, "SERVER",
                            playerName + " присоединился к игре!"));
                    break;

                case GameMessage.TYPE_DRAW:
                    broadcast(msg);
                    logArea.append("Рисование от " + playerName +
                            ": " + msg.getX1() + "," + msg.getY1() +
                            " -> " + msg.getX2() + "," + msg.getY2() + "\n");
                    break;

                case GameMessage.TYPE_GUESS:
                    String guess = msg.getText().trim().toUpperCase();
                    String player = msg.getPlayer();

                    logArea.append("Догадка от " + player + ": " + guess + "\n");

                    if (guess.equals(currentWord) && !player.equals(currentDrawer)) {
                        int currentScore = scores.getOrDefault(player, 0);
                        scores.put(player, currentScore + 10);

                        logArea.append(player + " угадал слово: " + currentWord +
                                "! +10 очков\n");

                        broadcast(new GameMessage(GameMessage.TYPE_CHAT, "SERVER",
                                 player + " угадал слово: " + currentWord +
                                        "! +10 очков"));

                        broadcast(new GameMessage(GameMessage.TYPE_SCORE,
                                player, String.valueOf(scores.get(player))));

                        nextDrawer();
                        startNewRound();
                    } else {
                        if (!player.equals(currentDrawer)) {
                            broadcast(new GameMessage(GameMessage.TYPE_CHAT,
                                    player, "Думаю, это... " + guess));
                        }
                    }
                    break;
            }
        }

        public void sendMessage(GameMessage msg) {
            out.println(msg.serialize());
        }
    }

    private void showWinnersHistory() {
        List<GameDatabase.WinnerRecord> winners = database.getWinnersHistory(20);

        if (winners.isEmpty()) {
            JOptionPane.showMessageDialog(this, "История игр пуста", "Информация",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JFrame historyFrame = new JFrame("История победителей");
        historyFrame.setSize(600, 400);
        historyFrame.setLocationRelativeTo(this);

        JLabel titleLabel = new JLabel("Всего сыграно игр: " + database.getTotalGamesCount(),
                SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 14));

        String[] columns = {"№", "Победитель", "Очки", "Дата игры"};
        Object[][] data = new Object[winners.size()][4];

        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yy HH:mm");

        for (int i = 0; i < winners.size(); i++) {
            GameDatabase.WinnerRecord winner = winners.get(i);
            data[i][0] = i + 1;
            data[i][1] = winner.getWinnerName();
            data[i][2] = winner.getScore();
            data[i][3] = sdf.format(winner.getGameDate());
        }

        JTable table = new JTable(data, columns);

        table.setRowHeight(30);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        for (int i = 0; i < columns.length; i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }

        JScrollPane scrollPane = new JScrollPane(table);

        JButton refreshButton = new JButton("Обновить");
        refreshButton.addActionListener(e -> {
            historyFrame.dispose();
            showWinnersHistory();
        });

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(refreshButton);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.add(titleLabel, BorderLayout.NORTH);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        historyFrame.add(mainPanel);
        historyFrame.setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                DrawGuessServer server = new DrawGuessServer();

                server.addWindowListener(new WindowAdapter() {
                    @Override
                    public void windowClosing(WindowEvent e) {
                        if (server.database != null) {
                            server.database.close();
                        }
                    }
                });

            } catch (IOException e) {
                JOptionPane.showMessageDialog(null,
                        "Ошибка запуска сервера: " + e.getMessage(),
                        "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}