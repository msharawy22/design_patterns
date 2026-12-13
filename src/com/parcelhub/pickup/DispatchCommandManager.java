package com.parcelhub.pickup;

import com.parcelhub.core.DataStore;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * PATTERN: Command — Invoker.
 * Executes commands, writes every attempt to the audit log and keeps an undo history.
 * <p>
 * The history is kept per user, so "Undo last action" always reverses the caller's own most
 * recent action and never silently reverts something another user (e.g. a merchant) did.
 */
public class DispatchCommandManager {
    private final Map<String, Deque<PickupCommand>> histories = new HashMap<>();

    private Deque<PickupCommand> history(String actor) {
        return histories.computeIfAbsent(actor, k -> new ArrayDeque<>());
    }

    public void execute(PickupCommand command, String actor) {
        try {
            command.execute();
            history(actor).push(command);
            DataStore.getInstance().audit(actor, command.describe(), "EXECUTED");
        } catch (RuntimeException ex) {
            DataStore.getInstance().audit(actor, command.describe(), "FAILED: " + message(ex));
            throw ex;
        }
    }

    /**
     * Undoes the caller's most recent successful command. Returns its description.
     * If that command can no longer be undone (e.g. the courier already collected the parcels),
     * it is removed from the history so older commands stay reachable, and the reason is reported.
     */
    public String undoLast(String actor) {
        Deque<PickupCommand> history = history(actor);
        if (history.isEmpty()) throw new IllegalStateException("Nothing to undo.");
        PickupCommand last = history.pop();
        try {
            last.undo();
        } catch (RuntimeException ex) {
            DataStore.getInstance().audit(actor, "UNDO " + last.describe(), "FAILED (discarded): " + message(ex));
            throw new IllegalStateException("Cannot undo '" + last.describe() + "': " + message(ex)
                    + "\nThis action was removed from the undo history.", ex);
        }
        DataStore.getInstance().audit(actor, "UNDO " + last.describe(), "UNDONE");
        return last.describe();
    }

    public boolean canUndo(String actor) {
        return !history(actor).isEmpty();
    }

    public String peekDescription(String actor) {
        Deque<PickupCommand> history = history(actor);
        return history.isEmpty() ? null : history.peek().describe();
    }

    public int size(String actor) {
        return history(actor).size();
    }

    public void clear() {
        histories.clear();
    }

    private static String message(RuntimeException ex) {
        String m = ex.getMessage();
        return m == null ? ex.getClass().getSimpleName() : m.replace('\n', ' ');
    }
}
