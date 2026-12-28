package net.dumbcode.projectnublar.incubator.rule;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

/**
 * One move of the arm, with all that a client needs to pose it at any game time. Immutable.
 *
 * @param kind what the arm does
 * @param place the egg place of the turn or, in a return, of the turn before it; {@link #NO_PLACE}
 *     for an arm at rest
 * @param startGameTime the game tick at which the move starts
 * @param chainStep the number of that egg in the chain, from 1; 0 for an arm at rest
 * @param from the hand at the start of the move
 * @param to the hand at the egg's grip point; its roll and its claw are not used. In a return it is
 *     the grip from which the egg settles
 * @param gripDegrees the opening of each finger that holds the egg
 * @param spinAtStart the egg's turn about its long axis at the start, in degrees
 * @param turnedMask a bit for each egg place that this chain has turned
 * @param movedEgg whether the egg still in this place must settle during the return
 * @param turnTo where the egg lies after a turn that gives it a new direction; null when it keeps
 *     its direction, and for every other move
 * @param spinAtEnd the egg's turn about its long axis at the end of a turn, in degrees; above the
 *     one at the start in an odd step of the chain and below it in an even one
 */
public record ArmEvent(
        Kind kind,
        int place,
        long startGameTime,
        int chainStep,
        HandPose from,
        HandPose to,
        float gripDegrees,
        float spinAtStart,
        int turnedMask,
        boolean movedEgg,
        @Nullable EggSpot turnTo,
        float spinAtEnd) {
    /** The degrees between two of the four turns about its long axis in which an egg can rest. */
    public static final float QUARTER_TURN = 90;

    /** The place of an event that has no egg. */
    public static final int NO_PLACE = -1;

    /** An arm that stands at rest. */
    public static final ArmEvent AT_REST =
            new ArmEvent(Kind.REST, NO_PLACE, 0, 0, HandPose.REST, HandPose.REST, 0, 0, 0);

    /** The first number that is no mask of egg places. */
    private static final int MASK_END = 1 << IncubatorRules.EGG_PLACES;

    private static final Codec<Integer> TURNED_MASK = Codec.intRange(0, MASK_END - 1);

    private static final Codec<Float> FINITE = Codec.FLOAT.validate(ArmEvent::checkedAngle);

    /** The saved and synced form. Each value that the constructor refuses is an error. */
    public static final Codec<ArmEvent> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    Step.CODEC.forGetter(ArmEvent::step),
                                    Codec.LONG
                                            .fieldOf("start_game_time")
                                            .forGetter(ArmEvent::startGameTime),
                                    HandPose.CODEC.fieldOf("from").forGetter(ArmEvent::from),
                                    HandPose.CODEC.fieldOf("to").forGetter(ArmEvent::to),
                                    FINITE.fieldOf("grip_degrees").forGetter(ArmEvent::gripDegrees),
                                    FINITE.fieldOf("spin_at_start")
                                            .forGetter(ArmEvent::spinAtStart),
                                    TURNED_MASK
                                            .fieldOf("turned_mask")
                                            .forGetter(ArmEvent::turnedMask),
                                    FINITE.optionalFieldOf("spin_at_end")
                                            .forGetter(ArmEvent::savedSpinAtEnd))
                            .apply(instance, ArmEvent::fromSave));

    /** Makes a move with no egg to settle. */
    public ArmEvent(
            Kind kind,
            int place,
            long startGameTime,
            int chainStep,
            HandPose from,
            HandPose to,
            float gripDegrees,
            float spinAtStart,
            int turnedMask) {
        this(
                kind,
                place,
                startGameTime,
                chainStep,
                from,
                to,
                gripDegrees,
                spinAtStart,
                turnedMask,
                false);
    }

    /** Makes a move in which an egg keeps its direction. A turn has half a turn about the egg. */
    public ArmEvent(
            Kind kind,
            int place,
            long startGameTime,
            int chainStep,
            HandPose from,
            HandPose to,
            float gripDegrees,
            float spinAtStart,
            int turnedMask,
            boolean movedEgg) {
        this(
                kind,
                place,
                startGameTime,
                chainStep,
                from,
                to,
                gripDegrees,
                spinAtStart,
                turnedMask,
                movedEgg,
                null,
                usualSpinAtEnd(kind, chainStep, spinAtStart));
    }

    /**
     * Checks the values against the kind.
     *
     * @throws IllegalArgumentException if an arm at rest has an egg place or a chain step, if
     *     another event has none, if a moved egg has no return, if a new direction has no turn, or
     *     if an angle is not finite
     * @throws IndexOutOfBoundsException if the mask has a bit for no egg place
     */
    public ArmEvent {
        if (!isStep(kind, place, chainStep, movedEgg, turnTo)) {
            throw new IllegalArgumentException(
                    "no " + kind + " with place " + place + " and chain step " + chainStep);
        }
        if (!Float.isFinite(gripDegrees)
                || !Float.isFinite(spinAtStart)
                || !Float.isFinite(spinAtEnd)) {
            throw new IllegalArgumentException(
                    "not finite: grip "
                            + gripDegrees
                            + ", spin "
                            + spinAtStart
                            + " to "
                            + spinAtEnd);
        }
        Objects.checkIndex(turnedMask, MASK_END);
    }

    /** Only an arm at rest has no egg place and no chain step. */
    private static boolean isStep(
            Kind kind, int place, int chainStep, boolean movedEgg, @Nullable EggSpot turnTo) {
        if ((movedEgg && kind != Kind.RETURN) || (turnTo != null && kind != Kind.TURN)) {
            return false;
        }
        return kind == Kind.REST
                ? place == NO_PLACE && chainStep == 0
                : place >= 0 && place < IncubatorRules.EGG_PLACES && chainStep >= 1;
    }

    private static DataResult<Float> checkedAngle(float degrees) {
        return Float.isFinite(degrees)
                ? DataResult.success(degrees)
                : DataResult.error(() -> "Not a finite angle: " + degrees);
    }

    private Step step() {
        return new Step(kind, place, chainStep, movedEgg, Optional.ofNullable(turnTo));
    }

    /** Returns the spin at the end when it is not the one of an event with none in its save. */
    private Optional<Float> savedSpinAtEnd() {
        return spinAtEnd == usualSpinAtEnd(kind, chainStep, spinAtStart)
                ? Optional.empty()
                : Optional.of(spinAtEnd);
    }

    private static float usualSpinAtEnd(Kind kind, int chainStep, float spinAtStart) {
        return kind == Kind.TURN ? spinAtStart + 2 * QUARTER_TURN * sense(chainStep) : spinAtStart;
    }

    /** Returns 1 or -1: each next turn of a chain rolls the claw to the other side. */
    static int sense(int chainStep) {
        return chainStep % 2 == 0 ? -1 : 1;
    }

    /**
     * Returns this turn with another end.
     *
     * @param newSpot where the egg lies after the turn, or null when it keeps its direction
     * @param quarterTurns the quarter turns about the long axis, to the side of the chain step
     */
    public ArmEvent endingAt(@Nullable EggSpot newSpot, int quarterTurns) {
        return new ArmEvent(
                kind,
                place,
                startGameTime,
                chainStep,
                from,
                to,
                gripDegrees,
                spinAtStart,
                turnedMask,
                movedEgg,
                newSpot,
                spinAtStart + quarterTurns * QUARTER_TURN * sense(chainStep));
    }

    /** Returns the same move with a later start. */
    public ArmEvent delayed(long ticks) {
        return new ArmEvent(
                kind,
                place,
                startGameTime + ticks,
                chainStep,
                from,
                to,
                gripDegrees,
                spinAtStart,
                turnedMask,
                movedEgg,
                turnTo,
                spinAtEnd);
    }

    /**
     * Returns the move back from this turn. An egg that stays on the bed settles from the direction
     * and the spin of this tick.
     *
     * @param hand the hand in this tick
     * @param moved whether the egg of the turn is still in its place
     */
    public ArmEvent startReturn(long gameTime, HandPose hand, boolean moved) {
        return new ArmEvent(
                Kind.RETURN,
                place,
                gameTime,
                chainStep,
                hand,
                ArmTimeline.eggGrip(this, gameTime),
                gripDegrees,
                moved ? ArmTimeline.eggSpin(this, gameTime, 0) : 0,
                0,
                moved);
    }

    /**
     * Adds each spot on the way of an egg that a turn swings to a new direction, and the new one
     * last. Every other move adds none.
     *
     * @param spots gets the spots
     * @param count the spots that are in the array already
     * @return the spots that are in the array now
     */
    public int addWay(EggSpot[] spots, int count) {
        if (turnTo == null) {
            return count;
        }
        int steps = ArmSolver.stepsBetween(to, turnTo);
        for (int step = 1; step <= steps; step++) {
            spots[count + step - 1] = ArmSolver.between(to, turnTo, (double) step / steps);
        }
        return count + steps;
    }

    /** Keeps the arm on the same path when the player takes a moved egg out. */
    public ArmEvent withoutMovedEgg() {
        return new ArmEvent(
                kind, place, startGameTime, chainStep, from, to, gripDegrees, 0, turnedMask);
    }

    private static ArmEvent fromSave(
            Step step,
            long startGameTime,
            HandPose from,
            HandPose to,
            float gripDegrees,
            float spinAtStart,
            int turnedMask,
            Optional<Float> spinAtEnd) {
        return new ArmEvent(
                step.kind,
                step.place,
                startGameTime,
                step.chainStep,
                from,
                to,
                gripDegrees,
                spinAtStart,
                turnedMask,
                step.movedEgg,
                step.turnTo.orElse(null),
                spinAtEnd.orElse(usualSpinAtEnd(step.kind, step.chainStep, spinAtStart)));
    }

    /** The saved values that depend on each other, checked before an event is made. */
    private record Step(
            Kind kind, int place, int chainStep, boolean movedEgg, Optional<EggSpot> turnTo) {
        private static final MapCodec<Step> UNCHECKED =
                RecordCodecBuilder.mapCodec(instance ->
                        instance.group(
                                        Kind.CODEC.fieldOf("kind").forGetter(Step::kind),
                                        Codec.INT.fieldOf("place").forGetter(Step::place),
                                        Codec.INT.fieldOf("chain_step").forGetter(Step::chainStep),
                                        Codec.BOOL
                                                .optionalFieldOf("moved_egg", false)
                                                .forGetter(Step::movedEgg),
                                        EggSpot.CODEC
                                                .optionalFieldOf("turn_to")
                                                .forGetter(Step::turnTo))
                                .apply(instance, Step::new));

        private static final MapCodec<Step> CODEC = UNCHECKED.validate(Step::checked);

        private DataResult<Step> checked() {
            return isStep(kind, place, chainStep, movedEgg, turnTo.orElse(null))
                    ? DataResult.success(this)
                    : DataResult.error(() -> "Not a step of the arm: " + this);
        }
    }

    /** What the arm does in an event. */
    public enum Kind {
        /** The arm stands beside the lid. */
        REST("rest"),

        /** The arm goes to an egg and turns it. */
        TURN("turn"),

        /** The arm goes back to its place beside the lid. */
        RETURN("return");

        private static final Kind[] kinds = values();

        /** The saved and synced form: the id. An unknown id is an error. */
        static final Codec<Kind> CODEC = Codec.STRING.comapFlatMap(Kind::byId, Kind::id);

        private final String id;

        Kind(String id) {
            this.id = id;
        }

        private String id() {
            return id;
        }

        private static DataResult<Kind> byId(String id) {
            for (Kind kind : kinds) {
                if (kind.id.equals(id)) {
                    return DataResult.success(kind);
                }
            }
            return DataResult.error(() -> "Unknown move of the arm: " + id);
        }
    }
}
