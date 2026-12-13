package com.parcelhub.ui;

import com.parcelhub.reports.ReportResult;
import com.parcelhub.reports.ReportType;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Reports built by the Template Method classes, with a small per-courier chart. */
public class ReportsPanel extends JPanel implements Refreshable {
    private final MainFrame app;
    private final JComboBox<ReportType> type = new JComboBox<>(ReportType.values());
    private final JPanel tableHolder = new JPanel(new BorderLayout());
    private final JTextArea summary = new JTextArea();
    private final Bars chart = new Bars();

    public ReportsPanel(MainFrame app) {
        this.app = app;
        setLayout(new BorderLayout());
        tableHolder.setOpaque(false);
        summary.setEditable(false);
        summary.setFont(Theme.BASE);
        summary.setOpaque(false);
        summary.setBorder(null);
        summary.setLineWrap(true);
        summary.setWrapStyleWord(true);
        type.addActionListener(e -> refresh());
        FlatButton regen = FlatButton.secondary("Regenerate");
        regen.addActionListener(e -> refresh());

        JPanel lower = new JPanel(new GridLayout(1, 2, 14, 0));
        lower.setOpaque(false);
        lower.add(Theme.card("Highlights", null, summary));
        lower.add(Theme.card("By courier", null, chart));
        lower.setPreferredSize(new Dimension(10, 230));

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(Ui.buttons(Theme.muted("Report"), type, regen), BorderLayout.NORTH);
        body.add(Theme.card(null, null, tableHolder), BorderLayout.CENTER);
        body.add(lower, BorderLayout.SOUTH);
        add(Ui.page("Reports", "Costs and delivery performance; each report is a Template Method subclass", body));
    }

    @Override
    public void refresh() {
        ReportType t = (ReportType) type.getSelectedItem();
        final ReportResult[] r = new ReportResult[1];
        if (!Ui.attempt(this, () -> r[0] = app.api().generateReport(t, app.api().getShipments()))) return;
        DefaultTableModel m = Theme.model(r[0].getColumns());
        for (Object[] row : r[0].getRows()) m.addRow(row);
        JTable table = Theme.table(m);
        tableHolder.removeAll();
        tableHolder.add(Theme.h2(r[0].getTitle()), BorderLayout.NORTH);
        tableHolder.add(Theme.scroll(table), BorderLayout.CENTER);
        tableHolder.revalidate();
        tableHolder.repaint();
        summary.setText("• " + String.join("\n• ", r[0].getSummary()));

        String col = t == ReportType.COSTS ? "Net cost" : t == ReportType.PERFORMANCE ? "On-time rate" : "Amount credited";
        int idx = -1;
        for (int i = 0; i < r[0].getColumns().length; i++) if (r[0].getColumns()[i].equals(col)) idx = i;
        List<String> labels = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        for (Object[] row : r[0].getRows()) {
            labels.add(String.valueOf(row[0]));
            values.add(parse(String.valueOf(row[idx])));
        }
        chart.set(col, labels, values, t == ReportType.PERFORMANCE);
    }

    private static double parse(String s) {
        String digits = s.replace("EGP", "").replace(",", "").replace("%", "").trim();
        try {
            return Double.parseDouble(digits);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Minimal vertical bar chart. */
    private static class Bars extends JComponent {
        private String title = "";
        private List<String> labels = new ArrayList<>();
        private List<Double> values = new ArrayList<>();
        private boolean percent;

        void set(String title, List<String> labels, List<Double> values, boolean percent) {
            this.title = title;
            this.labels = labels;
            this.values = values;
            this.percent = percent;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(Theme.SMALL);
            g2.setColor(Theme.MUTED);
            g2.drawString(title, 0, 12);
            double max = percent ? 100 : 1;
            for (double v : values) max = Math.max(max, v);
            int n = Math.max(1, values.size());
            int top = 26, bottom = getHeight() - 22;
            int slot = getWidth() / n;
            Color[] palette = {new Color(0x8E44AD), new Color(0x2E7D32), new Color(0xC62828), Theme.PRIMARY};
            for (int i = 0; i < values.size(); i++) {
                int h = (int) ((bottom - top) * values.get(i) / max);
                int x = i * slot + slot / 4;
                int w = slot / 2;
                Color c = colorFor(labels.get(i), palette[i % palette.length]);
                g2.setColor(c);
                g2.fillRoundRect(x, bottom - h, w, h, 8, 8);
                g2.setColor(Theme.TEXT);
                String v = percent ? String.format(Locale.ENGLISH, "%.0f%%", values.get(i)) : String.format(Locale.ENGLISH, "%,.0f", values.get(i));
                g2.drawString(v, x + w / 2 - g2.getFontMetrics().stringWidth(v) / 2, bottom - h - 4);
                g2.setColor(Theme.MUTED);
                g2.drawString(labels.get(i), x + w / 2 - g2.getFontMetrics().stringWidth(labels.get(i)) / 2, getHeight() - 6);
            }
            g2.dispose();
        }

        private static Color colorFor(String carrier, Color fallback) {
            switch (carrier) {
                case "FastEx": return new Color(0x6A1B9A);
                case "SwiftPost": return new Color(0xC62828);
                case "EcoShip": return new Color(0x2E7D32);
                default: return fallback;
            }
        }
    }
}
