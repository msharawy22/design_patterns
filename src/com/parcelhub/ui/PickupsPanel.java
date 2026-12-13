package com.parcelhub.ui;

import com.parcelhub.core.Fmt;
import com.parcelhub.model.Permission;
import com.parcelhub.model.User;
import com.parcelhub.pickup.AuditEntry;
import com.parcelhub.pickup.Pickup;
import com.parcelhub.pickup.PickupSlot;
import com.parcelhub.shipment.Shipment;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Pickup booking (merchants) and dispatch operations with undo + audit trail (Command pattern). */
public class PickupsPanel extends JPanel implements Refreshable {
    private final MainFrame app;
    private final boolean dispatcher;
    private final boolean requester;

    private final DefaultTableModel readyModel = Theme.model("ID", "Tracking no.", "Recipient", "Courier", "Parcels", "Weight");
    private final JTable readyTable = Theme.table(readyModel);
    private final List<Shipment> ready = new ArrayList<>();
    private final JComboBox<LocalDate> date = new JComboBox<>();
    private final JComboBox<PickupSlot> slot = new JComboBox<>(PickupSlot.values());

    private final DefaultTableModel pickupModel = Theme.model("Pickup", "Courier", "Date", "Slot", "Status", "Shipments", "Parcels",
            "Weight", "Address", "Merchant", "Confirmed by");
    private final JTable pickupTable = Theme.table(pickupModel);
    private final List<Pickup> pickups = new ArrayList<>();
    private final DefaultTableModel auditModel = Theme.model("Time", "User", "Action", "Result");
    private final JLabel undoLabel = Theme.muted("Nothing to undo");

