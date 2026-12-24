package net.dumbcode.projectnublar.entity.vehicle;

import com.mojang.serialization.Codec;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;

/**
 * Who belongs on which seat of one vehicle: its riders, and players who left the game in it and get
 * their seat back when they return. It is saved with the vehicle. Server thread only.
 */
final class SavedSeats {
    /** The answer for a player who has no seat here. */
    static final int NONE = -1;

    /** Players who never come back must not fill the save file: the oldest entry goes first. */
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

    /** Saves the seat of a player; an earlier one of his goes. */
    void put(UUID player, int seat) {
        seats.remove(player);
        seats.put(player, seat);
        if (seats.size() > MAX_ENTRIES) {
            Iterator<UUID> oldest = seats.keySet().iterator();
            oldest.next();
            oldest.remove();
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
     * have is left out.
     *
     * @param saved the players with their seats
     * @param seatCount the number of seats of the vehicle
     */
    void replaceWith(Map<UUID, Integer> saved, int seatCount) {
        seats.clear();
        saved.forEach((player, seat) -> {
            if (seat >= 0 && seat < seatCount) {
                put(player, seat);
            }
        });
    }
}
