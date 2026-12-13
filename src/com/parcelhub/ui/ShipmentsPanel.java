package com.parcelhub.ui;

import com.parcelhub.core.Fmt;
import com.parcelhub.model.Permission;
import com.parcelhub.model.User;
import com.parcelhub.shipment.Parcel;
import com.parcelhub.shipment.Shipment;
import com.parcelhub.shipment.ShipmentItem;

import javax.swing.JComboBox;
import javax.swing.JEditorPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

/** All visible shipments with details, label printing and lifecycle actions. */
public class ShipmentsPanel extends JPanel implements Refreshable {
    private final MainFrame app;
    private final DefaultTableModel model = Theme.model("ID", "Tracking no.", "Ref", "Recipient", "Route", "Courier / service",
            "Status", "Cost", "Promised by", "On time?");
    private final JTable table = Theme.table(model);
    private final List<Shipment> rows = new ArrayList<>();
    private final JTextField search = new JTextField(18);
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{"All statuses", "Created", "Label created",
            "Pickup scheduled", "In transit", "Out for delivery", "Exception", "Delivered", "Returned", "Cancelled"});
    private final JEditorPane details = new JEditorPane("text/html", "");

    public ShipmentsPanel(MainFrame app) {
        this.app = app;
        setLayout(new BorderLayout());
        User u = app.api().getCurrentUser();
        details.setEditable(false);
        Theme.widths(table, 75, 125, 105, 110, 135, 200, 125, 85, 95, 70);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) showDetails();
        });
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        statusFilter.addActionListener(e -> refresh());

        FlatButton label = FlatButton.primary("Label");
        FlatButton track = FlatButton.secondary("Track");
        FlatButton cancel = FlatButton.danger("Cancel shipment");
        FlatButton repeat = FlatButton.secondary("Repeat (clone)");
        FlatButton template = FlatButton.secondary("Save as template");
        FlatButton ret = FlatButton.secondary("Start return");
        FlatButton claim = FlatButton.secondary("File claim");
        label.addActionListener(e -> withSelected(s -> {
            LabelDialog.open(app, s);
            refresh();
        }));
        track.addActionListener(e -> withSelected(app::openTracking));
        cancel.addActionListener(e -> withSelected(s -> {
            if (JOptionPane.showConfirmDialog(this, "Cancel " + s.getId() + "?", "Cancel shipment", JOptionPane.YES_NO_OPTION) == 0) {
                Ui.attempt(this, () -> app.api().cancelShipment(s));
                refresh();
            }
        }));
        repeat.addActionListener(e -> withSelected(s -> {
            final Shipment[] copy = new Shipment[1];
            if (Ui.attempt(this, () -> copy[0] = app.api().repeatShipment(s))) {
                refresh();
                select(copy[0]);
                Ui.info(this, "Prototype", "Cloned " + s.getId() + " into " + copy[0].getId()
                        + ": same addresses, parcels (deep copy) and courier service; new tracking number " + copy[0].getTrackingNumber() + ".");
            }
        }));
        template.addActionListener(e -> withSelected(s -> {
            String name = JOptionPane.showInputDialog(this, "Template name:", "Weekly order to " + s.getRecipient().getContactName());
            if (name != null && Ui.attempt(this, () -> app.api().saveTemplate(name, s))) {
                Ui.info(this, "Template saved", "Use it from New shipment -> Create from template.");
            }
        }));
        ret.addActionListener(e -> withSelected(s -> app.openReturns(s, false)));
        claim.addActionListener(e -> withSelected(s -> app.openReturns(s, true)));
        boolean merchant = u.can(Permission.CREATE_SHIPMENT);
        cancel.setVisible(merchant);
        repeat.setVisible(merchant);
        template.setVisible(merchant);
        ret.setVisible(u.can(Permission.START_RETURN));
        claim.setVisible(u.can(Permission.FILE_CLAIM));

        JPanel tools = new JPanel(new BorderLayout());
        tools.setOpaque(false);
        tools.add(Ui.buttons(Theme.muted("Search"), search, statusFilter), BorderLayout.WEST);
        JPanel listCard = new JPanel(new BorderLayout(0, 8));
        listCard.setOpaque(false);
        listCard.add(tools, BorderLayout.NORTH);
        listCard.add(Theme.scroll(table), BorderLayout.CENTER);
        listCard.add(Ui.buttons(label, track, cancel, repeat, template, ret, claim), BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, Theme.card(null, null, listCard),
                Theme.card("Shipment details", null, Theme.scroll(details)));
        split.setResizeWeight(0.5);
        split.setDividerLocation(400);
        split.setBorder(null);
        split.setOpaque(false);
        add(Ui.page(merchant || u.can(Permission.VIEW_ALL_SHIPMENTS) ? "Shipments" : "My deliveries",
                "Only shipments you are allowed to see are listed (Protection Proxy)", split));
    }

    private interface ShipmentAction {
        void run(Shipment s);
    }

    private void withSelected(ShipmentAction a) {
        int r = Ui.selectedRow(table);
        if (r < 0) {
            Ui.info(this, "Shipments", "Select a shipment first.");
            return;
        }
        a.run(rows.get(r));
    }

    public void select(Shipment s) {
        int idx = rows.indexOf(s);
        if (idx < 0) {
            search.setText("");
            statusFilter.setSelectedIndex(0);
            idx = rows.indexOf(s);
        }
        if (idx >= 0) {
            int view = table.convertRowIndexToView(idx);
            table.setRowSelectionInterval(view, view);
            table.scrollRectToVisible(table.getCellRect(view, 0, true));
        }
    }

    @Override
    public void refresh() {
        Shipment keep = null;
        int r = Ui.selectedRow(table);
        if (r >= 0 && r < rows.size()) keep = rows.get(r);
        String q = search.getText().trim().toLowerCase();
        String st = (String) statusFilter.getSelectedItem();
        model.setRowCount(0);
        rows.clear();
        for (Shipment s : app.api().getShipments()) {
            String hay = (s.getId() + " " + s.getTrackingNumber() + " " + s.getReference() + " " + s.getRecipient().getContactName()
                    + " " + s.getCarrier().getName()).toLowerCase();
            if (!q.isEmpty() && !hay.contains(q)) continue;
            if (st != null && !st.startsWith("All") && !st.equals(s.getStateName())) continue;
            rows.add(s);
            String onTime = s.isDelivered() ? (s.isLate() ? "Late" : "On time") : (s.isLate() ? "Overdue" : "");
            model.addRow(new Object[]{s.getId(), s.getTrackingNumber(), (s.isReturnShipment() ? "[RETURN] " : "") + s.getReference(),
                    s.getRecipient().getContactName(), s.getSender().getCity() + " > " + s.getRecipient().getCity(),
                    s.getQuote().getDescription(), s.getStateName(), Fmt.money(s.getShippingCost()),
                    Fmt.shortDateTime(s.getPromisedBy()), onTime});
        }
        if (keep != null && rows.contains(keep)) select(keep);
        else details.setText("<html><body style='font-family:SansSerif;color:#6B7280'>Select a shipment to see its details.</body></html>");
    }

    private void showDetails() {
        int r = Ui.selectedRow(table);
        if (r < 0 || r >= rows.size()) return;
        Shipment s = rows.get(r);
        StringBuilder h = new StringBuilder("<html><body style='font-family:SansSerif;font-size:11px'>");
        h.append("<table width='100%'><tr><td valign='top' width='50%'>");
        h.append("<b style='font-size:13px'>").append(s.getId()).append(" &middot; ").append(s.getTrackingNumber()).append("</b><br>");
        h.append("Status: <b><font color='").append(hex(s.getStateName())).append("'>").append(s.getStateName()).append("</font></b>");
        h.append(" &nbsp; Allowed now: ").append(String.join(", ", s.getState().getAllowedActions())).append("<br>");
        h.append("<b>From:</b> ").append(esc(s.getSender().oneLine())).append("<br>");
        h.append("<b>To:</b> ").append(esc(s.getRecipient().oneLine())).append(" &middot; ").append(s.getRecipient().getPhone()).append("<br>");
        h.append("<b>Courier:</b> ").append(esc(s.getQuote().getDescription())).append(", ").append(s.getQuote().getEstimatedDays())
                .append(" day(s), ").append(Fmt.money(s.getShippingCost())).append("<br>");
        for (String line : s.getQuote().getBreakdown()) h.append("&nbsp;&nbsp;&nbsp;").append(esc(line)).append("<br>");
        if (s.getPickupId() != null) h.append("<b>Pickup:</b> ").append(s.getPickupId()).append("<br>");
        if (s.isReturnShipment()) h.append("<b>Return of:</b> ").append(s.getOriginalShipmentId()).append("<br>");
        h.append("<b>Courier simulation:</b> ").append(s.getSimulationProfile()).append("<br>");
        h.append("</td><td valign='top'><b>Contents (Composite)</b><br>");
        tree(h, s.getContents(), 0);
        h.append("<br><b>Status history (State transitions)</b><br>");
        for (String line : s.getStatusHistory()) h.append(esc(line)).append("<br>");
        h.append("</td></tr></table></body></html>");
        details.setText(h.toString());
        details.setCaretPosition(0);
    }

    private void tree(StringBuilder h, ShipmentItem item, int depth) {
        for (int i = 0; i < depth; i++) h.append("&nbsp;&nbsp;&nbsp;&nbsp;");
        if (item instanceof Parcel) {
            Parcel p = (Parcel) item;
            h.append("&#9633; ").append(esc(p.getName())).append(" - ").append(p.getCategory()).append(", ").append(p.dimensions())
                    .append(", ").append(Fmt.kg(p.getWeightKg())).append(", ").append(Fmt.money(p.getDeclaredValue())).append("<br>");
        } else {
            h.append("&#9638; <b>").append(esc(item.getName())).append("</b> (").append(item.countParcels()).append(" parcels, ")
                    .append(Fmt.kg(item.getWeightKg())).append(")<br>");
            for (ShipmentItem c : item.getChildren()) tree(h, c, depth + 1);
        }
    }

    private static String hex(String status) {
        java.awt.Color c = Theme.statusColor(status);
        return String.format("#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
