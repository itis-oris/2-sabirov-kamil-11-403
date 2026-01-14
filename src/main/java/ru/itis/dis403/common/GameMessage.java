package ru.itis.dis403.common;


public class GameMessage {
    public static final int TYPE_JOIN = 1;
    public static final int TYPE_WORD = 2;
    public static final int TYPE_DRAW = 3;
    public static final int TYPE_GUESS = 4;
    public static final int TYPE_CHAT = 5;
    public static final int TYPE_CLEAR = 6;
    public static final int TYPE_SCORE = 7;
    public static final int TYPE_NEXT_ROUND = 8;

    private int type;
    private String player;
    private String text;
    private int x1, y1, x2, y2;

    // Конструкторы
    public GameMessage(int type, String player) {
        this.type = type;
        this.player = player;
    }

    public GameMessage(int type, String player, String text) {
        this.type = type;
        this.player = player;
        this.text = text;
    }

    public GameMessage(int type, int x1, int y1, int x2, int y2) {
        this.type = type;
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x2;
        this.y2 = y2;
    }

    // Геттеры
    public int getType() { return type; }
    public String getPlayer() { return player; }
    public String getText() { return text; }
    public int getX1() { return x1; }
    public int getY1() { return y1; }
    public int getX2() { return x2; }
    public int getY2() { return y2; }

    // Сериализация в строку для отправки
    public String serialize() {
        switch (type) {
            case TYPE_JOIN:
            case TYPE_GUESS:
            case TYPE_CHAT:
                return type + "|" + player + "|" + text;
            case TYPE_DRAW:
                return type + "|" + x1 + "|" + y1 + "|" + x2 + "|" + y2;
            case TYPE_WORD:
                return type + "|" + text;
            case TYPE_CLEAR:
            case TYPE_NEXT_ROUND:
                return type + "";
            case TYPE_SCORE:
                return type + "|" + player + "|" + text; // text = очки
            default:
                return "";
        }
    }

    // Десериализация из строки
    public static GameMessage deserialize(String data) {
        String[] parts = data.split("\\|");
        int type = Integer.parseInt(parts[0]);

        switch (type) {
            case TYPE_JOIN:
            case TYPE_GUESS:
            case TYPE_CHAT:
                return new GameMessage(type, parts[1], parts[2]);
            case TYPE_DRAW:
                return new GameMessage(type,
                        Integer.parseInt(parts[1]),
                        Integer.parseInt(parts[2]),
                        Integer.parseInt(parts[3]),
                        Integer.parseInt(parts[4]));
            case TYPE_WORD:
                return new GameMessage(type, "server", parts[1]);
            case TYPE_SCORE:
                return new GameMessage(type, parts[1], parts[2]);
            default:
                return new GameMessage(type, "");
        }
    }
}