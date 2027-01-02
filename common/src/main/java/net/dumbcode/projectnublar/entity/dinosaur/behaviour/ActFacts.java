package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

import java.util.Objects;
import net.dumbcode.projectnublar.api.animation.Act;
import org.jetbrains.annotations.Nullable;

/**
 * What is true of a standing dinosaur when it asks {@link ActRules} for its next small act. Made
 * for one ask. Immutable.
 *
 * @param now the game time
 * @param stand the stand of now
 * @param body the animal
 * @param event what just happened, or {@link Event#NONE}. The same event with the same time can be
 *     given at each ask: it is one reason
 * @param eventAt the game time at which that happened. Its reason is dropped {@value
 *     ActMemory#KEPT_TICKS} ticks later
 * @param somebody the one near it that counts at this ask, or null for nobody
 */
public record ActFacts(
        long now, Stand stand, Body body, Event event, long eventAt, @Nullable Somebody somebody) {
    /** In place of the ticks that are left of a stand: it has no end yet. */
    public static final int NO_LIMIT = Integer.MAX_VALUE;

    /** In place of the time at which a flag of somebody came up: it is not up. */
    public static final long NOT_DUE = -1;

    /** Checks each part. */
    public ActFacts {
        Objects.requireNonNull(stand, "stand");
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(event, "event");
    }

    /** What can just have happened to the animal. */
    public enum Event {
        /** Nothing. */
        NONE,
        /** A walk ended at a place that it knows. */
        ARRIVED,
        /** A walk ended at a place where it has not been lately. */
        ARRIVED_AT_NEW_PLACE,
        /** A stop of an urgent search began. */
        URGENT_STOP,
        /** Its startle ended, and no threat stands near any more. */
        STARTLE_OVER,
        /** It ended a drink. */
        DRINK_OVER,
        /** It ended a meal. */
        MEAL_OVER,
        /** It got up from its sleep. */
        GOT_UP,
        /** It came out of the water and is wet. */
        WET_SHAKE_DUE
    }

    /**
     * The stand of now.
     *
     * @param sinceTicks the ticks since this stop began. They grow by one in each tick of the game
     *     time, so a stop is known by the time at which it began
     * @param leftTicks the ticks until this stand ends, or {@link #NO_LIMIT}
     * @param mood the mood of this stand
     */
    public record Stand(int sinceTicks, int leftTicks, ActRules.Mood mood) {
        /** Checks the mood. */
        public Stand {
            Objects.requireNonNull(mood, "mood");
        }
    }

    /**
     * The animal itself.
     *
     * @param isHungry whether it is hungry
     * @param isTired whether its stamina is below the line
     * @param isAbed whether it lies, or is in its sleep window
     * @param eatsMeat whether its diet has meat
     * @param eatsPlants whether its diet has plants
     * @param isAtPlants whether it stands on grass or beside a plant of its diet
     * @param isInRain whether it rains on it
     * @param ticksToBed the ticks until its next sleep window
     * @param ticksSinceUp the ticks of the game time since it got up
     * @param checkFactor {@link GeneTuning#checkFactor()}
     * @param nearBlocks {@code behaviour.look_at_player_radius}: how near somebody who stands must
     *     be to count
     */
    public record Body(
            boolean isHungry,
            boolean isTired,
            boolean isAbed,
            boolean eatsMeat,
            boolean eatsPlants,
            boolean isAtPlants,
            boolean isInRain,
            int ticksToBed,
            int ticksSinceUp,
            double checkFactor,
            double nearBlocks) {}

    /**
     * Somebody near the animal. Each of the four flags is given as the game time at which it came
     * up, or {@link #NOT_DUE}. So a flag that goes down and comes up again is another reason, also
     * when the animal did not ask in between.
     *
     * @param id the id of the entity
     * @param isOwnGroup whether it belongs to the group of the animal
     * @param side the side of the body on which it is, {@link Act.Side#LEFT} or {@link
     *     Act.Side#RIGHT}
     * @param distanceBlocks how far it is
     * @param isNew whether the animal does not know it yet
     * @param arrivedAt the game time at which the animal met it: now new, or back after a long time
     * @param ticksNotSeen how long the animal had not seen it before that
     * @param standsStill whether it does not move
     * @param ticksWatched how long the animal has watched it after a look at it
     * @param isInPersonalSpace whether it is inside the personal space of the animal
     * @param attention how much it still counts, 1 for somebody new to 0 for one that the animal is
     *     used to
     * @param lookDueAt when a look at it became due
     * @param snortDueAt when a warning to it became due
     * @param greetDueAt when a greeting became due
     * @param lostAt when the animal lost it behind cover
     */
    public record Somebody(
            int id,
            boolean isOwnGroup,
            Act.Side side,
            double distanceBlocks,
            boolean isNew,
            long arrivedAt,
            int ticksNotSeen,
            boolean standsStill,
            int ticksWatched,
            boolean isInPersonalSpace,
            double attention,
            long lookDueAt,
            long snortDueAt,
            long greetDueAt,
            long lostAt) {
        /**
         * Checks the side.
         *
         * @throws IllegalArgumentException for {@link Act.Side#BOTH}
         */
        public Somebody {
            Objects.requireNonNull(side, "side");
            if (side == Act.Side.BOTH) {
                throw new IllegalArgumentException("Somebody " + id + " is on no side");
            }
        }
    }
}
