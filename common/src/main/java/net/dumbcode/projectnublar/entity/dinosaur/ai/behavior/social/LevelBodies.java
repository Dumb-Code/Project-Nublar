package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdSpacing.Neighbour;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdSpacing.Trunk;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * The bodies of all loaded herd animals of one level in one tick, in a grid. So a herd sees the
 * animals of another herd too, and each animal looks only at the bodies near it. The first question
 * of a tick builds it; the arrays and maps are kept.
 *
 * <p>The speed of a body is its move since the snapshot before, and 0 for a body that was not in
 * it. The game's own {@code x - xo} is no use here: it is reset right before each animal's tick, so
 * every animal that had not ticked yet would count as standing.
 *
 * <p>The questions of the steering, the guard and the crowd relief search the grid as {@link
 * #forEachNear} does, each with a radius of its own, and then compare the trunks ({@link
 * HerdSpacing}). The part of one herd, in the order of its ranks, is a {@link HerdBodies}. The
 * server thread only.
 */
public final class LevelBodies {
    /** The side of a cell of the grid, in blocks. */
    private static final int CELL_BLOCKS = 8;

    private static final int FIRST_SIZE = 32;
    private static final int NONE = -1;

    /**
     * Two bodies on one spot part in the directions of their ids, this many degrees apart, so no
     * two animals leave the spot side by side.
     */
    private static final double PARTING_DEGREES = 137.5;

    /** Two bodies nearer to each other than this have no direction apart, in blocks. */
    private static final double PARTING_OFFSET = 1.0E-3;

    /**
     * Weak keys: a level that the server unloads is collected. No value may reach its level (no
     * level field, no entity), or the key would stay reachable for ever.
     */
    private static final Map<ServerLevel, LevelBodies> BY_LEVEL = new WeakHashMap<>();

    private long tick = Long.MIN_VALUE;
    private long ticksSinceLast = 1;
    private int count;
    private Body[] bodies = new Body[FIRST_SIZE];
    private Trunk[] trunks = new Trunk[FIRST_SIZE];
    private Object2IntOpenHashMap<UUID> indices = newIndices();

    /** The bodies of the snapshot before, for the speeds. */
    private Body[] lastBodies = new Body[FIRST_SIZE];

    private int lastCount;
    private Object2IntOpenHashMap<UUID> lastIndices = newIndices();

    /** The newest body of each cell, and the next one in the same cell for each body. */
    private final Long2IntOpenHashMap firstInCell = new Long2IntOpenHashMap();

    private int[] nextInCell = new int[FIRST_SIZE];

    /** The farthest reach of a trunk, the longest tail and the highest speed in the snapshot. */
    private double longestTrunk;

    private double longestTail;
    private double highestSpeed;

    /**
     * The bodies that the searches in work have found, as a stack: a visitor may ask a question of
     * its own.
     */
    private int[] found = new int[FIRST_SIZE];

    private int foundCount;

    /** How many bodies the last search compared with its place. */
    private int tested;

    private final List<Neighbour> inside = new ArrayList<>();

    LevelBodies() {
        this.firstInCell.defaultReturnValue(NONE);
    }

    private static Object2IntOpenHashMap<UUID> newIndices() {
        Object2IntOpenHashMap<UUID> indices = new Object2IntOpenHashMap<>();
        indices.defaultReturnValue(NONE);
        return indices;
    }

    /**
     * Returns the snapshot of a level for this tick. The first call of a tick builds it.
     *
     * @param level the level
     */
    public static LevelBodies of(ServerLevel level) {
        LevelBodies snapshot = BY_LEVEL.computeIfAbsent(level, key -> new LevelBodies());
        long now = level.getGameTime();
        if (snapshot.tick != now) {
            snapshot.begin(now);
            GroupManager.forEachLoaded(level, (herd, member) -> snapshot.add(bodyOf(member, herd)));
        }
        return snapshot;
    }