    public PickupsPanel(MainFrame app) {
        this.app = app;
        User u = app.api().getCurrentUser();
        dispatcher = u.can(Permission.MANAGE_PICKUPS);
        requester = u.can(Permission.REQUEST_PICKUP);
        setLayout(new BorderLayout());
        readyTable.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        Theme.widths(pickupTable, 70, 75, 130, 95, 100, 150, 55, 70, 170, 80, 90);
        date.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel, boolean focus) {
                super.getListCellRendererComponent(list, value, index, sel, focus);
                if (value instanceof LocalDate) {
                    LocalDate d = (LocalDate) value;
                    setText(Fmt.date(d) + (d.getDayOfWeek() == DayOfWeek.FRIDAY ? "  (no pickups on Friday)" : ""));
                }
                return this;
            }
        });

        FlatButton request = FlatButton.primary("Request pickup");
        request.addActionListener(e -> requestPickup());
        FlatButton confirm = FlatButton.primary("Confirm");
        FlatButton reschedule = FlatButton.secondary("Reschedule...");
        FlatButton cancel = FlatButton.danger("Cancel pickup");
        FlatButton undo = FlatButton.secondary("Undo last action");
        confirm.addActionListener(e -> withPickup(p -> app.api().confirmPickup(p)));
        reschedule.addActionListener(e -> withPickup(this::reschedule));
        cancel.addActionListener(e -> withPickup(p -> {
            if (JOptionPane.showConfirmDialog(this, "Cancel pickup " + p.getId() + "? Its shipments go back to 'Label created'.",
                    "Cancel pickup", JOptionPane.YES_NO_OPTION) == 0) app.api().cancelPickup(p);
        }));
        undo.addActionListener(e -> {
            final String[] done = new String[1];
            if (Ui.attempt(this, () -> done[0] = app.api().undoLastDispatchAction())) {
                Ui.info(this, "Undo (Command)", "Undone: " + done[0]);
            }
            refresh();
        });
        confirm.setVisible(dispatcher);
        reschedule.setVisible(dispatcher);
        undo.setVisible(dispatcher);
        undoLabel.setVisible(dispatcher);

        JPanel pickupsCard = new JPanel(new BorderLayout(0, 8));
        pickupsCard.setOpaque(false);
        pickupsCard.add(sized(Theme.scroll(pickupTable), 210), BorderLayout.CENTER);
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        actions.add(Ui.buttons(confirm, reschedule, cancel), BorderLayout.WEST);
        actions.add(Ui.buttons(undoLabel, undo), BorderLayout.EAST);
        pickupsCard.add(actions, BorderLayout.SOUTH);

        // Cards keep a real minimum height; spare room goes mostly to the queue. When the window is too short the
        // page scrolls instead of squashing every card (the old GridLayout split the height into equal slices).
        JPanel body = new JPanel(new java.awt.GridBagLayout());
        body.setOpaque(false);
        if (requester) {
            JPanel book = new JPanel(new BorderLayout(10, 0));
            book.setOpaque(false);
            book.add(sized(Theme.scroll(readyTable), 150), BorderLayout.CENTER);
            JPanel form = new Ui.Form().add("Date", date).add("Time slot", slot).full(Ui.buttons(request))
                    .full(Theme.muted("<html>Same courier and sender per pickup.<br>Courier slot capacity is enforced.</html>")).build();
            JPanel formHolder = new JPanel(new BorderLayout()) {
                @Override
                public Dimension getPreferredSize() { // fixed width, natural height
                    return new Dimension(300, super.getPreferredSize().height);
                }
            };
            formHolder.setOpaque(false);
            formHolder.add(form, BorderLayout.NORTH);
            book.add(formHolder, BorderLayout.EAST);
            addRow(body, Theme.card("Book a pickup", "Ctrl-click labelled shipments to collect together", book), dispatcher ? 0.25 : 0.4);
        }
        addRow(body, Theme.card(dispatcher ? "Pickup queue" : "My pickups", dispatcher
                ? "Every action is a Command object: audited and undoable" : "Dispatch confirms each request", pickupsCard), 0.6);
        if (dispatcher) {
            JTable audit = Theme.table(auditModel);
            audit.getColumnModel().getColumn(2).setPreferredWidth(520);
            addRow(body, Theme.card("Dispatch audit trail", "Written by the DispatchCommandManager (invoker) and the security proxy",
                    sized(Theme.scroll(audit), 120)), 0.3);
        }
        add(Ui.page(dispatcher ? "Pickups & dispatch" : "Pickups", "Schedule courier collections and record dispatch operations",
                Ui.fitOrScroll(body)));
    }

    private int rows;

    private void addRow(JPanel body, JPanel card, double weight) {
        java.awt.GridBagConstraints c = new java.awt.GridBagConstraints();
        c.gridx = 0;
        c.gridy = rows;
        c.weightx = 1;
        c.weighty = weight;
        c.fill = java.awt.GridBagConstraints.BOTH;
        c.insets = new java.awt.Insets(rows == 0 ? 0 : 14, 0, 0, 0);
        card.setMinimumSize(new Dimension(0, card.getPreferredSize().height));
        body.add(card, c);
        rows++;
    }

    private static javax.swing.JScrollPane sized(javax.swing.JScrollPane sp, int height) {
        sp.setPreferredSize(new Dimension(10, height));
        sp.setMinimumSize(new Dimension(10, height));
        return sp;
    }

    private interface PickupAction {
        void run(Pickup p);
    }

    private void withPickup(PickupAction a) {
        int r = Ui.selectedRow(pickupTable);
        if (r < 0) {
            Ui.info(this, "Pickups", "Select a pickup first.");
            return;
        }
        Pickup p = pickups.get(r);
        Ui.attempt(this, () -> a.run(p));
        refresh();
    }

    private void reschedule(Pickup p) {
        JComboBox<LocalDate> d = new JComboBox<>();
        for (int i = 0; i < 14; i++) d.addItem(app.api().getNow().toLocalDate().plusDays(i));
        d.setRenderer(date.getRenderer());
        d.setSelectedItem(p.getDate());
        JComboBox<PickupSlot> s = new JComboBox<>(PickupSlot.values());
        s.setSelectedItem(p.getSlot());
        JPanel form = new Ui.Form().add("New date", d).add("New slot", s).build();
        if (JOptionPane.showConfirmDialog(this, form, "Reschedule " + p.getId(), JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == 0) {
            app.api().reschedulePickup(p, (LocalDate) d.getSelectedItem(), (PickupSlot) s.getSelectedItem());
        }
    }

    private void requestPickup() {
        int[] sel = readyTable.getSelectedRows();
        if (sel.length == 0) {
            Ui.info(this, "Pickup", "Select one or more labelled shipments.");
            return;
        }
        List<Shipment> chosen = new ArrayList<>();
        for (int v : sel) chosen.add(ready.get(readyTable.convertRowIndexToModel(v)));
        final Pickup[] p = new Pickup[1];
        if (Ui.attempt(this, () -> p[0] = app.api().requestPickup(chosen, (LocalDate) date.getSelectedItem(), (PickupSlot) slot.getSelectedItem()))) {
            Ui.info(this, "Pickup requested", p[0].getId() + " booked with " + p[0].getCarrier().getName() + " for "
                    + Fmt.date(p[0].getDate()) + " " + p[0].getSlot() + ". Dispatch will confirm it.");
        }
        refresh();
    }

    @Override
    public void refresh() {
        LocalDate today = app.api().getNow().toLocalDate();
        if (date.getItemCount() == 0) {
            for (int i = 0; i < 14; i++) date.addItem(today.plusDays(i));
            date.setSelectedIndex(today.getDayOfWeek() == DayOfWeek.THURSDAY ? 2 : 1);
        }
        ready.clear();
        readyModel.setRowCount(0);
        if (requester) {
            for (Shipment s : app.api().getShipments()) {
                if (s.getStateName().equals("Label created") && s.getOwnerUsername().equals(app.api().getCurrentUser().getUsername())) {
                    ready.add(s);
                    readyModel.addRow(new Object[]{s.getId(), s.getTrackingNumber(), s.getRecipient().getContactName()
                            + (s.isReturnShipment() ? " (return)" : ""), s.getCarrier().getName(), s.getContents().countParcels(),
                            Fmt.kg(s.getContents().getWeightKg())});
                }
            }
        }
        pickups.clear();
        pickupModel.setRowCount(0);
        for (Pickup p : app.api().getPickups()) {
            pickups.add(p);
            List<String> ids = new ArrayList<>();
            for (Shipment s : p.getShipments()) ids.add(s.getId());
            pickupModel.addRow(new Object[]{p.getId(), p.getCarrier().getName(), Fmt.date(p.getDate()), p.getSlot().toString(),
                    p.getStatus().toString(), String.join(", ", ids), p.totalParcels(), Fmt.kg(p.totalWeight()),
                    p.getAddress().getStreet() + ", " + p.getAddress().getCity(), p.getOwnerUsername(),
                    p.getConfirmedBy() == null ? "" : p.getConfirmedBy()});
        }
        if (dispatcher) {
            String next = app.api().peekUndo();
            undoLabel.setText(next == null ? "Nothing to undo" : "Undo: " + (next.length() > 60 ? next.substring(0, 60) + "..." : next));
            auditModel.setRowCount(0);
            for (AuditEntry a : app.api().getAuditLog()) {
                auditModel.addRow(new Object[]{Fmt.dateTime(a.getTime()), a.getActor(), a.getAction(), a.getResult()});
            }
        }
    }
}
