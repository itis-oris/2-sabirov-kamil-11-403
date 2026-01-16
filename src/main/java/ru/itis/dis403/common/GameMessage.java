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
    public static final int TYPE_TIME_UPDATE = 9;
    public static final int TYPE_GAME_START = 10;
    public static final int TYPE_GAME_END = 11;

    private int type;
    private String player;
    private String text;
    private int x1, y1, x2, y2;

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
        this.player = "";
        this.text = "";
    }

    public int getType() { return type; }
    public String getPlayer() { return player; }
    public String getText() { return text; }
    public int getX1() { return x1; }
    public int getY1() { return y1; }
    public int getX2() { return x2; }
    public int getY2() { return y2; }

    public String serialize() {
        switch (type) {
            case TYPE_JOIN:
            case TYPE_GUESS:
            case TYPE_CHAT:
            case TYPE_SCORE:
                return type + "|" + player + "|" + text;
            case TYPE_DRAW:
                return type + "|" + x1 + "|" + y1 + "|" + x2 + "|" + y2;
            case TYPE_WORD:
                return type + "|SERVER|" + text;
            case TYPE_CLEAR:
            case TYPE_NEXT_ROUND:
            case TYPE_GAME_START:
                return type + "|SERVER";
            case TYPE_TIME_UPDATE:
                return type + "|SERVER|" + text;
            default:
                return "";
        }
    }

    public static GameMessage deserialize(String data) {
        try {
            String[] parts = data.split("\\|", -1); // -1 чтобы сохранить пустые строки

            if (parts.length < 2) {
                return new GameMessage(0, "ERROR", "Invalid message format");
            }

            int type = Integer.parseInt(parts[0]);

            switch (type) {
                case TYPE_JOIN:
                case TYPE_GUESS:
                case TYPE_CHAT:
                case TYPE_SCORE:
                    if (parts.length >= 3) {
                        return new GameMessage(type, parts[1], parts[2]);
                    } else {
                        return new GameMessage(type, parts[1], "");
                    }

                case TYPE_DRAW:
                    if (parts.length >= 5) {
                        return new GameMessage(type,
                                Integer.parseInt(parts[1]),
                                Integer.parseInt(parts[2]),
                                Integer.parseInt(parts[3]),
                                Integer.parseInt(parts[4]));
                    }
                    break;
                case TYPE_WORD:
                case TYPE_TIME_UPDATE:
                    if (parts.length >= 3) {
                        return new GameMessage(type, parts[1], parts[2]);
                    }
                    break;
                case TYPE_CLEAR:
                case TYPE_NEXT_ROUND:
                case TYPE_GAME_START:
                    return new GameMessage(type, parts[1], "");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return new GameMessage(0, "ERROR", "Failed to parse");
    }
}