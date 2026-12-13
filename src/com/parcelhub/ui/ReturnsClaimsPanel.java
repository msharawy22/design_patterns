package com.parcelhub.ui;

import com.parcelhub.claims.Claim;
import com.parcelhub.claims.ClaimStatus;
import com.parcelhub.claims.ClaimType;
import com.parcelhub.core.Fmt;
import com.parcelhub.model.Permission;
import com.parcelhub.model.User;
import com.parcelhub.returns.ItemCondition;
import com.parcelhub.returns.ReturnReason;
import com.parcelhub.returns.ReturnRequest;
import com.parcelhub.returns.ReturnStatus;
import com.parcelhub.shipment.Shipment;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

/** Returns (eligibility chain + Prototype return shipment) and claims (approval chain). */
public class ReturnsClaimsPanel extends JPanel implements Refreshable {
    private final MainFrame app;
    private final JTabbedPane tabs = new JTabbedPane();

    private final JComboBox<Shipment> returnShipment = new JComboBox<>();
    private final JComboBox<ReturnReason> reason = new JComboBox<>(ReturnReason.values());
    private final JComboBox<ItemCondition> condition = new JComboBox<>(ItemCondition.values());
    private final JTextField comment = new JTextField();
    private final DefaultTableModel returnModel = Theme.model("RMA", "Shipment", "Reason", "Condition", "Status", "Postage paid by",
            "Return tracking", "Requested by", "Requested");
    private final JTable returnTable = Theme.table(returnModel);
    private final List<ReturnRequest> returns = new ArrayList<>();
    private final JTextArea returnTrail = trailArea();

    private final JComboBox<Shipment> claimShipment = new JComboBox<>();
    private final JComboBox<ClaimType> claimType = new JComboBox<>(ClaimType.values());
    private final JTextField amount = new JTextField("500");
    private final JTextField description = new JTextField();
    private final DefaultTableModel claimModel = Theme.model("Claim", "Shipment", "Type", "Claimed", "Payable", "Status",
            "Assigned to", "Decided by", "Filed by");
    private final JTable claimTable = Theme.table(claimModel);
    private final List<Claim> claims = new ArrayList<>();
    private final JTextArea claimTrail = trailArea();

