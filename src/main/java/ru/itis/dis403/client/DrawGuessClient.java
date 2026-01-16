package ru.itis.dis403.client;

import ru.itis.dis403.common.GameMessage;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.*;


public class DrawGuessClient extends JFrame {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private ClientCanvas canvas;
    private String playerName;
    private boolean isDrawer = false;
    private String currentWord = "";

    private JTextArea chatArea;
    private JTextField inputField;
    private JLabel wordLabel;
    private JLabel scoreLabel;
    private JLabel timeLabel;
    private JLabel statusLabel;

    public DrawGuessClient(String serverAddress, String playerName) throws IOException {
        super("Рисовалка: " + playerName);
        this.playerName = playerName;

        setSize(1000, 700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        socket = new Socket(serverAddress, 5555);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        out = new PrintWriter(socket.getOutputStream(), true);

        setupUI();

        GameMessage joinMsg = new GameMessage(GameMessage.TYPE_JOIN,
                playerName, "Привет всем!");
        out.println(joinMsg.serialize());

        new Thread(() -> receiveMessages()).start();// Поток для получения сообщений от сервера

        setVisible(true);
    }

    private void setupUI() {
        setLayout(new BorderLayout());

        JPanel topPanel = new JPanel(new GridLayout(1, 4));

        wordLabel = new JLabel("Ожидание...", SwingConstants.CENTER);
        wordLabel.setFont(new Font("Arial", Font.BOLD, 16));
        wordLabel.setBorder(BorderFactory.createLineBorder(Color.GRAY));

        scoreLabel = new JLabel("Очки: 0", SwingConstants.CENTER);
        scoreLabel.setFont(new Font("Arial", Font.PLAIN, 14));

        timeLabel = new JLabel("Время: 60", SwingConstants.CENTER);
        timeLabel.setFont(new Font("Arial", Font.PLAIN, 14));

        statusLabel = new JLabel("Статус: ожидание", SwingConstants.CENTER);
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        statusLabel.setForeground(Color.BLUE);

        topPanel.add(wordLabel);
        topPanel.add(scoreLabel);
        topPanel.add(timeLabel);
        topPanel.add(statusLabel);

        add(topPanel, BorderLayout.NORTH);

        canvas = new ClientCanvas(this);
        add(canvas, BorderLayout.CENTER);

        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setPreferredSize(new Dimension(300, 0));

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setFont(new Font("Arial", Font.PLAIN, 12));

        JScrollPane chatScroll = new JScrollPane(chatArea);
        chatScroll.setBorder(BorderFactory.createTitledBorder("Чат игры"));

        JPanel inputPanel = new JPanel(new BorderLayout());
        inputField = new JTextField();
        inputField.addActionListener(e -> sendMessage());

        JButton sendButton = new JButton("Отпр.");
        sendButton.addActionListener(e -> sendMessage());


        JPanel buttonPanel = new JPanel(new GridLayout(1, 2));
        buttonPanel.add(sendButton);

        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(buttonPanel, BorderLayout.EAST);

        rightPanel.add(chatScroll, BorderLayout.CENTER);
        rightPanel.add(inputPanel, BorderLayout.SOUTH);

        add(rightPanel, BorderLayout.EAST);
    }

    private void sendMessage() {
        String text = inputField.getText().trim();
        if (!text.isEmpty()) {
            GameMessage msg = new GameMessage(GameMessage.TYPE_GUESS,
                    playerName, text);
            out.println(msg.serialize());

            chatArea.append("Я: " + text + "\n");
            chatArea.setCaretPosition(chatArea.getDocument().getLength());

            inputField.setText("");
        }
    }

    private void receiveMessages() {
        try {
            String message;
            while ((message = in.readLine()) != null) {
                final GameMessage msg = GameMessage.deserialize(message);
                SwingUtilities.invokeLater(() -> processServerMessage(msg));
            }
        } catch (IOException e) {
            SwingUtilities.invokeLater(() -> {
                chatArea.append("\n=== СОЕДИНЕНИЕ С СЕРВЕРОМ РАЗОРВАНО ===\n");
                statusLabel.setText("Статус: отключен");
                statusLabel.setForeground(Color.RED);
            });
        }
    }

    private void processServerMessage(GameMessage msg) {
        switch (msg.getType()) {
            case GameMessage.TYPE_WORD:
                isDrawer = true;
                currentWord = msg.getText();
                wordLabel.setText("Ты рисуешь: " + currentWord);
                wordLabel.setForeground(Color.RED);
                statusLabel.setText("Статус: рисуете");
                statusLabel.setForeground(Color.RED);

                chatArea.append("=== ВАМ ВЫПАЛО РИСОВАТЬ! ===\n");
                chatArea.append("Слово: " + currentWord + "\n");
                chatArea.append("Рисуйте так, чтобы другие угадали!\n");
                chatArea.setCaretPosition(chatArea.getDocument().getLength());
                break;

            case GameMessage.TYPE_DRAW:
                canvas.addLine(msg.getX1(), msg.getY1(), msg.getX2(), msg.getY2());
                break;

            case GameMessage.TYPE_CHAT:
                String chatText = msg.getText();
                if (chatText.contains("=== НОВЫЙ РАУНД ===")) {
                    isDrawer = false;
                    currentWord = "";
                    wordLabel.setText("Угадывайте!");
                    wordLabel.setForeground(Color.BLUE);
                    statusLabel.setText("Статус: угадываете");
                    statusLabel.setForeground(Color.BLUE);

                    chatArea.append("\n" + chatText + "\n");
                } else if (chatText.contains("рисует. Угадывайте!")) {
                    isDrawer = false;
                    currentWord = "";
                    wordLabel.setText("Угадывайте!");
                    wordLabel.setForeground(Color.BLUE);
                    statusLabel.setText("Статус: угадываете");
                    statusLabel.setForeground(Color.BLUE);

                    chatArea.append(msg.getPlayer() + ": " + chatText + "\n");
                } else if (chatText.contains("угадал слово:")) {
                    isDrawer = false;
                    currentWord = "";
                    wordLabel.setText("Ожидание...");
                    wordLabel.setForeground(Color.BLACK);
                    statusLabel.setText("Статус: ожидание");
                    statusLabel.setForeground(Color.BLUE);

                    chatArea.append(msg.getPlayer() + ": " + chatText + "\n");
                } else {
                    chatArea.append(msg.getPlayer() + ": " + chatText + "\n");
                }
                chatArea.setCaretPosition(chatArea.getDocument().getLength());
                break;

            case GameMessage.TYPE_CLEAR:
                canvas.clear();
                if (!isDrawer) {
                    wordLabel.setText("Угадывайте!");
                    wordLabel.setForeground(Color.BLUE);
                    statusLabel.setText("Статус: угадываете");
                    statusLabel.setForeground(Color.BLUE);
                }
                break;

            case GameMessage.TYPE_SCORE:
                if (msg.getPlayer().equals(playerName)) {
                    scoreLabel.setText("Очки: " + msg.getText());
                }
                break;

            case GameMessage.TYPE_TIME_UPDATE:
                timeLabel.setText("Время: " + msg.getText());
                break;

            case GameMessage.TYPE_NEXT_ROUND:
                isDrawer = false;
                currentWord = "";
                wordLabel.setText("Ожидание...");
                wordLabel.setForeground(Color.BLACK);
                break;
            case GameMessage.TYPE_GAME_END:
                String winner = msg.getText();
                chatArea.append("\n==================================\n");
                chatArea.append("ИГРА ОКОНЧЕНА!\n");
                chatArea.append("ПОБЕДИТЕЛЬ: " + winner + "\n");
                chatArea.append("==================================\n");

                isDrawer = false;
                canvas.setEnabled(false);

                statusLabel.setText("Игра окончена!");
                statusLabel.setForeground(Color.RED);
                wordLabel.setText("Победитель: " + winner);
                wordLabel.setForeground(Color.GREEN);

                break;
        }
    }

    public void sendDrawing(int x1, int y1, int x2, int y2) {
        if (isDrawer) {
            GameMessage msg = new GameMessage(GameMessage.TYPE_DRAW,
                    x1, y1, x2, y2);
            out.println(msg.serialize());
        }
    }

    public static void main(String[] args) {
        String name = JOptionPane.showInputDialog("Введите ваше имя:");
        if (name == null || name.trim().isEmpty()) {
            name = "Игрок" + (int)(Math.random() * 1000);
        }

        String finalName = name;
        SwingUtilities.invokeLater(() -> {
            try {
                new DrawGuessClient("localhost", finalName.trim());
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null,
                        "Не удалось подключиться к серверу: " + e.getMessage(),
                        "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    public boolean isDrawer() {
        return isDrawer;
    }
}