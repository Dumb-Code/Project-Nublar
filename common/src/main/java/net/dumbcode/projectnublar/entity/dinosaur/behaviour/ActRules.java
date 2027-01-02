package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.api.animation.Act;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.ActFacts.Body;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.ActFacts.Event;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.ActFacts.Somebody;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.ActMemory.Reason;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/**
 * Picks the small act of a standing dinosaur: a look, a sniff, a scratch, a yawn. This is the one
 * place that picks an act. Every act has a reason, and with no reason the animal stands and
 * breathes.
 *
 * <p>Somebody near comes before a need, and a need before the rest. Each reason has one draw, and a
 * failed draw uses it up. An act that the model cannot play, or that would not end before the stand
 * does, is passed by with no draw and keeps its reason. The act that played last waits while
 * another one has a reason that passes.
 *
 * <p>For the server's game thread. It makes one {@link Pick} for each pick and no other object.
 */
public final class ActRules {
    /** The chance of a shake of the body after a time in the water (lead). */
    public static final double WET_SHAKE_CHANCE = 0.75;

    /** A dinosaur watches somebody for this long before it taps its claw. */
    private static final int WATCHED_TICKS = 100;

    /** Who was not seen for this long gets a tilt of the head, as somebody new does. */
    private static final int FORGOTTEN_TICKS = 2_400;

    /** The nearest and the farthest somebody new for whom it stands up on two legs. */
    private static final double LEAST_RISE_BLOCKS = 12;

    private static final double MOST_RISE_BLOCKS = 24;

    /** The farthest somebody new whom it sniffs for. */
    private static final double SNIFF_BLOCKS = 16;

    /** A scratch needs a stop that has lasted this long. */
    private static final int SCRATCH_TICKS = 600;

    private ActRules() {
        throw new AssertionError("No ActRules instances");
    }

    /** What a look is for. */
    public enum LookPurpose {
        /** The act is no look. */
        NONE,
        /** To see who is there. */
        SOMEBODY,
        /** To find food or water. */
        NEED,
        /** To choose the next walk. */
        NEXT_WALK,
        /** To see the way that it will take. */
        WAY
    }

    /** What an animal does while it stands and strolls. */
    public enum Mood {
        /** Nothing presses it. */
        CALM,
        /** It is hungry or thirsty and knows no food or water. */
        SEARCHING,
        /** The same, and its bar is nearly empty. */
        SEARCHING_URGENT
    }

    /**
     * The act to play now.
     *
     * @param act the act
     * @param side the side to which it goes; {@link Act.Side#BOTH} for an act with no side
     * @param purpose what the look is for; {@link LookPurpose#NONE} for an act that is no look
     */
    public record Pick(Act act, Act.Side side, LookPurpose purpose) {
        /** Checks each part. */
        public Pick {
            Objects.requireNonNull(act, "act");
            Objects.requireNonNull(side, "side");
            Objects.requireNonNull(purpose, "purpose");
        }
    }

    /** How long each act of one model lasts. */
    @FunctionalInterface
    public interface ActLengths {
        /** Returns the ticks of an act with its blend, or 0 when the model cannot play it. */
        int ticksOf(Act act);
    }

    /**
     * Picks the next act. Call it only while no act plays. Each act that it gives is to start at
     * once; tell {@link ActMemory#ended} when it has played to its end.
     *
     * @param habits the chances and times of the species
     * @param lengths what the model of the animal can play
     * @param memory the memory of this animal. It is changed: each reason that had its draw is
     *     decided
     * @return the act, or null to stand and breathe
     */
    public static @Nullable Pick next(
            ActFacts facts,
            IdleHabits habits,
            ActLengths lengths,
            ActMemory memory,
            RandomSource random) {
        memory.observe(facts, habits, random);
        return switch (facts.stand().mood()) {
            case CALM -> calm(facts, habits, lengths, memory, random);
            case SEARCHING -> search(facts, habits, lengths, memory, random);
            case SEARCHING_URGENT -> urgentLook(facts, lengths, memory, random);
        };
    }

    private static @Nullable Pick calm(
            ActFacts facts,
            IdleHabits habits,
            ActLengths lengths,
            ActMemory memory,
            RandomSource random) {
        Pick pick = calm(facts, habits, lengths, memory, random, false);
        return pick == null ? calm(facts, habits, lengths, memory, random, true) : pick;
    }