    /**
     * Returns an animal as a body that stands still. An animal with no size yet counts as an adult.
     *
     * @param herd its herd; null only for a body that never comes into a snapshot
     */
    static Body bodyOf(Dinosaur animal, @Nullable DinoGroup herd) {
        // Tight ground is the measure that the move control keeps: no block is read here.
        HerdMoveControl control =
                animal.getMoveControl() instanceof HerdMoveControl own ? own : null;
        double ratio = BodyMass.sizeRatio(animal);
        return new Body(
                animal.getId(),
                animal.getUUID(),
                herd,
                animal.getX(),
                animal.getY(),
                animal.getZ(),
                0,
                0,
                animal.getYRot(),
                Double.isNaN(ratio) ? 1 : ratio,
                animal.bodySpine(),
                BodyMass.currentKg(animal),
                animal.isResting(),
                control != null && (control.tightGround() || control.isInFile()),
                control != null && control.wantsToMove(),
                control != null && control.ghosting());
    }

    // The snapshot.

    /** Returns the game time of the snapshot. */
    long tick() {
        return this.tick;
    }

    int count() {
        return this.count;
    }

    /** Starts the snapshot of a tick; the bodies so far give the speeds of the new ones. */
    void begin(long now) {
        this.ticksSinceLast = this.tick == Long.MIN_VALUE ? 1 : Math.max(1, now - this.tick);
        this.tick = now;

        Body[] oldBodies = this.lastBodies;
        Object2IntOpenHashMap<UUID> oldIndices = this.lastIndices;
        // A body names its herd, so no old one may stay in the arrays.
        Arrays.fill(oldBodies, 0, this.lastCount, null);
        oldIndices.clear();
        this.lastBodies = this.bodies;
        this.lastIndices = this.indices;
        this.lastCount = this.count;
        this.bodies = oldBodies;
        this.indices = oldIndices;

        this.count = 0;
        this.firstInCell.clear();
        this.longestTrunk = 0;
        this.longestTail = 0;
        this.highestSpeed = 0;
    }

    /**
     * Adds a body.
     *
     * @param standing the body; its speed is not read, the snapshot works it out
     */
    void add(Body standing) {
        Body body = withSpeed(standing);
        ensureRoom();
        int index = this.count++;
        this.bodies[index] = body;
        this.trunks[index] = Trunk.of(body);
        this.indices.put(body.id(), index);
        long cell = cellKey(cellOf(body.x()), cellOf(body.z()));
        this.nextInCell[index] = this.firstInCell.put(cell, index);

        this.longestTrunk = Math.max(this.longestTrunk, trunkReach(body));
        this.longestTail = Math.max(this.longestTail, body.reach(body.spine().tailReach()));
        this.highestSpeed = Math.max(this.highestSpeed, Math.hypot(body.vx(), body.vz()));
    }

    private Body withSpeed(Body body) {
        int last = this.lastIndices.getInt(body.id());
        if (last == NONE) {
            return body;
        }
        double vx = (body.x() - this.lastBodies[last].x()) / this.ticksSinceLast;
        double vz = (body.z() - this.lastBodies[last].z()) / this.ticksSinceLast;
        return vx == 0 && vz == 0 ? body : body.moving(vx, vz);
    }

    private void ensureRoom() {
        if (this.count == this.bodies.length) {
            this.bodies = Arrays.copyOf(this.bodies, this.count * 2);
        }
        if (this.count == this.trunks.length) {
            this.trunks = Arrays.copyOf(this.trunks, this.count * 2);
            this.nextInCell = Arrays.copyOf(this.nextInCell, this.count * 2);
        }
    }

    private static double trunkReach(Body body) {
        BodySpine spine = body.spine();
        double reach = Math.max(spine.halfWidth(), Math.max(spine.chestReach(), spine.hipReach()));
        return body.reach(reach);
    }

    /** Returns the body of an animal, or null when it is not in the snapshot. */
    @Nullable
    Body bodyOf(UUID id) {
        int index = this.indices.getInt(id);
        return index == NONE ? null : this.bodies[index];
    }

    /**
     * Returns the part of one herd, in the order of its ranks. The herd keeps it for this tick
     * ({@link DinoGroup#bodies}).
     */
    HerdBodies partOf(DinoGroup herd) {
        HerdBodies part = herd.bodies();
        if (part.tick() != this.tick) {
            part.begin(this.tick);
            for (UUID member : herd.memberIds()) {
                Body body = bodyOf(member);
                if (body != null) {
                    part.add(body, herd.rank(member));
                }
            }
        }
        return part;
    }

    // The grid.

    private static int cellOf(double coordinate) {
        return Math.floorDiv(Mth.floor(coordinate), CELL_BLOCKS);
    }

    private static long cellKey(int cellX, int cellZ) {
        return (long) cellX << 32 | cellZ & 0xFFFFFFFFL;
    }

