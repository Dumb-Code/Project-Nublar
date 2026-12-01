package net.dumbcode.projectnublar.machine;

import java.util.List;
import java.util.Objects;

/**
 * Holds the {@link MachineNetworkLookup} that every machine asks for its linked machines
 * ({@code MachineBlockEntity.linkedMachines}). Until F1.11 sets the real one, the lookup is
 * {@link #NO_NETWORK}: no machine is on a network, so no machine screen shows tabs.
 * <p>
 * Game-thread only: set and read it on the server thread.
 */
public final class MachineNetworks {
    /** The default lookup: every machine is on no network. */
    public static final MachineNetworkLookup NO_NETWORK = (level, master) -> List.of();

    private static MachineNetworkLookup lookup = NO_NETWORK;

    private MachineNetworks() {
        throw new AssertionError("No instances");
    }

    /**
     * Sets the lookup that every machine asks from now on.
     *
     * @param lookup the lookup; {@link #NO_NETWORK} puts the default back
     * @throws NullPointerException if {@code lookup} is null
     */
    public static void setLookup(MachineNetworkLookup lookup) {
        MachineNetworks.lookup = Objects.requireNonNull(lookup, "lookup");
    }

    /** Returns the lookup that the machines ask now. */
    public static MachineNetworkLookup lookup() {
        return lookup;
    }
}
