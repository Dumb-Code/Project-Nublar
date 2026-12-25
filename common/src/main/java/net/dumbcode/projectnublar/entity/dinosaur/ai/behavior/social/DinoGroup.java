package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.util.DebugFlags;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * One herd or pack: a capacity, the members and the leader, and the herd's movement state (spec: redesign).
 * <p>
 * {@link GroupManager} owns membership: only it adds or removes members, so the member set and its
 * index always agree. This class owns leadership. It works on UUIDs only and asks a {@link Roster}
 * which members are present and how dominant they are, so it holds no entity and no level, and a
 * unit test can drive it with a fake roster.
 * <p>
 * Movement state: GRAZE or TRAVEL, set by journeys ({@link #startJourney}, {@link #endJourney}), never
 * inferred from a path. The herd area has a fixed centre that moves only at the end of a journey or when
 * the leader has stood outside it ({@link #recentre}). A leader dragged out of the area starts an urgent journey
 * with no fixed target ({@link #startDrag}). Followers reserve graze spots here. A journey has a
 * travel order (nearest-first at the start; a member that joins or loads later comes at the end) and a per-tick
 * layout of target arcs and lane offsets, in bands for a large herd. A roaming journey may pause while the leader is down ({@link #startPause});
 * the pause is not a path end. A leader change ends any journey. Each journey end is
 * recorded once for the server log ({@link #recordEnd}). The group also holds the caches its
 * members share each tick: {@link BodyFit}, {@link HerdBodies}, the layout and the evaluation cap.
 * <p>
 * The state lies in four parts: {@link HerdRoster} (members, leader), {@link JourneyState} (state, journey,
 * pause, drag), {@link GrazeSpots} (reserved spots) and {@link TravelOrder} (travel order, bands, layout). This
 * class is their one door: it passes each call on, and it does itself the steps that touch several parts.
 * <p>
 * An unloaded member stays in the set, but it cannot lead: the leader is always a present member.
 */
public final class DinoGroup {

    /** What the group needs to know about its members. {@link GroupManager#roster} gives the live one. */
    interface Roster {

        /** {@code true} if the member is alive and loaded. */
        boolean isPresent(UUID member);

        /** The member's dominance. Only called for a present member. */
        float dominance(UUID member);

        /**
         * The {@code group_size_max} of the species record of a present animal, as it is now. Only a herd whose
         * limit follows the record asks it ({@link #ofFounder}).
         */
        default int groupSizeMax(UUID animal) {
            throw new UnsupportedOperationException("this roster knows no species record");
        }
    }

    /** A tick or time not set yet. */
    static final long UNSET = Long.MIN_VALUE;
    /**
     * Debug log lines for the straggler slow walk start at most this often (fix round 1, item 7), so a herd at the
     * 75% edge does not log every few ticks. Debug only.
     */
    static final int STRAGGLER_LOG_MIN_TICKS = 100;
    /** At most this many context-steering evaluations per band and tick (spec: performance budget). */
    static final int MAX_EVALUATIONS_PER_TICK = 10;

    private final HerdRoster members;
    private final HerdReserve reserve = new HerdReserve();
    private final JourneyState journey = new JourneyState();
    private final GrazeSpots spots = new GrazeSpots();
    private final LeaderTrail trail = new LeaderTrail();
    private final TravelOrder order;
    private final FallbackBudget fallbacks = new FallbackBudget();
    private final BodyFit fit = new BodyFit();
    private final HerdBodies bodies = new HerdBodies();

    private boolean hasCentre;
    private double centreX;
    /** Feet height of the ground at the centre: where the leader stood when the area was centred. */
    private double centreY;
    private double centreZ;
    private int outsideTicks;
    /** This herd's area scale ({@link #radius}): {@link HerdArea#HERD_AREA_SCALE} unless a GameTest sets its own. Not saved. */
    private double areaScale = HerdArea.HERD_AREA_SCALE;
    /** The lead switched this herd's debug visuals on with the debug stick ({@code HerdDebugVisuals}). Not saved. */
    private boolean debugVisuals;

    private long nextJourneyTick = UNSET;
    private long nextGrazeMoveTick = UNSET;

    /** The species block from which {@link #bandRule} was read last. */
    private SpeciesData.@Nullable Group bandRuleSource;
    private Band.Rule bandRule = Band.Rule.ONE_BAND;

    /** Makes a herd that holds a fixed number of members, whatever the species record says. */
    DinoGroup(int capacity) {
        this(UUID.randomUUID(), capacity, 1D);
    }

    private DinoGroup(UUID id, int fixedCapacity, double socialFactor) {
        this.members = new HerdRoster(id, fixedCapacity, socialFactor, this::onLeaderChange);
        this.order = new TravelOrder(this.members, this.trail);
    }

    /**
     * Makes a herd whose limit follows the species record.
     *
     * @param socialFactor the founder's factor of the gene that sizes its group; it stays when the founder is gone
     */
    static DinoGroup ofFounder(double socialFactor) {
        return ofSaved(UUID.randomUUID(), socialFactor);
    }

    /** Makes the herd of a saved id again, with no member and with the founder's factor that was saved with it. */
    static DinoGroup ofSaved(UUID id, double socialFactor) {
        return new DinoGroup(id, HerdRoster.LIMIT_OF_RECORD, socialFactor);
    }

    /**
     * Makes an empty herd for a part that leaves this one: a new id, the limit of this herd, and a leader that drops
     * the walk of its time as a follower ({@link #leaderChanged}).
     */
    DinoGroup emptyPart() {
        DinoGroup part = new DinoGroup(UUID.randomUUID(), this.members.fixedCapacity(), this.members.socialFactor());
        part.members.noteNewLead();
        return part;
    }

    /** Returns the one id of this herd, which each member saves. Code at run time passes the herd itself. */
    public UUID id() {
        return this.members.id();
    }

    /** Returns the factor of the Social gene of the animal that started the herd. */
    double socialFactor() {
        return this.members.socialFactor();
    }

    /** Returns the most members that this herd takes in now, by the species record of the animal that asks. */
    int capacity(UUID asker, Roster roster) {
        return this.members.capacity(asker, roster);
    }

    /** Returns a number that rises with each join, leave, load and unload of a member. */
    int version() {
        return this.members.version();
    }

    /** Returns the number of a member, 0 to size - 1, or -1. It can change when {@link #version} does. */
    int indexOf(UUID member) {
        return this.members.indexOf(member);
    }

    /** Notes which members are loaded in this tick ({@link #version}). */
    void noteLoaded(long now, Roster roster) {
        this.members.noteLoaded(now, roster);
    }

    public int size() {
        return this.members.size();
    }

    /** Returns the places that are taken: the members, and those that have not come back since a restart. */
    int places() {
        return this.members.size() + this.reserve.places();
    }

    /** The places that wait for members which have not come back since a restart. */
    HerdReserve reserve() {
        return this.reserve;
    }

    /** A read-only view of the member UUIDs. */
    Set<UUID> memberIds() {
        return this.members.memberIds();
    }

    /** {@code true} if {@code member} is the stored leader. Does not check that the leader is present. */
    boolean isLeader(UUID member) {
        return this.members.isLeader(member);
    }

    /**
     * Adds a member. A newcomer that outranks the present leader leads at once, so the leader is always
     * the best of the group, whatever the order of joining. If there is no present leader, the best
     * present member is elected now, so a leader exists from the moment the group forms. The contest
     * margin applies only to changes through growth ({@link #challenge}). A member that joins during travel gets
     * its place at the end of the travel order with the next layout ({@link #refreshLayout}).
     */
    void add(UUID member, Roster roster) {
        this.members.add(member);
        this.members.contest(member, roster);
    }

    /** Removes the member, its spot and its place in the order. If it led, the next {@link #leader} call elects a new one. */
    void remove(UUID member) {
        this.members.remove(member);
        this.fallbacks.forget(member);
        this.spots.release(member);
        this.order.remove(member);
        this.journey.forget(member);
        this.members.dropLeader(member);
    }

    /**
     * The leader. If the stored leader is not present, the highest-ranked present member takes its place
     * first, with no contest.
     *
     * @return the leader, or {@code null} if no member is present
     */
    @Nullable UUID leader(Roster roster) {
        return this.members.leader(roster);
    }

    /**
     * Gives the lead to {@code challenger} if its dominance is more than {@code margin} above the leader's.
     * The margin stops two near-equal animals from swapping the lead back and forth as they grow.
     *
     * @param margin at least 0; a negative margin would let the lead swap at every contest
     * @return {@code true} if the challenger is now the leader
     */
    boolean challenge(UUID challenger, float margin, Roster roster) {
        return this.members.challenge(challenger, margin, roster);
    }

    public HerdState state() {
        return this.journey.state();
    }

    /** The journey itself, for the code of the leader and of the followers. */
    JourneyState journey() {
        return this.journey;
    }

    /** Returns the phase of the herd's journey; {@link JourneyState.Phase#NONE} while it grazes. */
    public JourneyState.Phase journeyPhase() {
        return this.journey.phase();
    }

    /**
     * Starts a journey: TRAVEL from this tick, a fresh trail, no graze spots, and the given travel order
     * (followers nearest-first). Refused while the herd is pinned to grazing. {@code y} is NaN for a far
     * roaming target that has no ground height yet ({@link #journeyTargetKnown}).
     */
    boolean startJourney(JourneyPolicy.Kind kind, double x, double y, double z, List<UUID> followerOrder, long now) {
        if (this.journey.grazePinned()) {
            return false;
        }
        if (this.journey.journeyActive()) {
            // A GameTest's beginRoam over a running journey: that one ends here.
            recordEnd(JourneyPolicy.End.REPLACED, this.members.storedLeader(), this.journey.lastLeaderX(), this.journey.lastLeaderZ(), now);
        }
        this.journey.beginRecord(now);
        clearPause();
        this.journey.begin(kind, x, y, z);
        this.trail.clear();
        this.spots.clear();
        setTravelOrder(followerOrder);
        return true;
    }

    boolean journeyActive() {
        return this.journey.journeyActive();
    }

    /**
     * Starts a drag journey (playtest 2 fix P8c): an urgent journey ({@link #startJourney}) for a leader moved
     * out of the herd area with no walk of its own. Its target is the leader at (x, y, z) and follows it
     * ({@link #followDrag}); it ends when the leader has stood still ({@link #countStill}) or takes over a walk
     * target ({@link #adoptTarget}). Refused while the herd is pinned to grazing.
     */
    boolean startDrag(double x, double y, double z, List<UUID> followerOrder, long now) {
        if (!startJourney(JourneyPolicy.Kind.URGENT, x, y, z, followerOrder, now)) {
            return false;
        }
        this.journey.beginDrag(x, y, z);
        return true;
    }

    /**
     * Turns the journey in progress into a drag (P8c fix round 1: a leashed leader is followed along its route,
     * whatever journey it was on). Unlike {@link #startDrag} it keeps the trail, the travel order and the
     * journey count, so followers keep their slots. The leader is at (x, y, z); the still count starts there.
     * The straggler wait, a pause and the walk's path ends are dropped; the caller restores the leader's navigation
     * speed if {@link #leaderSlowed} and clears its walk target first.
     */
    void becomeDrag(double x, double y, double z) {
        this.journey.turnIntoDrag(x, z);
        // A member behind a fence may jump it now, so it needs a slot (RoomRecords.isCutOff).
        this.order.compareAgain();
        clearPause();
        followDrag(x, y, z);
    }

    /** {@code true} while the journey is a drag ({@link #startDrag}, {@link #becomeDrag}). */
    boolean dragged() {
        return this.journey.dragged();
    }

    /**
     * {@code true} while a dragged leader stands (it has stood still at least one tick, {@link #countStill}):
     * followers treat it like a leader that waits or settles.
     */
    boolean dragStanding() {
        return this.journey.dragStanding();
    }

    /**
     * A drag has no target of its own: it follows the leader at (x, y, z), {@link JourneyPolicy#DRAG_AHEAD}
     * ahead along the direction the leader was last dragged ({@link #leaderStep}), so the line from the leader
     * to it is the leader's line of travel (the make-way line, the debug readout).
     */
    void followDrag(double x, double y, double z) {
        this.journey.followDrag(x, y, z);
    }

    /**
     * Counts the ticks a dragged leader has stood still: within {@link JourneyPolicy#DRAG_STILL_RADIUS} of
     * where it stopped. Moving farther makes the current position the new place it stopped, and the count
     * starts again from 0. Measured from where it stopped, not from the previous tick, so a slow creep
     * still counts as movement.
     *
     * @return the ticks stood still so far
     */
    int countStill(double x, double z) {
        return this.journey.countStill(x, z);
    }

    /**
     * The dragged leader took a walk target of its own (a need): the drag becomes an ordinary urgent journey
     * to it, with the usual arrival rules (within 3 blocks, or the walk ended).
     */
    void adoptTarget(double x, double y, double z) {
        this.journey.adoptTarget(x, y, z);
    }

    /**
     * The leader's horizontal move since its previous tick, for {@link JourneyPolicy#dragStarts}; records the
     * position for the next call, and the direction of a step of at least {@link JourneyPolicy#DRAG_MIN_STEP}
     * ({@link #followDrag}). 0 on the first tick, after a skipped tick (the leader was not ticked, for
     * example unloaded) and after a change of lead. Call once per leader tick.
     */
    double leaderStep(double x, double z, long now) {
        return this.journey.leaderStep(x, z, now);
    }

    /** How many journeys have started (refused ones do not count). Followers compare it to notice a journey they missed. */
    int journeys() {
        return this.journey.journeys();
    }

    JourneyPolicy.Kind journeyKind() {
        return this.journey.journeyKind();
    }

    double journeyX() {
        return this.journey.journeyX();
    }

    /** The journey target's feet height; NaN while a far roaming target is only a heading and a distance ({@link #journeyTargetKnown}). */
    double journeyY() {
        return this.journey.journeyY();
    }

    double journeyZ() {
        return this.journey.journeyZ();
    }

    /**
     * {@code true} if the journey target has a ground height (playtest fix P11). A roaming target that
     * {@code LeaderJourney} picks has none (it reads no blocks there) until its last leg resolves it
     * ({@link #retarget}); a GameTest goal, a need's walk target and a drag have one from the start.
     */
    boolean journeyTargetKnown() {
        return this.journey.journeyTargetKnown();
    }

    /**
     * The last leg of a roaming journey resolved the target (playtest fix P11): the spot the leader stands on
     * at (or, when the target itself is not usable, beside) the target. Arrival is measured to it from now on.
     */
    void retarget(double x, double y, double z) {
        this.journey.retarget(x, y, z);
    }

    /**
     * The leader's walk ended at (x, z) before the journey target (Review Focus 6: a vanilla walk reaches at
     * most the follow range and runs 150-249 ticks). {@code true} if the leader has moved at least
     * {@link JourneyPolicy#REISSUE_PROGRESS} since the previous end, or this is the first end, so the walk
     * target is set again; {@code false} when the walk ended twice in one place, which counts as arrival. An end while
     * another animal held the leader does not count, until it got no nearer to the target for
     * {@link JourneyPolicy#HELD_LEADER_TICKS} ticks.
     */
    boolean pathEnded(double x, double z, long now) {
        return this.journey.pathEnded(x, z, now);
    }

    /** The leader arrived: the herd stays in TRAVEL for {@link JourneyPolicy#SETTLE_TICKS} more ticks. */
    void arrive(long now) {
        this.journey.settle(now);
        clearPause();
    }

    boolean settling() {
        return this.journey.settling();
    }

    boolean settleDone(long now) {
        return this.journey.settleDone(now);
    }

    /** Ends the journey: GRAZE, and the herd area recentres on the leader. */
    void endJourney(double leaderX, double leaderY, double leaderZ) {
        this.journey.stop();
        this.journey.clearWait();
        clearPause();
        recentre(leaderX, leaderY, leaderZ);
    }

    void addWait() {
        this.journey.addWait();
    }

    int waitedTicks() {
        return this.journey.waitedTicks();
    }

    /** {@code true} while the straggler wait slows the leader ({@code HerdLeading.gather}; the log lines at its start and end). */
    boolean stragglerSlow() {
        return this.journey.stragglerSlow();
    }

    void setStragglerSlow(boolean slow) {
        this.journey.setStragglerSlow(slow);
    }

    /**
     * Pauses the roaming journey for {@code kind} (P13a items 1 and 5): {@code HerdLeading} sets no leg, counts
     * no path end and no wait while it lasts. {@code true} if this starts a pause (none before, or another kind:
     * the pause ticks count from now).
     */
    boolean startPause(JourneyPolicy.Pause kind, long now) {
        return this.journey.startPause(kind, now);
    }

    JourneyPolicy.Pause pause() {
        return this.journey.pause();
    }

    /** {@code true} while the journey is paused: followers treat the leader like one that settles (no stuck window). */
    boolean journeyPaused() {
        return this.journey.journeyPaused();
    }

    /** Ticks since the current pause started; 0 without a pause. */
    int pausedTicks(long now) {
        return this.journey.pausedTicks(now);
    }

    /** The herd leaves its slots to rest for the rest of this pause (ruling Q1); counted once per pause ({@link #spreads}). */
    void spreadHerd() {
        this.journey.spreadHerd();
    }

    /** How many times a herd spread out to rest (fix round 1, item 6). */
    int spreads() {
        return this.journey.spreads();
    }

    /** Sets whether the leader is in its get-up during the pause ({@link JourneyPolicy#herdSpreads}). */
    void setLeaderRising(boolean rising) {
        this.journey.setLeaderRising(rising);
    }

    /** {@code true} while the paused leader gets up: members at a rest spot no longer lie down ({@link JourneyPolicy#sleepsAtSpot}). */
    boolean leaderRising() {
        return this.journey.leaderRising();
    }

    /** {@code HerdNeeds.lieDown} marked this member tired (fix round 1, item 5); kept once. */
    void markTired(UUID member) {
        this.journey.markTired(member);
    }

    boolean hasTiredMarks() {
        return this.journey.hasTiredMarks();
    }

    /**
     * The members marked tired so far, as a new list, and forgets them. The leader's tick takes them once no
     * pause is on, and clears the tired memory of each that never started its rest.
     */
    List<UUID> takeTiredMarks() {
        return this.journey.takeTiredMarks();
    }

    /**
     * {@code true} if a straggler slow-walk start may be logged at {@code now}: at least
     * {@link #STRAGGLER_LOG_MIN_TICKS} after the last logged start. Records the result for its end line
     * ({@link #takeStragglerStartLogged}). Debug only.
     */
    boolean mayLogStragglerStart(long now) {
        return this.journey.mayLogStragglerStart(now);
    }

    /** {@code true} once if the current slow walk's start was logged, so its end is logged too. */
    boolean takeStragglerStartLogged() {
        return this.journey.takeStragglerStartLogged();
    }

    /** {@code true} while the herd rests spread out round the leader (members pick rest spots, {@code FollowFormation}). */
    boolean herdSpread() {
        return this.journey.herdSpread();
    }

    /**
     * The leader is up and done (P13a item 1): the pause ends, and the previous path end is forgotten, so the
     * walk ends of the pause do not make the next end look like "twice in one place". The straggler wait
     * starts again (fix round 1). A herd that spread out drops its rest spots.
     *
     * @return {@code true} if the herd had spread out: the caller rebuilds the travel order from the members'
     *         positions, so the wedge re-forms
     */
    boolean endPause() {
        boolean spread = this.journey.herdSpread();
        clearPause();
        this.journey.forgetPathEnd();
        // Fix round 1 (lead ruling Q1): members that rose late follow, and the straggler wait covers them again.
        this.journey.clearWait();
        this.journey.setStragglerSlow(false);
        return spread;
    }

    private void clearPause() {
        if (this.journey.herdSpread()) {
            this.spots.clear();
        }
        this.journey.clearPause();
    }

    /**
     * Records why the journey ended, once per journey (the first reason wins), for one server log line
     * ({@link #takeEnd}). Nothing without a journey.
     *
     * @param leader the leader that led it; the leader at (leaderX, leaderZ) at tick {@code now}
     */
    void recordEnd(JourneyPolicy.End reason, @Nullable UUID leader, double leaderX, double leaderZ, long now) {
        this.journey.recordEnd(reason, leader, leaderX, leaderZ, this.trail.headArc(), now);
    }

    /** The journey end recorded since the last call, or {@code null}; each end is handed out once. */
    @Nullable JourneyPolicy.JourneyEnd takeEnd() {
        return this.journey.takeEnd();
    }

    boolean leaderSlowed() {
        return this.journey.leaderSlowed();
    }

    void setLeaderSlowed(boolean slowed) {
        this.journey.setLeaderSlowed(slowed);
    }

    /** While pinned, no journey starts (roaming or urgent). For GameTests that need a grazing herd. */
    public void pinGraze(boolean pinned) {
        this.journey.pinGraze(pinned);
    }

    boolean grazePinned() {
        return this.journey.grazePinned();
    }

    long nextJourneyTick() {
        return this.nextJourneyTick;
    }

    void setNextJourneyTick(long tick) {
        this.nextJourneyTick = tick;
    }

    long nextGrazeMoveTick() {
        return this.nextGrazeMoveTick;
    }

    void setNextGrazeMoveTick(long tick) {
        this.nextGrazeMoveTick = tick;
    }

    boolean hasCentre() {
        return this.hasCentre;
    }

    public double centreX() {
        return this.centreX;
    }

    public double centreZ() {
        return this.centreZ;
    }

    /**
     * Feet height of the centre, the ground where the leader stood: the height a member walking back into the
     * area paths to (playtest 2 fix P8a: the leader's current height is elsewhere while it is dragged on a lead).
     */
    double centreY() {
        return this.centreY;
    }

    /** Moves the herd area's centre (spec: only after a journey, or when the leader stood outside it) to the leader's feet. */
    void recentre(double x, double y, double z) {
        this.hasCentre = true;
        this.centreX = x;
        this.centreY = y;
        this.centreZ = z;
        this.outsideTicks = 0;
    }

    /** Counts ticks the leader stands outside the herd area in a row; returns the count. */
    int countOutside(boolean outside) {
        this.outsideTicks = outside ? this.outsideTicks + 1 : 0;
        return this.outsideTicks;
    }

    /** Herd area radius for members of this personal space and body width, at this herd's {@link #areaScale}. */
    public double radius(double personalSpace, double bodyWidth) {
        return HerdArea.radius(size(), HerdArea.grazeSpacing(personalSpace), bodyWidth, this.areaScale);
    }

    double areaScale() {
        return this.areaScale;
    }

    /**
     * Sets this herd's area scale (the radius factor, {@link HerdArea#radius}). For GameTests whose arenas were
     * sized for scale 1. The scale goes with the group: a group merged away loses it.
     */
    public void setAreaScale(double scale) {
        this.areaScale = scale;
    }

    void reserveSpot(UUID member, double x, double z) {
        this.spots.reserve(member, x, z);
    }

    void releaseSpot(UUID member) {
        this.spots.release(member);
    }

    @Nullable HerdArea.Point spotOf(UUID member) {
        return this.spots.of(member);
    }

    /** Every reserved graze spot, the leader's included, as a read-only view (debug visuals). */
    Collection<HerdArea.Point> reservedSpots() {
        return this.spots.all();
    }

    /** {@code true} while the lead has this herd's debug visuals switched on. */
    public boolean debugVisuals() {
        return this.debugVisuals;
    }

    /** Switches this herd's debug visuals (the debug stick). The flag goes with the group: a group merged away loses it. */
    public void setDebugVisuals(boolean on) {
        this.debugVisuals = on;
    }

    /** The other members' reserved spots, as a new list (spot picks only). */
    List<HerdArea.Point> reservedSpotsExcept(UUID member) {
        return this.spots.allExcept(member);
    }

    /** x of the member's graze spot, NaN without one. Public for GameTests. */
    public double spotX(UUID member) {
        HerdArea.Point spot = this.spots.of(member);
        return spot == null ? Double.NaN : spot.x();
    }

    /** z of the member's graze spot, NaN without one. Public for GameTests. */
    public double spotZ(UUID member) {
        HerdArea.Point spot = this.spots.of(member);
        return spot == null ? Double.NaN : spot.z();
    }

    /** The followers in travel order, read-only. */
    List<UUID> travelOrder() {
        return this.order.followers();
    }

    /** A member is cut off from the herd now, or is not any more ({@link RoomRecords#isCutOff}). */
    void compareOrder() {
        this.order.compareAgain();
    }


    /** Sets the travel order (followers nearest-first); the leader and non-members are skipped. */
    void setTravelOrder(List<UUID> followerOrder) {
        this.order.set(followerOrder);
    }

    /** Who goes first (spec "Who yields"): the leader 0, then the travel order from 1, others last. */
    int rank(UUID member) {
        return this.order.rank(member);
    }

    /**
     * Gives each follower its slot of this tick, from the trail's head (the leader) back ({@link TravelOrder}). The
     * first call of a tick does the work, and who calls makes no difference. A member that joined or loaded has its
     * slot after it, also when it came later in the tick than the last layout. Nothing without a leader.
     */
    void refreshLayout(ServerLevel level) {
        long now = level.getGameTime();
        if (this.order.isLaidOut(now)) {
            return;
        }
        Dinosaur leader = GroupManager.leaderOf(this, level);
        if (leader != null) {
            SpeciesData.Group species = leader.getSpeciesData().group();
            if (species != this.bandRuleSource) {
                this.bandRuleSource = species;
                this.bandRule = Band.Rule.of(species);
            }
            refreshLayout(now, this.bandRule, new LoadedMembers(level));
        }
    }

    /** {@link #refreshLayout(ServerLevel)} with the band rule and the members given. For unit tests. */
    void refreshLayout(long now, Band.Rule rule, TravelOrder.Members loaded) {
        TravelOrder.Form form = TravelOrder.Form.BY_GROUND;
        if (this.journey.closesRanks()) {
            form = TravelOrder.Form.CLOSED;
        } else if (this.journey.journeyKind() == JourneyPolicy.Kind.URGENT
                // One band has no ranks to close up: the switch of the debug stick makes its rows tight.
                && !(DebugFlags.fixedTravelSpacing && rule.bandsOf(size()) == 1)) {
            form = TravelOrder.Form.URGENT;
        } else if (DebugFlags.fixedTravelSpacing) {
            form = TravelOrder.Form.TIGHT_ROWS;
        }
        // A leader on a lead counts as standing between two pulls, so only a long stand is the end of its way.
        boolean isAtTheEnd = settling()
                || dragStanding() && this.journey.settledTicks(now) >= JourneyPolicy.DRAG_SETTLE_TICKS;
        double roomAhead = isAtTheEnd ? TravelOrder.SLOT_ROOM_AHEAD : TravelOrder.ROW_ROOM_WINDOW;
        this.order.refresh(now, rule, form, roomAhead, settling() ? new AtTheirSlots(loaded) : loaded);
    }

    /**
     * The members at the end of a journey: each band goes to its own slot, and not behind a lead animal that is late.
     * The slots of the last tick stay for the late members, so none of them may lie on the way of that animal.
     */
    private record AtTheirSlots(TravelOrder.Members members) implements TravelOrder.Members {

        @Override
        public boolean isPresent(UUID member) {
            return this.members.isPresent(member);
        }

        @Override
        public TravelOrder.Size sizeOf(UUID member, TravelOrder.@Nullable Size last) {
            return this.members.sizeOf(member, last);
        }

        @Override
        public boolean walksAlong(UUID member) {
            return false;
        }

        @Override
        public double x(UUID member) {
            return this.members.x(member);
        }

        @Override
        public double z(UUID member) {
            return this.members.z(member);
        }
    }

    /** Held once, so a layout boxes nothing. */
    private static final Double NO_PITCH = Double.NaN;

    /** The live members of a level, for one layout. */
    private record LoadedMembers(ServerLevel level) implements TravelOrder.Members {

        private Dinosaur animal(UUID member) {
            Dinosaur animal = GroupManager.resolve(this.level, member);
            if (animal == null) {
                throw new IllegalStateException("the member " + member + " is not loaded");
            }
            return animal;
        }

        @Override
        public boolean isPresent(UUID member) {
            Dinosaur animal = GroupManager.resolve(this.level, member);
            return animal != null && !RoomRecords.isCutOff(animal);
        }

        @Override
        public TravelOrder.Size sizeOf(UUID member, TravelOrder.@Nullable Size last) {
            Dinosaur animal = GroupManager.resolve(this.level, member);
            if (animal == null && last != null) {
                // It unloaded in this very tick: the next layout takes it out.
                return last;
            }
            return DinoGroup.sizeOf(animal(member), last);
        }

        @Override
        public boolean walksAlong(UUID member) {
            Dinosaur animal = GroupManager.resolve(this.level, member);
            return animal != null && TravelFollow.walksAlong(animal);
        }

        @Override
        public double x(UUID member) {
            return animal(member).getX();
        }

        @Override
        public double z(UUID member) {
            return animal(member).getZ();
        }
    }

    /** The member's target arc from the latest layout; NaN if it has none. Public for GameTests. */
    public double targetArcOf(UUID member) {
        return this.order.targetArcOf(member);
    }

    /** The member's lane offset from the latest layout; NaN if it has none. Public for GameTests. */
    public double laneOffsetOf(UUID member) {
        return this.order.laneOffsetOf(member);
    }

    /**
     * The row step with which the latest layout laid the row of the member, in blocks: the distance to the row ahead,
     * in open or in tight form, or between the two while its band opens. For the lead animal of a later band this is
     * the step without the gap between the bands. NaN if it has no slot.
     */
    double pitchOf(UUID member) {
        return this.order.pitchOf(member);
    }

    /**
     * How open the row of the member is in the latest layout: 0 in tight form, 1 in open form, and between the two
     * while its band opens. NaN if it has no slot.
     */
    double opennessOf(UUID member) {
        return this.order.opennessOf(member);
    }

    /** Lays the slots of this tick again: the debug stick changed the rule. */
    void layAgain(ServerLevel level) {
        this.order.dropLayout();
        refreshLayout(level);
    }

    /**
     * The size with which an animal counts in the layout, also one that is dying or has no herd.
     *
     * @param last what this gave before for the animal, or {@code null}
     */
    static TravelOrder.Size sizeOf(Dinosaur animal, TravelOrder.@Nullable Size last) {
        BodySpine spine = animal.bodySpine();
        double ratio = BodyMass.sizeRatio(animal);
        double width = animal.spacingWidth();
        SpeciesData.Group species = animal.getSpeciesData().group();
        double open = species.pitchOpenBlocks().orElse(NO_PITCH);
        double tight = species.pitchTightBlocks().orElse(NO_PITCH);
        boolean isSame = last != null && last.spine() == spine && last.sizeRatio() == ratio && last.width() == width
                && Double.compare(last.openPitch(), open) == 0 && Double.compare(last.tightPitch(), tight) == 0;
        return isSame ? last : new TravelOrder.Size(spine, ratio, width, open, tight);
    }

    /** Two followers change their places in the travel order, with their slots ({@link TravelOrder#changePlaces}). */
    void changePlaces(UUID a, UUID b) {
        this.order.changePlaces(a, b);
    }

    /** The step from a member to the animal ahead of it in tight ground, in blocks; NaN when one of them has no slot. */
    double tightPitchOf(UUID ahead, UUID follower) {
        return this.order.tightPitchOf(ahead, follower);
    }

    /** Whether two members walk in one band. Never before the first layout of a journey. */
    boolean isSameBand(UUID a, UUID b) {
        int band = this.order.bandOf(a);
        return band >= 0 && band == this.order.bandOf(b);
    }

    /** Whether the member leads a band behind the first one. */
    boolean leadsBand(UUID member) {
        return this.order.leadsBand(member);
    }

    /** Whether the member walks in the band that the herd leader leads: the leader waits for that one only. */
    boolean inLeadersBand(UUID member) {
        return this.order.bandOf(member) == 0;
    }

    /** Returns how many bands the herd walks in; 0 before the first layout of a journey. Public for GameTests. */
    public int bandCount() {
        return this.order.bandCount();
    }

    /** Returns the number of the member's band, 0 for the one of the leader, or -1. Public for GameTests. */
    public int bandOf(UUID member) {
        return this.order.bandOf(member);
    }

    /**
     * The member's slot distance from the latest layout: sqrt(depth^2 + offset^2), with the depth of its
     * target arc behind the trail head the layout was laid from and its lane offset
     * ({@link JourneyPolicy.Tally}). NaN if it has no slot.
     */
    double slotDistanceOf(UUID member) {
        return this.order.slotDistanceOf(member);
    }

    /** The length of the herd on the trail with each band at its slot, in blocks ({@link TravelOrder#columnBlocks}). */
    double columnBlocks() {
        return this.order.columnBlocks();
    }

    /**
     * Horizontal distance from the member's place to its slot now, in blocks: the slot of the latest layout as
     * the debug visuals draw it ({@link TravelOrder#slot}). NaN if it has no slot, or if the slot lies behind the
     * trail's tail. After {@link #endJourney} it still gives the distance to the last slot of that journey, as
     * {@link #targetArcOf} does, until the next journey starts. {@link #slotDistanceOf} is another number: how far
     * the slot lies behind the leader.
     */
    public double blocksFromSlot(Dinosaur member) {
        return blocksFromSlot(member.getUUID(), member.getX(), member.getZ());
    }

    /** {@link #blocksFromSlot(Dinosaur)} for a member that stands at (x, z). */
    double blocksFromSlot(UUID member, double x, double z) {
        return this.order.blocksFromSlot(member, x, z);
    }

    /**
     * {@code true} if one more context-steering evaluation fits this herd's budget for this tick:
     * {@link #MAX_EVALUATIONS_PER_TICK} per band.
     *
     * @param member the member that asks: its species record says how many bands a herd of this size makes
     */
    boolean tryEvaluate(Dinosaur member, long now) {
        return tryEvaluate(now, bandsOf(member));
    }

    /** {@link #tryEvaluate(Dinosaur, long)} for a herd of so many bands. */
    boolean tryEvaluate(long now, int bands) {
        return this.order.tryEvaluate(now, bands);
    }

    /** The most members that share the evaluations of one band, also while the herd grazes: the size for the cadence. */
    int membersPerBand(Dinosaur member) {
        return Math.ceilDiv(size(), bandsOf(member));
    }

    private int bandsOf(Dinosaur member) {
        SpeciesData.Group species = member.getSpeciesData().group();
        boolean isOneBand = species.bandLimit().isEmpty() || size() <= species.bandLimit().get();
        return isOneBand ? 1 : Math.ceilDiv(size(), species.bandSize());
    }

    LeaderTrail trail() {
        return this.trail;
    }

    FallbackBudget fallbacks() {
        return this.fallbacks;
    }

    BodyFit fit() {
        return this.fit;
    }

    HerdBodies bodies() {
        return this.bodies;
    }

    /** One line for the debug stick: herd state from the first step of a journey, centre, spot, travel target (on a journey), rank. */
    public String describe(UUID member) {
        StringBuilder text = new StringBuilder("Herd: ").append(this.journey.state());
        if (this.journey.journeyActive()) {
            text.append(", journey ").append(this.journey.journeyKind())
                    .append(String.format(" to %.0f %.0f", this.journey.journeyX(), this.journey.journeyZ()))
                    .append(this.journey.dragged() ? " (dragged)" : "")
                    .append(settling() ? " (settling)" : "")
                    .append(this.journey.leaderSlowed() ? " (leader slowed)" : "")
                    .append(this.journey.pause() == JourneyPolicy.Pause.REST ? " (leader resting)" : "")
                    .append(this.journey.herdSpread() ? " (herd resting)" : "");
        }
        if (this.hasCentre) {
            text.append(String.format(", centre %.1f %.1f", this.centreX, this.centreZ));
        }
        HerdArea.Point spot = this.spots.of(member);
        text.append(spot == null ? ", spot: none" : String.format(", spot %.1f %.1f", spot.x(), spot.z()));
        double arc = this.journey.journeyActive() ? targetArcOf(member) : Double.NaN;
        if (!Double.isNaN(arc)) {
            text.append(String.format(", target arc %.1f lane %.1f", arc, laneOffsetOf(member)));
        }
        int rank = rank(member);
        return text.append(", rank ").append(rank == Integer.MAX_VALUE ? "-" : String.valueOf(rank)).toString();
    }

    /**
     * One line for the debug stick on the leader: ticks until the leader's next graze move and next journey
     * try (negative: due, waiting for the leader to be idle with no walk target in GRAZE), so an idle leader
     * can be told apart from a broken one.
     */
    public String describeSchedule(long now) {
        return "Leader schedule: next graze move " + ticksUntil(this.nextGrazeMoveTick, now)
                + ", next journey " + ticksUntil(this.nextJourneyTick, now) + (this.journey.grazePinned() ? " (pinned to graze)" : "");
    }

    private static String ticksUntil(long tick, long now) {
        return tick == UNSET ? "not scheduled" : "in " + (tick - now) + " ticks";
    }

    /**
     * {@code true} if the lead changed hands and the new leader's walk is not reset yet. The first leader of
     * a new group is no change. {@code HerdLeading.settleLeaderChange} resets the walks (entity side) and
     * then calls {@link #leaderChangeSettled}.
     */
    boolean leaderChanged() {
        return this.members.leaderChanged();
    }

    /** Read-only: the animals that lost the lead (here, or in a group merged into this one) since the last settle. */
    List<UUID> deposedLeaders() {
        return this.members.deposedLeaders();
    }

    void leaderChangeSettled() {
        this.members.leaderChangeSettled();
    }

    /** A merge dissolves {@code from}: its deposed leaders are this group's to settle now (its own leader is one). */
    void takeDeposed(DinoGroup from) {
        this.members.takeDeposed(from.members);
    }

    /**
     * A new leader walks a new route: the trail goes, and a journey in progress ends (the herd grazes). The
     * herd area's centre is dropped too (spec: the centre moves to the leader at the end of a journey), so
     * followers do not turn back to a centre the old leader left behind; the leader's tick recentres on the
     * new leader when there is no centre. The walks of the old and the new leader are reset entity-side
     * (playtest 1, L1 and L2): the old one could keep the journey walk at a slowed speed, the new one a
     * follower's fallback walk that starts an urgent trip.
     *
     * @param previous the leader before the change, or {@code null} if the group had none (a new group)
     */
    private void onLeaderChange(@Nullable UUID previous) {
        if (previous != null) {
            this.members.noteLeaderChange(previous);
        }
        // Before the trail and the last leader tick go: they give the end's distances and time.
        recordEnd(JourneyPolicy.End.LEADER_CHANGE, previous, this.journey.lastLeaderX(), this.journey.lastLeaderZ(),
                this.journey.lastKnownTick());
        this.trail.clear();
        this.order.dropLayout();
        this.journey.forgetLeaderTick();
        if (this.journey.travelling()) {
            this.journey.stop();
            clearPause();
            this.hasCentre = false;
        }
    }
}
