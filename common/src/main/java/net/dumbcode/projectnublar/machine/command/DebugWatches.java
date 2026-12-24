package net.dumbcode.projectnublar.machine.command;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The dinosaur that each operator watches ({@code /projectnublar debug watch}), at most one each,
 * in server memory only. {@link #watched} checks the watch and forgets one that has ended, so no
 * event and no tick is needed. It holds ids, never a player, an animal or a level. Game-thread
 * only.
 */
public final class DebugWatches {
    private static final Map<UUID, Watch> WATCHES = new HashMap<>();

    private DebugWatches() {
        throw new AssertionError("No DebugWatches instances");
    }

    /**
     * Returns the dinosaur that an operator watches. The watch ends when the operator logged out
     * since, when the operator is in another dimension, and when the animal is gone from the world,
     * also with its chunk.
     *
     * @param operator the operator
     * @return the animal; null with no watch, or when the watch has ended
     */
    public static @Nullable Dinosaur watched(ServerPlayer operator) {
        Watch watch = WATCHES.get(operator.getUUID());
        if (watch == null) {
            return null;
        }
        if (watch.operatorId() == operator.getId()
                && watch.dimension().equals(operator.level().dimension())
                && operator.level().getEntity(watch.animal()) instanceof Dinosaur animal
                && !animal.isRemoved()) {
            return animal;
        }
        WATCHES.remove(operator.getUUID());
        return null;
    }

    /**
     * Starts to watch an animal, in place of the one before.
     *
     * @param operator the operator
     * @param animal an animal in the operator's dimension
     */
    static void watch(ServerPlayer operator, Dinosaur animal) {
        WATCHES.put(
                operator.getUUID(),
                new Watch(operator.getId(), animal.getUUID(), operator.level().dimension()));
    }

    /**
     * Ends the watch of an operator.
     *
     * @param operator the operator
     * @return whether there was one
     */
    static boolean clear(ServerPlayer operator) {
        boolean isWatching = watched(operator) != null;
        WATCHES.remove(operator.getUUID());
        return isWatching;
    }

    /**
     * One watch.
     *
     * @param operatorId the entity id of the operator: a respawn keeps it, a new login gets another
     * @param animal the animal's UUID
     * @param dimension the dimension of both
     */
    private record Watch(int operatorId, UUID animal, ResourceKey<Level> dimension) {}
}