    /**
     * Gives a caller each body whose place is at most {@code radius} blocks away from a place, seen
     * from above. It leaves out no body: not the one that asks, not a resting one and not one of
     * another herd.
     *
     * @param x the place
     * @param z the place
     * @param radius in blocks
     * @param visitor gets each body once, in no special order
     */
    public void forEachNear(double x, double z, double radius, Consumer<Body> visitor) {
        int from = search(null, x, z, radius);
        int to = this.foundCount;
        try {
            for (int i = from; i < to; i++) {
                visitor.accept(this.bodies[this.found[i]]);
            }
        } finally {
            this.foundCount = from;
        }
    }

    /**
     * Puts each body within the radius on the stack {@link #found}, and counts the bodies that it
     * compared ({@link #tested}).
     *
     * @param asker the body that asks, which is left out; null to leave out none
     * @return where the bodies of this search begin on the stack; its caller takes them off again
     */
    private int search(@Nullable Body asker, double x, double z, double radius) {
        int from = this.foundCount;
        this.tested = 0;
        int firstX = cellOf(x - radius);
        int lastX = cellOf(x + radius);
        int firstZ = cellOf(z - radius);
        int lastZ = cellOf(z + radius);
        if ((lastX - firstX + 1L) * (lastZ - firstZ + 1L) > this.count) {
            // Fewer bodies than cells. A body that was moved far in one tick makes a wide search.
            for (int index = 0; index < this.count; index++) {
                compare(asker, index, x, z, radius);
            }
            return from;
        }
        for (int cellX = firstX; cellX <= lastX; cellX++) {
            for (int cellZ = firstZ; cellZ <= lastZ; cellZ++) {
                int index = this.firstInCell.get(cellKey(cellX, cellZ));
                while (index != NONE) {
                    compare(asker, index, x, z, radius);
                    index = this.nextInCell[index];
                }
            }
        }
        return from;
    }

    private void compare(@Nullable Body asker, int index, double x, double z, double radius) {
        Body body = this.bodies[index];
        if (body == asker) {
            return;
        }
        this.tested++;
        if (Mth.lengthSquared(body.x() - x, body.z() - z) <= radius * radius) {
            if (this.foundCount == this.found.length) {
                this.found = Arrays.copyOf(this.found, this.foundCount * 2);
            }
            this.found[this.foundCount++] = index;
        }
    }

    /** Ends a question: takes its bodies off the stack and counts its body tests. */
    private void endQuestion(int from) {
        this.foundCount = from;
        HerdCounters.bodyTests(this.tested);
    }

    /**
     * How far away the middle of a body can be that this one could come too near to, when the two
     * get {@code travel} blocks closer.
     */
    private double touchRadius(Body self, double travel) {
        double gap = HerdSpacing.GAP + HerdSpacing.OTHER_HERD_MARGIN;
        return trunkReach(self) + this.longestTrunk + gap + travel;
    }

    // The six questions, and the look at a turn.

    /**
     * Returns the nearest body to which this one would come too near within {@link
     * HerdBodies#PREDICT_TICKS}, or null: the body to which a yield is, which the make-way ask
     * names (playtest 2 fix P8b). A walking body to which this one yields moves on along its way
     * ({@link #isPredicted}); every other one counts as standing.
     *
     * <p>Between two herds a way is closed too when the turn to it brings the trunk too near, at
     * its end or on the way there ({@link HerdSpacing#turnCrowds}). Without that an animal that is
     * clear swung its trunk into one that stands beside it. For the mates of its own herd {@link
     * #mateInTurn} asks that.
     *
     * @param dirX the unit direction in which this body would go, and to which it would be turned
     * @param dirZ the unit direction in which this body would go, and to which it would be turned
     * @param perTick how far it would go in a tick, in blocks
     */
    @Nullable
    Body crowder(Body self, double dirX, double dirZ, double perTick) {
        Trunk standing = trunkOf(self);
        Trunk own = standing.facing(dirX, dirZ);
        double travel = HerdBodies.PREDICT_TICKS * (perTick + this.highestSpeed);
        int from = search(self, self.x(), self.z(), touchRadius(self, travel));
        Body nearest = null;
        double nearestSqr = Double.POSITIVE_INFINITY;
        for (int i = from; i < this.foundCount; i++) {
            int index = this.found[i];
            Body other = this.bodies[index];
            double distanceSqr = distanceSqr(self, other);
            if (distanceSqr >= nearestSqr || !HerdSpacing.meetInHeight(self, other)) {
                continue;
            }
            Trunk trunk = this.trunks[index];
            double gap = HerdSpacing.gapToKeep(self, other);
            boolean isTurnedIn =
                    other.herd() != self.herd()
                            && HerdSpacing.turnCrowds(standing, own, trunk, gap);
            boolean moves = isPredicted(self, other);
            if (isTurnedIn
                    || HerdSpacing.wouldCrowd(
                            own,
                            dirX * perTick,
                            dirZ * perTick,
                            trunk,
                            moves ? other.vx() : 0,
                            moves ? other.vz() : 0,
                            gap,
                            HerdBodies.PREDICT_TICKS)) {
                nearest = other;
                nearestSqr = distanceSqr;
            }
        }
        endQuestion(from);
        return nearest;
    }

