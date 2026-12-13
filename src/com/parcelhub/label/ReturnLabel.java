package com.parcelhub.label;

import com.parcelhub.returns.ReturnRequest;
import com.parcelhub.shipment.Shipment;

/** PATTERN: Bridge — RefinedAbstraction: return authorization (RMA) label. */
public class ReturnLabel extends Label {
    private final ReturnRequest request;

    public ReturnLabel(ReturnRequest request, LabelRenderer renderer) {
        super(renderer);
        this.request = request;
    }

    @Override
    public String render() {
        Shipment rs = request.getReturnShipment();
        renderer.begin("RETURN - " + rs.getCarrier().getName(), rs.getCarrier().getBrandColor());
        renderer.section("RETURN AUTHORIZATION");
        renderer.field("RMA", request.getId());
        renderer.field("Original", request.getOriginal().getId() + " / " + request.getOriginal().getTrackingNumber());
        renderer.field("Reason", request.getReason().toString());
        renderer.field("Postage paid by", request.getPaidBy());
        renderer.section("FROM (customer)");
        renderer.field("Name", rs.getSender().getContactName());
        renderer.field("Address", rs.getSender().getStreet() + ", " + rs.getSender().getCity()
                + (rs.getSender().getPostalCode() == null || rs.getSender().getPostalCode().isEmpty() ? "" : " " + rs.getSender().getPostalCode()));
        renderer.section("RETURN TO");
        renderer.field("Name", rs.getRecipient().getContactName());
        renderer.field("Address", rs.getRecipient().getStreet() + ", " + rs.getRecipient().getCity()
                + (rs.getRecipient().getPostalCode() == null || rs.getRecipient().getPostalCode().isEmpty() ? "" : " " + rs.getRecipient().getPostalCode()));
        renderer.barcode(rs.getTrackingNumber());
        renderer.footer("Pack items securely. Drop off or hand to courier with this label attached.");
        return renderer.end();
    }
}
