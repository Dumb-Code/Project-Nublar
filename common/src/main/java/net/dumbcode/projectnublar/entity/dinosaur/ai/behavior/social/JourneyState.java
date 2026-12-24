package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * The movement state of one herd: GRAZE or TRAVEL, the journey in progress with its target, its
 * pause, its straggler wait and its drag, and the record of its end. Part of {@link DinoGroup},
 * which holds the contract of each call and does the steps that also touch the trail, the graze
 * spots, the travel order or the herd area. Game thread only.
 */
final class JourneyState {

    private HerdState state = HerdState.GRAZE;
    private boolean journeyActive;

    /**
     * Journeys started so far: a follower that did not run across a whole journey still sees the
     * count change.
     */
    private int journeys;

    private JourneyPolicy.Kind journeyKind = JourneyPolicy.Kind.ROAM;
    private double journeyX;
    private double journeyY;
    private double journeyZ;
    private long settleUntil = DinoGroup.UNSET;
    private int waitedTicks;

    /** The leader's navigation speed was slowed for stragglers and not restored yet. */
    private boolean leaderSlowed;

    /**
     * The last straggler check was a slow walk ({@link JourneyPolicy.Gathering#SLOW}): for the
     * start and end log lines.
     */
    private boolean stragglerSlow;

    /** Why the roaming journey is paused (P13a): the leader is down. */
    private JourneyPolicy.Pause pause = JourneyPolicy.Pause.NONE;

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
     * Where and when the journey started, for its end record; NaN when the leader's position was
     * not known.
     */
    private double journeyStartX = Double.NaN;

    private double journeyStartZ = Double.NaN;
    private long journeyStartTick = DinoGroup.UNSET;

    /** This journey's end is recorded ({@link #recordEnd}): one log line per journey. */
    private boolean endRecorded;

    private @Nullable JourneyPolicy.JourneyEnd unloggedEnd;
    private boolean hasPathEnd;
    private double pathEndX;
    private double pathEndZ;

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

    /**
     * Unit direction of the leader's last step of at least {@link JourneyPolicy#DRAG_MIN_STEP}; 0,
     * 0 before one.
     */
    private double dragDirX;

    private double dragDirZ;
    private boolean grazePinned;

    HerdState state() {
        return this.state;
    }

    /** {@code true} in TRAVEL, and also while a journey is on. */
    boolean travelling() {
        return this.state == HerdState.TRAVEL || this.journeyActive;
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
        this.stragglerSlow = false;
    }

    /** TRAVEL from this tick, to the target (x, y, z) ({@link DinoGroup#startJourney}). */
    void begin(JourneyPolicy.Kind kind, double x, double y, double z) {
        this.state = HerdState.TRAVEL;
        this.journeyActive = true;
        this.journeys++;
        this.journeyKind = kind;
        this.journeyX = x;
        this.journeyY = y;
        this.journeyZ = z;
        this.dragged = false;
        this.settleUntil = DinoGroup.UNSET;
        this.waitedTicks = 0;
        this.leaderSlowed = false;
        this.hasPathEnd = false;
    }

    /** GRAZE, with no journey. The count of waited ticks stays ({@link #clearWait}). */
    void stop() {
        this.state = HerdState.GRAZE;
        this.journeyActive = false;
        this.dragged = false;
        this.settleUntil = DinoGroup.UNSET;
        this.leaderSlowed = false;
        this.stragglerSlow = false;
    }

    boolean journeyActive() {
        return this.journeyActive;
    }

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
        this.journeyKind = JourneyPolicy.Kind.URGENT;
        this.dragged = true;
        this.stillX = x;
        this.stillZ = z;
        this.stillTicks = 0;
        this.waitedTicks = 0;
        this.leaderSlowed = false;
        this.stragglerSlow = false;
        this.hasPathEnd = false;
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

    /** See {@link DinoGroup#pathEnded}. */
    boolean pathEnded(double x, double z) {
        double dx = x - this.pathEndX;
        double dz = z - this.pathEndZ;
        boolean progressed =
                !this.hasPathEnd
                        || dx * dx + dz * dz
                                >= JourneyPolicy.REISSUE_PROGRESS * JourneyPolicy.REISSUE_PROGRESS;
        this.hasPathEnd = true;
        this.pathEndX = x;
        this.pathEndZ = z;
        return progressed;
    }

    /** Forgets the previous path end, so the next one is a first end. */
    void forgetPathEnd() {
        this.hasPathEnd = false;
    }

    /** The leader arrived ({@link DinoGroup#arrive}): all but the end of the pause. */
    void settle(long now) {
        if (this.journeyActive && this.settleUntil == DinoGroup.UNSET) {
            this.settleUntil = now + JourneyPolicy.SETTLE_TICKS;
        }
        this.leaderSlowed = false;
        this.stragglerSlow = false;
    }

    boolean settling() {
        return this.settleUntil != DinoGroup.UNSET;
    }

    boolean settleDone(long now) {
        return settling() && now >= this.settleUntil;
    }

    void addWait() {
        this.waitedTicks++;
    }

    int waitedTicks() {
        return this.waitedTicks;
    }

    void clearWait() {
        this.waitedTicks = 0;
    }

    boolean stragglerSlow() {
        return this.stragglerSlow;
    }

    void setStragglerSlow(boolean slow) {
        this.stragglerSlow = slow;
    }

    /** See {@link DinoGroup#startPause}. */
    boolean startPause(JourneyPolicy.Pause kind, long now) {
        if (kind == this.pause) {
            return false;
        }
        this.pause = kind;
        this.pauseStartTick = now;
        return true;
    }

    JourneyPolicy.Pause pause() {
        return this.pause;
    }

    boolean journeyPaused() {
        return this.pause != JourneyPolicy.Pause.NONE;
    }

    int pausedTicks(long now) {
        return journeyPaused() ? (int) Math.min(Integer.MAX_VALUE, now - this.pauseStartTick) : 0;
    }

    /** No pause. The herd's rest spots go with it in {@link DinoGroup}. */
    void clearPause() {
        this.pause = JourneyPolicy.Pause.NONE;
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
        if (!this.journeyActive || this.endRecorded) {
            return;
        }
        this.endRecorded = true;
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

    /** See {@link DinoGroup#takeEnd}. */
    @Nullable
    JourneyPolicy.JourneyEnd takeEnd() {
        JourneyPolicy.JourneyEnd end = this.unloggedEnd;
        this.unloggedEnd = null;
        return end;
    }

    boolean leaderSlowed() {
        return this.leaderSlowed;
    }

    void setLeaderSlowed(boolean slowed) {
        this.leaderSlowed = slowed;
    }

    void pinGraze(boolean pinned) {
        this.grazePinned = pinned;
    }

    boolean grazePinned() {
        return this.grazePinned;
    }
}
