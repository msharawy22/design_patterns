package com.parcelhub.ui;

import com.parcelhub.carrier.ServiceLevel;
import com.parcelhub.carrier.SimulationProfile;
import com.parcelhub.core.Fmt;
import com.parcelhub.model.Address;
import com.parcelhub.quote.BestValueStrategy;
import com.parcelhub.quote.CheapestFirstStrategy;
import com.parcelhub.quote.FastestFirstStrategy;
import com.parcelhub.quote.OptionalServices;
import com.parcelhub.quote.Quote;
import com.parcelhub.quote.QuoteSelectionStrategy;
import com.parcelhub.quote.ShippingRequest;
import com.parcelhub.shipment.Parcel;
import com.parcelhub.shipment.ParcelBundle;
import com.parcelhub.shipment.ParcelCategory;
import com.parcelhub.shipment.Shipment;
import com.parcelhub.shipment.ShipmentBuilder;
import com.parcelhub.shipment.ShipmentItem;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/** Shipment creation: route, parcels (Composite), courier quote (Strategy/Decorator), then the Builder. */
public class NewShipmentPanel extends JPanel implements Refreshable {
    private final MainFrame app;
    private final JComboBox<Address> sender = new JComboBox<>();
    private final JComboBox<Address> recipient = new JComboBox<>();
    private final JTextField reference = new JTextField();
    private final JTextField instructions = new JTextField();

    private final JTextField contents = new JTextField("Bluetooth speaker");
    private final JComboBox<ParcelCategory> category = new JComboBox<>(ParcelCategory.values());
    private final JTextField len = new JTextField("30");
    private final JTextField wid = new JTextField("20");
    private final JTextField hei = new JTextField("15");
    private final JTextField kg = new JTextField("1.8");
    private final JTextField value = new JTextField("1500");
    private final List<ShipmentItem> items = new ArrayList<>();
    private final DefaultMutableTreeNode root = new DefaultMutableTreeNode("Shipment contents");
    private final DefaultTreeModel treeModel = new DefaultTreeModel(root);
    private final JTree tree = new JTree(treeModel);
    private final JLabel totals = Theme.muted(" ");

    private final JComboBox<Object> level = new JComboBox<>();
    private final JComboBox<QuoteSelectionStrategy> strategy = new JComboBox<>(new QuoteSelectionStrategy[]{
            new BestValueStrategy(), new CheapestFirstStrategy(), new FastestFirstStrategy()});
    private final JCheckBox insurance = new JCheckBox("Insurance");
    private final JCheckBox signature = new JCheckBox("Signature");
    private final JCheckBox fragile = new JCheckBox("Fragile");
    private final JCheckBox saturday = new JCheckBox("Saturday");
    private final JComboBox<Object> profile = new JComboBox<>();
    private final QuotePicker picker = new QuotePicker();
    private javax.swing.JScrollPane treeScroll;
    private final JComboBox<String> templates = new JComboBox<>();

