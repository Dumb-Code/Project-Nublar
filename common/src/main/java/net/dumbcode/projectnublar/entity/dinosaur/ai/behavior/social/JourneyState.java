package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * The movement state of one herd: the {@link Phase} of its journey, the target, the need or the
 * missing things that drive it, the pause, the straggler wait, the drag, the way through deep water
 * and the close-up at its end, and the record of that end. Part of {@link DinoGroup}, which does
 * the steps that also touch the trail, the graze spots, the travel order or the herd area. It holds
 * ids and numbers only, no entity and no level. Game thread only.
 */
public final class JourneyState {

    /** Where the journey of a herd stands. Everything but {@link #NONE} is TRAVEL. */
    public enum Phase {
        /** No journey: the herd grazes. */
        NONE,
        /** The leader calls before it sets off. */
        CALLING,
        /** The herd is on its way. */
        WALKING,
        /** The leader walks slowly, because too many members are behind. */
        WAITING,
        /** The leader is down, and the journey goes on when it is up. */
        PAUSED,
        /** The leader waits on the far bank until the herd is across. */
        GATHERING,
        /** The leader has arrived, and the members go to their slots behind it. */
        SETTLING
    }

    /**
     * The stuck ladder found no way for a late member when it stays on its last rung for so many
     * looks in a row ({@link #followLate}). One that the rung set free gets on before that.
     */
    static final int LAST_RUNG_LOOKS = 12;

    /**
     * The members wait so long for a leader in land that does not tick; then another one leads
     * (start value).
     */
    static final int FROZEN_LEADER_TICKS = 100;

    /** Two looks that are farther apart do not see the same stop: the members stopped too. */
    static final int FROZEN_LOOK_GAP_TICKS = 40;

    private Phase phase = Phase.NONE;

    /**
     * Journeys started so far: a follower that did not run across a whole journey still sees the
     * count change.
     */
    private int journeys;

    private JourneyPolicy.Kind journeyKind = JourneyPolicy.Kind.ROAM;

    /** The need of the leader that drives an urgent journey; {@code null} for none. */
    private @Nullable HerdNeeds.Need need;

    /** What the home area of a pack lacked when its journey started (A15). */
    private JourneyPolicy.Missing missing = JourneyPolicy.Missing.NOTHING;

    private double journeyX;
    private double journeyY;
    private double journeyZ;
    private long settleStart = DinoGroup.UNSET;
    private int waitedTicks;

    /** The leader's navigation speed was slowed for stragglers and not restored yet. */
    private boolean leaderSlowed;

    /** The height of the leader's feet at the start of its jump; NaN while it does not jump. */
    private double jumpFeet = Double.NaN;

    private double jumpTop;

    /** How high every animal of the herd gets up ({@link LeaderJourney#roamJumpLimit}). */
    private HerdReach reach = HerdReach.ANY;

    private long pauseStartTick = DinoGroup.UNSET;

    /**
     * The herd left its slots to rest during this pause (ruling Q1, {@link
     * JourneyPolicy#herdSpreads}).
     */
    private boolean herdSpread;

    /**
     * Spreads so far ({@link #spreads}): a member compares it to notice a new one, even one it
     * slept through the start of.
     */
    private int spreads;

    /**
     * The leader is in its get-up during the pause (fix round 1: no spread, no lie-down at a rest
     * spot).
     */
    private boolean leaderRising;

    /**
     * Members {@code HerdNeeds.lieDown} marked tired, until the leader's tick checks them after the
     * pause ({@link #takeTiredMarks}).
     */
    private final List<UUID> tiredMarks = new ArrayList<>();

    /**
     * The last tick a straggler slow-walk start was logged, and whether the current one was ({@link
     * #mayLogStragglerStart}).
     */
    private long stragglerLogTick = DinoGroup.UNSET;

    private boolean stragglerStartLogged;

    /**
     * Where on the trail the leader began its last swim; NaN when no water lies behind the herd.
     */
    private double waterArc = Double.NaN;

    /** Where on the trail it came out of that water; NaN before. */
    private double landArc = Double.NaN;

    /** See {@link #shoreArc}. */
    private double shoreArc = Double.NaN;

