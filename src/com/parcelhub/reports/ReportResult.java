package com.parcelhub.reports;

import java.util.ArrayList;
import java.util.List;

/** Tabular report output displayed in the GUI or printed by the scenario runner. */
public class ReportResult {
    private final String title;
    private final String[] columns;
    private final List<Object[]> rows = new ArrayList<>();
    private final List<String> summary = new ArrayList<>();

    public ReportResult(String title, String[] columns) {
        this.title = title;
        this.columns = columns;
    }

    public void addRow(Object[] row) {
        rows.add(row);
    }

    public void addSummary(String line) {
        summary.add(line);
    }

    public String getTitle() { return title; }
    public String[] getColumns() { return columns; }
    public List<Object[]> getRows() { return rows; }
    public List<String> getSummary() { return summary; }

    public String toText() {
        StringBuilder sb = new StringBuilder(title).append('\n');
        int[] w = new int[columns.length];
        for (int i = 0; i < columns.length; i++) w[i] = columns[i].length();
        for (Object[] r : rows) for (int i = 0; i < r.length; i++) w[i] = Math.max(w[i], String.valueOf(r[i]).length());
        for (int i = 0; i < columns.length; i++) sb.append(String.format("%-" + (w[i] + 2) + "s", columns[i]));
        sb.append('\n');
        for (Object[] r : rows) {
            for (int i = 0; i < r.length; i++) sb.append(String.format("%-" + (w[i] + 2) + "s", r[i]));
            sb.append('\n');
        }
        for (String s : summary) sb.append("  * ").append(s).append('\n');
        return sb.toString();
    }
}
