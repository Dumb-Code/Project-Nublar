package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Opens a ring of animals that hold each other (F2.2). In a ring each animal stands behind the next
 * one, and the last one behind the first. None of them counts as stuck, because a wait behind
 * another animal is no fault. With long trunks close together each turn is held too, so the ways of
 * the {@link StuckLadder}, which begin with a turn, would lead none of them out. The way straight
 * back is often free.
 *
 * <p>So an animal that has not moved for {@value #STILL_TICKS} ticks asks who holds the one that
 * holds it, and so on. In a queue the question ends at the first animal, which moves or waits on
 * purpose. In a ring it comes back. Then one animal of the ring walks a step backward ({@link
 * ReverseMove}, {@link #whoGoesBack}), and while it does, the ring counts as open. A try with no
 * room behind counts as well, so the next one tries at its next look. In a ring in which nobody has
 * room behind, all stay as they are.
 *
 * <p>One per animal, a part of {@link HerdMoveControl}, for one herd and between herds. The server
 * thread only.
 *
 * <p>Cost: in each tick one distance. The guard and the steering know who holds the animal. Once in
 * {@value #LOOK_TICKS} ticks an animal that is held and has not moved looks at the {@value
 * #MOST_ANIMALS} next ones at most, one lookup by id each. It reads no block and tests no body.
 */
final class HoldRing {
    /** An animal that has not moved for so long can be in a ring, in ticks (start value). */
    static final int STILL_TICKS = 100;

    /** A smaller level way than this is no move, in blocks. */
    private static final double STILL_BLOCKS = 0.5;

    /** The ticks between two looks of one animal. */
    private static final int LOOK_TICKS = 20;

    /**
     * An animal that nobody holds any more still counts as held for so long. The walk of the
     * library pauses for up to 39 ticks between two walks, and nobody holds an animal in a pause.
     */
    private static final int PAUSE_TICKS = 40;

    /** The most animals of a ring. */
    private static final int MOST_ANIMALS = 8;

    private final Dinosaur dinosaur;
    private final HerdMoveControl control;

    /** Who held the animal at last, at {@link #heldTick}; null when nobody ever did. */
    private @Nullable UUID holder;

    private long heldTick;

    /** Where the animal stands; null before the first tick. */
    private @Nullable Vec3 stillAt;

    /** Since when it has stood there and been held. */
    private long stillSince;

    /** How often the animal was the one to go back, with room behind it or without. */
    private int tries;

    HoldRing(Dinosaur dinosaur, HerdMoveControl control) {
        this.dinosaur = dinosaur;
        this.control = control;
    }

    /**
     * What the question along the holders reads of one animal.
     *
     * @param holder who holds the animal, or held it a moment ago; null for nobody
     * @param isStill whether it has been held and has not moved for {@value #STILL_TICKS} ticks
     * @param isInOperation whether a {@link MoveOperation} has its body: it walks back or jumps
     * @param isOnLead whether it is on a lead, so it does not go back by itself
     * @param tries how often it was the one to go back
     */
    record Held(
            UUID id,
            int entityId,
            @Nullable UUID holder,
            boolean isStill,
            boolean isInOperation,
            boolean isOnLead,
            int tries) {
        /** Whether the question goes on from this animal to its holder. */
        private boolean leadsOn() {
            return this.holder != null && this.isStill && !this.isInOperation;
        }
    }

    /**
     * Goes on by one tick. Not called while a move operation has the body, or while the animal
     * fights.
     *
     * @param holderNow the animal that holds this one in this tick, or null
     */
    void tick(ServerLevel level, @Nullable UUID holderNow) {
        long now = level.getGameTime();
        if (holderNow != null) {
            if (this.holder == null || now - this.heldTick > PAUSE_TICKS) {
                // It stood of its own will up to now.
                this.stillSince = now;
            }
            this.holder = holderNow;
            this.heldTick = now;
        }
        Vec3 place = this.dinosaur.position();
        if (this.stillAt == null || hasMoved(this.stillAt, place)) {
            this.stillAt = place;
            this.stillSince = now;
        }
        if (holderNow != null && (now + this.dinosaur.getId()) % LOOK_TICKS == 0) {
            this.look(level, now);
        }
    }

    /**
     * Whether an animal has moved from a place. Only the level way counts: one that hops on the
     * spot has not.
     */
    static boolean hasMoved(Vec3 from, Vec3 to) {
        return to.subtract(from).horizontalDistanceSqr() > STILL_BLOCKS * STILL_BLOCKS;
    }

    private void look(ServerLevel level, long now) {
        Held self = this.held(now);
        if (!self.leadsOn()) {
            return;
        }
        List<Held> ring = ringFrom(self, id -> heldBy(level, id, now));
        Held first = whoGoesBack(ring);
        if (first == null || first.entityId() != this.dinosaur.getId()) {
            return;
        }
        this.tries++;
        if (ReverseMove.tryStart(this.dinosaur, ReverseMove.Trigger.RING, null)) {
            StuckLadder.logEpisode(this.dinosaur, "goes back out of a ring of " + ring.size());
        }
    }

    private Held held(long now) {
        boolean isHeld = now - this.heldTick <= PAUSE_TICKS;
        return new Held(
                this.dinosaur.getUUID(),
                this.dinosaur.getId(),
                isHeld ? this.holder : null,
                now - this.stillSince >= STILL_TICKS,
                this.control.moveOperation() != MoveOperation.NONE,
                this.dinosaur.isLeashed(),
                this.tries);
    }

    /** Returns what the question reads of the animal with an id, or null when it is not loaded. */
    private static @Nullable Held heldBy(ServerLevel level, UUID id, long now) {
        Dinosaur animal = GroupManager.resolve(level, id);
        return animal != null && animal.getMoveControl() instanceof HerdMoveControl control
                ? control.holdRing().held(now)
                : null;
    }

    /**
     * Returns the ring to which the holders of an animal lead. The animal itself can stand outside
     * it, behind one of the ring. The question ends at an animal that has moved, that nobody holds
     * or that a move operation moves now: one that walks back has opened the ring already.
     *
     * @param start the animal that asks
     * @param find gives the animal with an id, or null when there is none
     * @return the animals of the ring, each once; none when the question ends, or when the ring has
     *     more than {@value #MOST_ANIMALS} animals
     */
    static List<Held> ringFrom(Held start, Function<UUID, @Nullable Held> find) {
        List<Held> asked = new ArrayList<>();
        Held animal = start;
        while (animal != null && animal.leadsOn() && asked.size() <= MOST_ANIMALS) {
            int first = indexOf(asked, animal.id());
            if (first >= 0) {
                return asked.subList(first, asked.size());
            }
            asked.add(animal);
            animal = find.apply(animal.holder());
        }
        return List.of();
    }

    private static int indexOf(List<Held> animals, UUID id) {
        for (int i = 0; i < animals.size(); i++) {
            if (animals.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Returns the animal of a ring that goes back: of those that are not on a lead the one with the
     * fewest tries, and of these the one with the lowest entity id. Each of the ring comes to the
     * same answer, so only one goes.
     *
     * @return null for no ring, or when all are on a lead
     */
    static @Nullable Held whoGoesBack(List<Held> ring) {
        Held first = null;
        for (Held animal : ring) {
            if (!animal.isOnLead() && (first == null || goesBefore(animal, first))) {
                first = animal;
            }
        }
        return first;
    }

    private static boolean goesBefore(Held animal, Held other) {
        return animal.tries() == other.tries()
                ? animal.entityId() < other.entityId()
                : animal.tries() < other.tries();
    }
}
