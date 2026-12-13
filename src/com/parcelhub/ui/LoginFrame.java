package com.parcelhub.ui;

import com.parcelhub.model.Role;
import com.parcelhub.model.User;
import com.parcelhub.platform.AuthService;
import com.parcelhub.platform.SecuredShippingPlatformProxy;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;

/** Sign-in screen with self-registration and one-click demo accounts. */
public class LoginFrame extends JFrame {
    private final AuthService auth = new AuthService();
    private final JTextField username = new JTextField(18);
    private final JPasswordField password = new JPasswordField(18);

    public LoginFrame() {
        super("ParcelHub - Multi-Carrier Shipping & Returns");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(980, 620);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new GridLayout(1, 2));
        root.add(new BrandPanel());
        root.add(formSide());
        setContentPane(root);
        getRootPane().setDefaultButton(null);
    }

    private JPanel formSide() {
        JPanel side = new JPanel(new GridBagLayout());
        side.setBackground(Theme.BG);

        FlatButton login = FlatButton.primary("Sign in");
        FlatButton register = FlatButton.secondary("Create account");
        login.addActionListener(e -> doLogin());
        password.addActionListener(e -> doLogin());
        register.addActionListener(e -> register());

        DefaultTableModel demo = Theme.model("Username", "Password", "Role");
        demo.addRow(new Object[]{"merchant", "merchant123", "Merchant (Nile Gadgets)"});
        demo.addRow(new Object[]{"dispatch", "dispatch123", "Dispatch staff"});
        demo.addRow(new Object[]{"customer", "customer123", "Customer (Omar)"});
        demo.addRow(new Object[]{"customer2", "customer456", "Customer (Laila)"});
        demo.addRow(new Object[]{"merchant2", "merchant456", "Merchant (Cotton & Co.)"});
        demo.addRow(new Object[]{"admin", "admin1234", "Administrator"});
        JTable demoTable = Theme.table(demo);
        demoTable.setAutoCreateRowSorter(false);
        demoTable.getSelectionModel().addListSelectionListener(e -> {
            int r = demoTable.getSelectedRow();
            if (r >= 0) {
                username.setText((String) demo.getValueAt(r, 0));
                password.setText((String) demo.getValueAt(r, 1));
            }
        });
        demoTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) doLogin();
            }
        });
        javax.swing.JScrollPane demoScroll = Theme.scroll(demoTable);
        demoScroll.setPreferredSize(new Dimension(380, 200));

        JPanel form = new Ui.Form()
                .full(Theme.h1("Welcome back"))
                .full(Theme.muted("Sign in to compare couriers, ship parcels and manage returns."))
                .add("Username", username)
                .add("Password", password)
                .full(Ui.buttons(login, register))
                .full(Theme.muted("Demo accounts - click to fill, double-click to sign in:"))
                .full(demoScroll)
                .build();
        JPanel card = Theme.card(null, null, form);
        card.setPreferredSize(new Dimension(430, 520));
        side.add(card);
        return side;
    }

    private void doLogin() {
        try {
            User u = auth.login(username.getText(), new String(password.getPassword()));
            MainFrame main = new MainFrame(new SecuredShippingPlatformProxy(u));
            main.setVisible(true);
            dispose();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Sign in failed", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void register() {
        JComboBox<Role> role = new JComboBox<>(new Role[]{Role.MERCHANT, Role.CUSTOMER});
        JTextField user = new JTextField();
        JPasswordField pw = new JPasswordField();
        JTextField name = new JTextField();
        JTextField email = new JTextField();
        JTextField phone = new JTextField("010");
        JTextField company = new JTextField();
        JPanel form = new Ui.Form().add("Account type", role).add("Username", user).add("Password (8+ chars)", pw)
                .add("Full name", name).add("E-mail", email).add("Mobile", phone).add("Company (merchants)", company).build();
        form.setPreferredSize(new Dimension(420, 260));
        if (JOptionPane.showConfirmDialog(this, form, "Create account", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
                == JOptionPane.OK_OPTION) {
            Ui.attempt(this, () -> {
                User u = auth.registerSelf((Role) role.getSelectedItem(), user.getText(), new String(pw.getPassword()),
                        name.getText(), email.getText().trim(), phone.getText().trim(), company.getText().trim());
                username.setText(u.getUsername());
                password.setText(new String(pw.getPassword()));
                Ui.info(this, "Account created", "Welcome, " + u.getFullName() + "! You can sign in now.");
            });
        }
    }

    /** Left side: brand artwork drawn in code. */
    private static class BrandPanel extends JPanel {
        BrandPanel() {
            setLayout(new BorderLayout());
            setBorder(BorderFactory.createEmptyBorder(48, 44, 40, 44));
            JLabel title = new JLabel("<html><span style='font-size:30pt;color:white'><b>Parcel</b></span>"
                    + "<span style='font-size:30pt;color:#F59E0B'><b>Hub</b></span></html>");
            JLabel tag = new JLabel("<html><div style='color:#CBD5E1;font-size:13pt;width:330px'>"
                    + "One workspace for every courier.<br>Compare rates, book pickups, track parcels and handle "
                    + "returns across FastEx, SwiftPost and EcoShip.</div></html>");
            JPanel top = new JPanel(new BorderLayout(0, 14));
            top.setOpaque(false);
            top.add(title, BorderLayout.NORTH);
            top.add(tag, BorderLayout.CENTER);
            add(top, BorderLayout.NORTH);
            JLabel foot = new JLabel("<html><span style='color:#94A3B8'>Design Patterns Project 2026 &middot; "
                    + "simulated couriers, no real shipments</span></html>");
            foot.setFont(Theme.SMALL);
            add(foot, BorderLayout.SOUTH);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, new Color(0x0F1B2D), getWidth(), getHeight(), new Color(0x1E3A5F)));
            g2.fillRect(0, 0, getWidth(), getHeight());
            // route line connecting three courier "hubs"
            int y = getHeight() - 190;
            int[][] hubs = {{70, y + 40}, {230, y - 30}, {400, y + 20}};
            String[] names = {"FastEx", "SwiftPost", "EcoShip"};
            Color[] colors = {new Color(0x8E44AD), new Color(0xE53935), new Color(0x43A047)};
            g2.setStroke(new java.awt.BasicStroke(2f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND,
                    1f, new float[]{6f, 7f}, 0f));
            g2.setColor(new Color(255, 255, 255, 90));
            g2.drawLine(hubs[0][0], hubs[0][1], hubs[1][0], hubs[1][1]);
            g2.drawLine(hubs[1][0], hubs[1][1], hubs[2][0], hubs[2][1]);
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            for (int i = 0; i < 3; i++) {
                g2.setColor(new Color(colors[i].getRed(), colors[i].getGreen(), colors[i].getBlue(), 70));
                g2.fillOval(hubs[i][0] - 22, hubs[i][1] - 22, 44, 44);
                g2.setColor(colors[i]);
                g2.fillOval(hubs[i][0] - 11, hubs[i][1] - 11, 22, 22);
                g2.setColor(Color.WHITE);
                g2.drawString(names[i], hubs[i][0] - g2.getFontMetrics().stringWidth(names[i]) / 2, hubs[i][1] + 38);
            }
            // a parcel box
            g2.setColor(Theme.ACCENT);
            g2.fillRoundRect(hubs[1][0] - 16, hubs[1][1] - 70, 32, 26, 6, 6);
            g2.setColor(new Color(0x92400E));
            g2.drawLine(hubs[1][0], hubs[1][1] - 70, hubs[1][0], hubs[1][1] - 44);
            g2.dispose();
        }
    }
}
