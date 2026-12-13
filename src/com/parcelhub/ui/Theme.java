package com.parcelhub.ui;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;

/** Colours, fonts and factory helpers that give every screen the same look. */
public final class Theme {
    public static final Color SIDEBAR = new Color(0x0F1B2D);
    public static final Color SIDEBAR_HOVER = new Color(0x1B2B44);
    public static final Color SIDEBAR_ACTIVE = new Color(0x24406B);
    public static final Color ACCENT = new Color(0xF59E0B);
    public static final Color PRIMARY = new Color(0x2563EB);
    public static final Color PRIMARY_DARK = new Color(0x1D4ED8);
    public static final Color DANGER = new Color(0xDC2626);
    public static final Color SUCCESS = new Color(0x16A34A);
    public static final Color BG = new Color(0xF3F5F9);
    public static final Color CARD = Color.WHITE;
    public static final Color BORDER = new Color(0xE2E6EE);
    public static final Color TEXT = new Color(0x1F2937);
    public static final Color MUTED = new Color(0x6B7280);
    public static final Color ZEBRA = new Color(0xF8FAFC);
    public static final Color SELECTION = new Color(0xDBEAFE);

    public static final Font BASE = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font BOLD = BASE.deriveFont(Font.BOLD);
    public static final Font SMALL = BASE.deriveFont(11.5f);
    public static final Font H1 = new Font("SansSerif", Font.BOLD, 22);
    public static final Font H2 = new Font("SansSerif", Font.BOLD, 15);
    public static final Font MONO = new Font("Monospaced", Font.PLAIN, 12);

    private Theme() {
    }

    public static void install() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.put("nimbusBase", new Color(0x334155));
                    UIManager.put("nimbusBlueGrey", new Color(0xCBD5E1));
                    UIManager.put("control", BG);
                    UIManager.put("nimbusSelectionBackground", PRIMARY);
                    UIManager.put("nimbusFocus", new Color(0x93C5FD));
                    UIManager.put("text", TEXT);
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            // default look and feel is fine
        }
        UIManager.put("defaultFont", BASE);
        UIManager.put("Label.font", BASE);
        UIManager.put("Button.font", BOLD);
        UIManager.put("TextField.font", BASE);
        UIManager.put("ComboBox.font", BASE);
        UIManager.put("Table.font", BASE);
        UIManager.put("TabbedPane.font", BOLD);
    }

    public static Color statusColor(String status) {
        if (status == null) return MUTED;
        switch (status) {
            case "Created": return new Color(0x64748B);
            case "Label created": return new Color(0x6366F1);
            case "Pickup scheduled": return new Color(0xD97706);
            case "In transit": return new Color(0x2563EB);
            case "Out for delivery": return new Color(0x0891B2);
            case "Delivered": case "Approved": case "Completed": case "Confirmed":
            case "Approved - label issued": case "EXECUTED": case "UNDONE": case "OK": return SUCCESS;
            case "Exception": case "Rejected": case "ACCESS DENIED": case "Open": case "Inactive": return DANGER;
            case "Resolved": case "Active": return SUCCESS;
            case "Cancelled": return new Color(0x475569);
            case "Returned": return new Color(0x9333EA);
            case "Pending review": case "Requested": return new Color(0xD97706);
            default:
                if (status.startsWith("FAILED")) return DANGER;
                if (status.startsWith("HIGH")) return DANGER;
                if (status.startsWith("MEDIUM")) return new Color(0xD97706);
                return MUTED;
        }
    }

    public static JLabel h1(String text) {
        JLabel l = new JLabel(text);
        l.setFont(H1);
        l.setForeground(TEXT);
        return l;
    }

    public static JLabel h2(String text) {
        JLabel l = new JLabel(text);
        l.setFont(H2);
        l.setForeground(TEXT);
        return l;
    }

    public static JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setFont(SMALL);
        l.setForeground(MUTED);
        return l;
    }

    public static Border pad(int v, int h) {
        return BorderFactory.createEmptyBorder(v, h, v, h);
    }

    /** A white rounded card with an optional title and subtitle. */
    public static JPanel card(String title, String subtitle, JComponent body) {
        JPanel card = new RoundedPanel(CARD, 12);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(pad(12, 14));
        if (title != null) {
            JPanel head = new JPanel(new BorderLayout());
            head.setOpaque(false);
            head.add(h2(title), BorderLayout.NORTH);
            if (subtitle != null) head.add(muted(subtitle), BorderLayout.SOUTH);
            card.add(head, BorderLayout.NORTH);
        }
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    public static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    /** A styled table; columns whose name contains "Status" / "Result" / "Severity" are drawn as badges. */
    public static JTable table(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(28);
        t.setShowVerticalLines(false);
        t.setGridColor(BORDER);
        t.setSelectionBackground(SELECTION);
        t.setSelectionForeground(TEXT);
        t.setFillsViewportHeight(true);
        t.setAutoCreateRowSorter(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JTableHeader header = t.getTableHeader();
        header.setFont(BOLD.deriveFont(12f));
        header.setReorderingAllowed(false);
        DefaultTableCellRenderer zebra = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean sel, boolean focus, int row, int col) {
                Component c = super.getTableCellRendererComponent(table, value, sel, focus, row, col);
                if (!sel) c.setBackground(row % 2 == 0 ? Color.WHITE : ZEBRA);
                setBorder(pad(0, 6));
                return c;
            }
        };
        t.setDefaultRenderer(Object.class, zebra);
        t.setDefaultRenderer(Integer.class, zebra);
        StatusBadgeRenderer badge = new StatusBadgeRenderer();
        for (int i = 0; i < model.getColumnCount(); i++) {
            String name = model.getColumnName(i);
            if (name.contains("Status") || name.equals("Result") || name.equals("Severity")) {
                t.getColumnModel().getColumn(i).setCellRenderer(badge);
            }
        }
        return t;
    }

    /** Sets preferred column widths (0 = leave as is). */
    public static void widths(JTable t, int... w) {
        for (int i = 0; i < w.length && i < t.getColumnCount(); i++) {
            if (w[i] > 0) t.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
        }
    }

    public static JScrollPane scroll(Component c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createLineBorder(BORDER));
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }
}
