package com.parcelhub.quote;

import com.parcelhub.carrier.Carrier;
import com.parcelhub.carrier.CarrierService;
import com.parcelhub.carrier.RateCalculator;
import com.parcelhub.carrier.ServiceCatalog;

import java.util.ArrayList;
import java.util.List;

/**
 * Collects quotes from every courier (through the Abstract Factory products), wraps them
 * in the requested Decorators and orders them with the chosen Strategy.
 */
public class RateComparisonService {
    private final List<Carrier> carriers;
    private final List<String> lastSkipped = new ArrayList<>();

    public RateComparisonService(List<Carrier> carriers) {
        this.carriers = carriers;
    }

    public List<Quote> compare(ShippingRequest req, QuoteSelectionStrategy strategy) {
        List<Quote> quotes = new ArrayList<>();
        lastSkipped.clear();
        for (Carrier carrier : carriers) {
            ServiceCatalog catalog = carrier.getCatalog();
            if (!catalog.serves(req.getOriginCity()) || !catalog.serves(req.getDestinationCity())) {
                lastSkipped.add(carrier.getName() + ": does not serve " + req.getOriginCity() + " -> " + req.getDestinationCity());
                continue;
            }
            for (CarrierService svc : catalog.getServices()) {
                String reason = rejectReason(svc, req);
                if (reason != null) {
                    lastSkipped.add(svc + ": " + reason);
                    continue;
                }
                quotes.add(quoteFor(carrier, svc, req));
            }
        }
        return strategy.rank(quotes);
    }

    /** Builds one quote: base price from the courier's own calculator, then option decorators. */
    public Quote quoteFor(Carrier carrier, CarrierService svc, ShippingRequest req) {
        RateCalculator calc = carrier.getRateCalculator();
        Quote q = new BaseQuote(carrier, svc, calc.calculate(svc, req), calc.estimateDays(svc, req), calc.describeRule(svc, req));
        OptionalServices o = req.getOptions();
        if (o.isInsurance()) q = new InsuranceDecorator(q, req.getDeclaredValue());
        if (o.isSignature()) q = new SignatureDecorator(q);
        if (o.isFragile()) q = new FragileHandlingDecorator(q);
        if (o.isSaturday()) q = new SaturdayDeliveryDecorator(q);
        return q;
    }

    private String rejectReason(CarrierService svc, ShippingRequest req) {
        if (req.getLevelFilter() != null && svc.getLevel() != req.getLevelFilter()) return "different service level";
        if (req.getWeightKg() > svc.getMaxWeightKg()) return "over max weight " + svc.getMaxWeightKg() + " kg";
        if (req.getDistanceKm() > svc.getMaxDistanceKm()) return "distance over " + svc.getMaxDistanceKm() + " km";
        if (req.getOptions().isSaturday() && !svc.isSaturdayDelivery()) return "no Saturday delivery";
        if (req.getOptions().isInsurance() && !svc.isInsuranceAvailable()) return "insurance not offered";
        if (req.getOptions().isInsurance() && !(req.getDeclaredValue() > 0)) return "insurance needs a declared value above 0";
        return null;
    }

    public List<String> getLastSkipped() {
        return new ArrayList<>(lastSkipped);
    }
}
