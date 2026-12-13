package com.parcelhub.ui;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Draws status values as coloured pills. */
public class StatusBadgeRenderer extends JLabel implements TableCellRenderer {
    private Color color = Theme.MUTED;
    private boolean selected;
    private int row;

    public StatusBadgeRenderer() {
        setFont(Theme.BOLD.deriveFont(11.5f));
        setBorder(Theme.pad(0, 14));
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
        String text = value == null ? "" : value.toString();
        setText(text);
        color = Theme.statusColor(text);
        setForeground(color.darker());
        selected = isSelected;
        this.row = row;
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(selected ? Theme.SELECTION : (row % 2 == 0 ? Color.WHITE : Theme.ZEBRA));
        g2.fillRect(0, 0, getWidth(), getHeight());
        if (!getText().isEmpty()) {
            int w = Math.min(getWidth() - 8, g2.getFontMetrics(getFont()).stringWidth(getText()) + 18);
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 38));
            g2.fillRoundRect(4, 4, w, getHeight() - 8, getHeight() - 8, getHeight() - 8);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
