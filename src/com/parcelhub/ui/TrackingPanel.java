package com.parcelhub.ui;

import com.parcelhub.core.Fmt;
import com.parcelhub.model.Permission;
import com.parcelhub.shipment.Shipment;
import com.parcelhub.tracking.TrackingEvent;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;

/** Shipment timeline, progress stepper and (for dispatch) courier feed import through the Adapters. */
public class TrackingPanel extends JPanel implements Refreshable {
    private final MainFrame app;
    private final DefaultTableModel listModel = Theme.model("Tracking no.", "Recipient", "Status");
    private final JTable list = Theme.table(listModel);
    private final List<Shipment> rows = new ArrayList<>();
    private final JTextField search = new JTextField(14);
    private final DefaultTableModel timeline = Theme.model("Time", "Event", "Location", "Detail", "Vendor code", "Source");
    private final JLabel title = Theme.h2("Select a shipment");
    private final JLabel meta = Theme.muted(" ");
    private final Stepper stepper = new Stepper();
    private Shipment current;

    public TrackingPanel(MainFrame app) {
        this.app = app;
        setLayout(new BorderLayout());
        list.getSelectionModel().addListSelectionListener(e -> {
            int r = Ui.selectedRow(list);
            if (!e.getValueIsAdjusting() && r >= 0) show(rows.get(r));
        });
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.setOpaque(false);
        left.add(Ui.buttons(Theme.muted("Find"), search), BorderLayout.NORTH);
        left.add(Theme.scroll(list), BorderLayout.CENTER);
        JPanel leftCard = Theme.card("Parcels", null, left);
        leftCard.setPreferredSize(new Dimension(400, 10));

        JTable tl = Theme.table(timeline);
        Theme.widths(tl, 95, 120, 130, 300, 90, 140);
        Theme.widths(list, 130, 120, 125);
        FlatButton next = FlatButton.primary("Import next scan");
        FlatButton all = FlatButton.secondary("Import all scans");
        FlatButton exc = FlatButton.danger("Report exception");
        FlatButton res = FlatButton.secondary("Resolve exception");
        FlatButton ret = FlatButton.secondary("Return / claim...");
        next.addActionListener(e -> sync(false));
        all.addActionListener(e -> sync(true));
        exc.addActionListener(e -> {
            if (current == null) return;
            String reason = JOptionPane.showInputDialog(this, "Exception detail (e.g. 'Box damaged at hub', 'Address not found'):");
            if (reason != null && !reason.trim().isEmpty()) {
                Ui.attempt(this, () -> app.api().reportDeliveryException(current, reason.trim()));
                show(current);
                refresh();
            }
        });
        res.addActionListener(e -> {
            if (current == null) return;
            String note = JOptionPane.showInputDialog(this, "Resolution note:", "Recipient contacted, redelivery booked");
            if (note != null) {
                Ui.attempt(this, () -> app.api().resolveDeliveryException(current, note));
                show(current);
                refresh();
            }
        });
        ret.addActionListener(e -> {
            if (current != null) app.openReturns(current, !current.isDelivered());
        });
        boolean dispatch = app.api().getCurrentUser().can(Permission.SYNC_TRACKING);
        next.setVisible(dispatch);
        all.setVisible(dispatch);
        exc.setVisible(dispatch);
        res.setVisible(dispatch);
        ret.setVisible(app.api().getCurrentUser().can(Permission.START_RETURN));

        JPanel head = new JPanel(new BorderLayout(0, 4));
        head.setOpaque(false);
        head.add(title, BorderLayout.NORTH);
        head.add(meta, BorderLayout.CENTER);
        stepper.setPreferredSize(new Dimension(10, 86));
        head.add(stepper, BorderLayout.SOUTH);

        JPanel right = new JPanel(new BorderLayout(0, 10));
        right.setOpaque(false);
        right.add(head, BorderLayout.NORTH);
        right.add(Theme.scroll(tl), BorderLayout.CENTER);
        right.add(Ui.buttons(next, all, exc, res, ret), BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);
        body.add(leftCard, BorderLayout.WEST);
        body.add(Theme.card("Timeline", dispatch ? "Scans arrive in each courier's own format and are adapted (Adapter); "
                + "the shipment's State decides what each scan means" : "Updates are pushed to you by the Observer notifiers", right),
                BorderLayout.CENTER);
        add(Ui.page("Tracking", "Follow every parcel through its delivery stages", body));
    }

    private void sync(boolean toEnd) {
        if (current == null) {
            Ui.info(this, "Tracking", "Select a shipment first.");
            return;
        }
        final List<TrackingEvent> got = new ArrayList<>();
        if (Ui.attempt(this, () -> got.addAll(toEnd ? app.api().syncTrackingToEnd(current) : app.api().syncTracking(current, true)))) {
            if (got.isEmpty()) Ui.info(this, "Courier feed", "No new scans from " + current.getCarrier().getName() + ".");
        }
        show(current);
        refresh();
    }

