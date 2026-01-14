package ru.itis.dis403.client;

import ru.itis.dis403.common.GameMessage;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;

public class DrawGuessClient extends JFrame {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private ClientCanvas canvas;
    private String playerName;
    private boolean isDrawer = false;

    private JTextArea chatArea;
    private JTextField inputField;
    private JLabel wordLabel;
    private JLabel scoreLabel;

    public DrawGuessClient(String serverAddress, String playerName) throws IOException {
        super("Рисовалка: " + playerName);
        this.playerName = playerName;

        setSize(1000, 700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        // Подключение к серверу
        socket = new Socket(serverAddress, 5555);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        out = new PrintWriter(socket.getOutputStream(), true);

        setupUI();

        // Отправляем JOIN сообщение
        out.println(new GameMessage(GameMessage.TYPE_JOIN,
                playerName, "Привет!").serialize());

        // Поток для получения сообщений от сервера
        new Thread(() -> {
            try {
                String message;
                while ((message = in.readLine()) != null) {
                    processServerMessage(message);
                }
            } catch (IOException e) {
                System.out.println("Соединение с сервером разорвано");
            }
        }).start();

        setVisible(true);
    }

    private void setupUI() {
        setLayout(new BorderLayout());

        // Левая панель - холст для рисования
        canvas = new ClientCanvas(this);
        add(canvas, BorderLayout.CENTER);

        // Правая панель - чат и управление
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setPreferredSize(new Dimension(300, 0));

        // Информация
        JPanel infoPanel = new JPanel(new GridLayout(4, 1));
        wordLabel = new JLabel("Ожидаем слово...", SwingConstants.CENTER);
        wordLabel.setFont(new Font("Arial", Font.BOLD, 16));

        scoreLabel = new JLabel("Очки: 0", SwingConstants.CENTER);
        scoreLabel.setFont(new Font("Arial", Font.PLAIN, 14));

        infoPanel.add(new JLabel("Игрок: " + playerName, SwingConstants.CENTER));
        infoPanel.add(wordLabel);
        infoPanel.add(scoreLabel);
        infoPanel.add(new JLabel(""));

        // Чат
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        JScrollPane chatScroll = new JScrollPane(chatArea);

        // Ввод сообщения
        JPanel inputPanel = new JPanel(new BorderLayout());
        inputField = new JTextField();
        inputField.addActionListener(e -> sendMessage());

        JButton sendButton = new JButton("Отправить");
        sendButton.addActionListener(e -> sendMessage());

        JButton clearButton = new JButton("Очистить");
        clearButton.addActionListener(e -> {
            out.println(new GameMessage(GameMessage.TYPE_CLEAR,
                    playerName).serialize());
        });

        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);

        JPanel buttonPanel = new JPanel(new GridLayout(1, 2));
        buttonPanel.add(clearButton);
        buttonPanel.add(new JLabel(""));

        rightPanel.add(infoPanel, BorderLayout.NORTH);
        rightPanel.add(chatScroll, BorderLayout.CENTER);
        rightPanel.add(inputPanel, BorderLayout.SOUTH);

        add(rightPanel, BorderLayout.EAST);
    }

    private void sendMessage() {
        String text = inputField.getText().trim();
        if (!text.isEmpty()) {
            out.println(new GameMessage(GameMessage.TYPE_GUESS,
                    playerName, text).serialize());
            inputField.setText("");
        }
    }

    private void processServerMessage(String data) {
        GameMessage msg = GameMessage.deserialize(data);

        SwingUtilities.invokeLater(() -> {
            switch (msg.getType()) {
                case GameMessage.TYPE_WORD:
                    isDrawer = true;
                    wordLabel.setText("Рисуй: " + msg.getText());
                    wordLabel.setForeground(Color.RED);
                    break;

                case GameMessage.TYPE_DRAW:
                    canvas.addLine(msg.getX1(), msg.getY1(), msg.getX2(), msg.getY2());
                    break;

                case GameMessage.TYPE_CHAT:
                    chatArea.append(msg.getPlayer() + ": " + msg.getText() + "\n");
                    chatArea.setCaretPosition(chatArea.getDocument().getLength());
                    break;

                case GameMessage.TYPE_CLEAR:
                    canvas.clear();
                    if (!isDrawer) {
                        wordLabel.setText("Угадывай!");
                        wordLabel.setForeground(Color.BLUE);
                    }
                    break;

                case GameMessage.TYPE_SCORE:
                    if (msg.getPlayer().equals(playerName)) {
                        scoreLabel.setText("Очки: " + msg.getText());
                    }
                    break;

                case GameMessage.TYPE_NEXT_ROUND:
                    isDrawer = false;
                    break;
            }
        });
    }

    // Метод для отправки координат рисования
    public void sendDrawing(int x1, int y1, int x2, int y2) {
        if (isDrawer) {
            out.println(new GameMessage(GameMessage.TYPE_DRAW,
                    x1, y1, x2, y2).serialize());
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
}