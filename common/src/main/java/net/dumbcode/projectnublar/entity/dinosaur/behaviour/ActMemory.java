package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.api.animation.Act;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.ActFacts.Event;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.ActFacts.Somebody;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/**
 * What one dinosaur has decided about its small acts: {@link ActRules} gives each reason one draw,
 * and this knows which reasons had theirs and which still wait. It is not saved. One per animal,
 * for the server's game thread. It makes no objects after its constructor.
 */
public final class ActMemory {
    /** An event is no reason any more this long after it happened (a guess). */
    public static final int KEPT_TICKS = 300;

    /** The ticks before its bedtime in which an animal can yawn. */
    static final int BED_YAWN_TICKS = 2_400;

    /** The ticks after it got up in which an animal can yawn (a guess). */
    static final int WAKE_YAWN_TICKS = 600;

    /** The least ticks between two draws for a head shake in the rain (a guess). */
    static final int RAIN_TICKS = 1_200;

    /** After a draw for a claw tap the same somebody gets no other one for this long. */
    static final int TAP_AGAIN_TICKS = 400;

    /** The least part of the time between two check looks. The most is this and 1. */
    private static final double LEAST_CHECK_SHARE = 0.5;

    /** How many somebodies it remembers. */
    private static final int MOST_KNOWN = 8;

    /** The two looks of a stop of a search. */
    private static final int NEED_LOOKS = 2;

    /** No game time. */
    private static final long NEVER = -1;

    /** Nothing was drawn yet. */
    private static final int NOT_DRAWN = -1;

    private static final List<List<Act>> RELAXED_ORDERS =
            List.of(
                    List.of(Act.SCRATCH, Act.SECOND_POSE, Act.SNIFF_GROUND),
                    List.of(Act.SCRATCH, Act.SNIFF_GROUND, Act.SECOND_POSE),
                    List.of(Act.SECOND_POSE, Act.SCRATCH, Act.SNIFF_GROUND),
                    List.of(Act.SECOND_POSE, Act.SNIFF_GROUND, Act.SCRATCH),
                    List.of(Act.SNIFF_GROUND, Act.SCRATCH, Act.SECOND_POSE),
                    List.of(Act.SNIFF_GROUND, Act.SECOND_POSE, Act.SCRATCH));

    /** What somebody can be a reason for, but for the claw tap, which has a time of its own. */
    enum Reason {
        SNORT(0),
        PEEK(1),
        HEAD_TILT(2),
        TWO_LEGS(3),
        GREET(4),
        LOOK(5),
        SNIFF_AIR(6);

        private static final int COUNT = values().length;

        /** Its place in {@link Known#decided}. */
        private final int slot;

        Reason(int slot) {
            this.slot = slot;
        }

        /** Returns since when this is a reason: another time is another reason. */
        private long dueAt(Somebody somebody) {
            return switch (this) {
                case SNORT -> somebody.snortDueAt();
                case PEEK -> somebody.lostAt();
                case HEAD_TILT, TWO_LEGS, SNIFF_AIR -> somebody.arrivedAt();
                case GREET -> somebody.greetDueAt();
                case LOOK -> somebody.lookDueAt();
            };
        }
    }

    /** What was decided about one somebody. */
    private static final class Known {
        private int id;
        private long namedAt = NEVER;
        private long tappedAt = NEVER;
        private long lookDrawnAt = NEVER;

        /** By {@link Reason#slot}: the time of the reason that had its draw. */
        private final long[] decided = new long[Reason.COUNT];

        private void begin(int newId) {
            this.id = newId;
            this.tappedAt = NEVER;
            this.lookDrawnAt = NEVER;
            Arrays.fill(this.decided, NEVER);
        }
    }

    /** The last time of one kind of event, and whether that one still waits for its draw. */
    private static final class Kept {
        private long at = NEVER;
        private boolean isWaiting;
    }

    private final Known[] known = new Known[MOST_KNOWN];
    private final Map<Event, Kept> events = new EnumMap<>(Event.class);

    /** The last act that played to its end. */
    private @Nullable Act lastAct;

    // This stop.

    private long stopBegan = NEVER;
    private boolean isSomebodyDecided;
    private int needLooks;
    private Act.Side needSide = Act.Side.LEFT;
    private final EnumSet<Act> needSniffs = EnumSet.noneOf(Act.class);
    private boolean isSneezeOpen;

