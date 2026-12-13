package com.parcelhub.ui;

import com.parcelhub.carrier.ServiceLevel;
import com.parcelhub.model.CityDirectory;
import com.parcelhub.model.Permission;
import com.parcelhub.quote.BestValueStrategy;
import com.parcelhub.quote.CheapestFirstStrategy;
import com.parcelhub.quote.FastestFirstStrategy;
import com.parcelhub.quote.OptionalServices;
import com.parcelhub.quote.Quote;
import com.parcelhub.quote.QuoteSelectionStrategy;
import com.parcelhub.quote.ShippingRequest;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;
import java.util.Locale;

/** Quick quote comparison across every courier (Abstract Factory + Decorator + Strategy). */
public class RatesPanel extends JPanel implements Refreshable {
    private final MainFrame app;
    private final JComboBox<String> origin = new JComboBox<>(CityDirectory.cities().toArray(new String[0]));
    private final JComboBox<String> destination = new JComboBox<>(CityDirectory.cities().toArray(new String[0]));
    private final JTextField weight = new JTextField("2.5");
    private final JTextField length = new JTextField("40");
    private final JTextField width = new JTextField("30");
    private final JTextField height = new JTextField("20");
    private final JTextField value = new JTextField("1500");
    private final JComboBox<Object> level = new JComboBox<>();
    private final JComboBox<QuoteSelectionStrategy> strategy = new JComboBox<>(new QuoteSelectionStrategy[]{
            new BestValueStrategy(), new CheapestFirstStrategy(), new FastestFirstStrategy()});
    private final JCheckBox insurance = new JCheckBox("Insurance");
    private final JCheckBox signature = new JCheckBox("Signature");
    private final JCheckBox fragile = new JCheckBox("Fragile handling");
    private final JCheckBox saturday = new JCheckBox("Saturday delivery");
    private final QuotePicker picker = new QuotePicker();

    public RatesPanel(MainFrame app) {
        this.app = app;
        setLayout(new BorderLayout());
        destination.setSelectedItem("Alexandria");
        level.addItem("Any service level");
        for (ServiceLevel l : ServiceLevel.values()) level.addItem(l);
        for (JCheckBox c : new JCheckBox[]{insurance, signature, fragile, saturday}) c.setOpaque(false);

        JPanel dims = new JPanel(new GridLayout(1, 3, 6, 0));
        dims.setOpaque(false);
        dims.add(length);
        dims.add(width);
        dims.add(height);
        JPanel opts = new JPanel(new GridLayout(2, 2));
        opts.setOpaque(false);
        opts.add(insurance);
        opts.add(signature);
        opts.add(fragile);
        opts.add(saturday);

        FlatButton compare = FlatButton.primary("Compare couriers");
        compare.addActionListener(e -> compare());
        strategy.addActionListener(e -> {
            if (picker.getSelected() != null) compare();
        });
        FlatButton ship = FlatButton.secondary("Create a shipment...");
        ship.addActionListener(e -> app.navigate("new"));
        ship.setVisible(app.api().getCurrentUser().can(Permission.CREATE_SHIPMENT));

        JPanel form = new Ui.Form().add("From city", origin).add("To city", destination).add("Weight (kg)", weight)
                .add("L x W x H (cm)", dims).add("Declared value (EGP)", value).add("Service level", level)
                .add("Rank by (Strategy)", strategy).full(opts).full(Ui.buttons(compare, ship)).build();
        JPanel formCard = Theme.card("Parcel & route", "Optional services are added as Decorators", form);
        formCard.setPreferredSize(new Dimension(390, 10));

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);
        body.add(formCard, BorderLayout.WEST);
        body.add(Theme.card("Courier offers", "Each courier prices with its own RateCalculator from its Abstract Factory", picker),
                BorderLayout.CENTER);
        add(Ui.page("Compare rates", "Quotes from FastEx, SwiftPost and EcoShip for the same parcel", body));
    }

    private void compare() {
        Ui.attempt(this, () -> {
            ShippingRequest req = new ShippingRequest((String) origin.getSelectedItem(), (String) destination.getSelectedItem(),
                    positive(weight, "Weight"), positive(length, "Length") * positive(width, "Width") * positive(height, "Height"),
                    num(value, "Declared value"), level.getSelectedItem() instanceof ServiceLevel ? (ServiceLevel) level.getSelectedItem() : null,
                    new OptionalServices(insurance.isSelected(), signature.isSelected(), fragile.isSelected(), saturday.isSelected()));
            QuoteSelectionStrategy st = (QuoteSelectionStrategy) strategy.getSelectedItem();
            List<Quote> quotes = app.api().compareRates(req, st);
            picker.setQuotes(quotes, app.api().getLastSkippedServices(), st.getName());
        });
    }

    /** Parses a non-negative number (0 allowed, e.g. declared value). Rejects NaN / Infinity. */
    static double num(JTextField f, String name) {
        double v = parse(f, name, "zero or a positive number");
        if (v < 0) throw new IllegalArgumentException(name + " must be zero or a positive number.");
        return v;
    }

    /** Parses a strictly positive number (weights, dimensions, amounts). Rejects 0, NaN and Infinity. */
    static double positive(JTextField f, String name) {
        double v = parse(f, name, "a number greater than zero");
        if (v <= 0) throw new IllegalArgumentException(name + " must be a number greater than zero.");
        return v;
    }

    private static double parse(JTextField f, String name, String expected) {
        try {
            double v = Double.parseDouble(f.getText().trim().replace(',', '.'));
            if (Double.isNaN(v) || Double.isInfinite(v)) throw new NumberFormatException();
            return v;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(name + " must be " + expected + ".");
        }
    }

    static String fmt(double v) {
        return String.format(Locale.ENGLISH, "%.2f", v);
    }

    private boolean loaded;

    @Override
    public void refresh() {
        if (!loaded) {
            loaded = true;
            compare();
        }
    }
}
