package com.parcelhub.platform;

/** Raised by the protection proxy when the current role may not perform an operation. */
public class AccessDeniedException extends RuntimeException {
    public AccessDeniedException(String message) {
        super(message);
    }
}
