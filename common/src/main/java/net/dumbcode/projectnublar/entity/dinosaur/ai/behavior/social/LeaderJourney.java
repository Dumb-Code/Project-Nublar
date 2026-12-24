package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * The herd leader's own moves while the herd grazes (spec "Leader", lead decision 3), in place of the old
 * random wander:
 * <ul>
 *   <li><b>Graze move</b> every 400-800 ticks: walk 3-8 blocks to a free spot inside the herd area that the
 *       its box reaches in a straight line, at {@link JourneyPolicy#GRAZE_MOVE_SPEED}. The herd state
 *       does not change, so no follower moves because of it (T3).</li>
 *   <li><b>Journey</b> every 2400-6000 ticks: a heading and a distance of 156-314 blocks ({@link #journeyTarget};
 *       the target's chunk need not be loaded), walked in legs ({@link LegSearch}) at
 *       {@link JourneyPolicy#JOURNEY_SPEED}. TRAVEL starts at once ({@link DinoGroup#startJourney}). A try whose
 *       first leg is not usable is tried again after {@link JourneyPolicy#JOURNEY_RETRY_TICKS}, as is a try in the
 *       rest hours (the species' sleep window), after sunset for a day-active species, with less than 75% stamina
 *       ({@link JourneyPolicy#roamMayStart}, P13a rulings Q2 and Q3) or on a lead.</li>
 *   <li><b>A pack</b> (a species with {@code group.roams_freely} false, A15) checks its home area when a journey is
 *       due, and sets off only when it lacks food or water ({@link JourneyPolicy.PackCheck}). The next check comes a
 *       normal interval later.</li>
 * </ul>
 * A leashed leader picks no graze moves (P13a ruling 9): the lead decides where it goes.
 * {@link HerdLeading} runs the journey after it starts. Needs (water, food) start urgent journeys there.
 * Leader only; it runs only while the herd grazes and the leader is idle and has no walk target.
 */
public class LeaderJourney<E extends Dinosaur> extends ExtendedBehaviour<E> {

    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(1)
            .noMemory(MemoryModuleType.WALK_TARGET);

    /** A journey's walk target counts as reached this close (Manhattan, block positions). */
    static final int CLOSE_ENOUGH = 2;
    /** A graze move ends only in the spot's own block: the spot is reserved, so the leader should stand on it. */
    static final int GRAZE_MOVE_CLOSE_ENOUGH = 0;
    static final int COOLDOWN_TICKS = 20;

    /** The check of a pack whether its home area lacks something (A15). */
    private final JourneyPolicy.PackCheck packCheck = new JourneyPolicy.PackCheck();

    public LeaderJourney() {
        cooldownFor(entity -> COOLDOWN_TICKS);
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E entity) {
        DinoGroup group = GroupManager.groupOf(entity);
        if (group == null || !group.isLeader(entity.getUUID()) || !entity.isIdle()
                || BrainUtil.hasMemory(entity, MemoryModuleTypeInit.BRAIN_OVERRIDE.get())
                || group.state() != HerdState.GRAZE || !group.hasCentre() || !entity.youngGuard().mayStroll()) {
            return false;
        }
        long now = level.getGameTime();
        schedule(group, entity, now);
        return !group.grazePinned() && now >= group.nextJourneyTick() || now >= group.nextGrazeMoveTick();
    }

    @Override
    protected void start(E entity) {
        ServerLevel level = (ServerLevel) entity.level();
        DinoGroup group = GroupManager.groupOf(entity);
        if (group == null) {
            return;
        }
        long now = level.getGameTime();
        RandomSource random = entity.getRandom();
        if (!group.grazePinned() && now >= group.nextJourneyTick()) {
            // A leashed leader's ROAM journey would only become a drag (P8c), and P13a rulings Q2 and Q3 start
            // none in the rest hours or below 75% stamina: each a failed try, retried as usual (no probes).
            boolean isPack = !entity.getSpeciesData().group().roamsFreely();
            JourneyPolicy.Missing missing = isPack ? this.packCheck.look(now, missingNow(entity)) : JourneyPolicy.Missing.NOTHING;
            if (missing == null) {
                // The second look of the pack comes 40 ticks after the first: the journey stays due.
                return;
            }
            long dayTime = level.getOverworldClockTime();
            boolean mayStart = (!isPack || missing.isAny()) && !entity.isLeashed() && JourneyPolicy.roamMayStart(
                    JourneyPolicy.restHours(dayTime, entity.getSpeciesData()), JourneyPolicy.afterSunset(dayTime, entity.getSpeciesData()),
                    DinoNeedsUtils.getCurrentStamina(entity), DinoNeedsUtils.getMaxStamina(entity));
            Vec3 target = mayStart ? journeyTarget(level, entity, group) : null;
            boolean started = target != null && begin(entity, target, JourneyPolicy.Kind.ROAM);
            // A try that found no target is retried soon, not a whole interval later (playtest 1, R3); not for a pack.
            group.setNextJourneyTick(isPack ? JourneyPolicy.nextJourneyAfterPackCheck(now, random.nextDouble())
                    : JourneyPolicy.nextJourneyAfterTry(now, random.nextDouble(), started));
            if (started) {
                group.journey().setMissing(missing);
                return;
            }
        }
        if (now >= group.nextGrazeMoveTick()) {
            group.setNextGrazeMoveTick(JourneyPolicy.nextGrazeMove(now, random.nextDouble()));
            // P13a ruling 9: a leashed leader picks no graze move of its own (it would pull against the lead).
            Vec3 spot = entity.isLeashed() ? null : grazeMove(level, entity, group);
            if (spot != null) {
                group.reserveSpot(entity.getUUID(), spot.x, spot.z);
                BrainUtil.setMemory(entity, MemoryModuleType.WALK_TARGET,
                        new WalkTarget(spot, JourneyPolicy.GRAZE_MOVE_SPEED, GRAZE_MOVE_CLOSE_ENOUGH));
            }
        }
    }

    /** What the leader of a pack does not have in reach now (A15). One entity query, when it sees no other food. */
    static JourneyPolicy.Missing missingNow(Dinosaur leader) {
        return JourneyPolicy.Missing.of(leader.reachIsLoaded(), leader.hasWaterInReach(), leader.hasFoodInReach());
    }

    /**
     * Returns whether a hunter may look for prey on its own (A15): not while it leads its pack on a roaming journey,
     * and not while the next journey of the pack is due. A group has one journey at a time, and the search for prey
     * would else always come before the check of the pack. An animal that leads no pack may do so.
     *
     * @param hunter the animal
     */
    public static boolean mayRoamForPrey(Dinosaur hunter) {
        DinoGroup group = GroupManager.groupOf(hunter);
        if (group == null || !group.isLeader(hunter.getUUID()) || hunter.getSpeciesData().group().roamsFreely()) {
            return true;
        }
        if (group.journeyActive()) {
            return group.journeyKind() != JourneyPolicy.Kind.ROAM;
        }
        return group.grazePinned() || hunter.level().getGameTime() < group.nextJourneyTick();
    }

    /**
     * Makes the next journey of an animal's herd due now, so its leader tries to start one as soon as it is idle.
     * Public for GameTests: a herd else waits 2 to 5 minutes.
     */
    public static void makeJourneyDue(Dinosaur member) {
        DinoGroup group = GroupManager.groupOf(member);
        if (group != null) {
            group.setNextJourneyTick(member.level().getGameTime());
        }
    }

    /** Starts a roaming journey of the leader's herd toward {@code target}. Public for GameTests. */
    public static boolean beginRoam(Dinosaur leader, Vec3 target) {
        return begin(leader, target, JourneyPolicy.Kind.ROAM);
    }

    /**
     * Starts a roaming journey for what the home area of a pack lacks now, as the check of the pack does ({@link
     * #start}). Public for GameTests.
     *
     * @return {@code false} when it lacks nothing or no journey can start
     */
    public static boolean beginRoamForMissing(Dinosaur leader, Vec3 target) {
        JourneyPolicy.Missing missing = missingNow(leader);
        DinoGroup group = GroupManager.groupOf(leader);
        if (group == null || !missing.isAny() || !beginRoam(leader, target)) {
            return false;
        }
        group.journey().setMissing(missing);
        return true;
    }

    /**
     * Starts a journey: TRAVEL from this tick with the followers ordered nearest-first, and (for a roaming
     * journey) the leader's call and the search for the first leg ({@link LegSearch}); the search
     * waits for the call (fix P10). An urgent journey keeps the leader's own walk target (the need's).
     * {@code target.y} is NaN for a far target with no ground height yet (fix P11).
     *
     * @return {@code false} if the animal does not lead a herd or the herd is pinned to grazing
     */
    static boolean begin(Dinosaur leader, Vec3 target, JourneyPolicy.Kind kind) {
        if (!(leader.level() instanceof ServerLevel level)) {
            return false;
        }
        DinoGroup group = GroupManager.groupOf(leader);
        if (group == null) {
            return false;
        }
        // A change of lead not settled yet would erase the walk target set below (GameTests start journeys
        // from outside the animals' ticks).
        HerdLeading.settleLeaderChange(level, group);
        if (!group.isLeader(leader.getUUID())
                || !group.startJourney(kind, target.x, target.y, target.z, HerdLeading.followersByDistance(level, group, leader), level.getGameTime())) {
            return false;
        }
        leader.legSearch().leave(leader);
        // Fix P10: on a roaming journey the leader calls first; the first walk waits for the call (at most 60
        // ticks) and HerdLeading.travel asks for it when the wait ends. A species without a call sets off at once.
        if (kind == JourneyPolicy.Kind.ROAM) {
            HerdLeading.refreshJumpLimit(level, group);
            leader.legSearch().openFirst();
            if (leader.oneShots().beginJourneyCall() > 0) {
                group.journey().call();
            }
        }
        return true;
    }

    private static void schedule(DinoGroup group, Dinosaur leader, long now) {
        if (group.nextJourneyTick() == DinoGroup.UNSET) {
            group.setNextJourneyTick(JourneyPolicy.nextJourney(now, leader.getRandom().nextDouble()));
        }
        if (group.nextGrazeMoveTick() == DinoGroup.UNSET) {
            group.setNextGrazeMoveTick(JourneyPolicy.nextGrazeMove(now, leader.getRandom().nextDouble()));
        }
    }

    /**
     * A journey target in a random direction, {@link JourneyPolicy#JOURNEY_MIN}-{@link JourneyPolicy#JOURNEY_MAX}
     * blocks away (playtest fix P11): a heading and a horizontal distance only, with no height (NaN).
     * <p>
     * What the pick reads: only the first leg's points, never the target. The target is not read, and its chunk
     * need not be loaded. A heading counts only if its first leg is usable, by the same choice as every later
     * leg ({@link JourneyPolicy#chooseLeg}): the point {@link JourneyPolicy#LEG_LENGTH} (24) blocks straight
     * ahead, then the same distance at +20, -20, +40 and -40 degrees, so a tree or a pond straight ahead does not
     * throw the heading away. Each point goes through {@link BodyFit#surfaceStandY}, which first checks that the
     * point's chunk is loaded and entity-ticking and reads no block if it is not, and a point more than
     * {@link JourneyPolicy#JOURNEY_MAX_HEIGHT_DIFF} above or below the leader does not count (lead ruling 14). So
     * a leader with water, walls or cliffs on every side does not start a journey that would end at once.
     * <p>
     * Cost: at most {@link JourneyPolicy#JOURNEY_ATTEMPTS} x {@link JourneyPolicy#LEG_TRIES} = 50 surface probes,
     * once per try (a try comes every 2400-6000 ticks, or {@link JourneyPolicy#JOURNEY_RETRY_TICKS} after a
     * failed one); usually 1. The probes are cached in the herd's {@link BodyFit}, so a first walk set at once
     * ({@link #begin}, a species with no journey call) finds the same point in the cache. {@code null} after all
     * tries fail.
     */
    private static @Nullable Vec3 journeyTarget(ServerLevel level, Dinosaur leader, DinoGroup group) {
        BodyFit fit = group.fit();
        RandomSource random = leader.getRandom();
        JourneyPolicy.StandHeight stand = (x, z) -> fit.surfaceStandY(level, leader, x, z);
        for (int attempt = 0; attempt < JourneyPolicy.JOURNEY_ATTEMPTS; attempt++) {
            HerdArea.Point target = HerdArea.sampleRing(leader.getX(), leader.getZ(), JourneyPolicy.JOURNEY_MIN,
                    JourneyPolicy.JOURNEY_MAX, random.nextDouble(), random.nextDouble());
            // The target is at least JOURNEY_MIN away, so this probes first-leg points only (never the target).
            if (JourneyPolicy.chooseLeg(leader.getX(), leader.getY(), leader.getZ(), target.x(), target.z(), Double.NaN, stand) != null) {
                return new Vec3(target.x(), Double.NaN, target.z());
            }
        }
        return null;
    }

    /**
     * Returns the highest rise that a roaming journey of a herd may jump, in blocks (A9): the lowest one of its
     * loaded members and of the young that follow them, so that all can go where the leader goes; 0 when one of them
     * does not jump. It holds for the legs of the leader and for the fallback paths of its followers.
     */
    static double roamJumpLimit(DinoGroup herd) {
        return herd.journey().jumpLimit();
    }

    /**
     * The leader's search for the next leg of a roaming journey (playtest fix P11, F2.2 A10). It asks one path per
     * tick. First it looks for a dry way: straight ahead, then at +20, -20, +40 and -40 degrees
     * ({@link JourneyPolicy#chooseLeg}), each with "must reach" on, because a path that ends at the water is no way.
     * Only when no heading has one, it asks the first heading once more, with swimming, and then a part of the way
     * is enough. While too many animals want a path the answer waits, and the heading stays. After a walk that ended
     * while another animal held the leader, another heading comes first ({@link #beginWith}).
     * <p>
     * Each point is resolved with the leader's own box on the surface ({@link BodyFit#surfaceStandY}: nothing is read
     * unless the point's chunk is loaded and entity-ticking; ground height, hazards and water; at most
     * {@link JourneyPolicy#JOURNEY_MAX_HEIGHT_DIFF} above or below the leader, lead ruling 14). The last leg, once the
     * target is within {@link JourneyPolicy#LEG_LENGTH}, resolves the target: the spot it found becomes the journey
     * target ({@link DinoGroup#retarget}), so arrival is measured to a spot the leader can stand on.
     * <p>
     * It sets the limits of the journey ({@link SearchControl#setJourneyLimits}) before it asks, and takes them back
     * when the leg is over ({@link #leave}). It holds the navigation of its animal, so it lies with the animal and
     * never in the herd.
     */
    public static final class LegSearch {

        /** How a search stands. */
        enum Answer {
            /** No path yet: ask again in the next tick. */
            PENDING,
            /** The leader walks the leg. */
            WALKS,
            /** No heading has a way. */
            NONE
        }

        private final PathAsk ask = new PathAsk();
        private boolean isOpen;
        /** The journey has had no leg yet. */
        private boolean isFirst;
        private boolean maySwim;
        /** The number of the heading that comes first ({@link #beginWith}). */
        private int turn;
        /** No heading is asked with swimming ({@link #openDry}, {@link #openAway}). */
        private boolean isDryOnly;
        private double jumpLimit;
        /** The first heading where the leader can stand. */
        private JourneyPolicy.@Nullable Leg firstLeg;
        /** The leg that is asked or walked now. */
        private JourneyPolicy.@Nullable Leg leg;
        private @Nullable BlockPos goal;
        /** Where a leg goes that does not lead to the target of the journey ({@link #openAway}); else NaN. */
        private double awayX = Double.NaN;
        private double awayZ = Double.NaN;

        /** Makes the search of one animal. */
        public LegSearch() {
        }

        /** Begins the search for the first leg of a journey. */
        void openFirst() {
            open();
            this.isFirst = true;
        }

        /** Begins the search for the next leg, from where the leader stands. */
        void open() {
            this.ask.cancel();
            this.isOpen = true;
            this.isFirst = false;
            this.maySwim = false;
            this.isDryOnly = false;
            this.turn = 0;
            this.firstLeg = null;
            this.leg = null;
            this.goal = null;
            this.awayX = Double.NaN;
            this.awayZ = Double.NaN;
        }

        /** Begins the search for the next leg with no swimming at all: the herd is still in the water behind. */
        void openDry() {
            open();
            this.isDryOnly = true;
        }

        /** Sets the heading that comes first in the search that was just opened ({@link JourneyState#turn}). */
        void beginWith(int heading) {
            this.turn = heading;
        }

        /** Whether the leg that is asked or walked now may lead through deep water. */
        boolean maySwim() {
            return this.leg != null && this.maySwim;
        }

        /** Whether the walk of the leg, or the answer to the open search, may still lead into deep water. */
        boolean mayLeadIntoWater() {
            return maySwim() || this.isOpen && !this.isDryOnly;
        }

        /**
         * Begins the search for a leg that only makes room for the herd behind the leader: toward a place that is not
         * the target of the journey, and with no swimming at all.
         */
        void openAway(double x, double z) {
            openDry();
            this.awayX = x;
            this.awayZ = z;
        }

        /** How far the place of {@link #openAway} is from the leader, in blocks; NaN for a leg to the target. */
        double blocksAway(Dinosaur leader) {
            return Math.hypot(this.awayX - leader.getX(), this.awayZ - leader.getZ());
        }

        private boolean leadsAway() {
            return !Double.isNaN(this.awayX);
        }

        /** Whether a leg is asked and not answered yet. Nothing counts as the end of a walk then. */
        boolean isOpen() {
            return this.isOpen;
        }

        boolean isFirst() {
            return this.isFirst;
        }

        /** Asks for a path, at most one per tick. Call it only while the search is open. */
        Answer next(ServerLevel level, Dinosaur leader, DinoGroup group) {
            if (this.leg == null && !choose(level, leader, group, 0)) {
                leave(leader);
                return Answer.NONE;
            }
            return switch (this.ask.ask(leader, this.goal, JourneyPolicy.JOURNEY_SPEED, CLOSE_ENOUGH, !this.maySwim)) {
                case IDLE, PENDING -> Answer.PENDING;
                case TAKEN -> {
                    this.isOpen = false;
                    if (this.leg.last() && !leadsAway()) {
                        group.retarget(this.leg.x(), this.leg.y(), this.leg.z());
                    }
                    yield Answer.WALKS;
                }
                case FAILED -> {
                    // An animal whose search failed asks for no other goal in the same tick.
                    if (!this.maySwim && choose(level, leader, group, this.leg.attempt() + 1)) {
                        yield Answer.PENDING;
                    }
                    leave(leader);
                    yield Answer.NONE;
                }
            };
        }

        /**
         * Takes the next heading, from the given one on; with none left the first one again, with swimming. A leader
         * that swims already has no dry way from there.
         *
         * @return {@code false} if the leader can stand at no point
         */
        private boolean choose(ServerLevel level, Dinosaur leader, DinoGroup group, int attempt) {
            BodyFit fit = group.fit();
            double targetX = leadsAway() ? this.awayX : group.journeyX();
            double targetZ = leadsAway() ? this.awayZ : group.journeyZ();
            double targetY = leadsAway() ? Double.NaN : group.journeyY();
            JourneyPolicy.Leg next = JourneyPolicy.chooseLeg(leader.getX(), leader.getY(), leader.getZ(), targetX, targetZ, targetY,
                    (x, z) -> fit.surfaceStandY(level, leader, x, z), attempt, this.turn);
            if (this.firstLeg == null) {
                this.firstLeg = next;
                this.maySwim = leader.waterMode() == WaterMotion.Mode.SWIM;
            } else if (next == null && !this.isDryOnly) {
                next = this.firstLeg;
                this.maySwim = true;
            }
            if (next == null) {
                return false;
            }
            this.leg = next;
            this.goal = BlockPos.containing(next.x(), next.y(), next.z());
            setLimits(leader, roamJumpLimit(group));
            return true;
        }

        private void setLimits(Dinosaur leader, double jumpRise) {
            this.jumpLimit = jumpRise;
            SearchControl control = SearchControl.of(leader);
            if (control != null && this.goal != null) {
                control.setJourneyLimits(this.goal, jumpRise, this.maySwim);
            }
        }

        /** Sets the limits of the leg again when the herd jumps higher or lower than before. */
        void followJumpLimit(Dinosaur leader, double jumpRise) {
            if (jumpRise != this.jumpLimit) {
                setLimits(leader, jumpRise);
            }
        }

        /** Whether a walk target is the one of the leg. */
        boolean isLeg(WalkTarget walk) {
            return walk.getTarget().currentBlockPosition().equals(this.goal);
        }

        /** Takes away the walk target of a leg that the leader finished before its walk behaviour began. */
        void dropEndedWalk(Dinosaur leader) {
            this.ask.dropEndedWalk(leader);
        }

        /**
         * Ends the leg and its limits: it is done or given up, or the leader leaves for a need. A walk that the
         * animal has stays.
         */
        void leave(Dinosaur leader) {
            this.ask.cancel();
            // Also with no goal: a search that finds no point has the limits of the leg before it.
            SearchControl control = SearchControl.of(leader);
            if (control != null) {
                control.clearJourneyLimits();
            }
            this.isOpen = false;
            this.firstLeg = null;
            this.leg = null;
            this.goal = null;
        }
    }

    /** A free spot 3-8 blocks away inside the herd area, reachable in a straight line, or {@code null}. */
    private static @Nullable Vec3 grazeMove(ServerLevel level, Dinosaur leader, DinoGroup group) {
        double width = leader.spacingWidth();
        double personalSpace = HerdSpacing.personalSpace(width, width);
        double spacing = HerdArea.grazeSpacing(personalSpace);
        double radius = group.radius(personalSpace, width);
        List<HerdArea.Point> reserved = group.reservedSpotsExcept(leader.getUUID());
        BodyFit fit = group.fit();
        RandomSource random = leader.getRandom();
        for (int attempt = 0; attempt < HerdArea.SPOT_CANDIDATES; attempt++) {
            HerdArea.Point point = HerdArea.sampleRing(leader.getX(), leader.getZ(), JourneyPolicy.GRAZE_MOVE_MIN,
                    JourneyPolicy.GRAZE_MOVE_MAX, random.nextDouble(), random.nextDouble());
            if (!HerdArea.inside(group.centreX(), group.centreZ(), radius, point.x(), point.z())
                    || HerdArea.roominess(point, reserved) <= spacing) {
                continue;
            }
            double y = fit.reachY(level, leader, leader.getX(), leader.getY(), leader.getZ(), point.x(), point.z());
            if (!Double.isNaN(y)) {
                return new Vec3(point.x(), y, point.z());
            }
        }
        return null;
    }
}
