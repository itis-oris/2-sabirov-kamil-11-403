package ru.itis.dis403.server;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class GameDatabase {
    private Connection connection;

    public GameDatabase() {
        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection("jdbc:sqlite:drawguess_winners.db");
            createTable();
        } catch (Exception e) {
        }
    }

    private void createTable() {
        String sql = "CREATE TABLE IF NOT EXISTS winners (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "winner_name TEXT NOT NULL, " +
                "score INTEGER NOT NULL, " +
                "game_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP)";

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
        }
    }

    public void saveWinner(String winnerName, int score) {
        String sql = "INSERT INTO winners (winner_name, score) VALUES (?, ?)";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, winnerName);
            pstmt.setInt(2, score);
            pstmt.executeUpdate();
        } catch (SQLException e) {
        }
    }

    public List<WinnerRecord> getWinnersHistory(int limit) {
        List<WinnerRecord> winners = new ArrayList<>();
        String sql = "SELECT winner_name, score, game_date FROM winners ORDER BY game_date DESC LIMIT ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, limit);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                WinnerRecord winner = new WinnerRecord();
                winner.setWinnerName(rs.getString("winner_name"));
                winner.setScore(rs.getInt("score"));
                winner.setGameDate(rs.getTimestamp("game_date"));
                winners.add(winner);
            }
            rs.close();
        } catch (SQLException e) {
        }
        return winners;
    }

    public int getTotalGamesCount() {
        String sql = "SELECT COUNT(*) as total FROM winners";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getInt("total");
            }
        } catch (SQLException e) {
        }
        return 0;
    }

    public static class WinnerRecord {
        private String winnerName;
        private int score;
        private Timestamp gameDate;

        public String getWinnerName() { return winnerName; }
        public void setWinnerName(String winnerName) { this.winnerName = winnerName; }

        public int getScore() { return score; }
        public void setScore(int score) { this.score = score; }

        public Timestamp getGameDate() { return gameDate; }
        public void setGameDate(Timestamp gameDate) { this.gameDate = gameDate; }
    }

    public void close() {
        try {
            if (connection != null) {
                connection.close();
            }
        } catch (SQLException e) {
        }
    }
}