    public ReturnsClaimsPanel(MainFrame app) {
        this.app = app;
        setLayout(new BorderLayout());
        User u = app.api().getCurrentUser();
        DefaultListCellRenderer shipRenderer = new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel, boolean focus) {
                super.getListCellRendererComponent(list, value, index, sel, focus);
                if (value instanceof Shipment) {
                    Shipment s = (Shipment) value;
                    setText(s.getId() + "  " + s.getReference() + "  to " + s.getRecipient().getContactName() + "  [" + s.getStateName() + "]");
                }
                return this;
            }
        };
        returnShipment.setRenderer(shipRenderer);
        claimShipment.setRenderer(shipRenderer);

        // ---------------- returns tab
        FlatButton submitReturn = FlatButton.primary("Submit return request");
        submitReturn.addActionListener(e -> submitReturn());
        FlatButton returnLabel = FlatButton.secondary("Return label");
        FlatButton trackReturn = FlatButton.secondary("Track return parcel");
        returnLabel.addActionListener(e -> withReturn(r -> LabelDialog.open(app, r.getReturnShipment())));
        trackReturn.addActionListener(e -> withReturn(r -> app.openTracking(r.getReturnShipment())));
        returnTable.getSelectionModel().addListSelectionListener(e -> {
            int r = Ui.selectedRow(returnTable);
            if (r >= 0) {
                returnTrail.setText(trail(returns.get(r)));
                returnTrail.setCaretPosition(0);
            }
        });
        JPanel returnForm = twoColumns(
                new Ui.Form().add("Delivered shipment", returnShipment).add("Reason", reason).build(),
                new Ui.Form().add("Item condition", condition).add("Comment (required for damage, 10+ chars)", comment).build(),
                Ui.buttons(submitReturn, Theme.muted("<html>Rules checked in order (Chain of Responsibility): delivered &rarr; no duplicate &rarr; "
                        + "14/30-day window &rarr; returnable category &rarr; condition &rarr; authorization.</html>")));
        JPanel returnList = new JPanel(new BorderLayout(0, 8));
        returnList.setOpaque(false);
        JSplitPane rs = new JSplitPane(JSplitPane.VERTICAL_SPLIT, Theme.scroll(returnTable), Theme.scroll(returnTrail));
        rs.setResizeWeight(0.62);
        rs.setBorder(null);
        returnList.add(rs, BorderLayout.CENTER);
        returnList.add(Ui.buttons(returnLabel, trackReturn), BorderLayout.SOUTH);
        Theme.widths(returnTable, 75, 120, 120, 120, 85, 80, 170, 80, 0);
        JPanel returnsTab = new JPanel(new BorderLayout(0, 14));
        returnsTab.setOpaque(false);
        returnsTab.setBorder(Theme.pad(12, 0));
        if (u.can(Permission.START_RETURN)) returnsTab.add(Theme.card("Start a return", null, returnForm), BorderLayout.NORTH);
        returnsTab.add(Theme.card("Return requests", "Approved returns get a cloned return shipment (Prototype) and a return label; "
                + "select a row to see the chain's decision trail", returnList), BorderLayout.CENTER);

        // ---------------- claims tab
        FlatButton submitClaim = FlatButton.primary("File claim");
        submitClaim.addActionListener(e -> submitClaim());
        FlatButton approve = FlatButton.primary("Approve");
        FlatButton reject = FlatButton.danger("Reject");
        approve.addActionListener(e -> decide(true));
        reject.addActionListener(e -> decide(false));
        boolean reviewer = u.can(Permission.REVIEW_CLAIMS_SUPERVISOR) || u.can(Permission.REVIEW_CLAIMS_ADMIN);
        approve.setVisible(reviewer);
        reject.setVisible(reviewer);
        claimTable.getSelectionModel().addListSelectionListener(e -> {
            int r = Ui.selectedRow(claimTable);
            if (r >= 0) {
                claimTrail.setText(trail(claims.get(r)));
                claimTrail.setCaretPosition(0);
            }
        });
        JPanel claimForm = twoColumns(
                new Ui.Form().add("Shipment", claimShipment).add("Claim type", claimType).build(),
                new Ui.Form().add("Amount (EGP)", amount).add("Description", description).build(),
                Ui.buttons(submitClaim, Theme.muted("<html>Eligibility &rarr; liability cap &rarr; auto-approve &le; 500 &rarr; "
                        + "dispatch supervisor &le; 3,000 &rarr; administrator.</html>")));
        JPanel claimList = new JPanel(new BorderLayout(0, 8));
        claimList.setOpaque(false);
        JSplitPane cs = new JSplitPane(JSplitPane.VERTICAL_SPLIT, Theme.scroll(claimTable), Theme.scroll(claimTrail));
        cs.setResizeWeight(0.62);
        cs.setBorder(null);
        claimList.add(cs, BorderLayout.CENTER);
        claimList.add(Ui.buttons(approve, reject), BorderLayout.SOUTH);
        Theme.widths(claimTable, 75, 120, 150, 85, 85, 105, 100, 75, 70);
        JPanel claimsTab = new JPanel(new BorderLayout(0, 14));
        claimsTab.setOpaque(false);
        claimsTab.setBorder(Theme.pad(12, 0));
        if (u.can(Permission.FILE_CLAIM)) claimsTab.add(Theme.card("File a claim", null, claimForm), BorderLayout.NORTH);
        claimsTab.add(Theme.card("Claims", reviewer ? "Claims routed to your role can be approved or rejected here"
                : "Select a claim to see how the chain handled it", claimList), BorderLayout.CENTER);

        tabs.addTab("Returns", returnsTab);
        tabs.addTab("Claims", claimsTab);
        add(Ui.page("Returns & claims", "Start returns, verify eligibility and process damaged, lost or late claims", tabs));
    }

    private static JPanel twoColumns(JPanel left, JPanel right, JPanel bottom) {
        JPanel grid = new JPanel(new java.awt.GridLayout(1, 2, 24, 0));
        grid.setOpaque(false);
        grid.add(left);
        grid.add(right);
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.add(grid, BorderLayout.CENTER);
        p.add(bottom, BorderLayout.SOUTH);
        return p;
    }

    private static JTextArea trailArea() {
        JTextArea a = new JTextArea();
        a.setEditable(false);
        a.setFont(Theme.MONO);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setBorder(Theme.pad(8, 10));
        return a;
    }

    private interface ReturnAction {
        void run(ReturnRequest r);
    }

    private void withReturn(ReturnAction a) {
        int r = Ui.selectedRow(returnTable);
        if (r < 0 || returns.get(r).getReturnShipment() == null) {
            Ui.info(this, "Returns", "Select an approved return first.");
            return;
        }
        a.run(returns.get(r));
    }

    private void submitReturn() {
        Shipment s = (Shipment) returnShipment.getSelectedItem();
        if (s == null) return;
        // Missing input is a form error, not an eligibility decision: catch it before a (rejected) RMA is created
        if (reason.getSelectedItem() == ReturnReason.DAMAGED_ON_ARRIVAL && comment.getText().trim().length() < 10) {
            Ui.info(this, "Describe the damage", "For 'Arrived damaged' returns, please describe the damage in the Comment box "
                    + "(at least 10 characters), then submit again.");
            comment.requestFocusInWindow();
            return;
        }
        // An identical request to one that was already rejected would only be rejected again
        for (ReturnRequest old : returns) {
            if (old.getOriginal() == s && old.getStatus() == ReturnStatus.REJECTED && old.getReason() == reason.getSelectedItem()
                    && old.getCondition() == condition.getSelectedItem() && old.getComment().trim().equals(comment.getText().trim())) {
                Ui.info(this, "Already rejected", old.getId() + " with the same details was already rejected:\n"
                        + verdict(old).replace("RESULT: REJECTED - ", "") + "\n\nChange the details that caused the rejection and try again.");
                return;
            }
        }
        final ReturnRequest[] r = new ReturnRequest[1];
        if (Ui.attempt(this, () -> r[0] = app.api().startReturn(s, (ReturnReason) reason.getSelectedItem(),
                (ItemCondition) condition.getSelectedItem(), comment.getText()))) {
            refresh();
            Ui.info(this, "Return " + r[0].getId() + ": " + r[0].getStatus(), trail(r[0]));
            if (r[0].getStatus() != ReturnStatus.REJECTED) comment.setText("");   // keep the text so a rejected request can be corrected
        }
    }

    private void submitClaim() {
        Shipment s = (Shipment) claimShipment.getSelectedItem();
        if (s == null) return;
        final Claim[] c = new Claim[1];
        if (Ui.attempt(this, () -> c[0] = app.api().fileClaim(s, (ClaimType) claimType.getSelectedItem(),
                RatesPanel.positive(amount, "Amount"), description.getText()))) {
            refresh();
            Ui.info(this, "Claim " + c[0].getId() + ": " + c[0].getStatus(), trail(c[0]));
            description.setText("");
        }
    }

    private void decide(boolean approve) {
        int r = Ui.selectedRow(claimTable);
        if (r < 0) {
            Ui.info(this, "Claims", "Select a claim first.");
            return;
        }
        Claim c = claims.get(r);
        String note = JOptionPane.showInputDialog(this, (approve ? "Approve " : "Reject ") + c.getId() + " - note for the claimant:");
        if (note == null) return;
        Ui.attempt(this, () -> app.api().decideClaim(c, approve, note));
        refresh();
    }

    private String trail(ReturnRequest r) {
        StringBuilder sb = new StringBuilder(r.getId() + " for " + r.getOriginal().getId() + " - " + r.getReason() + ", " + r.getCondition() + "\n");
        sb.append(verdict(r)).append("\n\n");
        for (String t : r.getDecisionTrail()) sb.append(t).append('\n');
        if (r.getReturnShipment() != null) {
            sb.append("\nReturn shipment ").append(r.getReturnShipment().getId()).append(" / ").append(r.getReturnShipment().getTrackingNumber())
                    .append(" via ").append(r.getReturnShipment().getQuote().getDescription()).append(" (").append(Fmt.money(r.getReturnCost()))
                    .append(") - status ").append(r.getReturnShipment().getStateName());
        }
        return sb.toString();
    }

    /** One-line outcome shown first, so the reason is visible without scrolling through the passed checks. */
    private static String verdict(ReturnRequest r) {
        if (r.getStatus() != ReturnStatus.REJECTED) return "RESULT: " + r.getStatus() + (r.getReturnShipment() != null ? " - return label issued" : "");
        for (String t : r.getDecisionTrail()) {
            if (t.trim().startsWith("x ")) return "RESULT: REJECTED - " + t.trim().substring(2);
        }
        return "RESULT: REJECTED";
    }

    private String trail(Claim c) {
        StringBuilder sb = new StringBuilder(c.getId() + " " + c.getType() + " on " + c.getShipment().getId() + " - claimed "
                + Fmt.money(c.getClaimedAmount()) + "\n\"" + c.getDescription() + "\"\n\n");
        for (String t : c.getTrail()) sb.append(t).append('\n');
        return sb.toString();
    }

    public void preselect(Shipment s, boolean claim) {
        tabs.setSelectedIndex(claim ? 1 : 0);
        JComboBox<Shipment> box = claim ? claimShipment : returnShipment;
        for (int i = 0; i < box.getItemCount(); i++) {
            if (box.getItemAt(i) == s) {
                box.setSelectedIndex(i);
                return;
            }
        }
        // the shipment is not eligible here: clear the selection so Submit can never act on a different shipment
        box.setSelectedIndex(-1);
        Ui.info(this, claim ? "File a claim" : "Start a return", s.getId() + " ('" + s.getStateName() + "') "
                + (claim ? "cannot have a claim filed: it needs a printed label, must not be cancelled and must not be a return shipment."
                         : "cannot be returned: only delivered, outbound shipments can be returned."));
    }

    @Override
    public void refresh() {
        Object rs = returnShipment.getSelectedItem();
        Object cs = claimShipment.getSelectedItem();
        returnShipment.removeAllItems();
        claimShipment.removeAllItems();
        for (Shipment s : app.api().getShipments()) {
            if (s.isReturnShipment()) continue;
            if (s.getLabelCreatedAt() != null && !s.getStateName().equals("Cancelled")) claimShipment.addItem(s);
            if (s.isDelivered()) returnShipment.addItem(s);
        }
        if (rs != null) returnShipment.setSelectedItem(rs);
        if (cs != null) claimShipment.setSelectedItem(cs);

        returns.clear();
        returnModel.setRowCount(0);
        for (ReturnRequest r : app.api().getReturns()) {
            returns.add(r);
            returnModel.addRow(new Object[]{r.getId(), r.getOriginal().getId() + " " + r.getOriginal().getReference(), r.getReason().toString(),
                    r.getCondition().toString(), r.getStatus() == ReturnStatus.APPROVED ? "Approved" : r.getStatus().toString(), r.getPaidBy(),
                    r.getReturnShipment() == null ? "" : r.getReturnShipment().getTrackingNumber() + " (" + r.getReturnShipment().getStateName() + ")",
                    r.getRequestedBy(), Fmt.dateTime(r.getRequestedAt())});
        }
        claims.clear();
        claimModel.setRowCount(0);
        for (Claim c : app.api().getClaims()) {
            claims.add(c);
            claimModel.addRow(new Object[]{c.getId(), c.getShipment().getId() + " " + c.getShipment().getReference(), c.getType().toString(),
                    Fmt.money(c.getClaimedAmount()), c.getStatus() == ClaimStatus.REJECTED ? "-" : Fmt.money(c.getApprovedAmount()),
                    c.getStatus().toString(), c.getAssignedRole() == null ? "" : c.getAssignedRole().toString(),
                    c.getDecidedBy() == null ? "" : c.getDecidedBy(), c.getFiledBy()});
        }
    }
}