    /**
     * Returns the nearest mate to which the trunk of this body comes too near on the turn to a way,
     * or null ({@link HerdSpacing#turnCrowds}). The steering asks it for each way that is open
     * otherwise. An animal that makes room for another one does not ask: with each such turn closed
     * it would stay in the way, and hold its leader there.
     *
     * @param dirX the unit direction to which this body would turn
     * @param dirZ the unit direction to which this body would turn
     */
    @Nullable
    Body mateInTurn(Body self, double dirX, double dirZ) {
        Trunk standing = trunkOf(self);
        Trunk turned = standing.facing(dirX, dirZ);
        int from = search(self, self.x(), self.z(), touchRadius(self, 0));
        Body nearest = null;
        double nearestSqr = Double.POSITIVE_INFINITY;
        for (int i = from; i < this.foundCount; i++) {
            int index = this.found[i];
            Body other = this.bodies[index];
            double distanceSqr = distanceSqr(self, other);
            if (other.herd() != self.herd()
                    || distanceSqr >= nearestSqr
                    || !HerdSpacing.meetInHeight(self, other)) {
                continue;
            }
            double gap = HerdSpacing.leastGap(self, other);
            if (HerdSpacing.turnCrowds(standing, turned, this.trunks[index], gap)) {
                nearest = other;
                nearestSqr = distanceSqr;
            }
        }
        // Not endQuestion: the body tests are those of the six questions alone.
        this.foundCount = from;
        return nearest;
    }

    /**
     * Returns the nearest body to which this one comes too near when it goes on a little, or null.
     * This body keeps the way that it faces now. Only its own step counts, so one that comes from
     * behind never holds it. And a walking body to which it yields goes on for the same time
     * ({@link #isPredicted}), so a follower can hold its slot right behind a mate that walks at the
     * same speed.
     *
     * @param dirX the unit direction in which this body goes on
     * @param dirZ the unit direction in which this body goes on
     * @param blocks how far it goes on
     * @param passesOwnHerd whether it passes through the mates of its own herd: on a herd fallback
     *     path
     */
    @Nullable
    Body blockerAt(Body self, double dirX, double dirZ, double blocks, boolean passesOwnHerd) {
        Trunk own = trunkOf(self);
        // A body that stands goes on for the longest time that counts: the slowest walk.
        double slowest = blocks / HerdBodies.PREDICT_TICKS;
        double ticks = blocks / Math.max(slowest, Math.hypot(self.vx(), self.vz()));
        double travel = blocks + ticks * this.highestSpeed;
        int from = search(self, self.x(), self.z(), touchRadius(self, travel));
        Body nearest = null;
        double nearestSqr = Double.POSITIVE_INFINITY;
        for (int i = from; i < this.foundCount; i++) {
            int index = this.found[i];
            Body other = this.bodies[index];
            double distanceSqr = distanceSqr(self, other);
            if (distanceSqr >= nearestSqr
                    || (passesOwnHerd && other.herd() == self.herd())
                    || !HerdSpacing.meetInHeight(self, other)) {
                continue;
            }
            Trunk trunk = this.trunks[index];
            double gap = HerdSpacing.gapToKeep(self, other);
            double stepX = dirX * blocks;
            double stepZ = dirZ * blocks;
            boolean isInTheWay = HerdSpacing.stepCrowds(own, stepX, stepZ, trunk, gap);
            if (isInTheWay && isPredicted(self, other)) {
                double otherX = other.vx() * ticks;
                double otherZ = other.vz() * ticks;
                isInTheWay =
                        HerdSpacing.stepCrowds(own, stepX - otherX, stepZ - otherZ, trunk, gap);
            }
            if (isInTheWay) {
                nearest = other;
                nearestSqr = distanceSqr;
            }
        }
        endQuestion(from);
        return nearest;
    }

