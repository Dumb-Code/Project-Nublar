package net.dumbcode.projectnublar.block.entity;

import static net.dumbcode.projectnublar.incubator.rule.ArmEvent.NO_PLACE;

import java.util.Objects;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmFrame;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggShapes;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.HandPose;
import net.dumbcode.projectnublar.registry.SoundInit;
import net.minecraft.util.RandomSource;

/**
 * The arm of one Incubator. On the server it turns each egg by half a turn after a time of
 * incubation: first the egg that waited longest, then each other egg that is due, then it goes back
 * to rest. It keeps one {@link ArmEvent}, and {@link ArmTimeline} gives the pose of any game time
 * from it. On a client it holds only the event of the last sync.
 */
final class IncubatorArm {
    private static final float HALF_TURN_DEGREES = 180;

    private final IncubatorBlockEntity incubator;

    /** The Incubator's own places: the arm sets the spin and the wait of an egg that it turned. */
    private final BedEgg[] bed;

    /** Room for the pose that {@link #handAt} works out. */
    private final ArmFrame frame = new ArmFrame();

    private ArmEvent event = ArmEvent.AT_REST;

    /** The first game tick in which the arm at rest looks for an egg that is due. */
    private long searchFrom;

    /**
     * Makes an arm at rest.
     *
     * @param bed the egg places of the Incubator, which the two share
     */
    IncubatorArm(IncubatorBlockEntity incubator, BedEgg[] bed) {
        this.incubator = incubator;
        this.bed = bed;
    }

    /** Returns what the arm does. */
    ArmEvent event() {
        return event;
    }

    boolean atRest() {
        return event.kind() == ArmEvent.Kind.REST;
    }

    /** Takes over the event of a save or of a sync. The game time says how far it is. */
    void load(ArmEvent loaded) {
        event = loaded;
        searchFrom =
                loaded.kind() == ArmEvent.Kind.RETURN
                        ? loaded.startGameTime() + ArmTimeline.SEARCH_AFTER_RETURN_TICKS
                        : 0;
    }

    /**
     * Puts the arm at rest when its move starts only after this tick. No move of this world does: a
     * structure file, for example, brought the Incubator from a world with a later game time, and
     * the arm would stand still under a lifted lid until then. The egg keeps its spin and its wait,
     * so its turn starts again.
     *
     * @param gameTime the game tick of the first check after a load
     */
    void endFutureMove(long gameTime) {
        if (event.startGameTime() > gameTime) {
            load(ArmEvent.AT_REST);
            incubator.poseChanged();
        }
    }

    /**
     * Ends a move whose ticks are over and starts the next one. The Incubator calls it once in each
     * game tick, after it has counted the waits of the eggs.
     *
     * @param gameTime the game tick
     * @param advancedMask a bit for each place whose egg incubated in this tick
     */
    void tick(long gameTime, int advancedMask) {
        if (ArmTimeline.over(event, gameTime)) {
            if (event.kind() == ArmEvent.Kind.TURN) {
                endTurn(gameTime, advancedMask);
            } else {
                // No sync: the last pose of a return is the arm at rest.
                event = ArmEvent.AT_REST;
            }
        }
        if (atRest() && gameTime >= searchFrom) {
            startTurn(gameTime, advancedMask, 0);
        }
    }

    /**
     * Ends a turn before the stack changes. A new egg must not finish the old egg's move.
     *
     * @param place the egg place that lost or changed its stack
     * @param gameTime the game tick of the change
     */
    void placeChanged(int place, long gameTime) {
        if (event.place() != place) {
            return;
        }
        if (event.kind() == ArmEvent.Kind.TURN) {
            startReturn(gameTime, false);
        } else if (event.movedEgg()) {
            event = event.withoutMovedEgg();
            incubator.poseChanged();
        }
    }

    /** Releases the same egg at its shown angle when the player moves it. */
    void eggMoved(int place, long gameTime) {
        if (event.kind() == ArmEvent.Kind.TURN && event.place() == place) {
            startReturn(gameTime, true);
        }
    }

    private void endTurn(long gameTime, int advancedMask) {
        BedEgg egg = bed[event.place()];
        egg.spin = egg.spin == 0 ? HALF_TURN_DEGREES : 0;
        egg.turnWait = 0;
        int turnedMask = event.turnedMask() | 1 << event.place();
        if (!startTurn(gameTime, advancedMask, turnedMask)) {
            startReturn(gameTime, false);
        }
    }

    /**
     * Starts the turn of the due egg that waited longest: the first of a chain from the arm at
     * rest, else the next one.
     *
     * @param turnedMask a bit for each place that this chain has turned; none gets a second turn
     * @return false when no egg is due or none incubates; nothing changed then
     */
    private boolean startTurn(long gameTime, int advancedMask, int turnedMask) {
        int place = advancedMask == 0 ? NO_PLACE : longestWait(turnedMask);
        if (place == NO_PLACE) {
            return false;
        }
        EggSpot spot = Objects.requireNonNull(bed[place].spot, "spot of a due egg");
        // A first turn begins with the lift of the lid. A lid that is up already saves that time.
        int liftedTicks = atRest() ? Math.round(incubator.lid().ticks(gameTime, 0)) : 0;
        begin(
                new ArmEvent(
                        ArmEvent.Kind.TURN,
                        place,
                        gameTime - liftedTicks,
                        event.chainStep() + 1,
                        handAt(gameTime),
                        ArmSolver.grip(spot),
                        EggShapes.gripDegrees(spot.shape()),
                        bed[place].spin,
                        turnedMask));
        return true;
    }

    private void startReturn(long gameTime, boolean movedEgg) {
        searchFrom = gameTime + ArmTimeline.SEARCH_AFTER_RETURN_TICKS;
        begin(event.startReturn(gameTime, handAt(gameTime), movedEgg));
    }

    /** Starts a turn or a return, which is heard once. */
    private void begin(ArmEvent next) {
        event = next;
        incubator.poseChanged();
        incubator.playStateSound(SoundInit.INCUBATOR_ARM_MOVE);
    }

    /** Returns where the claw is in this tick, by the event that still runs. */
    private HandPose handAt(long gameTime) {
        ArmTimeline.pose(event, gameTime, 0, frame);
        return frame.toHandPose();
    }

    /**
     * Returns the place of the due egg with the longest wait, or -1 when none is due. Among equal
     * ones the level's random picks, each with the same chance.
     */
    private int longestWait(int turnedMask) {
        int interval = NublarConfig.incubationArmTurnIntervalTicks();
        int longest = NO_PLACE;
        int equalOnes = 0;
        for (int place = 0; place < bed.length; place++) {
            BedEgg egg = bed[place];
            if ((turnedMask & 1 << place) != 0 || !isDue(egg, interval)) {
                continue;
            }
            if (longest == NO_PLACE || egg.turnWait > bed[longest].turnWait) {
                longest = place;
                equalOnes = 1;
            } else if (egg.turnWait == bed[longest].turnWait) {
                equalOnes++;
                if (random().nextInt(equalOnes) == 0) {
                    longest = place;
                }
            }
        }
        return longest;
    }

    /** An egg that no click put on the bed has no spot, so the arm cannot reach it. */
    private static boolean isDue(BedEgg egg, int interval) {
        return egg.kind == EggKind.INCUBATING && egg.spot != null && egg.turnWait >= interval;
    }

    private RandomSource random() {
        return Objects.requireNonNull(incubator.getLevel(), "level").getRandom();
    }
}
