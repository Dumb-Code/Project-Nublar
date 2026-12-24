package net.dumbcode.projectnublar.entity.dinosaur.ai;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The places to which {@code /projectnublar debug route} asks a way, one for each animal (F2.2),
 * with what the last ask found. An operator pins a place once and asks for the same route again.
 *
 * <p>A pin goes when the animal comes to it, and when the animal dies, unloads or leaves the level
 * ({@link #tick}). A level holds {@value #MOST_PINS} pins; one more drops the oldest. They are in
 * server memory only and are not saved. No animal walks to its pin because of it.
 *
 * <p>Cost: one look-up and one distance for each pin in a tick. The server thread only.
 */
public final class RoutePins {
    /** The most pins of a level. */
    static final int MOST_PINS = 16;

    /**
     * An animal has come to its pin when the pin is this near the ground under its body, in blocks.
     * From the middle of a wide body a pin would be up to 3 blocks away at the end of a walk.
     */
    private static final double ARRIVED_BLOCKS = 1.5;

    /** The pins of each level by the id of the animal, the oldest first. A closed level goes. */
    private static final Map<ServerLevel, Map<UUID, Pin>> BY_LEVEL = new WeakHashMap<>();

    private RoutePins() {
        throw new AssertionError("no instances");
    }

    /**
     * A pin.
     *
     * @param place where the asks go to
     * @param last what the last ask found, or null before the first
     */
    private record Pin(BlockPos place, @Nullable RouteReport last) {}

    /**
     * Pins a place for an animal, in place of the pin that it had.
     *
     * @param animal an animal on the server
     * @param place the goal of its asks from now on
     */
    public static void pin(Mob animal, BlockPos place) {
        Map<UUID, Pin> pins = pinsOf(animal);
        pins.remove(animal.getUUID());
        if (pins.size() >= MOST_PINS) {
            Iterator<UUID> oldestFirst = pins.keySet().iterator();
            oldestFirst.next();
            oldestFirst.remove();
        }
        pins.put(animal.getUUID(), new Pin(place.immutable(), null));
    }

    /** Returns the pinned place of an animal, or null for none. */
    public static @Nullable BlockPos placeOf(Mob animal) {
        Pin pin = pinsOf(animal).get(animal.getUUID());
        return pin == null ? null : pin.place();
    }

    /**
     * Keeps what an ask found, for the next one.
     *
     * @param animal an animal with a pin; without one nothing is kept
     * @param report what the ask found
     * @return what the ask before found, or null for none
     */
    public static @Nullable RouteReport keep(Mob animal, RouteReport report) {
        Map<UUID, Pin> pins = pinsOf(animal);
        Pin old = pins.get(animal.getUUID());
        if (old == null) {
            return null;
        }
        pins.put(animal.getUUID(), new Pin(old.place(), report));
        return old.last();
    }

    /**
     * Takes the pin of an animal away.
     *
     * @return whether it had one
     */
    public static boolean clear(Mob animal) {
        return pinsOf(animal).remove(animal.getUUID()) != null;
    }

    /** Drops each pin of a level that is over. The command calls it in each tick of a level. */
    public static void tick(ServerLevel level) {
        Map<UUID, Pin> pins = BY_LEVEL.get(level);
        if (pins == null) {
            return;
        }
        pins.entrySet().removeIf(pin -> isOver(level.getEntity(pin.getKey()), pin.getValue()));
        if (pins.isEmpty()) {
            BY_LEVEL.remove(level);
        }
    }

    private static boolean isOver(@Nullable Entity animal, Pin pin) {
        if (animal == null || animal.isRemoved()) {
            return true;
        }
        AABB body = animal.getBoundingBox();
        Vec3 place = Vec3.atBottomCenterOf(pin.place());
        return body.setMaxY(body.minY).distanceToSqr(place) <= ARRIVED_BLOCKS * ARRIVED_BLOCKS;
    }

    /** The pins of the level of an animal; {@link #tick} takes an empty map away. */
    private static Map<UUID, Pin> pinsOf(Mob animal) {
        if (animal.level() instanceof ServerLevel level) {
            return BY_LEVEL.computeIfAbsent(level, key -> new LinkedHashMap<>());
        }
        throw new IllegalArgumentException("not on a server: " + animal);
    }
}
