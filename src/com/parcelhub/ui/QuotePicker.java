package com.parcelhub.ui;

import com.parcelhub.core.Fmt;
import com.parcelhub.quote.Quote;

import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

/** Ranked quote table plus the decorator-by-decorator price breakdown of the selected quote. */
public class QuotePicker extends JPanel {
    private final DefaultTableModel model = Theme.model("#", "Courier", "Service", "Level", "Days", "Courier price", "Add-ons", "Total");
    private final JTable table = Theme.table(model);
    private final JTextArea breakdown = new JTextArea();
    private final List<Quote> quotes = new ArrayList<>();
    private List<String> skipped = new ArrayList<>();

    public QuotePicker() {
        super(new BorderLayout());
        setOpaque(false);
        table.setAutoCreateRowSorter(false);
        table.getColumnModel().getColumn(0).setMaxWidth(36);
        table.getColumnModel().getColumn(4).setMaxWidth(50);
        breakdown.setEditable(false);
        breakdown.setFont(Theme.MONO);
        breakdown.setLineWrap(true);
        breakdown.setWrapStyleWord(true);
        breakdown.setBorder(Theme.pad(8, 10));
        table.getSelectionModel().addListSelectionListener(e -> showBreakdown());
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, Theme.scroll(table), Theme.scroll(breakdown));
        split.setResizeWeight(0.62);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);
    }

    public void setQuotes(List<Quote> ranked, List<String> skippedServices, String strategyName) {
        quotes.clear();
        quotes.addAll(ranked);
        skipped = skippedServices;
        model.setRowCount(0);
        int i = 1;
        for (Quote q : ranked) {
            model.addRow(new Object[]{i == 1 ? "★1" : String.valueOf(i), q.getCarrier().getName(), q.getService().getName(),
                    q.getService().getLevel(), q.getEstimatedDays(), Fmt.money(q.getBaseCost()),
                    Fmt.money(q.getCost() - q.getBaseCost()), Fmt.money(q.getCost())});
            i++;
        }
        if (!ranked.isEmpty()) table.setRowSelectionInterval(0, 0);
        else breakdown.setText("No courier service matches this request.\n\n" + skippedText());
        if (strategyName != null) table.setToolTipText("Ranked by strategy: " + strategyName);
    }

    private String skippedText() {
        if (skipped.isEmpty()) return "";
        return "Services not offered for this request:\n  - " + String.join("\n  - ", skipped);
    }

    private void showBreakdown() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= quotes.size()) return;
        Quote q = quotes.get(r);
        StringBuilder sb = new StringBuilder(q.getDescription()).append("  -  ").append(q.getEstimatedDays())
                .append(" day(s)\n\nPrice built by the Decorator chain:\n");
        for (String line : q.getBreakdown()) sb.append("  ").append(line).append('\n');
        sb.append("  = ").append(Fmt.money(q.getCost())).append("\n\n").append(skippedText());
        breakdown.setText(sb.toString());
        breakdown.setCaretPosition(0);
    }

    public Quote getSelected() {
        int r = table.getSelectedRow();
        return r < 0 || r >= quotes.size() ? null : quotes.get(r);
    }

    public void clear() {
        quotes.clear();
        model.setRowCount(0);
        breakdown.setText("");
    }
}
