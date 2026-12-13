package com.parcelhub.ui;

import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** A flat rounded button in one of three styles. */
public class FlatButton extends JButton {
    public enum Style { PRIMARY, SECONDARY, DANGER }

    private final Style style;
    private boolean hover;

    public FlatButton(String text, Style style) {
        super(text);
        this.style = style;
        setFont(Theme.BOLD);
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                repaint();
            }
        });
    }

    public static FlatButton primary(String text) {
        return new FlatButton(text, Style.PRIMARY);
    }

    public static FlatButton secondary(String text) {
        return new FlatButton(text, Style.SECONDARY);
    }

    public static FlatButton danger(String text) {
        return new FlatButton(text, Style.DANGER);
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(fm.stringWidth(getText()) + 28, 32);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Color bg;
        Color fg;
        Color border = null;
        switch (style) {
            case PRIMARY:
                bg = hover ? Theme.PRIMARY_DARK : Theme.PRIMARY;
                fg = Color.WHITE;
                break;
            case DANGER:
                bg = hover ? new Color(0xFEE2E2) : Color.WHITE;
                fg = Theme.DANGER;
                border = new Color(0xFCA5A5);
                break;
            default:
                bg = hover ? new Color(0xEEF2F7) : Color.WHITE;
                fg = Theme.TEXT;
                border = new Color(0xCBD5E1);
        }
        if (!isEnabled()) {
            bg = new Color(0xE5E7EB);
            fg = new Color(0x9CA3AF);
            border = null;
        }
        g2.setColor(bg);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
        if (border != null) {
            g2.setColor(border);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
        }
        g2.setColor(fg);
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        int x = (getWidth() - fm.stringWidth(getText())) / 2;
        int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
        g2.drawString(getText(), x, y);
        g2.dispose();
    }
}