    /**
     * Whether a body that an animal of another herd holds on its way can go on straight ahead, with
     * no turn: the way lies at most {@link HerdMoveControl#GUARD_TURN_LIMIT_DEGREES} off its
     * heading, and the step along its heading is free. In a lane between two animals each turn
     * brings a long trunk too near, and only straight ahead is open.
     *
     * @param wayX the direction of the way that it wants to go
     * @param wayZ the direction of the way that it wants to go
     * @param passesOwnHerd as for {@link #blockerAt}
     */
    boolean mayGoStraightOn(
            Body self, double wayX, double wayZ, double blocks, boolean passesOwnHerd) {
        if (!ContextSteering.facesDirection(
                self.yaw(), wayX, wayZ, HerdMoveControl.GUARD_TURN_LIMIT_DEGREES)) {
            return false;
        }
        Trunk own = trunkOf(self);
        return blockerAt(self, own.dirX(), own.dirZ(), blocks, passesOwnHerd) == null;
    }

    /**
     * Returns the nearest body into which a turn swings the trunk of this one, or null. A turn
     * counts only when it leads to a way on which that body stands: it gives the animal nothing. A
     * turn to a free way counts never, also when the trunk swings past somebody: without it an
     * animal between others could not leave. Between two herds a turn counts also when the way is
     * free, but the body would be too near on it from the start, or the trunk would come too near
     * to the other one on the way there. It is held before it begins. A trunk that is too near to
     * an animal of another herd already may swing past that one, but not through it. A turn that
     * takes the body away from such an animal is held only before it swings through one: it would
     * stop too near to it.
     *
     * @param yaw the way that this body faces after the turn of this tick, in degrees
     * @param dirX the unit direction of the way to which it turns
     * @param dirZ the unit direction of the way to which it turns
     * @param blocks how far it looks along that way
     * @param passesOwnHerd as for {@link #blockerAt}
     */
    @Nullable
    Body turnBlocker(
            Body self, float yaw, double dirX, double dirZ, double blocks, boolean passesOwnHerd) {
        Trunk own = trunkOf(self);
        double angle = Math.toRadians(yaw);
        Trunk turned = own.facing(-Math.sin(angle), Math.cos(angle));
        Trunk onTheWay = own.facing(dirX, dirZ);
        int from = search(self, self.x(), self.z(), touchRadius(self, blocks));
        boolean leavesOne = false;
        boolean anySwingsThrough = false;
        Body nearest = null;
        double nearestSqr = Double.POSITIVE_INFINITY;
        for (int i = from; i < this.foundCount; i++) {
            int index = this.found[i];
            Body other = this.bodies[index];
            double distanceSqr = distanceSqr(self, other);
            if ((passesOwnHerd && other.herd() == self.herd())
                    || !HerdSpacing.meetInHeight(self, other)) {
                continue;
            }
            Trunk trunk = this.trunks[index];
            double now = own.gapTo(trunk);
            double after = turned.gapTo(trunk);
            boolean isOtherHerd = other.herd() != self.herd();
            double least = HerdSpacing.leastGap(self, other);
            leavesOne |= isOtherHerd && now < least && after > now;
            boolean swingsThrough = isOtherHerd && HerdSpacing.turnCrowds(own, onTheWay, trunk, 0);
            anySwingsThrough |= swingsThrough;
            if (distanceSqr >= nearestSqr) {
                continue;
            }
            boolean sweepsTooNear =
                    isOtherHerd
                            && now >= least
                            && HerdSpacing.turnCrowds(own, onTheWay, trunk, least);
            double gap = HerdSpacing.gapToKeep(self, other);
            boolean endsTooNear =
                    isOtherHerd && onTheWay.gapTo(trunk) < gap && onTheWay.gapTo(trunk) < now;
            boolean swingsIn =
                    after < gap
                            && after < now
                            && HerdSpacing.stepCrowds(
                                    onTheWay, dirX * blocks, dirZ * blocks, trunk, gap);
            if (endsTooNear || swingsIn || swingsThrough || sweepsTooNear) {
                nearest = other;
                nearestSqr = distanceSqr;
            }
        }
        // Not endQuestion: the body tests are those of the six questions alone.
        this.foundCount = from;
        return leavesOne && !anySwingsThrough ? null : nearest;
    }

