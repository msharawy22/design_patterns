package com.parcelhub.ui;

import com.parcelhub.model.Address;
import com.parcelhub.model.CityDirectory;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

/** Sender / recipient address management with validation. */
public class AddressBookPanel extends JPanel implements Refreshable {
    private final MainFrame app;
    private final DefaultTableModel model = Theme.model("Label", "Contact", "Phone", "E-mail", "Street", "City", "Postal", "Default sender");
    private final JTable table = Theme.table(model);
    private final List<Address> rows = new ArrayList<>();
    private Address editing;

    private final JTextField label = new JTextField();
    private final JTextField contact = new JTextField();
    private final JTextField phone = new JTextField();
    private final JTextField email = new JTextField();
    private final JTextField street = new JTextField();
    private final JComboBox<String> city = new JComboBox<>(CityDirectory.cities().toArray(new String[0]));
    private final JTextField postal = new JTextField();
    private final JCheckBox defaultSender = new JCheckBox("Use as my default sender address");

    public AddressBookPanel(MainFrame app) {
        this.app = app;
        setLayout(new BorderLayout());
        defaultSender.setOpaque(false);
        table.getSelectionModel().addListSelectionListener(e -> {
            int r = Ui.selectedRow(table);
            if (r >= 0 && !e.getValueIsAdjusting()) load(rows.get(r));
        });
        FlatButton newBtn = FlatButton.secondary("New");
        FlatButton save = FlatButton.primary("Save address");
        FlatButton delete = FlatButton.danger("Delete");
        newBtn.addActionListener(e -> load(null));
        save.addActionListener(e -> save());
        delete.addActionListener(e -> delete());

        JPanel form = new Ui.Form().add("Label", label).add("Contact name", contact).add("Mobile", phone).add("E-mail", email)
                .add("Street", street).add("City", city).add("Postal code", postal).full(defaultSender)
                .full(Ui.buttons(save, newBtn, delete)).build();
        JPanel formCard = Theme.card("Address details", "Phone: 11-digit Egyptian mobile; city must be in the service directory", form);
        formCard.setPreferredSize(new Dimension(400, 10));

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);
        body.add(Theme.card("Saved addresses", null, Theme.scroll(table)), BorderLayout.CENTER);
        body.add(formCard, BorderLayout.EAST);
        add(Ui.page("Address book", "Sender and recipient addresses used when creating shipments and pickups", body));
        load(null);
    }

    private void load(Address a) {
        editing = a;
        label.setText(a == null ? "" : a.getLabel());
        contact.setText(a == null ? "" : a.getContactName());
        phone.setText(a == null ? "" : a.getPhone());
        email.setText(a == null ? "" : a.getEmail());
        street.setText(a == null ? "" : a.getStreet());
        city.setSelectedItem(a == null ? "Cairo" : a.getCity());
        postal.setText(a == null ? "" : a.getPostalCode());
        defaultSender.setSelected(a != null && a.isDefaultSender());
        if (a == null) table.clearSelection();
    }

    private void save() {
        Address target = editing != null ? editing.copy() : new Address(null, null, "", "", "", "", "", "", "", false);
        target.setLabel(label.getText().trim().isEmpty() ? contact.getText().trim() : label.getText().trim());
        target.setContactName(contact.getText().trim());
        target.setPhone(phone.getText().trim());
        target.setEmail(email.getText().trim());
        target.setStreet(street.getText().trim());
        target.setCity((String) city.getSelectedItem());
        target.setPostalCode(postal.getText().trim());
        target.setDefaultSender(defaultSender.isSelected());
        if (Ui.attempt(this, () -> {
            List<String> errors = target.validate();
            if (!errors.isEmpty()) throw new IllegalArgumentException(String.join("\n", errors));
            if (editing != null) {
                editing.setLabel(target.getLabel());
                editing.setContactName(target.getContactName());
                editing.setPhone(target.getPhone());
                editing.setEmail(target.getEmail());
                editing.setStreet(target.getStreet());
                editing.setCity(target.getCity());
                editing.setPostalCode(target.getPostalCode());
                editing.setDefaultSender(target.isDefaultSender());
                app.api().saveAddress(editing);
            } else {
                app.api().saveAddress(target);
            }
        })) {
            refresh();
            load(null);
        }
    }

    private void delete() {
        if (editing == null) return;
        if (JOptionPane.showConfirmDialog(this, "Delete '" + editing.getLabel() + "'? Existing shipments keep their copy.",
                "Delete address", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            Ui.attempt(this, () -> app.api().deleteAddress(editing));
            refresh();
            load(null);
        }
    }

    @Override
    public void refresh() {
        model.setRowCount(0);
        rows.clear();
        for (Address a : app.api().getAddressBook()) {
            rows.add(a);
            model.addRow(new Object[]{a.getLabel(), a.getContactName(), a.getPhone(), a.getEmail(), a.getStreet(), a.getCity(),
                    a.getPostalCode(), a.isDefaultSender() ? "Yes" : ""});
        }
    }
}
