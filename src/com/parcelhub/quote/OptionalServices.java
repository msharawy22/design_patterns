package com.parcelhub.quote;

/** Optional add-ons a seller can request; each becomes a decorator around the base quote. */
public class OptionalServices {
    private final boolean insurance;
    private final boolean signature;
    private final boolean fragile;
    private final boolean saturday;

    public OptionalServices(boolean insurance, boolean signature, boolean fragile, boolean saturday) {
        this.insurance = insurance;
        this.signature = signature;
        this.fragile = fragile;
        this.saturday = saturday;
    }

    public static OptionalServices none() {
        return new OptionalServices(false, false, false, false);
    }

    public boolean isInsurance() { return insurance; }
    public boolean isSignature() { return signature; }
    public boolean isFragile() { return fragile; }
    public boolean isSaturday() { return saturday; }
}