    /**
     * The exact places at which the leader began and ended its last swim ({@link #waterMiddle}).
     */
    private double swimStart = Double.NaN;

    private double swimEnd = Double.NaN;

    private long gatherEnd = DinoGroup.UNSET;

    /**
     * Why the journey ends when the herd is gathered behind the water; {@code null} while it goes
     * on after that.
     */
    private JourneyPolicy.@Nullable End endAfterWater;

    /** See {@link #makesRoom}. */
    private boolean makesRoom;

    /** The herd stays close together because of the water ({@link #closesRanks}). */
    private boolean closesRanks;

    /**
     * The members that were not at their slot when the herd began to graze again, with the looks in
     * a row at which the stuck ladder had them on its last rung.
     */
    private final Map<UUID, Integer> late = new HashMap<>();

    /** When the herd began to graze with the {@link #late} members. */
    private long lateSince;

    /** The adults that stay with a young that cannot follow, each with it ({@link YoungGuard}). */
    private final Map<UUID, UUID> guards = new HashMap<>();

    /**
     * Where and when the journey started, for its end record; NaN when the leader's position was
     * not known.
     */
    private double journeyStartX = Double.NaN;

    private double journeyStartZ = Double.NaN;
    private long journeyStartTick = DinoGroup.UNSET;

    /** This journey's end is recorded ({@link #recordEnd}): one log line per journey. */
    private boolean endRecorded;

    private @Nullable JourneyPolicy.JourneyEnd unloggedEnd;

    /** What the log line of the end adds, such as who is late; empty for nothing. */
    private String endNote = "";

    private String lastEnd = "";

    private boolean hasPathEnd;
    private double pathEndX;
    private double pathEndZ;

    /** The tick of the last path end. */
    private long pathEndTick;

    /** The last tick in which another animal held the leader ({@link #leaderIsHeld}). */
    private long heldTick = DinoGroup.UNSET;

    /**
     * Since when a held leader gets no nearer to its target, and how far it was from it then; the
     * distance is NaN before the first hold of the journey.
     */
    private long heldSince;

    private double heldDistance = Double.NaN;

    /** See {@link #turn}. */
    private int turn;

    /**
     * The journey is a drag (playtest 2 fix P8c): its target is the leader, it ends when the leader
     * stood still.
     */
    private boolean dragged;

    /** Where the dragged leader stopped ({@link #countStill}). */
    private double stillX;

    private double stillZ;
    private int stillTicks;

    /** The leader's position on its previous tick ({@link #leaderStep}). */
    private long lastLeaderTick = DinoGroup.UNSET;

    private double lastLeaderX;
    private double lastLeaderZ;

    /** The first and last look at which the leader did not tick ({@link #leaderStaysFrozen}). */
    private long frozenSince;

    private long lastFrozenLook = JourneyPolicy.NO_TRY;

    /**
     * Unit direction of the leader's last step of at least {@link JourneyPolicy#DRAG_MIN_STEP}; 0,
     * 0 before one.
     */
    private double dragDirX;

    private double dragDirZ;
    private boolean grazePinned;

    JourneyState() {}

    // The phase.

    /** Where the journey stands. A dragged leader that stands lets its herd close up. */
    Phase phase() {
        return this.phase == Phase.WALKING && dragStanding() ? Phase.SETTLING : this.phase;
    }

    HerdState state() {
        return journeyActive() ? HerdState.TRAVEL : HerdState.GRAZE;
    }

    boolean journeyActive() {
        return this.phase != Phase.NONE;
    }

    /** The same: the herd is in TRAVEL as long as a journey is on. */
    boolean travelling() {
        return journeyActive();
    }

    /** Whether the leader stands for the herd: its followers close in and are not stuck. */
    boolean leaderStands() {
        return switch (phase()) {
            case PAUSED, GATHERING, SETTLING -> true;
            case NONE, CALLING, WALKING, WAITING -> false;
        };
    }