    /** After how many ticks of this stop a relaxed act can come. */
    private int relaxedAfter = NOT_DRAWN;

    private List<Act> relaxedOrder = RELAXED_ORDERS.getFirst();
    private final EnumSet<Act> relaxedDrawn = EnumSet.noneOf(Act.class);
    private boolean wasRelaxed;

    // The urgent search.

    /** The side of the next urgent look; null before the first one was drawn. */
    private Act.@Nullable Side urgentSide;

    private ActRules.@Nullable Pick urgentLook;

    // The yawns.

    /** The next bedtime in game time, as the last ask had it; {@link #NEVER} when it is far. */
    private long bedAt = NEVER;

    /** How long before that bedtime the animal can yawn. */
    private int bedYawnTicks;

    private boolean isBedYawnDecided;
    private long wokeDecided = Long.MIN_VALUE;
    private boolean isTiredDecided;

    private long rainDrawnAt = NEVER;

    // The check looks.

    private long nextCheckLook = NEVER;
    private Act.Side checkSide = Act.Side.LEFT;
    private ActRules.@Nullable Pick checkLook;

    /** A memory with nothing in it. */
    public ActMemory() {
        for (int i = 0; i < MOST_KNOWN; i++) {
            this.known[i] = new Known();
        }
        for (Event event : Event.values()) {
            this.events.put(event, new Kept());
        }
    }

    /**
     * Keeps an event until it had its draw or its {@value #KEPT_TICKS} ticks are over. For an event
     * that comes while an act plays; {@link ActRules#next} does the same with the event of its
     * facts.
     *
     * @param at the game time at which it happened. The same event with the same time is one event
     */
    public void keep(Event event, long at) {
        Kept kept = this.events.get(event);
        if (event != Event.NONE && kept.at != at) {
            kept.at = at;
            kept.isWaiting = true;
        }
    }

    /**
     * Takes note that an act played to its end. An act that was cut is not told here: it counts as
     * no act, and an urgent look that was cut comes again to the same side.
     *
     * @param pick the very object that {@link ActRules#next} gave
     */
    public void ended(ActRules.Pick pick) {
        this.lastAct = pick.act();
        if (pick.act() == Act.SNIFF_GROUND) {
            this.isSneezeOpen = true;
        }
        // By identity: a look at somebody can be equal to a check look.
        if (pick == this.checkLook) {
            this.checkSide = pick.side().other();
        }
        if (pick == this.urgentLook) {
            this.urgentSide = pick.side().other();
        }
    }

    /** Sets the game time of the next look for danger, in place of the one that was drawn. */
    public void setNextCheckLook(long gameTime) {
        this.nextCheckLook = gameTime;
    }

    /** Returns the game time of the next look for danger, or -1 before the first ask. */
    public long nextCheckLook() {
        return this.nextCheckLook;
    }

    /**
     * Returns the game time of the last draw for a look at somebody, also of one that failed; -1
     * for none, and for somebody that it does not remember.
     */
    public long lookDrawnAt(int somebodyId) {
        Known entry = this.find(somebodyId);
        return entry == null ? NEVER : entry.lookDrawnAt;
    }

    /** Takes the facts of an ask in, before any rule reads this memory. */
    void observe(ActFacts facts, IdleHabits habits, RandomSource random) {
        long now = facts.now();
        long began = now - facts.stand().sinceTicks();
        if (began != this.stopBegan) {
            this.beginStop(began);
        }
        this.keep(facts.event(), facts.eventAt());
        if (!facts.body().isTired()) {
            this.isTiredDecided = false;
        }
        this.observeBedtime(now, facts.body().ticksToBed(), random);
        if (this.nextCheckLook == NEVER) {
            this.drawNextCheckLook(facts, habits, random);
        }
        Known entry = facts.somebody() == null ? null : this.find(facts.somebody().id());
        if (entry != null) {
            entry.namedAt = now;
        }
    }

    private void beginStop(long began) {
        this.stopBegan = began;
        this.isSomebodyDecided = false;
        this.needLooks = 0;
        this.needSniffs.clear();
        this.isSneezeOpen = false;
        this.relaxedAfter = NOT_DRAWN;
        this.relaxedDrawn.clear();
        this.wasRelaxed = false;
    }

