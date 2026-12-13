package com.parcelhub.shipment.state;

/** Thrown when an operation is not allowed in the shipment's current state. */
public class IllegalTransitionException extends RuntimeException {
    public IllegalTransitionException(String message) {
        super(message);
    }
}
