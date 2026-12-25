package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import com.mojang.serialization.Codec;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.NublarSaveContainer;
import net.dumbcode.projectnublar.entity.dinosaur.TravelKeys;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * The companion of a young animal (D736): another young one of its species, at whose side it walks
 * and lies down. An animal up to half grown with none picks one: the one in reach that is nearest
 * to it in age. The link goes one way. Two young can have each other, and several can have the same
 * one. An animal that is more than half grown has none.
 *
 * <ul>
 *   <li><b>Pick and end</b> ({@link #tick}). The link ends when one of the two is more than half
 *       grown or dead, or when they were apart for too long ({@link Link}). It is saved.
 *   <li><b>Walk beside.</b> {@link CalfFollow} walks to the side that {@link #takesSide} chose. Of
 *       two young that have each other, one goes beside the other, and that one follows the adult.
 *       The adult comes before the companion: a young leaves a companion that lies down, that goes
 *       with another herd or that is too far from the adult.
 *   <li><b>Rest beside.</b> {@code Rest} asks {@link #isReadyToRest}, which first walks it to a
 *       place beside its companion.
 * </ul>
 *
 * <p>Young are no members of a herd ({@link HerdYoung}), so no slot of the herd changes.
 *
 * <p>Cost: one compare per tick for an animal with no link, and per {@code
 * companion.pick_interval_ticks} a look at a few animals of the memory of its senses. One with a
 * link has one look-up and one distance per {@value #CHECK_TICKS} ticks, and while it follows an
 * adult one choice of the side in the same time. There is no entity query. One object per animal;
 * server thread only.
 */
public final class Companion {
    private static final String COMPANION_KEY = "companion";
    private static final String APART_KEY = "companion_apart_since";

    /** The ticks between two checks of the link. */
    private static final int CHECK_TICKS = 20;

    /** The ticks for which the choice of the side holds. */
    private static final int SIDE_TICKS = 20;

    /**
     * A young at the side of its companion leaves it when its adult is farther away than this, in
     * blocks. {@link CalfFollow} gives an adult up at 16 blocks, so it still catches up.
     */
    private static final double SIDE_GIVE_UP_BLOCKS = 12;

    /** A young goes to the side of its companion only this near to its adult, in blocks. */
    private static final double SIDE_REACH_BLOCKS = 10;

    /**
     * The most steps from companion to companion. A row of young that walk beside each other is
     * shorter, and a ring of them would have no end.
     */
    private static final int MOST_STEPS = 8;

    /**
     * The other side is the nearer one to the adult only when it is this much nearer, in blocks.
     * Else a young would change the side again and again behind an adult that walks straight ahead.
     */
    private static final double SIDE_MARGIN_BLOCKS = 1;

    /**
     * Beside a companion that walks, the goal lies this far ahead of the side, in blocks. So the
     * young walks on without a stop, and it plans a new path when the companion stops: the walk
     * does so when its goal moved more than 2 blocks.
     */
    private static final double LEAD_BLOCKS = 3;

    /** A young starts to walk when its goal at the side is farther away than this, in blocks. */
    private static final double SIDE_START_BLOCKS = 2;

    /** Beside a companion that stands, the walk ends this near to the side, in blocks. */
    private static final double SIDE_STOP_BLOCKS = 1;

    /** The part of its speed that a young gains or loses per block behind or ahead of the side. */
    private static final double PACE_PER_BLOCK = 0.25;

    /** The least and the most modifier of a walk at the side of a companion. */
    private static final double SLOWEST_PACE = 0.6;

    private static final double FASTEST_PACE = 1.15;

    /** A young walks to its companion's side for at most this time before it lies down. */
    private static final int REST_WALK_TICKS = 200;

    /**
     * How often it takes up a walk to its rest place that ended before the place, and how often it
     * goes after a companion that has moved on.
     */
    private static final int REST_WALK_TRIES = 3;

    /** A rest that is asked for later than this after the walk gets a walk of its own. */
    private static final int REST_LATE_TICKS = 20;

    /** The place for a rest is reached at this level distance, in blocks. */
    private static final double REST_PLACE_BLOCKS = 0.75;

    /**
     * Two animals whose feet are more than this apart in height are on different floors, in blocks.
     */
    private static final double SAME_FLOOR_BLOCKS = 1.5;

    /** At most so many animals near it, the nearest first, keep a side or a place taken. */
    private static final int MOST_NEIGHBOURS = 8;

    private static final int NO_SIDE = 0;
    private static final int RIGHT = 1;
    private static final int LEFT = -1;
    private static final long NOT_SET = Long.MIN_VALUE;

    private final Dinosaur owner;
    private @Nullable Link link;

    /** The companion as it was found last; it can be dead or gone by now ({@link #find}). */
    private @Nullable Dinosaur companion;

    // The pick.

    private long nextPickTime = NOT_SET;

    /**
     * The animals near it when this sweep began; null between two sweeps. The senses put a new list
     * into the memory each second, in which the places are others.
     */
    private @Nullable List<LivingEntity> swept;

    /** The next entry of {@link #swept} to look at; a pick looks only at some. */
    private int nextEntry;

    /** The best one of the entries that this sweep through the memory has seen. */
    private @Nullable Candidate best;

    // The walk at the side.

    private int side = NO_SIDE;
    private long nextSideTime;

    /** Whether there is ground at the side ahead, so that the goal can lie there. */
    private boolean isWayAheadFree;

    // The walk to a rest.

    private @Nullable Vec3 restPlace;
    private long restWalkEnd;
    private int restWalkTries;

    /** How often the place was chosen again because the companion had moved on. */
    private int restMoves;

    /** Whether the companion has its own place for the rest, so that its side does not move. */
    private boolean isRestPlaceFinal;

    /**
     * Makes the state of an animal with no companion.
     *
     * @param owner the animal
     */
    public Companion(Dinosaur owner) {
        this.owner = owner;
    }

    // The rules, with no animal.

    /**
     * The saved link of a young.
     *
     * @param companion the id of its companion
     * @param apartSince the game time since which the two are apart, or {@link #TOGETHER}
     */
    record Link(UUID companion, long apartSince) {
        static final long TOGETHER = Long.MIN_VALUE;

        /** The link of two young that are together. */
        static Link to(UUID companion) {
            return new Link(companion, TOGETHER);
        }

        /**
         * Returns the link after a check. The time apart is game time, so it also counts while one
         * of the two is not loaded, and a change of the day time does not change it.
         *
         * @param isTogether whether the companion is loaded and near now
         * @param gameTime the game time now
         * @param apartTicks the time apart after which the link ends
         * @return this link when nothing changed; {@code null} when it ends, also when the two are
         *     near again after that time
         */
        @Nullable
        Link after(boolean isTogether, long gameTime, int apartTicks) {
            if (isTogether && this.apartSince == TOGETHER) {
                return this;
            }
            // A time after now comes from a damaged save, and the link would never end.
            boolean isTimeKnown = this.apartSince != TOGETHER && this.apartSince <= gameTime;
            long since = isTimeKnown ? this.apartSince : gameTime;
            if (gameTime - since >= apartTicks) {
                return null;
            }
            if (isTogether) {
                return to(this.companion);
            }
            return since == this.apartSince ? this : new Link(this.companion, since);
        }
    }

    /**
     * Whether two living animals can be companions at these ages, and stay so.
     *
     * @param growth the growth of the one, 0 to 1
     * @param otherGrowth the growth of the other
     */
    static boolean areYoung(double growth, double otherGrowth) {
        return GrowthCurve.isYoung(growth) && GrowthCurve.isYoung(otherGrowth);
    }

    /**
     * Whether a row of links leads back to an animal. It takes at most {@value #MOST_STEPS} steps:
     * a longer row, or a ring in which the animal is not, counts as one that does.
     *
     * @param first the first animal of the row
     * @param animal the animal that must not be in it
     * @param next gives the animal to which one is linked; {@code null} at the end of the row
     */
    static <T> boolean leadsBack(T first, T animal, UnaryOperator<@Nullable T> next) {
        T now = first;
        for (int steps = 0; steps < MOST_STEPS; steps++) {
            if (now == null) {
                return false;
            }
            if (now.equals(animal)) {
                return true;
            }
            now = next.apply(now);
        }
        return now != null;
    }

    /**
     * The side of the companion that is nearer to the adult.
     *
     * @param toLeft the distance from the adult to the left side, in blocks
     * @param toRight the distance to the right side
     * @param side the side at which the young walks now; it keeps it while the other one is less
     *     than {@value #SIDE_MARGIN_BLOCKS} block nearer
     */
    static int nearerSide(double toLeft, double toRight, int side) {
        if (side != NO_SIDE && Math.abs(toLeft - toRight) < SIDE_MARGIN_BLOCKS) {
            return side;
        }
        return toRight <= toLeft ? RIGHT : LEFT;
    }

    /**
     * A young that another one can take as its companion.
     *
     * @param id its id
     * @param growthGap how far the two are apart in growth, 0 or more
     * @param isLinkedBack whether it has the other one as its companion
     * @param isOfSameHerd whether the two belong to one herd, or both to none
     * @param distanceSqr the square of the distance in blocks
     */
    record Candidate(
            UUID id,
            double growthGap,
            boolean isLinkedBack,
            boolean isOfSameHerd,
            double distanceSqr) {
        /** The least growth gap comes first; the rest decides only between equal gaps. */
        static final Comparator<Candidate> BEST_FIRST =
                Comparator.comparingDouble(Candidate::growthGap)
                        .thenComparing(Candidate::isLinkedBack, Comparator.reverseOrder())
                        .thenComparing(Candidate::isOfSameHerd, Comparator.reverseOrder())
                        .thenComparingDouble(Candidate::distanceSqr);
    }

    // The link.

    /** Returns the id of the companion, loaded or not; {@code null} with none. */
    public @Nullable UUID id() {
        return this.link == null ? null : this.link.companion();
    }

    /** Takes the link out of the save of the animal, which was read right before. */
    public void load() {
        NublarSaveContainer data = this.owner.saveContainer();
        long apartSince = data.get(APART_KEY, Codec.LONG).orElse(Link.TOGETHER);
        this.link =
                data.get(COMPANION_KEY, UUIDUtil.CODEC)
                        .map(id -> new Link(id, apartSince))
                        .orElse(null);
        this.companion = null;
        leaveSide();
    }

    /** Sets the link here and in the save, which keeps the two keys as they are. */
    private void set(@Nullable Link next) {
        this.link = next;
        boolean isApart = next != null && next.apartSince() != Link.TOGETHER;
        NublarSaveContainer data = this.owner.saveContainer();
        data.put(COMPANION_KEY, UUIDUtil.CODEC, next == null ? null : next.companion());
        data.put(APART_KEY, Codec.LONG, isApart ? next.apartSince() : null);
        if (next == null) {
            this.companion = null;
            leaveSide();
        }
    }

    /**
     * Picks a companion when that is due, or checks the link. Call it in each tick of the animal.
     *
     * @param gameTime the game time now
     */
    public void tick(long gameTime) {
        if (this.restPlace != null && (this.link == null || !isInSleepWindow())) {
            // The night is over, or the companion is gone: nobody lies down beside it any more.
            endRestWalk();
        }
        if (this.link != null) {
            if ((gameTime + this.owner.getId()) % CHECK_TICKS == 0) {
                check(gameTime);
            }
            return;
        }
        if (this.nextPickTime == NOT_SET) {
            // Animals that load together do not pick together.
            this.nextPickTime =
                    gameTime + this.owner.getId() % TravelKeys.companionPickIntervalTicks();
        }
        if (gameTime < this.nextPickTime) {
            return;
        }
        this.nextPickTime = gameTime + TravelKeys.companionPickIntervalTicks();
        if (this.owner.isYoung() && this.owner.isAlive()) {
            pick();
        } else {
            this.swept = null;
        }
    }

    private boolean isInSleepWindow() {
        long dayTime = this.owner.level().getOverworldClockTime();
        return this.owner.getSpeciesData().inSleepWindow(dayTime);
    }

    private void check(long gameTime) {
        Dinosaur other = find();
        if (this.link == null) {
            return;
        }
        if (!this.owner.isYoung()) {
            set(null);
            return;
        }
        double radius = TravelKeys.companionTogetherRadius();
        boolean isTogether = other != null && this.owner.distanceToSqr(other) <= radius * radius;
        Link next = this.link.after(isTogether, gameTime, TravelKeys.companionApartTicks());
        if (next != this.link) {
            set(next);
        }
    }

    /**
     * Returns the companion when it is loaded and both are young. Ends the link when the companion
     * is dead, was taken out of the world or has grown up.
     */
    private @Nullable Dinosaur find() {
        if (this.link == null) {
            return null;
        }
        Dinosaur other = this.companion;
        if (other != null && other.isRemoved() && !other.getRemovalReason().shouldDestroy()) {
            // Its chunk was unloaded: when it comes back it is another object.
            other = null;
        }
        if (other == null
                && this.owner.level() instanceof ServerLevel level
                && level.getEntity(this.link.companion()) instanceof Dinosaur loaded) {
            other = loaded;
        }
        if (other != this.companion) {
            // The side was one of the old object: no other young has looked at this link.
            leaveSide();
            this.companion = other;
        }
        if (other == null) {
            return null;
        }
        if (!other.isAlive()
                || !areYoung(this.owner.getGrowthFraction(), other.getGrowthFraction())) {
            set(null);
            return null;
        }
        return other;
    }

    // The pick.

    /**
     * Looks at the next entries of the memory of the animals near it. When it has seen all that are
     * in reach, it takes the best one: with many animals near it a sweep takes several picks. They
     * all read the list of the first one.
     */
    private void pick() {
        double radius = TravelKeys.companionPickRadius();
        if (this.swept == null) {
            this.swept = nearOnes(radius);
        }
        List<LivingEntity> near = this.swept;
        if (near == null) {
            return;
        }
        int end = Math.min(near.size(), this.nextEntry + TravelKeys.companionPickCandidates());
        boolean isSwept = end == near.size();
        for (int i = this.nextEntry; i < end; i++) {
            LivingEntity other = near.get(i);
            double distanceSqr = this.owner.distanceToSqr(other);
            // The animals walk between two picks, so one that is far now tells nothing of the next.
            if (distanceSqr <= radius * radius && isYoungOfSpecies(other)) {
                keepBetter(candidate((Dinosaur) other, distanceSqr));
            }
        }
        this.nextEntry = isSwept ? 0 : end;
        if (isSwept) {
            this.swept = null;
            Candidate winner = this.best;
            this.best = null;
            if (winner != null) {
                take(winner.id(), radius);
            }
        }
    }

    /** Returns the animals in the pick radius now, the nearest one first; null with no memory. */
    private @Nullable List<LivingEntity> nearOnes(double radius) {
        List<LivingEntity> all =
                BrainUtil.getMemory(this.owner, MemoryModuleType.NEAREST_LIVING_ENTITIES);
        if (all == null) {
            return null;
        }
        int count = 0;
        while (count < all.size() && this.owner.distanceToSqr(all.get(count)) <= radius * radius) {
            count++;
        }
        return all.subList(0, count);
    }

    private void keepBetter(Candidate other) {
        if (this.best == null || Candidate.BEST_FIRST.compare(other, this.best) < 0) {
            this.best = other;
        }
    }

    /** The best one can have been seen some picks ago, so it is looked at once more. */
    private void take(UUID id, double radius) {
        if (this.owner.level() instanceof ServerLevel level
                && level.getEntity(id) instanceof Dinosaur other
                && isYoungOfSpecies(other)
                && this.owner.distanceToSqr(other) <= radius * radius) {
            set(Link.to(id));
            this.companion = other;
        }
    }

    private boolean isYoungOfSpecies(LivingEntity other) {
        return other.getType() == this.owner.getType()
                && other != this.owner
                // The memory is up to 20 ticks old: an animal in it can be dead or gone.
                && other.isAlive()
                && other instanceof Dinosaur young
                && young.isYoung();
    }

    private Candidate candidate(Dinosaur other, double distanceSqr) {
        return new Candidate(
                other.getUUID(),
                Math.abs(other.getGrowthFraction() - this.owner.getGrowthFraction()),
                this.owner.getUUID().equals(other.companion().id()),
                HerdYoung.herdOf(this.owner) == HerdYoung.herdOf(other),
                distanceSqr);
    }

    // The walk at the side.

    /**
     * Returns the companion at whose side this young walks; {@code null} while it walks at none.
     * Public for GameTests.
     */
    public @Nullable Dinosaur besideOf() {
        return this.side == NO_SIDE || this.companion == null || this.companion.isRemoved()
                ? null
                : this.companion;
    }

    /** Ends the walk at the side of the companion; the link stays. */
    void leaveSide() {
        this.side = NO_SIDE;
        this.nextSideTime = NOT_SET;
    }

    /**
     * Whether the young walks at the side of its companion now, and not after its adult. It chooses
     * the side once per {@value #SIDE_TICKS} ticks: the one nearer to the adult, else the other
     * one. None fits when a fence, a drop, the adult or another young is there.
     *
     * @param adult the adult that the young follows
     */
    boolean takesSide(Dinosaur adult) {
        Dinosaur other = find();
        if (other == null || !isNearAdult(adult, this.owner.getX(), this.owner.getZ())) {
            leaveSide();
            return false;
        }
        long now = this.owner.level().getGameTime();
        if (now >= this.nextSideTime) {
            this.nextSideTime = now + SIDE_TICKS;
            this.side = goesWith(other, adult) ? chooseSide(other, adult) : NO_SIDE;
            this.isWayAheadFree =
                    this.side != NO_SIDE
                            && canReach(
                                    other.getY(),
                                    sideX(other, this.side, 0),
                                    sideZ(other, this.side, 0),
                                    sideX(other, this.side, LEAD_BLOCKS),
                                    sideZ(other, this.side, LEAD_BLOCKS));
        }
        return this.side != NO_SIDE;
    }

    /** Whether a point is so near to the adult that the young may walk at a side there. */
    private boolean isNearAdult(Dinosaur adult, double x, double z) {
        double reach = this.side == NO_SIDE ? SIDE_REACH_BLOCKS : SIDE_GIVE_UP_BLOCKS;
        return adult.distanceToSqr(x, adult.getY(), z) <= reach * reach;
    }

    /**
     * Whether the young can walk at a side of its companion and still go with its adult: the
     * companion is on its feet, it follows the same adult or one of the same herd, and it does not
     * walk beside this young itself.
     */
    private boolean goesWith(Dinosaur other, Dinosaur adult) {
        return !HerdNeeds.isDown(other)
                && isOfAdult(other, adult)
                && !leadsBack(other, this.owner, next -> next.companion().besideOf())
                && !leadsPair(other, adult);
    }

    private static boolean isOfAdult(Dinosaur other, Dinosaur adult) {
        if (HerdYoung.adultOf(other) == adult) {
            return true;
        }
        DinoGroup herd = GroupManager.groupOf(adult);
        return herd != null && HerdYoung.herdOf(other) == herd;
    }

    /**
     * Whether this young has to go first of two that have each other: it is the one nearer to the
     * adult, so the other one comes up to its side, and it does not turn back.
     */
    private boolean leadsPair(Dinosaur other, Dinosaur adult) {
        return this.side == NO_SIDE
                && this.owner.getUUID().equals(other.companion().id())
                && this.owner.distanceToSqr(adult) < other.distanceToSqr(adult);
    }

    private int chooseSide(Dinosaur other, Dinosaur adult) {
        int first =
                nearerSide(
                        distanceToSide(other, LEFT, adult),
                        distanceToSide(other, RIGHT, adult),
                        this.side);
        if (isSideFree(other, first, adult)) {
            return first;
        }
        return isSideFree(other, -first, adult) ? -first : NO_SIDE;
    }

    private double distanceToSide(Dinosaur other, int side, LivingEntity from) {
        return Math.hypot(sideX(other, side, 0) - from.getX(), sideZ(other, side, 0) - from.getZ());
    }

    private boolean isSideFree(Dinosaur other, int side, Dinosaur adult) {
        double x = sideX(other, side, 0);
        double z = sideZ(other, side, 0);
        return isNearAdult(adult, x, z)
                && !CalfFollow.isTooNearAt(this.owner, adult, x, z)
                && !isSideTaken(other, side, x, z)
                && canReach(other.getY(), other.getX(), other.getZ(), x, z);
    }

    /**
     * Whether another young walks at that side, or the companion walks beside one that is there.
     */
    private boolean isSideTaken(Dinosaur other, int side, double x, double z) {
        Dinosaur next = other.companion().besideOf();
        if (next != null && next.distanceToSqr(x, next.getY(), z) < Mth.square(leastGap(next))) {
            return true;
        }
        List<LivingEntity> near =
                BrainUtil.getMemory(this.owner, MemoryModuleType.NEAREST_LIVING_ENTITIES);
        int count = near == null ? 0 : Math.min(near.size(), MOST_NEIGHBOURS);
        for (int i = 0; i < count; i++) {
            if (near.get(i) instanceof Dinosaur young
                    && young.companion().side == side
                    && young.companion().besideOf() == other) {
                return true;
            }
        }
        return false;
    }

    /** The least distance of the two middles while one of the two rests. */
    private double leastGap(Dinosaur other) {
        return HerdSpacing.hardMinimum(
                other.spacingWidth(), this.owner.spacingWidth(), true, false);
    }

    /** Whether the body can go straight from one point to another: no wall, fence or drop there. */
    private boolean canReach(double y, double fromX, double fromZ, double x, double z) {
        return this.owner.level() instanceof ServerLevel level
                && !Double.isNaN(
                        BodyFit.of(this.owner).reachY(level, this.owner, fromX, y, fromZ, x, z));
    }

    /** The x of the point beside an animal, some blocks ahead of it. */
    private double sideX(Dinosaur other, int side, double ahead) {
        double yaw = Math.toRadians(other.getYRot());
        return other.getX() - Math.cos(yaw) * side * walkGap(other) - Math.sin(yaw) * ahead;
    }

    private double sideZ(Dinosaur other, int side, double ahead) {
        double yaw = Math.toRadians(other.getYRot());
        return other.getZ() - Math.sin(yaw) * side * walkGap(other) + Math.cos(yaw) * ahead;
    }

    private double walkGap(Dinosaur other) {
        return CalfDistance.beside(other.spacingWidth(), this.owner.spacingWidth(), false);
    }

    /** How far the goal lies ahead of the side now. */
    private double lead() {
        return this.isWayAheadFree && isWalking(this.companion) ? LEAD_BLOCKS : 0;
    }

    private static boolean isWalking(Dinosaur animal) {
        return !animal.getNavigation().isDone();
    }

    /** Whether the goal at the side is so far away that the young has to walk. */
    boolean isAwayFromSide() {
        return distanceToGoal() > SIDE_START_BLOCKS;
    }

    /** Whether the walk is over: the companion stands and the young is beside it. */
    boolean isAtSide() {
        return !isWalking(this.companion) && distanceToGoal() <= SIDE_STOP_BLOCKS;
    }

    private double distanceToGoal() {
        double ahead = lead();
        return Math.hypot(
                sideX(this.companion, this.side, ahead) - this.owner.getX(),
                sideZ(this.companion, this.side, ahead) - this.owner.getZ());
    }

    /** Whether the way to the side leads nearer to an adult. */
    boolean leadsTowards(LivingEntity adult) {
        double ahead = lead();
        double goalX = sideX(this.companion, this.side, ahead) - this.owner.getX();
        double goalZ = sideZ(this.companion, this.side, ahead) - this.owner.getZ();
        return goalX * (adult.getX() - this.owner.getX())
                        + goalZ * (adult.getZ() - this.owner.getZ())
                > 0;
    }

    /** Makes a walk whose goal moves with the side of the companion. */
    WalkTarget walkToSide() {
        return new WalkTarget(new SideTracker(), 1F, 0);
    }

    /**
     * The speed modifier with which the young stays beside a companion that walks: the speed of the
     * companion, a little more while it is behind and a little less while it is ahead.
     */
    double pace() {
        if (!isWalking(this.companion)) {
            return 1;
        }
        double yaw = Math.toRadians(this.companion.getYRot());
        double ahead =
                Math.cos(yaw) * (this.owner.getZ() - this.companion.getZ())
                        - Math.sin(yaw) * (this.owner.getX() - this.companion.getX());
        double wanted =
                this.companion.walkBlocksPerTick() * Math.max(0, 1 - PACE_PER_BLOCK * ahead);
        double attribute = this.owner.getAttributeValue(Attributes.MOVEMENT_SPEED);
        return Mth.clamp(GroundSpeed.modifierFor(wanted, attribute), SLOWEST_PACE, FASTEST_PACE);
    }

    /**
     * The goal of the walk at the side. When the young walks at no side any more, the goal is its
     * own place.
     */
    private final class SideTracker implements PositionTracker {
        private BlockPos block = Companion.this.owner.blockPosition();

        @Override
        public Vec3 currentPosition() {
            return Vec3.atCenterOf(currentBlockPosition());
        }

        /** Makes a new position only when the goal is in another block: the walk asks each tick. */
        @Override
        public BlockPos currentBlockPosition() {
            Dinosaur other = besideOf();
            if (other == null) {
                return Companion.this.owner.blockPosition();
            }
            double ahead = lead();
            int x = Mth.floor(sideX(other, Companion.this.side, ahead));
            int z = Mth.floor(sideZ(other, Companion.this.side, ahead));
            int y = other.getBlockY();
            if (this.block.getX() != x || this.block.getY() != y || this.block.getZ() != z) {
                this.block = new BlockPos(x, y, z);
            }
            return this.block;
        }

        @Override
        public boolean isVisibleBy(LivingEntity body) {
            return true;
        }
    }

    // The walk to a rest.

    /**
     * Returns whether the young walks to the side of its companion to lie down there. One whose
     * hunger or thirst bar runs empty does not any more: it goes to food or water first.
     */
    public boolean walksToRest() {
        return this.restPlace != null
                && this.owner.level().getGameTime() < this.restWalkEnd
                && !DinoNeedsUtils.isDehydratedOrStarving(this.owner);
    }

    /**
     * Whether the young goes to the side of its companion to sleep before it eats or drinks, by the
     * conditions of {@code Rest}: it is on that walk, or the walk begins in this tick. One whose
     * hunger or thirst bar is empty goes to food or water first.
     */
    public boolean goesToRestFirst() {
        if (this.restPlace != null) {
            return walksToRest();
        }
        return this.link != null
                && !HerdNeeds.isDown(this.owner)
                && !this.owner.isWaterTired()
                && !BrainUtil.hasMemory(this.owner, MemoryModuleTypeInit.IS_DEHYDRATED.get())
                && !BrainUtil.hasMemory(this.owner, MemoryModuleTypeInit.IS_STARVING.get())
                && HerdNeeds.sleepsNow(this.owner)
                && HerdNeeds.mayRest(this.owner)
                && findRestPlace() != null;
    }

    /**
     * Whether an animal that wants to sleep may lie down now. A young with a companion near it
     * first walks to the side of the companion, for at most {@value #REST_WALK_TICKS} ticks. The
     * first call starts the walk; call it in each tick until it returns {@code true}.
     *
     * <p>Two young that have each other do not wait for each other. The one that asks second counts
     * the place to which the first one goes as the place of the first one. When it is next to that
     * place already, it lies down where it is, else it walks there.
     *
     * @return {@code false} while it walks
     */
    public boolean isReadyToRest() {
        if (this.link != null && isOnRestWalk(this.owner.level().getGameTime())) {
            return false;
        }
        endRestWalk();
        return true;
    }

    private boolean isOnRestWalk(long now) {
        return this.restPlace == null || now > this.restWalkEnd + REST_LATE_TICKS
                ? startRestWalk(now)
                : now < this.restWalkEnd && isStillWalkingToRest();
    }

    /**
     * Forgets the place, and takes the walk target of that walk away. The walk behaviour begins no
     * walk to the block in which the young is already, so it would not end this one either, and the
     * young would stand still after its sleep.
     */
    private void endRestWalk() {
        this.restPlace = null;
        WalkTarget walk = BrainUtil.getMemory(this.owner, MemoryModuleType.WALK_TARGET);
        if (walk != null && walk.getTarget() instanceof RestTracker) {
            BrainUtil.clearMemory(this.owner, MemoryModuleType.WALK_TARGET);
        }
    }

    private boolean startRestWalk(long now) {
        this.restPlace = null;
        Vec3 place = findRestPlace();
        if (place == null) {
            return false;
        }
        this.restWalkEnd = now + REST_WALK_TICKS;
        this.restWalkTries = 0;
        this.restMoves = 0;
        walkToRestPlace(this.companion, place);
        return true;
    }

    /**
     * Returns the place to which the young goes before it lies down; {@code null} when it lies down
     * where it is.
     */
    private @Nullable Vec3 findRestPlace() {
        Dinosaur other = find();
        double radius = TravelKeys.companionTogetherRadius();
        if (other == null
                || this.owner.distanceToSqr(other) > radius * radius
                || other.companion().isGoingBeside(this.owner)
                        && isNextTo(other, other.companion().restPlace)) {
            return null;
        }
        return chooseRestPlace(other);
    }

    /** Whether the young stands so near to a place of another one that the two lie side by side. */
    private boolean isNextTo(Dinosaur other, Vec3 place) {
        double distance = this.owner.position().subtract(place).horizontalDistance();
        return isOnSameFloor(this.owner.position(), place)
                && distance >= leastGap(other)
                && distance <= restGap(other) + 1;
    }

    private static boolean isOnSameFloor(Vec3 body, Vec3 place) {
        return Math.abs(body.y - place.y) <= SAME_FLOOR_BLOCKS;
    }

    private double restGap(Dinosaur other) {
        return CalfDistance.beside(other.spacingWidth(), this.owner.spacingWidth(), true);
    }

    private boolean isGoingBeside(Dinosaur other) {
        return walksToRest() && this.companion == other;
    }

    private void walkToRestPlace(Dinosaur other, Vec3 place) {
        this.restPlace = place;
        this.isRestPlaceFinal = hasRestPlace(other);
        setRestWalk(place);
    }

    /** Whether an animal lies or goes to a place to lie down, so that it stays there. */
    private static boolean hasRestPlace(Dinosaur animal) {
        return animal.companion().walksToRest() || HerdNeeds.isDown(animal);
    }

    private void setRestWalk(Vec3 place) {
        BrainUtil.setMemory(
                this.owner,
                MemoryModuleType.WALK_TARGET,
                new WalkTarget(new RestTracker(place), 1F, 0));
    }

    /** The goal of the walk to a rest, so that it is told from every other walk. */
    private static final class RestTracker extends BlockPosTracker {
        private RestTracker(Vec3 place) {
            super(place);
        }
    }

    /**
     * Whether the walk to the rest place goes on. It is over at the place, when another walk took
     * its place, and when it ended before the place too often.
     */
    private boolean isStillWalkingToRest() {
        Dinosaur other = find();
        if (other == null) {
            return false;
        }
        if (!this.isRestPlaceFinal && hasRestPlace(other)) {
            // The companion has a place of its own now. One that comes to this young needs none.
            this.isRestPlaceFinal = true;
            if (!other.companion().isGoingBeside(this.owner)) {
                return followToRest(other);
            }
        }
        if (isAtRestPlace(this.owner.position(), this.restPlace)) {
            // The companion is still awake: it can have moved on since the place was chosen.
            this.restMoves++;
            return !this.isRestPlaceFinal
                    && this.restMoves <= REST_WALK_TRIES
                    && followToRest(other);
        }
        WalkTarget walk = BrainUtil.getMemory(this.owner, MemoryModuleType.WALK_TARGET);
        if (walk != null) {
            return walk.getTarget() instanceof RestTracker;
        }
        // The walk that it was on ends first, and takes the new goal along.
        this.restWalkTries++;
        if (this.restWalkTries > REST_WALK_TRIES) {
            return false;
        }
        setRestWalk(this.restPlace);
        return true;
    }

    /**
     * Chooses the place again, beside the companion as it is now.
     *
     * @return {@code false} when the young is beside it already or when no place is free
     */
    private boolean followToRest(Dinosaur other) {
        Vec3 place = chooseRestPlace(other);
        if (place == null) {
            return false;
        }
        walkToRestPlace(other, place);
        return true;
    }

    /**
     * Whether a body is at its place for a rest: near it, or in the same block. There the walk ends
     * in any case, up to 1.4 blocks from the place, and no new one begins.
     */
    static boolean isAtRestPlace(Vec3 body, Vec3 place) {
        return isOnSameFloor(body, place)
                        && place.subtract(body).horizontalDistance() <= REST_PLACE_BLOCKS
                || BlockPos.containing(body).equals(BlockPos.containing(place));
    }

    /**
     * Finds the free place beside the companion, where it is or where it goes to lie down. Returns
     * {@code null} when the young is beside it already or when no place is free.
     */
    private @Nullable Vec3 chooseRestPlace(Dinosaur other) {
        Vec3 there = restPlaceOf(other);
        double yaw = Math.toRadians(other.getYRot());
        double headingX = -Math.sin(yaw);
        double headingZ = Math.cos(yaw);
        double wayX = there.x - other.getX();
        double wayZ = there.z - other.getZ();
        double way = Math.hypot(wayX, wayZ);
        if (way > REST_PLACE_BLOCKS) {
            // It lies down with the heading of its walk.
            headingX = wayX / way;
            headingZ = wayZ / way;
        }
        double ownX = this.owner.getX() - there.x;
        double ownZ = this.owner.getZ() - there.z;
        double toRight = ownZ * headingX - ownX * headingZ;
        double gap = restGap(other);
        boolean isLevel = Math.abs(ownX * headingX + ownZ * headingZ) <= 1;
        if (isLevel
                && isOnSameFloor(this.owner.position(), there)
                && Math.abs(toRight) >= leastGap(other)
                && Math.abs(toRight) <= gap + 1) {
            return null;
        }

        int first = toRight >= 0 ? RIGHT : LEFT;
        for (int side = first, tries = 0; tries < 2; side = -side, tries++) {
            Vec3 place = there.add(-headingZ * side * gap, 0, headingX * side * gap);
            if (isFreeForRest(other, there, place)) {
                return place;
            }
        }
        return null;
    }

    /** Where an animal lies or will lie: the end of its walk to a rest, else where it is. */
    private static Vec3 restPlaceOf(Dinosaur animal) {
        Companion own = animal.companion();
        return own.walksToRest() ? own.restPlace : animal.position();
    }

    private boolean isFreeForRest(Dinosaur other, Vec3 there, Vec3 place) {
        Dinosaur adult = HerdYoung.adultOf(this.owner);
        if (adult != null && !CalfFollow.isInReach(adult, place.x, place.z)
                || !LabHatchling.mayGoTo(this.owner, place.x, place.z)
                || !canReach(there.y, there.x, there.z, place.x, place.z)) {
            return false;
        }
        List<LivingEntity> near =
                BrainUtil.getMemory(this.owner, MemoryModuleType.NEAREST_LIVING_ENTITIES);
        int count = near == null ? 0 : Math.min(near.size(), MOST_NEIGHBOURS);
        for (int i = 0; i < count; i++) {
            if (near.get(i) instanceof Dinosaur neighbour
                    && neighbour != other
                    && neighbour.isAlive()
                    && restPlaceOf(neighbour).subtract(place).horizontalDistance()
                            < leastGap(neighbour)) {
                return false;
            }
        }
        return true;
    }
}
