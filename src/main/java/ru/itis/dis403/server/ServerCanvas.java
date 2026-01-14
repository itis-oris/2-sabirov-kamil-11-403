package ru.itis.dis403.server;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;

public class ServerCanvas extends JPanel {
    private ArrayList<Line> lines = new ArrayList<>();

    public ServerCanvas() {
        setPreferredSize(new Dimension(800, 500));
        setBackground(Color.WHITE);
    }

    public void addDrawingPoint(int x1, int y1, int x2, int y2) {
        lines.add(new Line(x1, y1, x2, y2));
        repaint();
    }

    public void clearCanvas() {
        lines.clear();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        // Рисуем все линии
        g2d.setColor(Color.BLACK);
        g2d.setStroke(new BasicStroke(3));
        for (Line line : lines) {
            g2d.drawLine(line.x1, line.y1, line.x2, line.y2);
        }

        // Сетка (опционально)
        g2d.setColor(new Color(240, 240, 240));
        g2d.setStroke(new BasicStroke(1));
        for (int i = 0; i < getWidth(); i += 20) {
            g2d.drawLine(i, 0, i, getHeight());
        }
        for (int i = 0; i < getHeight(); i += 20) {
            g2d.drawLine(0, i, getWidth(), i);
        }
    }

    class Line {
        int x1, y1, x2, y2;
        Line(int x1, int y1, int x2, int y2) {
            this.x1 = x1; this.y1 = y1;
            this.x2 = x2; this.y2 = y2;
        }
    }
}