    /** The first step of a new journey: a fresh end record, started where the leader is now. */
    void beginRecord(long now) {
        this.endRecorded = false;
        this.journeyStartTick = now;
        // The leader's latest tick position (this tick from HerdLeading, the previous one from a
        // brain or a GameTest).
        boolean known = this.lastLeaderTick != DinoGroup.UNSET;
        this.journeyStartX = known ? this.lastLeaderX : Double.NaN;
        this.journeyStartZ = known ? this.lastLeaderZ : Double.NaN;
    }

    /** TRAVEL from this tick, to the target (x, y, z) ({@link DinoGroup#startJourney}). */
    void begin(JourneyPolicy.Kind kind, double x, double y, double z) {
        this.phase = Phase.WALKING;
        this.journeys++;
        this.journeyKind = kind;
        this.need = null;
        this.missing = JourneyPolicy.Missing.NOTHING;
        this.journeyX = x;
        this.journeyY = y;
        this.journeyZ = z;
        this.dragged = false;
        this.settleStart = DinoGroup.UNSET;
        this.waitedTicks = 0;
        this.leaderSlowed = false;
        this.hasPathEnd = false;
        this.heldDistance = Double.NaN;
        this.turn = 0;
        this.shoreArc = Double.NaN;
        this.closesRanks = false;
        forgetWater();
        this.late.clear();
        this.guards.clear();
    }

    /**
     * GRAZE, with no journey. The count of waited ticks stays ({@link #clearWait}), and so do the
     * late members, the ranks of the herd and the adults that stay with a young: they count until
     * the next journey.
     */
    void stop() {
        this.phase = Phase.NONE;
        this.dragged = false;
        this.settleStart = DinoGroup.UNSET;
        this.leaderSlowed = false;
        forgetWater();
    }

    /** The leader calls first ({@link #setOff} ends it). */
    void call() {
        if (this.phase == Phase.WALKING) {
            this.phase = Phase.CALLING;
        }
    }

    void setOff() {
        if (this.phase == Phase.CALLING) {
            this.phase = Phase.WALKING;
        }
    }

    /** A member left the herd. */
    void forget(UUID member) {
        this.late.remove(member);
        this.guards.remove(member);
    }

    /** The highest rise that every animal of the herd jumps, in blocks; 0 before the first look. */
    double jumpLimit() {
        return Double.isInfinite(this.reach.jumpRise()) ? 0D : this.reach.jumpRise();
    }

    /**
     * The highest rise that a way of a roaming journey may step up, in blocks: every animal of the
     * herd gets up there. Infinite before the first look.
     */
    double climbLimit() {
        return this.reach.climbRise();
    }

    void setReach(HerdReach reach) {
        this.reach = reach;
    }

    // What drives the journey.

    /**
     * The need whose own walk drives this urgent journey; {@code null} for a drag and a roaming
     * one.
     */
    HerdNeeds.@Nullable Need need() {
        return this.need;
    }

    void setNeed(HerdNeeds.@Nullable Need need) {
        this.need = need;
    }

    /** What the home area of the pack lacked; nothing for a herd and for a journey of a test. */
    JourneyPolicy.Missing missing() {
        return this.missing;
    }

    void setMissing(JourneyPolicy.Missing missing) {
        this.missing = missing;
    }

    // The drag.

    /** The journey is a drag from now on: its first steps ({@link DinoGroup#startDrag}). */
    void beginDrag(double x, double y, double z) {
        this.dragged = true;
        this.stillX = x;
        this.stillZ = z;
        this.stillTicks = 0;
        // Ahead from the first tick: a follower's one make-way check per journey may come right
        // after this.
        followDrag(x, y, z);
    }

    /**
     * The journey in progress turns into a drag ({@link DinoGroup#becomeDrag}): all but the end of
     * the pause and the target.
     */
    void turnIntoDrag(double x, double z) {
        this.phase = Phase.WALKING;
        this.journeyKind = JourneyPolicy.Kind.URGENT;
        this.need = null;
        this.missing = JourneyPolicy.Missing.NOTHING;
        this.dragged = true;
        this.stillX = x;
        this.stillZ = z;
        this.stillTicks = 0;
        this.waitedTicks = 0;
        this.leaderSlowed = false;
        this.hasPathEnd = false;
        // The lead can take the leader through another water, and nobody notes that.
        this.shoreArc = Double.NaN;
        forgetWater();
    }