    /**
     * One round over all rules of a calm animal.
     *
     * @param isRepeat whether this round is for the act that played last, or for all others
     */
    private static @Nullable Pick calm(
            ActFacts facts,
            IdleHabits habits,
            ActLengths lengths,
            ActMemory memory,
            RandomSource random,
            boolean isRepeat) {
        Pick pick = forSomebody(facts, habits, lengths, memory, random, isRepeat);
        if (pick == null) {
            pick = afterAnEvent(facts, habits, lengths, memory, random, isRepeat);
        }
        if (pick == null) {
            pick = ofItsBody(facts, habits, lengths, memory, random, isRepeat);
        }
        if (pick == null) {
            pick = checkLook(facts, habits, lengths, memory, random, isRepeat);
        }
        return pick == null ? relaxed(facts, habits, lengths, memory, random, isRepeat) : pick;
    }

    /** Whether the model has the act, the act fits into the stand, and it belongs to this round. */
    private static boolean fits(
            Act act, ActFacts facts, ActLengths lengths, ActMemory memory, boolean isRepeat) {
        int ticks = lengths.ticksOf(act);
        return ticks > 0
                && ticks <= facts.stand().leftTicks()
                && (act == memory.lastAct()) == isRepeat;
    }

    /** The one draw of a reason. The caller marks the reason as decided before it. */
    private static boolean passes(double chance, RandomSource random) {
        return random.nextDouble() < chance;
    }

    private static Pick act(Act act) {
        return new Pick(act, Act.Side.BOTH, LookPurpose.NONE);
    }

    private static Pick look(Act.Side side, LookPurpose purpose) {
        return new Pick(lookAct(side), side, purpose);
    }

    private static Act lookAct(Act.Side side) {
        return side == Act.Side.LEFT ? Act.LOOK_LEFT : Act.LOOK_RIGHT;
    }

    // Somebody near.

    private static @Nullable Pick forSomebody(
            ActFacts facts,
            IdleHabits habits,
            ActLengths lengths,
            ActMemory memory,
            RandomSource random,
            boolean isRepeat) {
        Somebody somebody = facts.somebody();
        if (somebody == null) {
            return null;
        }
        if (!somebody.isOwnGroup()) {
            Pick pick = forAStranger(somebody, facts, habits, lengths, memory, random, isRepeat);
            if (pick != null) {
                return pick;
            }
        }

        if (memory.isOpen(somebody, Reason.GREET)
                && fits(Act.GREET, facts, lengths, memory, isRepeat)) {
            memory.decide(somebody, Reason.GREET, facts.now());
            if (passes(habits.chanceOf(Act.GREET), random)) {
                return act(Act.GREET);
            }
        }
        if (isLookOpen(somebody, facts, lengths, memory, isRepeat)) {
            Pick pick = lookAt(somebody, facts, habits, memory, random);
            if (pick != null) {
                return pick;
            }
        }
        return isSniffOpen(somebody, facts, lengths, memory, isRepeat)
                ? sniffFor(somebody, facts, habits, memory, random)
                : null;
    }

    /** The acts that a member of its own group never gets, but for the sniff. */
    private static @Nullable Pick forAStranger(
            Somebody somebody,
            ActFacts facts,
            IdleHabits habits,
            ActLengths lengths,
            ActMemory memory,
            RandomSource random,
            boolean isRepeat) {
        long now = facts.now();
        if (memory.isOpen(somebody, Reason.SNORT)
                && fits(Act.SNORT, facts, lengths, memory, isRepeat)) {
            memory.decide(somebody, Reason.SNORT, now);
            if (passes(habits.chanceOf(Act.SNORT), random)) {
                return act(Act.SNORT);
            }
        }
        if ((facts.body().isHungry() || somebody.isInPersonalSpace())
                && isTapOpen(somebody, facts, lengths, memory, isRepeat)) {
            Pick pick = tapAt(somebody, facts, habits, memory, random);
            if (pick != null) {
                return pick;
            }
        }
        Act peek = somebody.side() == Act.Side.LEFT ? Act.PEEK_LEFT : Act.PEEK_RIGHT;
        if (memory.isOpen(somebody, Reason.PEEK) && fits(peek, facts, lengths, memory, isRepeat)) {
            memory.decide(somebody, Reason.PEEK, now);
            if (passes(habits.chanceOf(peek), random)) {
                return new Pick(peek, somebody.side(), LookPurpose.SOMEBODY);
            }
        }
        if (isTiltDue(somebody, facts.body())
                && memory.isOpen(somebody, Reason.HEAD_TILT)
                && fits(Act.HEAD_TILT, facts, lengths, memory, isRepeat)) {
            memory.decide(somebody, Reason.HEAD_TILT, now);
            if (passes(habits.chanceOf(Act.HEAD_TILT), random)) {
                return act(Act.HEAD_TILT);
            }
        }
        if (isRiseDue(somebody)
                && memory.isOpen(somebody, Reason.TWO_LEGS)
                && fits(Act.TWO_LEGS, facts, lengths, memory, isRepeat)) {
            memory.decide(somebody, Reason.TWO_LEGS, now);
            if (passes(habits.chanceOf(Act.TWO_LEGS), random)) {
                return new Pick(Act.TWO_LEGS, Act.Side.BOTH, LookPurpose.SOMEBODY);
            }
        }
        return null;
    }