    /** Draws the moment of the yawn once for each bedtime. */
    private void observeBedtime(long now, int ticksToBed, RandomSource random) {
        if (ticksToBed <= 0 || ticksToBed > BED_YAWN_TICKS) {
            this.bedAt = NEVER;
            return;
        }
        if (this.bedAt == NEVER || now > this.bedAt) {
            this.bedYawnTicks = 1 + random.nextInt(BED_YAWN_TICKS);
            this.isBedYawnDecided = false;
        }
        this.bedAt = now + ticksToBed;
    }

    /** Returns the last act that played to its end, or null before the first. */
    @Nullable
    Act lastAct() {
        return this.lastAct;
    }

    // Each "take" below answers whether the reason still waits for its draw, and marks it as
    // decided when it does. The caller then makes the one draw.

    /** Returns whether an event still waits for its draw. */
    boolean isWaiting(Event event, long now) {
        Kept kept = this.events.get(event);
        return kept.isWaiting && now - kept.at <= KEPT_TICKS;
    }

    /** Marks an event as decided. */
    void decide(Event event) {
        this.events.get(event).isWaiting = false;
    }

    /** Returns whether somebody is a reason that had no draw yet. */
    boolean isOpen(Somebody somebody, Reason reason) {
        long dueAt = reason.dueAt(somebody);
        if (dueAt == ActFacts.NOT_DUE) {
            return false;
        }
        Known entry = this.find(somebody.id());
        return entry == null || entry.decided[reason.slot] != dueAt;
    }

    /** Marks a reason of somebody as decided. */
    void decide(Somebody somebody, Reason reason, long now) {
        Known entry = this.findOrBegin(somebody.id(), now);
        entry.decided[reason.slot] = reason.dueAt(somebody);
        if (reason == Reason.LOOK) {
            entry.lookDrawnAt = now;
        }
    }

    /** Returns whether the last draw for a claw tap at somebody is long enough ago. */
    boolean isTapOpen(Somebody somebody, long now) {
        Known entry = this.find(somebody.id());
        return entry == null || entry.tappedAt == NEVER || now - entry.tappedAt >= TAP_AGAIN_TICKS;
    }

    /** Marks the claw tap at somebody as decided. */
    void decideTap(Somebody somebody, long now) {
        this.findOrBegin(somebody.id(), now).tappedAt = now;
    }

    private @Nullable Known find(int id) {
        for (Known entry : this.known) {
            if (entry.namedAt != NEVER && entry.id == id) {
                return entry;
            }
        }
        return null;
    }

    /** With no free entry, the one that was not named for the longest time goes. */
    private Known findOrBegin(int id, long now) {
        Known entry = this.find(id);
        if (entry == null) {
            entry = this.known[0];
            for (Known other : this.known) {
                if (other.namedAt < entry.namedAt) {
                    entry = other;
                }
            }
            entry.begin(id);
        }
        entry.namedAt = now;
        return entry;
    }

    /** Returns whether somebody had the one draw of this stop of a search. */
    boolean isSomebodyDecided() {
        return this.isSomebodyDecided;
    }

    /** Marks somebody as decided for this stop of a search. */
    void decideSomebody() {
        this.isSomebodyDecided = true;
    }

    /** Returns how many of the two looks of this stop of a search were taken. */
    int needLooks() {
        return this.needLooks;
    }

    /** Returns whether this stop of a search still owes a look. */
    boolean owesNeedLook() {
        return this.needLooks < NEED_LOOKS;
    }

    /** Takes the next look of this stop of a search. The first side comes by chance. */
    Act.Side takeNeedSide(RandomSource random) {
        this.needSide = this.needLooks == 0 ? sideByChance(random) : this.needSide.other();
        this.needLooks++;
        return this.needSide;
    }

    /** Returns whether a sniff had no draw yet in this stop of a search. */
    boolean isNeedSniffOpen(Act sniff) {
        return !this.needSniffs.contains(sniff);
    }

    /** Marks a sniff as decided for this stop of a search. */
    void decideNeedSniff(Act sniff) {
        this.needSniffs.add(sniff);
    }