    public NewShipmentPanel(MainFrame app) {
        this.app = app;
        setLayout(new BorderLayout());
        level.addItem("Any level");
        for (ServiceLevel l : ServiceLevel.values()) level.addItem(l);
        profile.addItem("Auto (from tracking no.)");
        for (SimulationProfile p : SimulationProfile.values()) profile.addItem(p);
        for (JCheckBox c : new JCheckBox[]{insurance, signature, fragile, saturday}) {
            c.setOpaque(false);
            c.addActionListener(e -> picker.clear());
        }
        sender.addActionListener(e -> picker.clear());
        recipient.addActionListener(e -> picker.clear());
        tree.setRootVisible(true);
        tree.setRowHeight(22);

        // ---- route card
        JPanel route = new Ui.Form().add("From (sender)", sender).add("To (recipient)", recipient)
                .add("Order reference", reference).add("Delivery notes", instructions).build();

        // ---- parcels card (Composite)
        JPanel dims = new JPanel(new GridLayout(1, 3, 6, 0));
        dims.setOpaque(false);
        dims.add(len);
        dims.add(wid);
        dims.add(hei);
        FlatButton add = FlatButton.primary("Add parcel");
        FlatButton bundle = FlatButton.secondary("Bundle selected");
        FlatButton remove = FlatButton.danger("Remove");
        add.addActionListener(e -> addParcel());
        bundle.addActionListener(e -> bundleSelected());
        remove.addActionListener(e -> removeSelected());
        JPanel parcelForm = new Ui.Form().add("Contents", contents).add("Category", category).add("L x W x H (cm)", dims)
                .add("Weight (kg)", kg).add("Declared value", value).full(Ui.buttons(add, bundle, remove)).build();
        JPanel parcels = new JPanel(new BorderLayout(0, 8));
        parcels.setOpaque(false);
        parcels.add(parcelForm, BorderLayout.NORTH);
        treeScroll = Theme.scroll(tree);
        treeScroll.setPreferredSize(new Dimension(10, 170));
        treeScroll.setMinimumSize(new Dimension(10, 170));
        parcels.add(treeScroll, BorderLayout.CENTER);
        parcels.add(totals, BorderLayout.SOUTH);

        JPanel left = new JPanel(new BorderLayout(0, 12)) {
            @Override
            public Dimension getPreferredSize() { // fixed width, natural height (so the page scrolls instead of hiding parcels)
                return new Dimension(430, super.getPreferredSize().height);
            }
        };
        left.setOpaque(false);
        left.add(Theme.card("1. Route", "Addresses come from your address book", route), BorderLayout.NORTH);
        left.add(Theme.card("2. Parcels", "Ctrl-click several parcels and 'Bundle' them to consolidate (Composite)", parcels),
                BorderLayout.CENTER);

        // ---- courier card
        JPanel opts = new JPanel(new GridLayout(1, 4));
        opts.setOpaque(false);
        opts.add(insurance);
        opts.add(signature);
        opts.add(fragile);
        opts.add(saturday);
        FlatButton compare = FlatButton.primary("Get quotes");
        compare.addActionListener(e -> compare());
        JPanel courierTop = new Ui.Form().add("Service level", level).add("Rank by", strategy).full(opts)
                .add("Courier simulation (demo)", profile).full(Ui.buttons(compare)).build();
        FlatButton create = FlatButton.primary("Create shipment");
        create.addActionListener(e -> create());
        FlatButton fromTemplate = FlatButton.secondary("Create from template");
        fromTemplate.addActionListener(e -> fromTemplate());
        // action bar: pinned under the scrolling form so "Create shipment" is always visible, even on short screens
        JPanel tpl = new JPanel(new BorderLayout(8, 0));
        tpl.setOpaque(false);
        tpl.add(Theme.muted("Or clone a template (Prototype):"), BorderLayout.WEST);
        tpl.add(templates, BorderLayout.CENTER);
        tpl.add(fromTemplate, BorderLayout.EAST);
        JPanel bar = new JPanel(new BorderLayout(16, 0));
        bar.setOpaque(false);
        bar.add(Ui.buttons(create), BorderLayout.WEST);
        bar.add(tpl, BorderLayout.EAST);
        JPanel courier = new JPanel(new BorderLayout(0, 8));
        courier.setOpaque(false);
        courier.add(courierTop, BorderLayout.NORTH);
        picker.setPreferredSize(new Dimension(10, 230)); // grows when the window is taller
        courier.add(picker, BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);
        body.add(left, BorderLayout.WEST);
        body.add(Theme.card("3. Courier & options", "Select a quote to reserve that courier service", courier), BorderLayout.CENTER);
        JPanel main = new JPanel(new BorderLayout(0, 10));
        main.setOpaque(false);
        main.add(Ui.fitOrScroll(body), BorderLayout.CENTER);
        main.add(Theme.card(null, null, bar), BorderLayout.SOUTH);
        add(Ui.page("New shipment", "The ShipmentBuilder validates every part before the shipment exists", main));
    }

    private void addParcel() {
        Ui.attempt(this, () -> {
            Parcel p = new Parcel(contents.getText(), (ParcelCategory) category.getSelectedItem(), RatesPanel.positive(len, "Length"),
                    RatesPanel.positive(wid, "Width"), RatesPanel.positive(hei, "Height"), RatesPanel.positive(kg, "Weight"), RatesPanel.num(value, "Value"));
            items.add(p);
            rebuildTree();
            revealParcels();
        });
    }

    /** On short screens the page scrolls: bring the parcel list and its totals into view after a change. */
    private void revealParcels() {
        Ui.later(() -> {
            javax.swing.JComponent parcels = (javax.swing.JComponent) treeScroll.getParent();
            parcels.scrollRectToVisible(new java.awt.Rectangle(0, treeScroll.getY(), parcels.getWidth(),
                    parcels.getHeight() - treeScroll.getY()));
            int last = tree.getRowCount() - 1;
            if (last >= 0) tree.scrollRowToVisible(last);
        });
    }

    private void bundleSelected() {
        TreePath[] paths = tree.getSelectionPaths();
        List<ShipmentItem> chosen = new ArrayList<>();
        if (paths != null) {
            for (TreePath p : paths) {
                if (p.getPathCount() == 2) chosen.add((ShipmentItem) ((DefaultMutableTreeNode) p.getLastPathComponent()).getUserObject());
            }
        }
        if (chosen.size() < 2) {
            Ui.info(this, "Bundle", "Ctrl-click at least two top-level items in the tree to bundle them.");
            return;
        }
        String name = JOptionPane.showInputDialog(this, "Name for the bundle:", "Bundle " + (items.size()));
        if (name == null || name.trim().isEmpty()) return;
        ParcelBundle b = new ParcelBundle(name.trim());
        for (ShipmentItem i : chosen) {
            b.add(i);
            items.remove(i);
        }
        items.add(b);
        rebuildTree();
        revealParcels();
    }

    private void removeSelected() {
        TreePath p = tree.getSelectionPath();
        if (p == null || p.getPathCount() != 2) return;
        items.remove(((DefaultMutableTreeNode) p.getLastPathComponent()).getUserObject());
        rebuildTree();
    }