    /**
     * Returns the body that limits how far this one walks on a line: the one with the least {@link
     * #freeTo}, if that is less than {@code cap}, else null. Bodies behind the line or beside it do
     * not count, and neither does one that the walker does not see ({@link MateView#sees}): the
     * body behind does the waiting for the body in front.
     *
     * @param dirX the unit direction of the line
     * @param dirZ the unit direction of the line
     * @param cap in blocks
     */
    @Nullable
    Body nearestAhead(Body self, double dirX, double dirZ, double cap) {
        Trunk standing = trunkOf(self);
        Trunk own = standing.facing(dirX, dirZ);
        // A circle round the middle of the line covers it, with few bodies beside and behind it.
        double half =
                (cap
                                + self.reach(self.spine().chestReach())
                                + Math.max(this.longestTail, this.longestTrunk)
                                + HerdSpacing.GAP)
                        / 2;
        double radius = Math.hypot(half, touchRadius(self, 0));
        int from = search(self, self.x() + dirX * half, self.z() + dirZ * half, radius);
        Body nearest = null;
        double free = cap;
        for (int i = from; i < this.foundCount; i++) {
            Body other = this.bodies[this.found[i]];
            if (!HerdSpacing.meetInHeight(self, other)
                    || !MateView.sees(
                            standing.dirX(),
                            standing.dirZ(),
                            other.x() - self.x(),
                            other.z() - self.z())) {
                continue;
            }
            double way = freeTo(self, other, own);
            if (way < free) {
                free = way;
                nearest = other;
            }
        }
        endQuestion(from);
        return nearest;
    }

    /**
     * Returns whether another body stands less than {@code spacing} blocks from a place, from
     * middle to middle.
     */
    boolean anyWithin(Body self, double x, double z, double spacing) {
        int from = search(self, x, z, spacing);
        boolean isAny = false;
        for (int i = from; i < this.foundCount && !isAny; i++) {
            Body other = this.bodies[this.found[i]];
            isAny =
                    Mth.lengthSquared(other.x() - x, other.z() - z) < spacing * spacing
                            && HerdSpacing.meetInHeight(self, other);
        }
        endQuestion(from);
        return isAny;
    }

    /**
     * Returns the body with the least gap among those that are too near to this one and to which it
     * yields, or null (spec "Unstack").
     */
    @Nullable
    Body crowdedBy(Body self) {
        Trunk own = trunkOf(self);
        int from = search(self, self.x(), self.z(), touchRadius(self, 0));
        Body nearest = null;
        double least = 0;
        for (int i = from; i < this.foundCount; i++) {
            int index = this.found[i];
            Body other = this.bodies[index];
            double spare = own.gapTo(this.trunks[index]) - HerdSpacing.leastGap(self, other);
            if (spare < least
                    && HerdSpacing.meetInHeight(self, other)
                    && HerdSpacing.yields(self, other)) {
                nearest = other;
                least = spare;
            }
        }
        endQuestion(from);
        return nearest;
    }

    /**
     * Returns the bodies that are too near to this one, for {@link HerdSpacing#away}. Of two bodies
     * on one spot each goes a way of its own.
     *
     * @return one list for all calls: the next call empties it
     */
    List<Neighbour> inside(Body self) {
        this.inside.clear();
        Trunk own = trunkOf(self);
        int from = search(self, self.x(), self.z(), touchRadius(self, 0));
        for (int i = from; i < this.foundCount; i++) {
            int index = this.found[i];
            Body other = this.bodies[index];
            double gap = HerdSpacing.leastGap(self, other);
            if (own.gapTo(this.trunks[index]) < gap && HerdSpacing.meetInHeight(self, other)) {
                Neighbour neighbour = own.neighbour(this.trunks[index], gap);
                this.inside.add(isOnOneSpot(neighbour) ? parting(self, neighbour) : neighbour);
            }
        }
        endQuestion(from);
        return this.inside;
    }