    boolean dragged() {
        return this.dragged;
    }

    /** See {@link DinoGroup#dragStanding}. */
    boolean dragStanding() {
        return this.dragged && this.stillTicks > 0;
    }

    /** See {@link DinoGroup#followDrag}. */
    void followDrag(double x, double y, double z) {
        this.journeyX = x + this.dragDirX * JourneyPolicy.DRAG_AHEAD;
        this.journeyY = y;
        this.journeyZ = z + this.dragDirZ * JourneyPolicy.DRAG_AHEAD;
    }

    /** See {@link DinoGroup#countStill}. */
    int countStill(double x, double z) {
        if (JourneyPolicy.leftStillSpot(x - this.stillX, z - this.stillZ)) {
            this.stillX = x;
            this.stillZ = z;
            this.stillTicks = 0;
        } else {
            this.stillTicks++;
        }
        return this.stillTicks;
    }

    /** See {@link DinoGroup#adoptTarget}. */
    void adoptTarget(double x, double y, double z) {
        this.dragged = false;
        this.journeyX = x;
        this.journeyY = y;
        this.journeyZ = z;
        this.hasPathEnd = false;
    }

    /** See {@link DinoGroup#leaderStep}. */
    double leaderStep(double x, double z, long now) {
        double step = 0D;
        if (this.lastLeaderTick != DinoGroup.UNSET && now == this.lastLeaderTick + 1) {
            double dx = x - this.lastLeaderX;
            double dz = z - this.lastLeaderZ;
            step = Math.sqrt(dx * dx + dz * dz);
            if (step >= JourneyPolicy.DRAG_MIN_STEP) {
                this.dragDirX = dx / step;
                this.dragDirZ = dz / step;
            }
        }
        this.lastFrozenLook = JourneyPolicy.NO_TRY;
        this.lastLeaderTick = now;
        this.lastLeaderX = x;
        this.lastLeaderZ = z;
        return step;
    }

    double lastLeaderX() {
        return this.lastLeaderX;
    }

    double lastLeaderZ() {
        return this.lastLeaderZ;
    }

    /** The leader's previous tick; the start of the journey when that tick is not known. */
    long lastKnownTick() {
        return this.lastLeaderTick == DinoGroup.UNSET ? this.journeyStartTick : this.lastLeaderTick;
    }

    /** The next {@link #leaderStep} is a first one: the lead changed hands. */
    void forgetLeaderTick() {
        this.lastLeaderTick = DinoGroup.UNSET;
    }

    /**
     * Notes a look of a member that ticks at a leader that does not.
     *
     * @return whether the leader has not ticked for {@link #FROZEN_LEADER_TICKS} while members did
     */
    boolean leaderStaysFrozen(long now) {
        if (now - this.lastFrozenLook > FROZEN_LOOK_GAP_TICKS) {
            this.frozenSince = now;
        }
        this.lastFrozenLook = now;
        return now - this.frozenSince >= FROZEN_LEADER_TICKS;
    }

    int journeys() {
        return this.journeys;
    }

    JourneyPolicy.Kind journeyKind() {
        return this.journeyKind;
    }

    double journeyX() {
        return this.journeyX;
    }

    double journeyY() {
        return this.journeyY;
    }

    double journeyZ() {
        return this.journeyZ;
    }

    /** See {@link DinoGroup#journeyTargetKnown}. */
    boolean journeyTargetKnown() {
        return !Double.isNaN(this.journeyY);
    }

    /** See {@link DinoGroup#retarget}. */
    void retarget(double x, double y, double z) {
        this.journeyX = x;
        this.journeyY = y;
        this.journeyZ = z;
    }

    /** Notes that another animal stops the leader on its way in this tick. */
    void leaderIsHeld(long now) {
        this.heldTick = now;
    }

