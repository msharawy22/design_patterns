package com.parcelhub.ui;

import com.parcelhub.core.Fmt;
import com.parcelhub.model.Permission;
import com.parcelhub.model.User;
import com.parcelhub.platform.ShippingPlatform;
import com.parcelhub.shipment.Shipment;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;

/** Application shell: sidebar navigation (filtered by role), header and screen area. */
public class MainFrame extends JFrame {
    private final ShippingPlatform api;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, JComponent> screens = new LinkedHashMap<>();
    private final Map<String, JLabel> navItems = new LinkedHashMap<>();
    private final JLabel clock = new JLabel();
    private String current;

    private ShipmentsPanel shipmentsPanel;
    private TrackingPanel trackingPanel;
    private NewShipmentPanel newShipmentPanel;
    private ReturnsClaimsPanel returnsPanel;

    public MainFrame(ShippingPlatform api) {
        super("ParcelHub - " + api.getCurrentUser().getFullName() + " (" + api.getCurrentUser().getRole() + ")");
        this.api = api;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        // never open larger than the usable screen (e.g. 1366x728 laptops), otherwise the bottom buttons are off-screen
        java.awt.Rectangle screen = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1360, screen.width), Math.min(840, screen.height));
        setMinimumSize(new Dimension(Math.min(1150, screen.width), Math.min(700, screen.height)));
        setLocationRelativeTo(null);

        User u = api.getCurrentUser();
        register("dashboard", "Dashboard", new DashboardPanel(this));
        if (u.can(Permission.MANAGE_ADDRESSES)) register("addresses", "Address book", new AddressBookPanel(this));
        if (u.can(Permission.COMPARE_RATES)) register("rates", "Compare rates", new RatesPanel(this));
        if (u.can(Permission.CREATE_SHIPMENT)) {
            newShipmentPanel = new NewShipmentPanel(this);
            register("new", "New shipment", newShipmentPanel);
        }
        shipmentsPanel = new ShipmentsPanel(this);
        register("shipments", u.can(Permission.CREATE_SHIPMENT) || u.can(Permission.VIEW_ALL_SHIPMENTS) ? "Shipments" : "My deliveries", shipmentsPanel);
        if (u.can(Permission.REQUEST_PICKUP) || u.can(Permission.MANAGE_PICKUPS)) {
            register("pickups", u.can(Permission.MANAGE_PICKUPS) ? "Pickups & dispatch" : "Pickups", new PickupsPanel(this));
        }
        trackingPanel = new TrackingPanel(this);
        register("tracking", "Tracking", trackingPanel);
        returnsPanel = new ReturnsClaimsPanel(this);
        register("returns", "Returns & claims", returnsPanel);
        if (u.can(Permission.VIEW_REPORTS)) register("reports", "Reports", new ReportsPanel(this));
        if (u.can(Permission.MANAGE_USERS)) register("admin", "Users & audit", new AdminPanel(this));
        register("inbox", "Notifications", new InboxPanel(this));

        JPanel root = new JPanel(new BorderLayout());
        root.add(sidebar(), BorderLayout.WEST);
        JPanel right = new JPanel(new BorderLayout());
        right.add(header(), BorderLayout.NORTH);
        content.setBackground(Theme.BG);
        right.add(content, BorderLayout.CENTER);
        root.add(right, BorderLayout.CENTER);
        setContentPane(root);
        navigate("dashboard");
    }

    private void register(String key, String title, JComponent panel) {
        screens.put(key, panel);
        content.add(panel, key);
        JLabel item = new JLabel(title);
        item.setFont(Theme.BOLD.deriveFont(13.5f));
        item.setForeground(new Color(0xCBD5E1));
        item.setOpaque(true);
        item.setBackground(Theme.SIDEBAR);
        item.setBorder(BorderFactory.createEmptyBorder(10, 22, 10, 10));
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        item.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                navigate(key);
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                if (!key.equals(current)) item.setBackground(Theme.SIDEBAR_HOVER);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!key.equals(current)) item.setBackground(Theme.SIDEBAR);
            }
        });
        navItems.put(key, item);
    }

    private JComponent sidebar() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(Theme.SIDEBAR);
        side.setPreferredSize(new Dimension(220, 10));
        JLabel logo = new JLabel("<html><span style='font-size:19pt;color:white'><b>Parcel</b></span>"
                + "<span style='font-size:19pt;color:#F59E0B'><b>Hub</b></span></html>");
        logo.setBorder(BorderFactory.createEmptyBorder(22, 22, 4, 10));
        side.add(logo);
        JLabel sub = new JLabel("Multi-carrier shipping");
        sub.setForeground(new Color(0x94A3B8));
        sub.setFont(Theme.SMALL);
        sub.setBorder(BorderFactory.createEmptyBorder(0, 22, 18, 10));
        side.add(sub);
        for (JLabel item : navItems.values()) side.add(item);
        side.add(Box.createVerticalGlue());
        JLabel couriers = new JLabel("<html><span style='color:#8E44AD'>&#9679;</span> FastEx &nbsp;"
                + "<span style='color:#E53935'>&#9679;</span> SwiftPost<br><span style='color:#43A047'>&#9679;</span> EcoShip</html>");
        couriers.setForeground(new Color(0x94A3B8));
        couriers.setFont(Theme.SMALL);
        couriers.setBorder(BorderFactory.createEmptyBorder(10, 22, 18, 10));
        side.add(couriers);
        return side;
    }

    private JComponent header() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(10, 22, 10, 18)));
        clock.setForeground(Theme.MUTED);
        bar.add(clock, BorderLayout.WEST);

        User u = api.getCurrentUser();
        JLabel who = new JLabel("<html><b>" + u.getFullName() + "</b> &nbsp;<span style='color:#2563EB'>" + u.getRole()
                + "</span> &nbsp;<span style='color:#6B7280'>notified by " + u.getPreferredChannelName() + "</span></html>");
        who.setFont(Theme.BASE.deriveFont(Font.PLAIN, 13f));
        FlatButton pw = FlatButton.secondary("Change password");
        FlatButton out = FlatButton.secondary("Sign out");
        pw.addActionListener(e -> changePassword());
        out.addActionListener(e -> {
            dispose();
            new LoginFrame().setVisible(true);
        });
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        right.add(who);
        right.add(pw);
        right.add(out);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void changePassword() {
        JPasswordField oldPw = new JPasswordField(16);
        JPasswordField newPw = new JPasswordField(16);
        JPanel form = new Ui.Form().add("Current password", oldPw).add("New password (8+ chars)", newPw).build();
        if (JOptionPane.showConfirmDialog(this, form, "Change password", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
                == JOptionPane.OK_OPTION) {
            if (Ui.attempt(this, () -> api.changeOwnPassword(new String(oldPw.getPassword()), new String(newPw.getPassword())))) {
                Ui.info(this, "Password", "Password changed.");
            }
        }
    }

    public void navigate(String key) {
        if (!screens.containsKey(key)) return;
        if (current != null && navItems.containsKey(current)) {
            navItems.get(current).setBackground(Theme.SIDEBAR);
            navItems.get(current).setForeground(new Color(0xCBD5E1));
        }
        current = key;
        JLabel item = navItems.get(key);
        item.setBackground(Theme.SIDEBAR_ACTIVE);
        item.setForeground(Color.WHITE);
        JComponent screen = screens.get(key);
        if (screen instanceof Refreshable) ((Refreshable) screen).refresh();
        cards.show(content, key);
        clock.setText("Simulated clock: " + Fmt.dateTime(api.getNow()) + "  (" + api.getNow().getDayOfWeek().toString().charAt(0)
                + api.getNow().getDayOfWeek().toString().substring(1).toLowerCase() + ")");
    }

    public ShippingPlatform api() {
        return api;
    }

    public void openTracking(Shipment s) {
        navigate("tracking");
        trackingPanel.select(s);
    }

    public void openShipment(Shipment s) {
        navigate("shipments");
        shipmentsPanel.select(s);
    }

    public void openReturns(Shipment s, boolean claim) {
        navigate("returns");
        returnsPanel.preselect(s, claim);
    }

    public NewShipmentPanel newShipmentPanel() {
        return newShipmentPanel;
    }
}