    /** Returns the side of the one look of an urgent stop: not that of the last one that ended. */
    Act.Side urgentSide(RandomSource random) {
        if (this.urgentSide == null) {
            this.urgentSide = sideByChance(random);
        }
        return this.urgentSide;
    }

    /** Takes note of the look of an urgent stop, to know it when it ends. */
    void startUrgentLook(ActRules.Pick look) {
        this.urgentLook = look;
    }

    private static Act.Side sideByChance(RandomSource random) {
        return random.nextBoolean() ? Act.Side.LEFT : Act.Side.RIGHT;
    }

    /** Returns whether the last ground sniff of this stop had no draw for a sneeze yet. */
    boolean isSneezeOpen() {
        return this.isSneezeOpen;
    }

    /** Marks the sneeze as decided. */
    void decideSneeze() {
        this.isSneezeOpen = false;
    }

    /** Takes the yawn before this bedtime. */
    boolean takeBedYawn(int ticksToBed) {
        boolean isDue =
                this.bedAt != NEVER && !this.isBedYawnDecided && ticksToBed <= this.bedYawnTicks;
        this.isBedYawnDecided |= isDue;
        return isDue;
    }

    /** Takes the yawn after it got up. */
    boolean takeWakeYawn(long now, int ticksSinceUp) {
        long woke = now - ticksSinceUp;
        boolean isDue = ticksSinceUp < WAKE_YAWN_TICKS && this.wokeDecided != woke;
        if (isDue) {
            this.wokeDecided = woke;
        }
        return isDue;
    }

    /** Takes the yawn of an animal whose stamina fell below the line. */
    boolean takeTiredYawn(boolean isTired) {
        boolean isDue = isTired && !this.isTiredDecided;
        this.isTiredDecided |= isDue;
        return isDue;
    }

    /** Returns whether the last draw for a head shake in the rain is long enough ago. */
    boolean isRainShakeOpen(long now) {
        return this.rainDrawnAt == NEVER || now - this.rainDrawnAt >= RAIN_TICKS;
    }

    /** Marks the head shake in the rain as decided. */
    void decideRainShake(long now) {
        this.rainDrawnAt = now;
    }

    /** Returns the side of the next look for danger. The looks that ended take turns. */
    Act.Side checkSide() {
        return this.checkSide;
    }

    /** Takes note of a look for danger that starts, and draws the time of the next one. */
    void startCheckLook(
            ActRules.Pick look, ActFacts facts, IdleHabits habits, RandomSource random) {
        this.checkLook = look;
        this.drawNextCheckLook(facts, habits, random);
    }

    private void drawNextCheckLook(ActFacts facts, IdleHabits habits, RandomSource random) {
        double middle = habits.looks().checkEveryTicks() * facts.body().checkFactor();
        this.nextCheckLook =
                facts.now() + (long) (middle * (LEAST_CHECK_SHARE + random.nextDouble()));
    }

    /**
     * Returns whether this stop has lasted long enough for its relaxed act and had none yet. The
     * time and the order of the acts are drawn at the first ask that can need them.
     */
    boolean isRelaxedDue(int sinceTicks, InclusiveRange<Integer> afterTicks, RandomSource random) {
        int least = afterTicks.minInclusive();
        if (this.wasRelaxed || sinceTicks < least) {
            return false;
        }
        if (this.relaxedAfter == NOT_DRAWN) {
            this.relaxedAfter = random.nextIntBetweenInclusive(least, afterTicks.maxInclusive());
            this.relaxedOrder = RELAXED_ORDERS.get(random.nextInt(RELAXED_ORDERS.size()));
        }
        return sinceTicks >= this.relaxedAfter;
    }

    /** Returns the relaxed acts in the order of this stop. */
    List<Act> relaxedOrder() {
        return this.relaxedOrder;
    }

    /** Returns whether a relaxed act had no draw yet in this stop. */
    boolean isRelaxedOpen(Act act) {
        return !this.relaxedDrawn.contains(act);
    }

    /** Marks a relaxed act as decided for this stop. */
    void decideRelaxed(Act act) {
        this.relaxedDrawn.add(act);
    }

    /** Takes note that this stop has its relaxed act. */
    void startRelaxed() {
        this.wasRelaxed = true;
    }
}