    /** See {@link DinoGroup#pathEnded}. */
    boolean pathEnded(double x, double z, long now) {
        double dx = x - this.pathEndX;
        double dz = z - this.pathEndZ;
        boolean isNewPlace =
                !this.hasPathEnd
                        || dx * dx + dz * dz
                                >= JourneyPolicy.REISSUE_PROGRESS * JourneyPolicy.REISSUE_PROGRESS;
        if (isNewPlace) {
            this.hasPathEnd = true;
            this.pathEndX = x;
            this.pathEndZ = z;
        }
        // The walk of a body that stands ends by itself, also when it only waits for the other one.
        boolean isHeld = this.heldTick > this.pathEndTick;
        this.pathEndTick = now;
        if (isHeld) {
            return this.goesOnAfterHold(x, z, now);
        }
        this.turn = 0;
        if (isNewPlace) {
            // It walked freely again: an old hold does not count for the next one.
            this.heldDistance = Double.NaN;
        }
        return isNewPlace;
    }

    /**
     * Whether a held leader tries again. Its time starts anew only when it is nearer to its target:
     * one that the others push to and fro changes its place each time and gets nowhere.
     */
    private boolean goesOnAfterHold(double x, double z, long now) {
        double distance = Math.hypot(this.journeyX - x, this.journeyZ - z);
        boolean isNearer =
                Double.isNaN(this.heldDistance)
                        || distance <= this.heldDistance - JourneyPolicy.REISSUE_PROGRESS;
        if (isNearer) {
            this.heldDistance = distance;
            this.heldSince = now;
        }
        // A hold in the middle of a walk that then went on is over.
        this.turn =
                now - this.heldTick <= JourneyPolicy.HELD_END_TICKS
                        ? JourneyPolicy.nextTurn(this.turn, isNearer)
                        : 0;
        return now - this.heldSince < JourneyPolicy.HELD_LEADER_TICKS;
    }

    /** Forgets the previous path end, so the next one is a first end. */
    void forgetPathEnd() {
        this.hasPathEnd = false;
        this.turn = 0;
    }

    /**
     * The number of the heading with which the next leg begins: 0 is straight to the target, and it
     * is another one after a walk that ended while another animal held the leader ({@link
     * JourneyPolicy#nextTurn}).
     */
    int turn() {
        return this.turn;
    }

    // The jumps on the way (A9).

    /**
     * Follows a jump of the leader. The body rises before it moves to the side, so the rise is
     * known when it is over the obstacle.
     *
     * @param feetY the height of its feet now
     * @return how much higher than its start it was in this jump, in blocks
     */
    double followJump(double feetY) {
        if (Double.isNaN(this.jumpFeet)) {
            this.jumpFeet = feetY;
            this.jumpTop = feetY;
        }
        this.jumpTop = Math.max(this.jumpTop, feetY);
        return this.jumpTop - this.jumpFeet;
    }

    /** The leader does not jump now. */
    void endJump() {
        this.jumpFeet = Double.NaN;
    }

    // The deep water on the way (A10).

    /**
     * Notes that the leader swims.
     *
     * @param arc the last point of the trail
     * @param place the exact place of the leader, up to a block past that point
     */
    void leaderSwims(double arc, double place) {
        if (Double.isNaN(this.waterArc) || !Double.isNaN(this.landArc)) {
            // Behind an island the last water counts: an animal on the island is not across.
            this.waterArc = arc;
            this.swimStart = place;
        }
        this.swimEnd = place;
        this.landArc = Double.NaN;
        this.shoreArc = Double.NaN;
        this.closesRanks = true;
    }

    /**
     * Notes that the leader is on land. It counts once after each swim.
     *
     * @param arc its place on the trail
     * @return whether it came out of the water just now
     */
    boolean leaderIsOnLand(double arc) {
        if (Double.isNaN(this.waterArc) || !Double.isNaN(this.landArc)) {
            return false;
        }
        this.landArc = arc;
        this.shoreArc = arc;
        return true;
    }

    /**
     * Whether the leader of a roaming journey is still on its way through deep water: it swam, and
     * it has not stood on land since.
     */
    boolean isInCrossing() {
        return !Double.isNaN(this.waterArc) && Double.isNaN(this.landArc);
    }

    /** Whether the leader came through deep water and the herd is not gathered behind it yet. */
    boolean hasWaterBehind() {
        return !Double.isNaN(this.landArc);
    }

