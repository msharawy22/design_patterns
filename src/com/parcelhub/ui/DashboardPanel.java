package com.parcelhub.ui;

import com.parcelhub.claims.Claim;
import com.parcelhub.claims.ClaimStatus;
import com.parcelhub.core.Fmt;
import com.parcelhub.model.Permission;
import com.parcelhub.model.User;
import com.parcelhub.notify.Notification;
import com.parcelhub.pickup.Pickup;
import com.parcelhub.pickup.PickupStatus;
import com.parcelhub.shipment.Shipment;
import com.parcelhub.shipment.observer.ExceptionAlert;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Role-aware overview: KPI tiles, status mix, open exceptions and latest notifications. */
public class DashboardPanel extends JPanel implements Refreshable {
    private final MainFrame app;
    private final JPanel tiles = new JPanel(new GridLayout(1, 6, 12, 0));
    private final StatusBars bars = new StatusBars();
    private final DefaultTableModel alerts = Theme.model("Raised", "Tracking", "Courier", "Severity", "Detail", "Status");
    private final DefaultTableModel notes = Theme.model("Time", "Channel", "Subject");
    private final JLabel greeting = Theme.h1("");

    public DashboardPanel(MainFrame app) {
        this.app = app;
        setLayout(new BorderLayout());
        setBackground(Theme.BG);
        tiles.setOpaque(false);
        tiles.setPreferredSize(new Dimension(10, 92));

        JPanel quick = Ui.buttons(quickActions());
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(greeting, BorderLayout.NORTH);
        head.add(Theme.muted("Here is what is happening across your couriers today."), BorderLayout.SOUTH);
        JPanel headRow = new JPanel(new BorderLayout());
        headRow.setOpaque(false);
        headRow.add(head, BorderLayout.WEST);
        headRow.add(quick, BorderLayout.EAST);
        top.add(headRow, BorderLayout.NORTH);
        top.add(tiles, BorderLayout.CENTER);

        JTable alertTable = Theme.table(alerts);
        Theme.widths(alertTable, 130, 130, 90, 150, 420, 90);
        JTable noteTable = Theme.table(notes);
        Theme.widths(noteTable, 125, 70, 330);

        JPanel middle = new JPanel(new GridLayout(1, 2, 14, 0));
        middle.setOpaque(false);
        middle.add(Theme.card("Shipments by status", "Every status is a State class", bars));
        middle.add(Theme.card("Your latest notifications", "Delivered through your Factory-Method channel", Theme.scroll(noteTable)));
        middle.setPreferredSize(new Dimension(10, 280));

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(middle, BorderLayout.NORTH);
        center.add(Theme.card("Delivery exceptions", "Raised automatically by the ExceptionMonitor observer", Theme.scroll(alertTable)),
                BorderLayout.CENTER);

        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setOpaque(false);
        page.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        page.add(top, BorderLayout.NORTH);
        page.add(center, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);
    }

    private JComponent[] quickActions() {
        User u = app.api().getCurrentUser();
        java.util.List<JComponent> list = new java.util.ArrayList<>();
        if (u.can(Permission.CREATE_SHIPMENT)) {
            FlatButton b = FlatButton.primary("+ New shipment");
            b.addActionListener(e -> app.navigate("new"));
            list.add(b);
        }
        if (u.can(Permission.MANAGE_PICKUPS)) {
            FlatButton b = FlatButton.primary("Review pickups");
            b.addActionListener(e -> app.navigate("pickups"));
            list.add(b);
        }
        FlatButton t = FlatButton.secondary("Track a parcel");
        t.addActionListener(e -> app.navigate("tracking"));
        list.add(t);
        return list.toArray(new JComponent[0]);
    }

