package net.dumbcode.projectnublar.entity.vehicle;

import com.mojang.serialization.Codec;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.UUIDUtil;

/**
 * Who belongs on which seat of one vehicle: its riders, and players who left the game in it and get
 * their seat back when they return. It is saved with the vehicle. Server thread only.
 */
final class SavedSeats {
    /** The answer for a player who has no seat here. */
    static final int NONE = -1;

    /**
     * Players who never come back must not fill the save file: the oldest entry of a player who
     * does not sit in the vehicle now goes first.
     */
    static final int MAX_ENTRIES = 16;

    private static final Codec<Map<UUID, Integer>> CODEC =
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT);

    private final Map<UUID, Integer> seats = new LinkedHashMap<>();

    /** Returns the codec of {@link #copy}. */
    static Codec<Map<UUID, Integer>> codec() {
        return CODEC;
    }

    /** Returns the saved seat of a player, or {@link #NONE}. */
    int seatOf(UUID player) {
        Integer seat = seats.get(player);
        return seat == null ? NONE : seat;
    }

    /**
     * Saves the seat of a player; an earlier one of his goes. Whoever sits in the vehicle now keeps
     * his entry: after a trip through a portal he gets his seat back from it.
     *
     * @param player the player
     * @param seat his seat, from 0
     * @param isAboard whether a player sits in the vehicle now
     */
    void put(UUID player, int seat, Predicate<UUID> isAboard) {
        seats.remove(player);
        seats.put(player, seat);
        if (seats.size() > MAX_ENTRIES) {
            forgetOldest(other -> !other.equals(player) && !isAboard.test(other));
        }
    }

    private void forgetOldest(Predicate<UUID> mayGo) {
        Iterator<UUID> oldestFirst = seats.keySet().iterator();
        while (oldestFirst.hasNext()) {
            if (mayGo.test(oldestFirst.next())) {
                oldestFirst.remove();
                return;
            }
        }
    }

    /** Forgets the seat of a player. */
    void forget(UUID player) {
        seats.remove(player);
    }

    /** Returns whether no player has a seat here. */
    boolean isEmpty() {
        return seats.isEmpty();
    }

    /** Returns every player with his seat, the oldest entry first. */
    Map<UUID, Integer> copy() {
        return new LinkedHashMap<>(seats);
    }

    /**
     * Takes the seats of a save file in place of the present ones. A seat that the vehicle does not
     * have is left out. Nobody sits in the vehicle yet.
     *
     * @param saved the players with their seats
     * @param seatCount the number of seats of the vehicle
     */
    void replaceWith(Map<UUID, Integer> saved, int seatCount) {
        seats.clear();
        saved.forEach((player, seat) -> {
            if (seat >= 0 && seat < seatCount) {
                put(player, seat, nobody -> false);
            }
        });
    }
}