    /**
     * Where on the trail the leader of a roaming journey came out of the last deep water; NaN for
     * none and while it swims. Unlike {@link #landArc} it stays when the herd is across.
     */
    double shoreArc() {
        return this.shoreArc;
    }

    /**
     * The middle of the last deep water of a roaming journey on the trail: an animal before it has
     * still to cross. NaN as for {@link #shoreArc}, which lies up to a block before the real bank,
     * so in a narrow stream it lies on the near one.
     */
    double waterMiddle() {
        return Double.isNaN(this.shoreArc) ? Double.NaN : (this.swimStart + this.swimEnd) / 2;
    }

    /** Where on the trail the leader came out of the last water; NaN with none behind it. */
    double landArc() {
        return this.landArc;
    }

    /**
     * The leader is at the end of its way, and only the wait for the herd is left. The first reason
     * counts.
     */
    void endAfterWater(JourneyPolicy.End reason) {
        if (this.endAfterWater == null) {
            this.endAfterWater = reason;
        }
        this.makesRoom = true;
    }

    /** No dry leg leads on from the land behind the water: only the wait there is left. */
    void makeRoom() {
        this.makesRoom = true;
    }

    /** Whether the leader walks only to make room for the herd on the land behind the water. */
    boolean makesRoom() {
        return this.makesRoom;
    }

    /** Why the journey ends behind this water; {@code null} while it goes on after it. */
    JourneyPolicy.@Nullable End endAfterWater() {
        return this.endAfterWater;
    }

    /** How far the leader walked since it came out of the water, in blocks. */
    double inlandBlocks(double arc) {
        return arc - this.landArc;
    }

    /**
     * Whether an animal on land is on the far side.
     *
     * @param arc the place of the trail that is nearest to it. Beside the way through the water
     *     that is a place on the bank where the animal stands, or a little into the water
     */
    boolean isAcross(double arc) {
        return arc > waterMiddle();
    }

    /** The leader waits from now on until the herd is across. */
    void gather(long now) {
        this.phase = Phase.GATHERING;
        this.gatherEnd = now + JourneyPolicy.GATHER_TICKS;
    }

    boolean gatherTimeIsOver(long now) {
        return now >= this.gatherEnd;
    }

    /** The herd is across: the journey goes on. */
    void goOn() {
        this.phase = Phase.WALKING;
        this.closesRanks = false;
        forgetWater();
        forgetPathEnd();
        clearWait();
    }

    private void forgetWater() {
        this.waterArc = Double.NaN;
        this.landArc = Double.NaN;
        this.gatherEnd = DinoGroup.UNSET;
        this.endAfterWater = null;
        this.makesRoom = false;
    }

    /**
     * Whether the herd walks as one short column, with no gap between its bands, because of deep
     * water: from the moment the leader swims until the herd is across. When the journey ends on
     * the far bank it holds until the next one, so that no slot lies in the water.
     */
    boolean closesRanks() {
        return this.closesRanks;
    }

    /** Lets the herd walk as one short column until the next journey ({@link #closesRanks}). */
    void closeRanks() {
        this.closesRanks = true;
    }

    // The close-up at the end (D478).

    /** The leader arrived ({@link DinoGroup#arrive}): all but the end of the pause. */
    void settle(long now) {
        if (journeyActive() && this.phase != Phase.SETTLING) {
            this.phase = Phase.SETTLING;
            this.settleStart = now;
        }
        this.leaderSlowed = false;
    }

    boolean settling() {
        return this.phase == Phase.SETTLING;
    }

    /** Whether the least time of the close-up is over ({@link JourneyPolicy#SETTLE_TICKS}). */
    boolean settleDone(long now) {
        return settling() && settledTicks(now) >= JourneyPolicy.SETTLE_TICKS;
    }

    /**
     * How long the leader has stood at the end of the journey, in ticks. For a member that is late
     * when the herd grazes again, the close-up is over.
     */
    long settledTicks(long now) {
        if (dragStanding()) {
            return this.stillTicks;
        }
        return this.settleStart == DinoGroup.UNSET
                ? JourneyPolicy.CLOSE_UP_TICKS
                : now - this.settleStart;
    }