    private static boolean isTiltDue(Somebody somebody, Body body) {
        return somebody.standsStill()
                && somebody.distanceBlocks() <= body.nearBlocks()
                && (somebody.isNew() || somebody.ticksNotSeen() >= FORGOTTEN_TICKS);
    }

    private static boolean isRiseDue(Somebody somebody) {
        return somebody.isNew()
                && somebody.distanceBlocks() >= LEAST_RISE_BLOCKS
                && somebody.distanceBlocks() <= MOST_RISE_BLOCKS;
    }

    private static boolean isTapOpen(
            Somebody somebody,
            ActFacts facts,
            ActLengths lengths,
            ActMemory memory,
            boolean isRepeat) {
        return !somebody.isOwnGroup()
                && somebody.ticksWatched() >= WATCHED_TICKS
                && memory.isTapOpen(somebody, facts.now())
                && fits(Act.CLAW_TAP, facts, lengths, memory, isRepeat);
    }

    private static @Nullable Pick tapAt(
            Somebody somebody,
            ActFacts facts,
            IdleHabits habits,
            ActMemory memory,
            RandomSource random) {
        memory.decideTap(somebody, facts.now());
        return passes(habits.chanceOf(Act.CLAW_TAP), random) ? act(Act.CLAW_TAP) : null;
    }

    private static boolean isLookOpen(
            Somebody somebody,
            ActFacts facts,
            ActLengths lengths,
            ActMemory memory,
            boolean isRepeat) {
        return memory.isOpen(somebody, Reason.LOOK)
                && fits(lookAct(somebody.side()), facts, lengths, memory, isRepeat);
    }

    private static @Nullable Pick lookAt(
            Somebody somebody,
            ActFacts facts,
            IdleHabits habits,
            ActMemory memory,
            RandomSource random) {
        memory.decide(somebody, Reason.LOOK, facts.now());
        return passes(habits.looks().chance() * somebody.attention(), random)
                ? look(somebody.side(), LookPurpose.SOMEBODY)
                : null;
    }

    private static boolean isSniffOpen(
            Somebody somebody,
            ActFacts facts,
            ActLengths lengths,
            ActMemory memory,
            boolean isRepeat) {
        return !somebody.isOwnGroup()
                && somebody.isNew()
                && somebody.distanceBlocks() <= SNIFF_BLOCKS
                && memory.isOpen(somebody, Reason.SNIFF_AIR)
                && fits(Act.SNIFF_AIR, facts, lengths, memory, isRepeat);
    }

    private static @Nullable Pick sniffFor(
            Somebody somebody,
            ActFacts facts,
            IdleHabits habits,
            ActMemory memory,
            RandomSource random) {
        memory.decide(somebody, Reason.SNIFF_AIR, facts.now());
        return passes(habits.chanceOf(Act.SNIFF_AIR), random) ? act(Act.SNIFF_AIR) : null;
    }

    // A need: the stop of a search.

    /**
     * Somebody gets one draw in such a stop, before the first of the two looks or after the second,
     * and never between them. The sniffs come last.
     */
    private static @Nullable Pick search(
            ActFacts facts,
            IdleHabits habits,
            ActLengths lengths,
            ActMemory memory,
            RandomSource random) {
        if (memory.needLooks() == 0) {
            Pick pick = forSomebodyInSearch(facts, habits, lengths, memory, random, false);
            if (pick == null) {
                pick = forSomebodyInSearch(facts, habits, lengths, memory, random, true);
            }
            if (pick != null) {
                return pick;
            }
        }
        // Each look starts whatever is left of the stand, which then lasts until it is done.
        while (memory.owesNeedLook()) {
            Act.Side side = memory.takeNeedSide(random);
            if (lengths.ticksOf(lookAct(side)) > 0) {
                return look(side, LookPurpose.NEED);
            }
        }

        Pick pick = afterTheLooks(facts, habits, lengths, memory, random, false);
        return pick == null ? afterTheLooks(facts, habits, lengths, memory, random, true) : pick;
    }

