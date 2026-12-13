package com.parcelhub.pickup;

/**
 * PATTERN: Command (Behavioral) — Command.
 * <p>
 * Dispatch actions (request, confirm, reschedule, cancel) must be recorded in an audit trail
 * and must be reversible when a dispatcher makes a mistake. Turning each action into an object
 * that knows how to execute AND undo itself lets the invoker keep a history without knowing
 * any pickup business rules.
 */
public interface PickupCommand {
    void execute();

    void undo();

    String describe();
}
