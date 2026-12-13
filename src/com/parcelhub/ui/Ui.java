package com.parcelhub.ui;

import com.parcelhub.platform.AccessDeniedException;
import com.parcelhub.shipment.state.IllegalTransitionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Dialog, layout and error-handling helpers. */
public final class Ui {
    private Ui() {
    }

    /** Runs an action and turns any exception into a friendly dialog. Returns true on success. */
    public static boolean attempt(Component parent, Runnable action) {
        try {
            action.run();
            return true;
        } catch (AccessDeniedException ex) {
            JOptionPane.showMessageDialog(parent, ex.getMessage(), "Access denied (Protection Proxy)", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalTransitionException ex) {
            JOptionPane.showMessageDialog(parent, ex.getMessage(), "Not allowed in this status (State)", JOptionPane.WARNING_MESSAGE);
        } catch (RuntimeException ex) {
            String msg = ex.getMessage() == null ? ex.toString() : ex.getMessage();
            JOptionPane.showMessageDialog(parent, wrap(msg), "Cannot complete action", JOptionPane.ERROR_MESSAGE);
        }
        return false;
    }

    public static void info(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, wrap(message), title, JOptionPane.INFORMATION_MESSAGE);
    }

    private static Object wrap(String msg) {
        if (msg.length() < 120 && !msg.contains("\n")) return msg;
        JTextArea area = new JTextArea(msg);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setFont(Theme.BASE);
        area.setColumns(48);
        area.setRows(Math.min(14, msg.split("\n").length + msg.length() / 60 + 1));
        return area;
    }

    public static void showText(Component parent, String title, String text, boolean html) {
        JComponent view;
        if (html) {
            JEditorPane pane = new JEditorPane("text/html", text);
            pane.setEditable(false);
            view = pane;
        } else {
            JTextArea area = new JTextArea(text);
            area.setEditable(false);
            area.setFont(Theme.MONO);
            view = area;
        }
        JScrollPane sp = new JScrollPane(view);
        sp.setPreferredSize(new Dimension(560, 520));
        JOptionPane.showMessageDialog(parent, sp, title, JOptionPane.PLAIN_MESSAGE);
    }

    /** Simple two-column form builder. */
    public static final class Form {
        private final JPanel panel = new JPanel(new GridBagLayout());
        private int row;

        public Form() {
            panel.setOpaque(false);
        }

        public Form add(String label, Component field) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.gridy = row;
            c.anchor = GridBagConstraints.WEST;
            c.insets = new Insets(4, 0, 4, 10);
            JLabel l = new JLabel(label);
            l.setForeground(Theme.MUTED);
            panel.add(l, c);
            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.insets = new Insets(4, 0, 4, 0);
            panel.add(field, c);
            row++;
            return this;
        }

        public Form full(Component comp) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.gridy = row++;
            c.gridwidth = 2;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.insets = new Insets(6, 0, 4, 0);
            panel.add(comp, c);
            return this;
        }

        public JPanel build() {
            GridBagConstraints c = new GridBagConstraints();
            c.gridy = row;
            c.weighty = 1;
            panel.add(Box.createVerticalGlue(), c);
            return panel;
        }
    }

    public static JPanel buttons(Component... comps) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        for (Component c : comps) p.add(c);
        return p;
    }

    public static JPanel vertical(Component... comps) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        for (Component c : comps) {
            if (c instanceof JComponent) ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(c);
            p.add(Box.createVerticalStrut(12));
        }
        return p;
    }

    public static JPanel page(String title, String subtitle, JComponent body) {
        JPanel page = new JPanel(new java.awt.BorderLayout(0, 14));
        page.setBackground(Theme.BG);
        page.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        JPanel head = new JPanel(new java.awt.BorderLayout());
        head.setOpaque(false);
        head.add(Theme.h1(title), java.awt.BorderLayout.NORTH);
        if (subtitle != null) head.add(Theme.muted(subtitle), java.awt.BorderLayout.SOUTH);
        page.add(head, java.awt.BorderLayout.NORTH);
        page.add(body, java.awt.BorderLayout.CENTER);
        return page;
    }

    /**
     * Wraps a page body so it fills the window when there is room, but scrolls vertically (instead of
     * squashing its contents to nothing) when the window is shorter than the body needs.
     */
    public static JScrollPane fitOrScroll(JComponent body) {
        final class Holder extends JPanel implements javax.swing.Scrollable {
            Holder() {
                super(new java.awt.BorderLayout());
                setOpaque(false);
                add(body, java.awt.BorderLayout.CENTER);
            }

            @Override
            public Dimension getPreferredScrollableViewportSize() {
                return getPreferredSize();
            }

            @Override
            public int getScrollableUnitIncrement(java.awt.Rectangle r, int orientation, int direction) {
                return 16;
            }

            @Override
            public int getScrollableBlockIncrement(java.awt.Rectangle r, int orientation, int direction) {
                return Math.max(16, r.height - 32);
            }

            @Override
            public boolean getScrollableTracksViewportWidth() {
                return true;
            }

            @Override
            public boolean getScrollableTracksViewportHeight() {
                return getParent() != null && getParent().getHeight() >= getPreferredSize().height;
            }
        }
        JScrollPane sp = new JScrollPane(new Holder(), JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    /** Model index of the selected row, or -1. */
    public static int selectedRow(JTable t) {
        int v = t.getSelectedRow();
        return v < 0 ? -1 : t.convertRowIndexToModel(v);
    }

    public static void later(Runnable r) {
        SwingUtilities.invokeLater(r);
    }
}