    private static @Nullable Pick afterTheLooks(
            ActFacts facts,
            IdleHabits habits,
            ActLengths lengths,
            ActMemory memory,
            RandomSource random,
            boolean isRepeat) {
        Pick pick = forSomebodyInSearch(facts, habits, lengths, memory, random, isRepeat);
        if (pick != null) {
            return pick;
        }
        if (isNeedSniffOpen(Act.SNIFF_AIR, facts, lengths, memory, isRepeat)) {
            memory.decideNeedSniff(Act.SNIFF_AIR);
            if (passes(habits.chanceOf(Act.SNIFF_AIR), random)) {
                return act(Act.SNIFF_AIR);
            }
        }
        if (facts.body().isHungry()
                && facts.body().eatsMeat()
                && isNeedSniffOpen(Act.SNIFF_GROUND, facts, lengths, memory, isRepeat)) {
            memory.decideNeedSniff(Act.SNIFF_GROUND);
            if (passes(habits.chanceOf(Act.SNIFF_GROUND), random)) {
                return act(Act.SNIFF_GROUND);
            }
        }
        return null;
    }

    private static boolean isNeedSniffOpen(
            Act sniff, ActFacts facts, ActLengths lengths, ActMemory memory, boolean isRepeat) {
        return memory.isNeedSniffOpen(sniff) && fits(sniff, facts, lengths, memory, isRepeat);
    }

    /** The first of three reasons that holds decides about somebody, also when its draw fails. */
    private static @Nullable Pick forSomebodyInSearch(
            ActFacts facts,
            IdleHabits habits,
            ActLengths lengths,
            ActMemory memory,
            RandomSource random,
            boolean isRepeat) {
        Somebody somebody = facts.somebody();
        if (somebody == null || memory.isSomebodyDecided()) {
            return null;
        }
        if (facts.body().isHungry() && isTapOpen(somebody, facts, lengths, memory, isRepeat)) {
            memory.decideSomebody();
            return tapAt(somebody, facts, habits, memory, random);
        }
        if (isLookOpen(somebody, facts, lengths, memory, isRepeat)) {
            memory.decideSomebody();
            return lookAt(somebody, facts, habits, memory, random);
        }
        if (isSniffOpen(somebody, facts, lengths, memory, isRepeat)) {
            memory.decideSomebody();
            return sniffFor(somebody, facts, habits, memory, random);
        }
        return null;
    }

    /** The one act of a stop of an urgent search. It starts whatever is left of the stand. */
    private static @Nullable Pick urgentLook(
            ActFacts facts, ActLengths lengths, ActMemory memory, RandomSource random) {
        if (!memory.isWaiting(Event.URGENT_STOP, facts.now())) {
            return null;
        }
        memory.decide(Event.URGENT_STOP);
        Act.Side side = memory.urgentSide(random);
        if (lengths.ticksOf(lookAct(side)) <= 0) {
            return null;
        }
        Pick look = look(side, LookPurpose.NEED);
        memory.startUrgentLook(look);
        return look;
    }

    // The rest: a calm animal.

    private static @Nullable Pick afterAnEvent(
            ActFacts facts,
            IdleHabits habits,
            ActLengths lengths,
            ActMemory memory,
            RandomSource random,
            boolean isRepeat) {
        double headChance = habits.chanceOf(Act.SHAKE_HEAD);
        if (isEventOpen(Event.WET_SHAKE_DUE, Act.SHAKE_BODY, facts, lengths, memory, isRepeat)
                && passesFor(Event.WET_SHAKE_DUE, WET_SHAKE_CHANCE, memory, random)) {
            return act(Act.SHAKE_BODY);
        }
        if (isEventOpen(Event.DRINK_OVER, Act.SHAKE_HEAD, facts, lengths, memory, isRepeat)
                && passesFor(Event.DRINK_OVER, headChance, memory, random)) {
            return act(Act.SHAKE_HEAD);
        }
        if (isEventOpen(Event.MEAL_OVER, Act.SHAKE_HEAD, facts, lengths, memory, isRepeat)
                && passesFor(Event.MEAL_OVER, headChance, memory, random)) {
            return act(Act.SHAKE_HEAD);
        }
        if (isEventOpen(Event.GOT_UP, Act.SHAKE_BODY, facts, lengths, memory, isRepeat)
                && passesFor(Event.GOT_UP, habits.chanceOf(Act.SHAKE_BODY), memory, random)) {
            return act(Act.SHAKE_BODY);
        }
        if (isEventOpen(Event.STARTLE_OVER, Act.LOOK_AROUND, facts, lengths, memory, isRepeat)
                && passesFor(
                        Event.STARTLE_OVER, habits.chanceOf(Act.LOOK_AROUND), memory, random)) {
            return new Pick(Act.LOOK_AROUND, Act.Side.BOTH, LookPurpose.SOMEBODY);
        }
        return null;
    }

