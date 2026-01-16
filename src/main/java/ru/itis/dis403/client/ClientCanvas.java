package ru.itis.dis403.client;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;

public class ClientCanvas extends JPanel implements MouseMotionListener, MouseListener {
    private DrawGuessClient client;
    private ArrayList<Line> lines = new ArrayList<>();
    private int lastX, lastY;
    private boolean drawing = false;

    public ClientCanvas(DrawGuessClient client) {
        this.client = client;
        setPreferredSize(new Dimension(700, 500));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createLineBorder(Color.GRAY));

        addMouseMotionListener(this);
        addMouseListener(this);
    }

    public void addLine(int x1, int y1, int x2, int y2) {
        lines.add(new Line(x1, y1, x2, y2));
        repaint();
    }

    public void clear() {
        lines.clear();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        g2d.setColor(new Color(250, 250, 250));
        for (int i = 0; i < getWidth(); i += 20) {
            g2d.drawLine(i, 0, i, getHeight());
        }
        for (int i = 0; i < getHeight(); i += 20) {
            g2d.drawLine(0, i, getWidth(), i);
        }

        g2d.setColor(Color.BLACK);
        g2d.setStroke(new BasicStroke(3));
        for (Line line : lines) {
            g2d.drawLine(line.x1, line.y1, line.x2, line.y2);
        }

        if (lines.isEmpty()) {
            g2d.setColor(Color.LIGHT_GRAY);
            g2d.setFont(new Font("Arial", Font.ITALIC, 16));
            String instruction = client.isDrawer() ?
                    "РИСУЙТЕ МЫШКОЙ: нажмите и тяните" :
                    "СМОТРИТЕ РИСУНОК И УГАДЫВАЙТЕ";
            g2d.drawString(instruction, getWidth()/2 - 150, getHeight()/2);
        }
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        if (drawing && client.isDrawer()) {
            client.sendDrawing(lastX, lastY, e.getX(), e.getY());
            addLine(lastX, lastY, e.getX(), e.getY());
        }
        lastX = e.getX();
        lastY = e.getY();
    }

    @Override
    public void mouseMoved(MouseEvent e) {

    }

    @Override
    public void mousePressed(MouseEvent e) {
        if (client.isDrawer()) {
            drawing = true;
            lastX = e.getX();
            lastY = e.getY();
        }
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        drawing = false;
    }

    @Override public void mouseClicked(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e) {}
    @Override public void mouseExited(MouseEvent e) {}

    class Line {
        int x1, y1, x2, y2;
        Line(int x1, int y1, int x2, int y2) {
            this.x1 = x1; this.y1 = y1;
            this.x2 = x2; this.y2 = y2;
        }
    }
}