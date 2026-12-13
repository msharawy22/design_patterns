package com.parcelhub.ui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Panel with a rounded, softly bordered background. */
public class RoundedPanel extends JPanel {
    private final Color fill;
    private final int radius;

    public RoundedPanel(Color fill, int radius) {
        this.fill = fill;
        this.radius = radius;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(0, 0, 0, 12));
        g2.fillRoundRect(1, 2, getWidth() - 2, getHeight() - 2, radius, radius);
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth() - 2, getHeight() - 3, radius, radius);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(0, 0, getWidth() - 2, getHeight() - 3, radius, radius);
        g2.dispose();
        super.paintComponent(g);
    }
}