    /** Whether a member goes to its slot now, also when it stands beside it or ahead of it. */
    boolean closesUp(UUID member) {
        return phase() == Phase.SETTLING || isLate(member);
    }

    /**
     * Whether a member goes to the far bank when its slot lies in or behind the water: while the
     * leader waits there for the herd, and at the end of the journey.
     */
    boolean goesAshore(UUID member) {
        return phase() == Phase.GATHERING || closesUp(member);
    }

    /**
     * Notes the members that were not at their slot when the herd began to graze: each goes on to
     * it before it takes a graze spot. Call it in the tick in which the journey ended.
     */
    void noteLate(List<UUID> members, long now) {
        this.lateSince = now;
        for (UUID member : members) {
            this.late.put(member, 0);
        }
    }

    /** Whether a member is on an urgent trip, or still on its way behind the herd after one. */
    boolean isOnUrgentTrip(UUID member) {
        return this.journeyKind == JourneyPolicy.Kind.URGENT && (journeyActive() || isLate(member));
    }

    boolean isLate(UUID member) {
        return this.late.containsKey(member);
    }

    /**
     * Whether the herd may still wait for its late members before it roams again: the next journey
     * clears them, and one that is not through a gap yet would stand there until the herd comes
     * near. An urgent trip does not wait.
     */
    boolean waitsForLate(long now) {
        return !this.late.isEmpty() && now - this.lateSince < JourneyPolicy.GUARD_WAY_TICKS;
    }

    /** The late members, as a new list. */
    List<UUID> lateMembers() {
        return this.late.isEmpty() ? List.of() : List.copyOf(this.late.keySet());
    }

    /**
     * Looks how a late member gets on. It goes on to its slot until it is there, or no way leads
     * there: the stuck ladder has tried its last rung, and the member still stands.
     *
     * @param isDone it has arrived
     * @param isOnLastRung the stuck ladder has it on its last rung now
     */
    void followLate(UUID member, boolean isDone, boolean isOnLastRung) {
        this.late.computeIfPresent(
                member,
                (id, looks) -> {
                    int now = isOnLastRung ? looks + 1 : 0;
                    return isDone || now >= LAST_RUNG_LOOKS ? null : now;
                });
    }

    // The adults that stay with a young (A9).

    boolean guardsYoung(UUID member) {
        return this.guards.containsKey(member);
    }

    /** Sets the adults that stay with a young from now on, each with that young. */
    void setGuards(Map<UUID, UUID> youngByGuard) {
        this.guards.clear();
        this.guards.putAll(youngByGuard);
    }

    /** The adults that stay with a young, each with that young. The map cannot be changed. */
    Map<UUID, UUID> guards() {
        return Collections.unmodifiableMap(this.guards);
    }

    boolean hasGuards() {
        return !this.guards.isEmpty();
    }

    // The wait for stragglers.

    void addWait() {
        this.waitedTicks++;
    }

    int waitedTicks() {
        return this.waitedTicks;
    }

    void clearWait() {
        this.waitedTicks = 0;
    }

    /** The last straggler check was a slow walk: for the start and end log lines. */
    boolean stragglerSlow() {
        return this.phase == Phase.WAITING;
    }

    void setStragglerSlow(boolean slow) {
        if (slow && this.phase == Phase.WALKING) {
            this.phase = Phase.WAITING;
        } else if (!slow && this.phase == Phase.WAITING) {
            this.phase = Phase.WALKING;
        }
    }

    boolean leaderSlowed() {
        return this.leaderSlowed;
    }

    void setLeaderSlowed(boolean slowed) {
        this.leaderSlowed = slowed;
    }

    /** See {@link DinoGroup#mayLogStragglerStart}. */
    boolean mayLogStragglerStart(long now) {
        this.stragglerStartLogged =
                this.stragglerLogTick == DinoGroup.UNSET
                        || now - this.stragglerLogTick >= DinoGroup.STRAGGLER_LOG_MIN_TICKS;
        if (this.stragglerStartLogged) {
            this.stragglerLogTick = now;
        }
        return this.stragglerStartLogged;
    }

