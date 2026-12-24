package net.dumbcode.projectnublar.client.vehicle;

/** Carries the local player along while he stands on a vehicle. Client thread only. */
public final class DeckRide {
    private DeckRide() {
        throw new AssertionError("No instances");
    }

    /** Runs at the end of each client tick, after every entity has ticked. */
    public static void tick() {}
}
