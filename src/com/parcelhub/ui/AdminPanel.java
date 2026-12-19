package com.parcelhub.ui;

import com.parcelhub.core.Fmt;
import com.parcelhub.model.Role;
import com.parcelhub.model.User;
import com.parcelhub.pickup.AuditEntry;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/** Administrator screen: user accounts, roles, activation and the full audit log. */
public class AdminPanel extends JPanel implements Refreshable {
    private final MainFrame app;
    private final DefaultTableModel userModel = Theme.model("Username", "Name", "Role", "E-mail", "Mobile", "Notified by", "Status");
    private final JTable userTable = Theme.table(userModel);
    private final List<User> users = new ArrayList<>();
    private final DefaultTableModel auditModel = Theme.model("Time", "User", "Action", "Result");

    private final JComboBox<Role> role = new JComboBox<>(Role.values());
    private final JTextField username = new JTextField();
    private final JPasswordField password = new JPasswordField();
    private final JTextField name = new JTextField();
    private final JTextField email = new JTextField();
    private final JTextField phone = new JTextField("010");
    private final JTextField company = new JTextField();

    public AdminPanel(MainFrame app) {
        this.app = app;
        setLayout(new BorderLayout());
        FlatButton create = FlatButton.primary("Create account");
        create.addActionListener(e -> create());
        FlatButton toggle = FlatButton.secondary("Activate / deactivate");
        toggle.addActionListener(e -> {
            int r = Ui.selectedRow(userTable);
            if (r < 0) return;
            User u = users.get(r);
            Ui.attempt(this, () -> app.api().setUserActive(u, !u.isActive()));
            refresh();
        });
        JPanel form = new Ui.Form().add("Role", role).add("Username", username).add("Password", password).add("Full name", name)
                .add("E-mail", email).add("Mobile", phone).add("Company", company).full(Ui.buttons(create)).build();
        JPanel formCard = Theme.card("New account", "Admins can create any role", form);
        formCard.setPreferredSize(new Dimension(360, 10));

        JPanel usersCard = new JPanel(new BorderLayout(0, 8));
        usersCard.setOpaque(false);
        usersCard.add(Theme.scroll(userTable), BorderLayout.CENTER);
        usersCard.add(Ui.buttons(toggle), BorderLayout.SOUTH);
        JPanel top = new JPanel(new BorderLayout(14, 0));
        top.setOpaque(false);
        top.add(Theme.card("Accounts & roles", "Each role's notification channel comes from its Factory Method", usersCard), BorderLayout.CENTER);
        top.add(formCard, BorderLayout.EAST);

        JTable audit = Theme.table(auditModel);
        audit.getColumnModel().getColumn(2).setPreferredWidth(560);
        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(top, BorderLayout.NORTH);
        body.add(Theme.card("Audit log", "Logins, shipments, dispatch commands and denied access attempts", Theme.scroll(audit)), BorderLayout.CENTER);
        add(Ui.page("Users & audit", "Manage accounts and inspect every recorded action", Ui.fitOrScroll(body)));
    }

    private void create() {
        if (Ui.attempt(this, () -> app.api().registerUser((Role) role.getSelectedItem(), username.getText(),
                new String(password.getPassword()), name.getText(), email.getText().trim(), phone.getText().trim(), company.getText().trim()))) {
            username.setText("");
            password.setText("");
            name.setText("");
            email.setText("");
            company.setText("");
            refresh();
        }
    }

    @Override
    public void refresh() {
        users.clear();
        userModel.setRowCount(0);
        for (User u : app.api().listUsers()) {
            users.add(u);
            userModel.addRow(new Object[]{u.getUsername(), u.getFullName(), u.getRole().toString(), u.getEmail(), u.getPhone(),
                    u.getPreferredChannelName(), u.isActive() ? "Active" : "Inactive"});
        }
        auditModel.setRowCount(0);
        for (AuditEntry a : app.api().getAuditLog()) {
            auditModel.addRow(new Object[]{Fmt.dateTime(a.getTime()), a.getActor(), a.getAction(), a.getResult()});
        }
    }
}