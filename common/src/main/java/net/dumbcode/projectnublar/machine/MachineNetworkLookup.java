package net.dumbcode.projectnublar.machine;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Finds the machines that share a network with one machine, for the linked-machine tabs. The
 * loader entry points install the power network lookup through {@link MachineNetworks#setLookup}.
 * Called on the server thread only.
 */
@FunctionalInterface
public interface MachineNetworkLookup {

    /**
     * Returns the master cells of the machines on the same network as the machine at
     * {@code master}, in chain order, that machine included. An implementation must not load a
     * chunk.
     *
     * @param level  the machine's level
     * @param master the asking machine's master cell
     * @return the linked masters; an empty list when the machine is on no network
     */
    List<BlockPos> machinesLinkedTo(ServerLevel level, BlockPos master);
}