    @Override
    public void refresh() {
        User u = app.api().getCurrentUser();
        greeting.setText("Hello, " + u.getFullName().split(" ")[0]);
        List<Shipment> shipments = app.api().getShipments();
        Map<String, Integer> byStatus = new LinkedHashMap<>();
        for (String s : new String[]{"Created", "Label created", "Pickup scheduled", "In transit", "Out for delivery",
                "Exception", "Delivered", "Returned", "Cancelled"}) byStatus.put(s, 0);
        int active = 0;
        for (Shipment s : shipments) {
            byStatus.merge(s.getStateName(), 1, Integer::sum);
            if (!s.getState().isTerminal() && !s.getStateName().equals("Delivered")) active++;
        }
        int openAlerts = 0;
        alerts.setRowCount(0);
        for (ExceptionAlert a : app.api().getExceptionAlerts()) {
            if (!a.isResolved()) openAlerts++;
            alerts.addRow(new Object[]{Fmt.dateTime(a.getRaisedAt()), a.getTrackingNumber(), a.getCarrier(), a.getSeverity(),
                    a.getDetail(), a.isResolved() ? "Resolved" : "Open"});
        }
        int pendingClaims = 0;
        for (Claim c : app.api().getClaims()) if (c.getStatus() == ClaimStatus.PENDING_REVIEW) pendingClaims++;
        int awaitingConfirm = 0;
        if (u.can(Permission.REQUEST_PICKUP) || u.can(Permission.MANAGE_PICKUPS)) {
            for (Pickup p : app.api().getPickups()) if (p.getStatus() == PickupStatus.REQUESTED) awaitingConfirm++;
        }

        tiles.removeAll();
        tiles.add(tile("Active shipments", active, Theme.PRIMARY));
        tiles.add(tile("In transit", byStatus.get("In transit") + byStatus.get("Out for delivery"), new Color(0x0891B2)));
        tiles.add(tile("Delivered", byStatus.get("Delivered") + byStatus.get("Returned"), Theme.SUCCESS));
        tiles.add(tile("Pickups to confirm", awaitingConfirm, new Color(0xD97706)));
        tiles.add(tile("Open exceptions", openAlerts, Theme.DANGER));
        tiles.add(tile("Claims in review", pendingClaims, new Color(0x9333EA)));
        tiles.revalidate();
        tiles.repaint();
        bars.setData(byStatus);

        notes.setRowCount(0);
        int n = 0;
        for (Notification x : app.api().getMyNotifications()) {
            notes.addRow(new Object[]{Fmt.dateTime(x.getTime()), x.getChannel(), x.getSubject()});
            if (++n >= 12) break;
        }
    }

    private JComponent tile(String label, int value, Color accent) {
        RoundedPanel p = new RoundedPanel(Color.WHITE, 12) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(accent);
                g.fillRoundRect(0, 0, 5, getHeight() - 3, 4, 4);
            }
        };
        p.setLayout(new BorderLayout());
        p.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 10));
        JLabel v = new JLabel(String.valueOf(value));
        v.setFont(new Font("SansSerif", Font.BOLD, 28));
        v.setForeground(Theme.TEXT);
        p.add(v, BorderLayout.CENTER);
        p.add(Theme.muted(label), BorderLayout.SOUTH);
        return p;
    }

    /** Horizontal bar chart of shipments per state. */
    private static class StatusBars extends JComponent {
        private Map<String, Integer> data = new LinkedHashMap<>();

        void setData(Map<String, Integer> d) {
            data = d;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int max = 1;
            for (int v : data.values()) max = Math.max(max, v);
            int rowH = Math.max(18, (getHeight() - 4) / Math.max(1, data.size()));
            int labelW = 130;
            int y = 2;
            g2.setFont(Theme.SMALL);
            for (Map.Entry<String, Integer> e : data.entrySet()) {
                g2.setColor(Theme.MUTED);
                g2.drawString(e.getKey(), 0, y + rowH / 2 + 4);
                int w = (int) ((getWidth() - labelW - 40) * (e.getValue() / (double) max));
                g2.setColor(new Color(0xEEF2F7));
                g2.fillRoundRect(labelW, y + 3, getWidth() - labelW - 40, rowH - 6, 8, 8);
                g2.setColor(Theme.statusColor(e.getKey()));
                if (w > 0) g2.fillRoundRect(labelW, y + 3, Math.max(6, w), rowH - 6, 8, 8);
                g2.setColor(Theme.TEXT);
                g2.drawString(String.valueOf(e.getValue()), getWidth() - 30, y + rowH / 2 + 4);
                y += rowH;
            }
            g2.dispose();
        }
    }
}
