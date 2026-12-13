package com.parcelhub.label;

import com.parcelhub.core.Fmt;
import com.parcelhub.model.Address;
import com.parcelhub.shipment.Shipment;

/** PATTERN: Bridge — RefinedAbstraction: the outbound shipping label. */
public class ShippingLabel extends Label {
    private final Shipment shipment;

    public ShippingLabel(Shipment shipment, LabelRenderer renderer) {
        super(renderer);
        this.shipment = shipment;
    }

    @Override
    public String render() {
        Address from = shipment.getSender();
        Address to = shipment.getRecipient();
        renderer.begin(shipment.getCarrier().getName() + " - " + shipment.getQuote().getService().getName().toUpperCase(),
                shipment.getCarrier().getBrandColor());
        renderer.section("FROM");
        renderer.field("Name", from.getContactName());
        renderer.field("Address", from.getStreet() + ", " + from.getCity() + postal(from));
        renderer.field("Phone", from.getPhone());
        renderer.section("SHIP TO");
        renderer.field("Name", to.getContactName());
        renderer.field("Address", to.getStreet() + ", " + to.getCity() + postal(to));
        renderer.field("Phone", to.getPhone());
        renderer.section("PARCEL");
        renderer.field("Shipment", shipment.getId() + (shipment.getReference().isEmpty() ? "" : "  Ref " + shipment.getReference()));
        renderer.field("Pieces", shipment.getContents().countParcels() + "   Weight " + Fmt.kg(shipment.getContents().getWeightKg()));
        renderer.field("Options", shipment.getQuote().getDescription());
        renderer.barcode(shipment.getTrackingNumber());
        renderer.footer("Deliver by " + Fmt.dateTime(shipment.getPromisedBy())
                + (shipment.getInstructions().isEmpty() ? "" : "  |  " + shipment.getInstructions()));
        return renderer.end();
    }

    private static String postal(Address a) {
        return a.getPostalCode() == null || a.getPostalCode().isEmpty() ? "" : " " + a.getPostalCode();
    }
}
