package net.dumbcode.projectnublar.incubator.rule;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;

/**
 * One move of the arm, with all that a client needs to pose it at any game time. Immutable.
 *
 * @param kind what the arm does
 * @param place the egg place of the turn or, in a return, of the turn before it; {@link #NO_PLACE}
 *     for an arm at rest
 * @param startGameTime the game tick at which the move starts
 * @param chainStep the number of that egg in the chain, from 1; 0 for an arm at rest
 * @param from the hand at the start of the move
 * @param to the hand at the egg's grip point; its roll and its claw are not used
 * @param gripDegrees the opening of each finger that holds the egg
 * @param spinAtStart the egg's turn about its long axis at the start, in degrees
 * @param turnedMask a bit for each egg place that this chain has turned
 * @param movedEgg whether the egg still in this place must settle during the return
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
        boolean movedEgg) {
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
                                            .forGetter(ArmEvent::turnedMask))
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

    /**
     * Checks the values against the kind.
     *
     * @throws IllegalArgumentException if an arm at rest has an egg place or a chain step, if
     *     another event has none, if a moved egg has no return, or if an angle is not finite
     * @throws IndexOutOfBoundsException if the mask has a bit for no egg place
     */
    public ArmEvent {
        if (!isStep(kind, place, chainStep, movedEgg)) {
            throw new IllegalArgumentException(
                    "no " + kind + " with place " + place + " and chain step " + chainStep);
        }
        if (!Float.isFinite(gripDegrees) || !Float.isFinite(spinAtStart)) {
            throw new IllegalArgumentException(
                    "not finite: grip " + gripDegrees + ", spin " + spinAtStart);
        }
        Objects.checkIndex(turnedMask, MASK_END);
    }

    /** Only an arm at rest has no egg place and no chain step. */
    private static boolean isStep(Kind kind, int place, int chainStep, boolean movedEgg) {
        if (movedEgg && kind != Kind.RETURN) {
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
        return new Step(kind, place, chainStep, movedEgg);
    }

    /** Returns the move back from this turn. Only a drag keeps the egg's shown angle. */
    public ArmEvent startReturn(long gameTime, HandPose hand, boolean moved) {
        return new ArmEvent(
                Kind.RETURN,
                place,
                gameTime,
                chainStep,
                hand,
                to,
                gripDegrees,
                moved ? ArmTimeline.eggSpin(this, gameTime, 0) : 0,
                0,
                moved);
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
            int turnedMask) {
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
                step.movedEgg);
    }

    /** The saved values that depend on each other, checked before an event is made. */
    private record Step(Kind kind, int place, int chainStep, boolean movedEgg) {
        private static final MapCodec<Step> UNCHECKED =
                RecordCodecBuilder.mapCodec(instance ->
                        instance.group(
                                        Kind.CODEC.fieldOf("kind").forGetter(Step::kind),
                                        Codec.INT.fieldOf("place").forGetter(Step::place),
                                        Codec.INT.fieldOf("chain_step").forGetter(Step::chainStep),
                                        Codec.BOOL
                                                .optionalFieldOf("moved_egg", false)
                                                .forGetter(Step::movedEgg))
                                .apply(instance, Step::new));

        private static final MapCodec<Step> CODEC = UNCHECKED.validate(Step::checked);

        private DataResult<Step> checked() {
            return isStep(kind, place, chainStep, movedEgg)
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