    private static boolean isOnOneSpot(Neighbour neighbour) {
        return Mth.lengthSquared(neighbour.dx(), neighbour.dz()) < PARTING_OFFSET * PARTING_OFFSET;
    }

    private static Neighbour parting(Body self, Neighbour neighbour) {
        double angle = Math.toRadians(self.entityId() * PARTING_DEGREES % 360);
        return new Neighbour(
                Math.cos(angle) * PARTING_OFFSET,
                Math.sin(angle) * PARTING_OFFSET,
                neighbour.space());
    }

    // Two bodies.

    /**
     * Returns how far a body walks along a unit direction before it is as near to another one as
     * its place in the herd allows ({@link HerdSpacing#freeBehind}); infinite if the other one is
     * behind it or beside the line. Only a herd that travels has such places: afterwards the last
     * layout of the journey says nothing about the ground here, so the ground of the two decides.
     */
    double freeTo(Body self, Body other, double dirX, double dirZ) {
        return freeTo(self, other, trunkOf(self).facing(dirX, dirZ));
    }

    private double freeTo(Body self, Body other, Trunk own) {
        DinoGroup herd = self.herd();
        boolean hasPlaces = herd == other.herd() && herd.state() == HerdState.TRAVEL;
        double laidPitch = hasPlaces ? herd.pitchOf(self.id()) : Double.NaN;
        return HerdSpacing.freeBehind(self, other, own, trunkOf(other), laidPitch);
    }

    /**
     * Spec "Who yields": a body takes the walk of another one into account only when it yields to
     * it. Every other body counts as standing, so the one that yields waits for the other. Speed
     * matching uses the same rule (playtest 4 fix P12b), so a matched follow and the masks agree.
     */
    static boolean isPredicted(Body self, Body other) {
        return other.isWalking() && HerdSpacing.yields(self, other);
    }

    private Trunk trunkOf(Body body) {
        int index = this.indices.getInt(body.id());
        return index == NONE || this.bodies[index] != body ? Trunk.of(body) : this.trunks[index];
    }

    private static double distanceSqr(Body a, Body b) {
        return Mth.lengthSquared(a.x() - b.x(), a.z() - b.z());
    }

    /**
     * One herd animal in one tick.
     *
     * @param entityId its entity id
     * @param id its own id, by which its herd knows it
     * @param herd its herd
     * @param x the middle of its body
     * @param y its feet
     * @param z the middle of its body
     * @param vx its move per tick since the snapshot before, in blocks
     * @param vz its move per tick since the snapshot before, in blocks
     * @param yaw the way that it faces, in degrees
     * @param sizeRatio its size against an adult of its species
     * @param spine the reaches and the trunk of an adult
     * @param massKg its mass
     * @param resting whether it lies down
     * @param tight whether it stands in tight ground ({@link HerdMoveControl#tightGround})
     * @param wantsToMove whether something means to move it ({@link HerdMoveControl#wantsToMove})
     * @param onFallbackPath whether it walks a herd fallback path, on which it passes through the
     *     mates of its herd
     */
    public record Body(
            int entityId,
            UUID id,
            DinoGroup herd,
            double x,
            double y,
            double z,
            double vx,
            double vz,
            float yaw,
            double sizeRatio,
            BodySpine spine,
            double massKg,
            boolean resting,
            boolean tight,
            boolean wantsToMove,
            boolean onFallbackPath) {
        /** Returns a length of an adult at the size of this body, in blocks. */
        double reach(double adultBlocks) {
            return adultBlocks * this.sizeRatio;
        }

        /** Whether it moved since the snapshot before. */
        boolean isWalking() {
            return Mth.lengthSquared(this.vx, this.vz)
                    > HerdBodies.WALKING_SPEED * HerdBodies.WALKING_SPEED;
        }

        /**
         * Returns its speed along a unit direction, in blocks per tick; 0 when it goes against it.
         */
        double speedAlong(double dirX, double dirZ) {
            return Math.max(0, this.vx * dirX + this.vz * dirZ);
        }

        private Body moving(double toVx, double toVz) {
            return new Body(
                    this.entityId,
                    this.id,
                    this.herd,
                    this.x,
                    this.y,
                    this.z,
                    toVx,
                    toVz,
                    this.yaw,
                    this.sizeRatio,
                    this.spine,
                    this.massKg,
                    this.resting,
                    this.tight,
                    this.wantsToMove,
                    this.onFallbackPath);
        }
    }
}