    private void rebuildTree() {
        root.removeAllChildren();
        for (ShipmentItem i : items) root.add(node(i));
        treeModel.reload();
        for (int r = 0; r < tree.getRowCount(); r++) tree.expandRow(r);
        picker.clear();
        if (items.isEmpty()) {
            totals.setText(" ");
            return;
        }
        ShipmentItem all = builderBase().buildContents();
        totals.setText(String.format("Total: %d parcel(s), %s, declared %s  (bundle wrap adds %.2f kg each)", all.countParcels(),
                Fmt.kg(all.getWeightKg()), Fmt.money(all.getDeclaredValue()), ParcelBundle.PACKAGING_KG));
    }

    private DefaultMutableTreeNode node(ShipmentItem i) {
        DefaultMutableTreeNode n = new DefaultMutableTreeNode(i);
        for (ShipmentItem c : i.getChildren()) n.add(node(c));
        return n;
    }

    private ShipmentBuilder builderBase() {
        String ref = reference.getText().trim();
        ShipmentBuilder b = new ShipmentBuilder(app.api().getCurrentUser().getUsername())
                .from((Address) sender.getSelectedItem()).to((Address) recipient.getSelectedItem())
                .reference(ref).instructions(instructions.getText()).consolidateAs(ref.isEmpty() ? "Consolidated shipment" : "Order " + ref);
        for (ShipmentItem i : items) b.addItem(i);
        return b;
    }

    private void compare() {
        Ui.attempt(this, () -> {
            if (items.isEmpty()) throw new IllegalArgumentException("Add at least one parcel first.");
            Address from = (Address) sender.getSelectedItem();
            Address to = (Address) recipient.getSelectedItem();
            if (from == null || to == null) throw new IllegalArgumentException("Choose sender and recipient.");
            ShippingRequest req = ShippingRequest.forItem(from.getCity(), to.getCity(), builderBase().buildContents(),
                    level.getSelectedItem() instanceof ServiceLevel ? (ServiceLevel) level.getSelectedItem() : null,
                    new OptionalServices(insurance.isSelected(), signature.isSelected(), fragile.isSelected(), saturday.isSelected()));
            QuoteSelectionStrategy st = (QuoteSelectionStrategy) strategy.getSelectedItem();
            List<Quote> quotes = app.api().compareRates(req, st);
            picker.setQuotes(quotes, app.api().getLastSkippedServices(), st.getName());
        });
    }

    /** Books the shipment only when the user presses "Create shipment"; printing the label is offered afterwards. */
    private void create() {
        final Shipment[] created = new Shipment[1];
        boolean ok = Ui.attempt(this, () -> {
            ShipmentBuilder b = builderBase().withQuote(picker.getSelected());
            if (profile.getSelectedItem() instanceof SimulationProfile) b.simulationProfile((SimulationProfile) profile.getSelectedItem());
            List<String> errors = b.validate(); // surface every input error before asking anything
            if (!errors.isEmpty()) throw new IllegalStateException(String.join("\n", errors));
            Quote q = picker.getSelected();
            int answer = JOptionPane.showConfirmDialog(this, "Book this shipment with " + q.getDescription() + " for "
                            + Fmt.money(q.getCost()) + "?\nThe shipment and its tracking number are created only after you confirm.",
                    "Create shipment", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) return;
            created[0] = app.api().createShipment(b);
        });
        if (!ok || created[0] == null) return;
        Shipment s = created[0];
        items.clear();
        rebuildTree();
        reference.setText("");
        instructions.setText("");
        Object[] choices = {"Print label", "Close"};
        int choice = JOptionPane.showOptionDialog(this, s.getId() + " booked with " + s.getQuote().getDescription() + " for "
                        + Fmt.money(s.getShippingCost()) + ".\nTracking number: " + s.getTrackingNumber(), "Shipment created",
                JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, choices, choices[0]);
        if (choice == 0) LabelDialog.open(app, s);
        app.openShipment(s);
    }

    private void fromTemplate() {
        String name = (String) templates.getSelectedItem();
        if (name == null) {
            Ui.info(this, "Templates", "No templates yet. Save one from the Shipments screen.");
            return;
        }
        final Shipment[] s = new Shipment[1];
        if (Ui.attempt(this, () -> s[0] = app.api().createFromTemplate(name))) {
            Ui.info(this, "Prototype", "Cloned template '" + name + "' into " + s[0].getId() + " (new tracking " + s[0].getTrackingNumber() + ").");
            app.openShipment(s[0]);
        }
    }

    @Override
    public void refresh() {
        Object prevS = sender.getSelectedItem();
        Object prevR = recipient.getSelectedItem();
        sender.removeAllItems();
        recipient.removeAllItems();
        Address def = null;
        for (Address a : app.api().getAddressBook()) {
            sender.addItem(a);
            recipient.addItem(a);
            if (a.isDefaultSender()) def = a;
        }
        if (prevS != null) sender.setSelectedItem(prevS);
        else if (def != null) sender.setSelectedItem(def);
        if (prevR != null) recipient.setSelectedItem(prevR);
        else if (recipient.getItemCount() > 2) recipient.setSelectedIndex(2);
        templates.removeAllItems();
        for (String t : app.api().getTemplateNames()) templates.addItem(t);
    }
}
