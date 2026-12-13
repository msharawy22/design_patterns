package com.parcelhub.returns;

/** PATTERN: Chain of Responsibility — final ConcreteHandler: authorizes and decides who pays postage. */
public class ReturnAuthorizationHandler extends ReturnEligibilityHandler {
    @Override
    protected String name() {
        return "Authorization";
    }

    @Override
    protected String check(ReturnRequest r) {
        String payer = r.getReason().isMerchantFault() ? "Merchant" : "Customer";
        r.approve(payer);
        r.addTrail("  Return authorized; postage paid by " + payer);
        return null;
    }
}
