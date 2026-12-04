package net.dumbcode.projectnublar.machine;

import java.util.List;
import java.util.Objects;

/**
 * Holds the {@link MachineNetworkLookup} that every machine asks for its linked machines
 * ({@code MachineBlockEntity.linkedMachines}). The NeoForge and Fabric entry points set the real
 * lookup at start-up: the power networks ({@code PowerNetworkManager.machinesLinkedTo}), so the
 * machines on one conduit or generator network show each other as tabs. This package may not name
 * the power package, so the field starts as {@link #NO_NETWORK}, which stays only where no entry
 * point ran.
 * <p>
 * Threads: the entry points set it at start-up, on the mod loading thread, before a server thread
 * starts; after that only a test sets it, on the server thread. Read it on the server thread.
 */
public final class MachineNetworks {
    /** The lookup before an entry point sets the real one: every machine is on no network. */
    public static final MachineNetworkLookup NO_NETWORK = (level, master) -> List.of();

    private static MachineNetworkLookup lookup = NO_NETWORK;

    private MachineNetworks() {
        throw new AssertionError("No instances");
    }

    /**
     * Sets the lookup that every machine asks from now on.
     *
     * @param lookup the lookup; a test that sets its own puts back the one it found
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