    private static boolean isEventOpen(
            Event event,
            Act act,
            ActFacts facts,
            ActLengths lengths,
            ActMemory memory,
            boolean isRepeat) {
        return memory.isWaiting(event, facts.now()) && fits(act, facts, lengths, memory, isRepeat);
    }

    private static boolean passesFor(
            Event event, double chance, ActMemory memory, RandomSource random) {
        memory.decide(event);
        return passes(chance, random);
    }

    /** The sneeze, the yawn and the head shake in the rain. */
    private static @Nullable Pick ofItsBody(
            ActFacts facts,
            IdleHabits habits,
            ActLengths lengths,
            ActMemory memory,
            RandomSource random,
            boolean isRepeat) {
        if (memory.isSneezeOpen() && fits(Act.SNEEZE, facts, lengths, memory, isRepeat)) {
            memory.decideSneeze();
            if (passes(habits.chanceOf(Act.SNEEZE), random)) {
                return act(Act.SNEEZE);
            }
        }
        if (!facts.body().isAbed()
                && fits(Act.YAWN, facts, lengths, memory, isRepeat)
                && yawns(facts, habits.chanceOf(Act.YAWN), memory, random)) {
            return act(Act.YAWN);
        }
        if (facts.body().isInRain()
                && memory.isRainShakeOpen(facts.now())
                && fits(Act.SHAKE_HEAD, facts, lengths, memory, isRepeat)) {
            memory.decideRainShake(facts.now());
            if (passes(habits.chanceOf(Act.SHAKE_HEAD), random)) {
                return act(Act.SHAKE_HEAD);
            }
        }
        return null;
    }

    /** One draw for each of its three moments: before bed, after it got up, and tired. */
    private static boolean yawns(
            ActFacts facts, double chance, ActMemory memory, RandomSource random) {
        Body body = facts.body();
        return (memory.takeBedYawn(body.ticksToBed()) && passes(chance, random))
                || (memory.takeWakeYawn(facts.now(), body.ticksSinceUp()) && passes(chance, random))
                || (memory.takeTiredYawn(body.isTired()) && passes(chance, random));
    }

    /** The look for danger. Its time is drawn in place of a chance, so it has no draw. */
    private static @Nullable Pick checkLook(
            ActFacts facts,
            IdleHabits habits,
            ActLengths lengths,
            ActMemory memory,
            RandomSource random,
            boolean isRepeat) {
        Act.Side side = memory.checkSide();
        if (facts.now() < memory.nextCheckLook()
                || !fits(lookAct(side), facts, lengths, memory, isRepeat)) {
            return null;
        }
        Pick look = look(side, LookPurpose.SOMEBODY);
        memory.startCheckLook(look, facts, habits, random);
        return look;
    }

    private static @Nullable Pick relaxed(
            ActFacts facts,
            IdleHabits habits,
            ActLengths lengths,
            ActMemory memory,
            RandomSource random,
            boolean isRepeat) {
        int sinceTicks = facts.stand().sinceTicks();
        if (facts.somebody() != null
                || !memory.isRelaxedDue(sinceTicks, habits.relaxedAfterTicks(), random)) {
            return null;
        }
        List<Act> order = memory.relaxedOrder();
        for (int i = 0; i < order.size(); i++) {
            Act act = order.get(i);
            if (memory.isRelaxedOpen(act)
                    && hasRelaxedReason(act, facts)
                    && fits(act, facts, lengths, memory, isRepeat)) {
                memory.decideRelaxed(act);
                if (passes(habits.chanceOf(act), random)) {
                    memory.startRelaxed();
                    return act(act);
                }
            }
        }
        return null;
    }

    private static boolean hasRelaxedReason(Act act, ActFacts facts) {
        return switch (act) {
            case SCRATCH -> facts.stand().sinceTicks() >= SCRATCH_TICKS;
            case SNIFF_GROUND -> facts.body().eatsPlants() && facts.body().isAtPlants();
            default -> true;
        };
    }
}
