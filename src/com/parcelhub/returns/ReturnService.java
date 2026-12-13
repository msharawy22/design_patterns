package com.parcelhub.returns;

import com.parcelhub.carrier.Carrier;
import com.parcelhub.carrier.CarrierService;
import com.parcelhub.core.DataStore;
import com.parcelhub.quote.OptionalServices;
import com.parcelhub.quote.Quote;
import com.parcelhub.quote.RateComparisonService;
import com.parcelhub.quote.ShippingRequest;
import com.parcelhub.shipment.Shipment;
import com.parcelhub.shipment.observer.ReturnCompletionObserver;
import com.parcelhub.shipment.observer.StandardObservers;

/** Runs the eligibility chain and, when approved, clones the shipment into a return shipment. */
public class ReturnService {
    private final DataStore store = DataStore.getInstance();
    private final ReturnEligibilityHandler chain;

    public ReturnService() {
        chain = new DeliveredStatusHandler();
        chain.linkWith(new DuplicateReturnHandler())
                .linkWith(new ReturnWindowHandler())
                .linkWith(new ReturnableCategoryHandler())
                .linkWith(new ItemConditionHandler())
                .linkWith(new ReturnAuthorizationHandler());
    }

    public ReturnRequest start(Shipment original, ReturnReason reason, ItemCondition condition, String comment, String actor) {
        ReturnRequest r = new ReturnRequest(store.nextId("RMA"), original, reason, condition, comment, actor);
        chain.handle(r);
        store.getReturns().add(0, r);
        if (r.getStatus() == ReturnStatus.APPROVED) {
            Shipment rs = original.copyAsReturn();          // Prototype: same parcels and courier, addresses swapped
            rs.setQuote(cheapestQuote(original.getCarrier(), rs));
            StandardObservers.attachTo(rs);
            rs.attach(new ReturnCompletionObserver(r));      // Observer: completes the return on delivery
            store.getShipments().add(0, rs);
            r.setReturnShipment(rs);
        }
        return r;
    }

    private Quote cheapestQuote(Carrier carrier, Shipment rs) {
        ShippingRequest req = ShippingRequest.forItem(rs.getSender().getCity(), rs.getRecipient().getCity(),
                rs.getContents(), null, OptionalServices.none());
        RateComparisonService rates = new RateComparisonService(store.getCarriers());
        Quote best = null;
        for (CarrierService svc : carrier.getCatalog().getServices()) {
            if (req.getWeightKg() > svc.getMaxWeightKg() || req.getDistanceKm() > svc.getMaxDistanceKm()) continue;
            Quote q = rates.quoteFor(carrier, svc, req);
            if (best == null || q.getCost() < best.getCost()) best = q;
        }
        return best != null ? best : rs.getQuote();
    }
}
