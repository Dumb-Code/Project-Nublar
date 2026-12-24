package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Tells listeners about each change of one synced entity value that this client saw.
 *
 * <p>The data that comes together with a new entity is its state, not a change: a player who walks
 * up to an animal that already swims gets the value, and no listener is called. That time is the
 * pairing. The entity's {@code onSyncedDataUpdated} gives each new value to {@link #onUpdate}, and
 * the client ends the pairing when it has the entity's first data.
 *
 * <p>Nothing ends the pairing of an animal on the server or of an animal that no packet added (a
 * preview), so there the edge only stores the value. For the game thread only. No argument may be
 * null.
 *
 * @param <T> the type of the value; two values are the same when {@code equals} says so
 */
public final class SyncedEdge<T> {
    private final List<Consumer<T>> listeners = new ArrayList<>();
    private T last;
    private boolean pairing = true;

    /**
     * Makes an edge in its pairing.
     *
     * @param initial the default of the synced value; the server does not send a default value
     */
    public SyncedEdge(T initial) {
        last = Objects.requireNonNull(initial);
    }

    /**
     * Stores the value. After the pairing, a value that differs from the last one also goes to each
     * listener, in the order in which they were added.
     *
     * @param value the synced value after the update; it can be the same as before
     */
    public void onUpdate(T value) {
        Objects.requireNonNull(value);
        if (value.equals(last)) {
            return;
        }
        last = value;
        if (pairing) {
            return;
        }

        for (Consumer<T> listener : listeners) {
            listener.accept(value);
        }
    }

    /** Ends the pairing: from now on a new value is a change. A second call does nothing. */
    public void endPairing() {
        pairing = false;
    }

    /**
     * Adds a listener for the life of the entity.
     *
     * @param listener gets the new value at each change after the pairing
     */
    public void listen(Consumer<T> listener) {
        listeners.add(Objects.requireNonNull(listener));
    }
}
