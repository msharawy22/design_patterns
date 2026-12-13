package com.parcelhub.ui;

import com.parcelhub.core.Fmt;
import com.parcelhub.notify.Notification;

import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;

/** The signed-in user's notifications (produced by the Observer notifiers). */
public class InboxPanel extends JPanel implements Refreshable {
    private final MainFrame app;
    private final DefaultTableModel model = Theme.model("Time", "Channel", "Sent to", "Subject", "Message");

    public InboxPanel(MainFrame app) {
        this.app = app;
        setLayout(new BorderLayout());
        JTable t = Theme.table(model);
        t.getColumnModel().getColumn(3).setPreferredWidth(260);
        t.getColumnModel().getColumn(4).setPreferredWidth(420);
        add(Ui.page("Notifications", "Messages sent to you through your preferred channel ("
                + app.api().getCurrentUser().getPreferredChannelName() + ")", Theme.card(null, null, Theme.scroll(t))));
    }

    @Override
    public void refresh() {
        model.setRowCount(0);
        for (Notification n : app.api().getMyNotifications()) {
            model.addRow(new Object[]{Fmt.dateTime(n.getTime()), n.getChannel(), n.getContact(), n.getSubject(), n.getBody()});
        }
    }
}