    /** See {@link DinoGroup#takeStragglerStartLogged}. */
    boolean takeStragglerStartLogged() {
        boolean logged = this.stragglerStartLogged;
        this.stragglerStartLogged = false;
        return logged;
    }

    // The pause.

    /** See {@link DinoGroup#startPause}. */
    boolean startPause(JourneyPolicy.Pause kind, long now) {
        if (kind == pause() || !journeyActive()) {
            return false;
        }
        this.phase = Phase.PAUSED;
        this.pauseStartTick = now;
        return true;
    }

    JourneyPolicy.Pause pause() {
        return journeyPaused() ? JourneyPolicy.Pause.REST : JourneyPolicy.Pause.NONE;
    }

    boolean journeyPaused() {
        return this.phase == Phase.PAUSED;
    }

    int pausedTicks(long now) {
        return journeyPaused() ? (int) Math.min(Integer.MAX_VALUE, now - this.pauseStartTick) : 0;
    }

    /** No pause. The herd's rest spots go with it in {@link DinoGroup}. */
    void clearPause() {
        if (journeyPaused()) {
            this.phase = Phase.WALKING;
        }
        this.pauseStartTick = DinoGroup.UNSET;
        this.herdSpread = false;
        this.leaderRising = false;
    }

    /** See {@link DinoGroup#spreadHerd}. */
    void spreadHerd() {
        if (!this.herdSpread) {
            this.herdSpread = true;
            this.spreads++;
        }
    }

    boolean herdSpread() {
        return this.herdSpread;
    }

    int spreads() {
        return this.spreads;
    }

    void setLeaderRising(boolean rising) {
        this.leaderRising = rising;
    }

    boolean leaderRising() {
        return this.leaderRising;
    }

    /** See {@link DinoGroup#markTired}. */
    void markTired(UUID member) {
        if (!this.tiredMarks.contains(member)) {
            this.tiredMarks.add(member);
        }
    }

    boolean hasTiredMarks() {
        return !this.tiredMarks.isEmpty();
    }

    /** See {@link DinoGroup#takeTiredMarks}. */
    List<UUID> takeTiredMarks() {
        List<UUID> marks = new ArrayList<>(this.tiredMarks);
        this.tiredMarks.clear();
        return marks;
    }

    // The record of the end.

    /**
     * See {@link DinoGroup#recordEnd}.
     *
     * @param headArc arc length of the trail's newest point; NaN for an empty trail
     */
    void recordEnd(
            JourneyPolicy.End reason,
            @Nullable UUID leader,
            double leaderX,
            double leaderZ,
            double headArc,
            long now) {
        if (!journeyActive() || this.endRecorded) {
            return;
        }
        this.endRecorded = true;
        this.endNote = "";
        this.unloggedEnd =
                new JourneyPolicy.JourneyEnd(
                        leader,
                        reason,
                        this.journeyKind,
                        Math.hypot(this.journeyX - leaderX, this.journeyZ - leaderZ),
                        Math.hypot(leaderX - this.journeyStartX, leaderZ - this.journeyStartZ),
                        Double.isNaN(headArc) ? 0D : headArc,
                        this.journeyStartTick == DinoGroup.UNSET
                                ? 0L
                                : now - this.journeyStartTick);
    }

    /** Adds a text to the log line of the end that was recorded last. */
    void addToEnd(String note) {
        this.endNote += note;
    }

    /** The text of {@link #addToEnd}, empty for none. Read it before {@link #takeEnd}. */
    String endNote() {
        return this.endNote;
    }

    /** The log line of the last journey, empty before the first end. */
    String lastEnd() {
        return this.lastEnd;
    }

    void setLastEnd(String line) {
        this.lastEnd = line;
    }

    /** See {@link DinoGroup#takeEnd}. */
    @Nullable
    JourneyPolicy.JourneyEnd takeEnd() {
        JourneyPolicy.JourneyEnd end = this.unloggedEnd;
        this.unloggedEnd = null;
        return end;
    }

    void pinGraze(boolean pinned) {
        this.grazePinned = pinned;
    }

    boolean grazePinned() {
        return this.grazePinned;
    }
}
