package com.parcelhub.ui;

import com.parcelhub.shipment.Shipment;

import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Frame;

/** Label preview: the same label (Bridge abstraction) rendered by any of the renderer implementations. */
public class LabelDialog extends JDialog {
    private final MainFrame app;
    private final Shipment shipment;
    private final JScrollPane view = new JScrollPane();
    private final JComboBox<String> format = new JComboBox<>(new String[]{"Courier default", "HTML", "Text", "ZPL"});
    private boolean ok;

    public LabelDialog(MainFrame app, Shipment shipment) {
        super((Frame) app, "Label " + shipment.getTrackingNumber(), true);
        this.app = app;
        this.shipment = shipment;
        setSize(620, 640);
        setLocationRelativeTo(app);
        FlatButton close = FlatButton.secondary("Close");
        close.addActionListener(e -> dispose());
        format.setPrototypeDisplayValue("Courier default   ");
        format.addActionListener(e -> render());
        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(Theme.pad(8, 12));
        top.add(Ui.buttons(Theme.muted("Renderer (Bridge implementor):"), format), BorderLayout.WEST);
        top.add(close, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);
        add(view, BorderLayout.CENTER);
        ok = render();
    }

    private boolean render() {
        final String[] out = new String[1];
        if (!Ui.attempt(app, () -> out[0] = app.api().renderLabel(shipment, (String) format.getSelectedItem()))) {
            return false;
        }
        Component c;
        if (out[0].startsWith("<html>")) {
            JEditorPane pane = new JEditorPane("text/html", out[0]);
            pane.setEditable(false);
            c = pane;
        } else {
            JTextArea area = new JTextArea(out[0]);
            area.setEditable(false);
            area.setFont(Theme.MONO);
            area.setBorder(Theme.pad(10, 12));
            c = area;
        }
        view.setViewportView(c);
        return true;
    }

    public static void open(MainFrame app, Shipment s) {
        LabelDialog d = new LabelDialog(app, s);
        if (d.ok) d.setVisible(true);
        else d.dispose();
    }
}
