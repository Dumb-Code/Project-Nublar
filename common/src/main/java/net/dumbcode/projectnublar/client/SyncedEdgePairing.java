package net.dumbcode.projectnublar.client;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.SyncedEdge;
import net.minecraft.world.entity.Entity;

/**
 * Ends the pairing of the {@link SyncedEdge}s of each dinosaur that the server adds to this client.
 *
 * <p>The server sends a new entity and its first data in one bundle, so the pairing ends when the
 * client has handled the whole bundle. For an entity that comes outside a bundle, the pairing ends
 * right after the add. Each connection has one object of this class, which the loader's {@code
 * ClientPacketListenerMixin} calls. For the game thread only.
 */
public final class SyncedEdgePairing {
    /** The dinosaurs that the running bundle added; empty outside a bundle. */
    private final List<Dinosaur> addedInBundle = new ArrayList<>();

    private boolean inBundle;

    /** Starts a bundle. The game handles no bundle inside another one. */
    public void bundleStarted() {
        inBundle = true;
    }

    /**
     * Notes an entity that a packet added to the client level.
     *
     * @param entity the new entity; only a dinosaur has edges
     */
    public void entityAdded(Entity entity) {
        if (!(entity instanceof Dinosaur dinosaur)) {
            return;
        }
        if (inBundle) {
            addedInBundle.add(dinosaur);
        } else {
            endPairing(dinosaur);
        }
    }

    /** Ends the bundle, and with it the pairing of each dinosaur that it added. */
    public void bundleEnded() {
        inBundle = false;
        for (Dinosaur dinosaur : addedInBundle) {
            endPairing(dinosaur);
        }
        addedInBundle.clear();
    }

    /**
     * Ends the pairing of every edge of the animal: a new edge of {@link Dinosaur} needs a line.
     */
    private static void endPairing(Dinosaur dinosaur) {
        dinosaur.swimEdge().endPairing();
        dinosaur.reverseEdge().endPairing();
    }
}