    public void select(Shipment s) {
        search.setText("");
        refresh();
        int idx = rows.indexOf(s);
        if (idx >= 0) {
            int v = list.convertRowIndexToView(idx);
            list.setRowSelectionInterval(v, v);
            list.scrollRectToVisible(list.getCellRect(v, 0, true));
        }
        show(s);
    }

    private void show(Shipment s) {
        current = s;
        title.setText(s.getTrackingNumber() + "  -  " + s.getStateName() + (s.isReturnShipment() ? "  (return)" : ""));
        title.setForeground(Theme.statusColor(s.getStateName()).darker());
        meta.setText("<html>" + s.getCarrier().getName() + " " + s.getQuote().getService().getName() + " &middot; "
                + s.getSender().getCity() + " &rarr; " + s.getRecipient().getCity() + " (" + s.getRecipient().getContactName() + ")"
                + " &middot; promised by " + (s.getPromisedBy() == null ? "-" : Fmt.dateTime(s.getPromisedBy()))
                + (s.isDelivered() ? " &middot; delivered " + Fmt.dateTime(s.getDeliveredAt()) + (s.isLate() ? " <font color='#DC2626'><b>LATE</b></font>" : " <font color='#16A34A'><b>on time</b></font>") : "")
                + "<br>Courier feed format: " + s.getCarrier().getTrackingFeed().getVendorFormat() + "</html>");
        stepper.setShipment(s);
        timeline.setRowCount(0);
        List<TrackingEvent> ev = s.getEvents();
        for (int i = ev.size() - 1; i >= 0; i--) {
            TrackingEvent e = ev.get(i);
            timeline.addRow(new Object[]{Fmt.shortDateTime(e.getTime()), e.getType().toString(), e.getLocation(), e.getDetail(),
                    e.getRawCode(), e.getSource()});
        }
    }

    @Override
    public void refresh() {
        String q = search.getText().trim().toLowerCase();
        Shipment keep = current;
        rows.clear();
        listModel.setRowCount(0);
        for (Shipment s : app.api().getShipments()) {
            String hay = (s.getTrackingNumber() + " " + s.getId() + " " + s.getRecipient().getContactName()).toLowerCase();
            if (!q.isEmpty() && !hay.contains(q)) continue;
            rows.add(s);
            listModel.addRow(new Object[]{s.getTrackingNumber(), s.getRecipient().getContactName(), s.getStateName()});
        }
        if (keep != null) {
            int idx = rows.indexOf(keep);
            if (idx >= 0) {
                int v = list.convertRowIndexToView(idx);
                list.getSelectionModel().setValueIsAdjusting(true);
                list.setRowSelectionInterval(v, v);
                list.getSelectionModel().setValueIsAdjusting(false);
            }
        }
    }

    /** Delivery progress: Label -> Picked up -> Out for delivery -> Delivered. */
    private static class Stepper extends JComponent {
        private static final String[] STEPS = {"Booked", "Label created", "Picked up", "Out for delivery", "Delivered"};
        private Shipment s;

        void setShipment(Shipment s) {
            this.s = s;
            repaint();
        }

        private int reached() {
            if (s == null) return -1;
            switch (s.getStateName()) {
                case "Created": return 0;
                case "Label created": case "Pickup scheduled": return 1;
                case "In transit": return 2;
                case "Exception": return s.getEvents().isEmpty() ? 1 : 2;
                case "Out for delivery": return 3;
                case "Delivered": case "Returned": return 4;
                default: return 0;
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (s == null) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int n = STEPS.length;
            int margin = 60;
            int y = 30;
            int gap = (getWidth() - 2 * margin) / (n - 1);
            int reached = reached();
            boolean problem = s.getStateName().equals("Exception");
            boolean cancelled = s.getStateName().equals("Cancelled");
            Color done = cancelled ? Theme.MUTED : Theme.SUCCESS;
            g2.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < n - 1; i++) {
                g2.setColor(i < reached ? done : new Color(0xE2E8F0));
                g2.drawLine(margin + i * gap, y, margin + (i + 1) * gap, y);
            }
            g2.setFont(Theme.SMALL);
            FontMetrics fm = g2.getFontMetrics();
            for (int i = 0; i < n; i++) {
                int x = margin + i * gap;
                Color c = i <= reached ? done : new Color(0xCBD5E1);
                if (i == reached && problem) c = Theme.DANGER;
                g2.setColor(Color.WHITE);
                g2.fillOval(x - 12, y - 12, 24, 24);
                g2.setColor(c);
                g2.fillOval(x - 9, y - 9, 18, 18);
                String label = STEPS[i];
                if (i == reached && problem) label = "Exception!";
                if (i == 4 && s.getStateName().equals("Returned")) label = "Delivered > Returned";
                g2.setColor(i <= reached ? Theme.TEXT : Theme.MUTED);
                g2.drawString(label, x - fm.stringWidth(label) / 2, y + 30);
            }
            if (cancelled) {
                g2.setColor(Theme.DANGER);
                g2.setFont(Theme.BOLD);
                g2.drawString("CANCELLED", margin, y + 52);
            }
            g2.dispose();
        }
    }
}
