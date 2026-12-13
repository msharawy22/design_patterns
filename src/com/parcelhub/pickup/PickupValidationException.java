package com.parcelhub.pickup;

import java.util.List;

public class PickupValidationException extends RuntimeException {
    private final List<String> errors;

    public PickupValidationException(List<String> errors) {
        super(String.join("\n", errors));
        this.errors = errors;
    }

    public List<String> getErrors() {
        return errors;
    }
}
