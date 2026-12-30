package net.dumbcode.projectnublar.entity.dinosaur;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The search of one swimmer for its way out of the water: a path onto the nearest dry ledge that it
 * can kick itself onto (D384, {@link ClimbOut}), and on to a place inland of it.
 *
 * <p>One search looks for a path to the few ledges that are nearest. It remembers the ledges that
 * did not work, so the next search goes on after them: an animal that finds none does not move. It
 * also remembers where a way out failed, because the ledges behind that place have the same way. An
 * exit where it only waited comes after the others. It forgets all this when the animal is at
 * another place, or when all ledges were tried.
 *
 * <p>A path search can be refused, because too many animals want a path now. Then the search for a
 * ledge is not over: the next call goes on with the same ledges ({@link Round}).
 */
final class LedgeSearch {
    /** How far from the animal the search goes, in blocks. */
    private static final int BLOCKS_OUT = 12;

    private static final int BLOCKS_UP = 6;

    /** The ledges of one search, and the most path searches that it costs. */
    private static final int MAX_LEDGES = 6;

    /** An animal that is nearer than this to a place is still there, in blocks (start value). */
    private static final int SAME_PLACE_BLOCKS = 2;

    /**
     * An animal nearer than this to its exit can be waiting there, in blocks on each level axis.
     */
    private static final double AT_EXIT_BLOCKS = 3;

    /** How far behind the ledge the animal walks on, in body lengths (start values). */
    private static final double LEAST_INLAND_LENGTHS = 1;

    private static final double MOST_INLAND_LENGTHS = 2;
    private static final double INLAND_LENGTHS_STEP = 0.5;

    /** An animal so near below a ledge has no way inland that could be told, in blocks. */
    private static final double LEAST_WAY_BLOCKS = 0.5;

    /** So many places of its path a swimmer looks ahead for a ledge: as far as its planner does. */
    private static final int PLACES_AHEAD = 16;

    /** So many places behind the next one a ledge is still that of its bank (a guess). */
    private static final int PLACES_AT_BANK = 1;

    /** A search that waited longer than this for its next call begins again. In ticks. */
    private static final int KEPT_TICKS = 20;

    private final Dinosaur animal;

    /** The ledges with no good path onto them. */
    private final LongSet failedLedges = new LongOpenHashSet();

    /** The exits ({@link #findExit}) where the animal did not get out of the water. */
    private final Set<Vec3> failedExits = new HashSet<>();

    /** The exits where the animal waited for others: good ones, but taken last. */
    private final Set<Vec3> busyExits = new HashSet<>();

    /** Where the animal was when it got the last path, or when the lists of failures began. */
    private BlockPos place = BlockPos.ZERO;

    /** The exit of the last path, until the animal climbs or searches again. */
    private @Nullable Vec3 lastExit;

    /** Whether a kick was refused since the last path. */
    private boolean wasKickRefused;

    /** The search whose last path search was refused, or null for none. */
    private @Nullable Round open;

    /** One search: the ledges that it still looks at. */
    private static final class Round {
        /** Each goal of the path search, with the ledge over which the animal gets there. */
        private final Map<BlockPos, BlockPos> ledgeByGoal;

        /** Whether there are no other ledges after these. */
        private final boolean areLast;

        private int pathSearches;
        private @Nullable Path busyWay;
        private long refusedAt;

        private Round(Map<BlockPos, BlockPos> ledgeByGoal) {
            this.ledgeByGoal = ledgeByGoal;
            this.areLast = ledgeByGoal.size() < MAX_LEDGES;
        }
    }

    LedgeSearch(Dinosaur animal) {
        this.animal = animal;
    }

    /**
     * Notes a try to climb: with one that starts, the last path was good.
     *
     * @param path the path in use: a new plan can lead over another exit than the last one here
     */
    void noteKick(Path path, boolean hasStarted) {
        this.lastExit = hasStarted ? null : this.findExit(path);
        this.wasKickRefused = !hasStarted;
    }

    /**
     * Looks for the shortest path to one of the nearest dry ledges. Loads no chunk. It costs one
     * path search, and one more for each path over an exit that failed or was busy before: at most
     * {@value #MAX_LEDGES}. A path over a busy exit is the answer when these ledges have no other.
     *
     * @return the path, or {@code null} for none. When its path search was refused ({@link
     *     SearchControl#isRefused}), the search is not over, and the caller asks again in the next
     *     tick
     */
    @Nullable
    Path findPath() {
        long now = this.animal.level().getGameTime();
        Round round = this.open;
        this.open = null;
        if (round == null || now - round.refusedAt > KEPT_TICKS) {
            this.noteEndOfLastWay();
            round = new Round(this.goalsBehind(this.findNextLedges()));
        }
        if (round.ledgeByGoal.isEmpty()) {
            // A request for no place fails. So the caller never reads the end of an older one.
            this.findPathTo(Set.of());
        }
        // The count ends the loop when the navigation gives an old path back, as it does in a kick.
        while (round.pathSearches < MAX_LEDGES && !round.ledgeByGoal.isEmpty()) {
            Path path = this.findPathTo(round.ledgeByGoal.keySet());
            if (path == null && SearchControl.isRefused(this.animal)) {
                round.refusedAt = now;
                this.open = round;
                return null;
            }
            round.pathSearches++;
            Vec3 exit = path == null ? null : this.findExit(path);
            if (path == null || !(path.canReach() || exit != null && endsOnLand(path))) {
                break;
            }
            if (exit != null && !this.failedExits.contains(exit)) {
                if (!this.busyExits.contains(exit)) {
                    return this.take(path);
                }
                if (round.busyWay == null) {
                    round.busyWay = path;
                }
            }
            BlockPos ledge = round.ledgeByGoal.remove(path.getTarget());
            if (ledge != null) {
                this.failedLedges.add(ledge.asLong());
            }
        }
        round.ledgeByGoal.values().forEach(ledge -> this.failedLedges.add(ledge.asLong()));
        if (round.areLast) {
            // All were tried: the next search begins with the nearest again.
            this.forget();
        }
        return round.busyWay == null ? null : this.take(round.busyWay);
    }

    private @Nullable Path findPathTo(Set<BlockPos> goals) {
        return this.animal.getNavigation().createPath(goals, 0);
    }

    /**
     * Whether a path that does not come to its goal still brings the animal out of the water. The
     * goal lies inland, and the search looks at a limited number of places.
     */
    private static boolean endsOnLand(Path path) {
        Node end = path.getEndNode();
        return end != null && end.type != PathType.WATER;
    }

    /**
     * Gives each ledge the place inland to which the animal walks on (F2.2). One that stops on the
     * edge is in the way of the next, and it falls in again easily.
     */
    private Map<BlockPos, BlockPos> goalsBehind(Set<BlockPos> ledges) {
        Map<BlockPos, BlockPos> ledgeByGoal = new HashMap<>();
        double length = bodyLength(this.animal);
        for (BlockPos ledge : ledges) {
            BlockPos goal = this.findPlaceInland(ledge, length);
            if (goal == null || ledgeByGoal.putIfAbsent(goal, ledge) != null) {
                ledgeByGoal.put(ledge, ledge);
            }
        }
        return ledgeByGoal;
    }

    /**
     * The farthest place behind a ledge to which the body can walk on straight: 2, else 1.5, else 1
     * body length from it, away from the animal; {@code null} for none.
     *
     * @param length the length of the body, in blocks
     */
    private @Nullable BlockPos findPlaceInland(BlockPos ledge, double length) {
        Vec3 edge = Vec3.atBottomCenterOf(ledge);
        Vec3 way = edge.subtract(this.animal.position()).multiply(1, 0, 1);
        if (!(this.animal.level() instanceof ServerLevel level)
                || way.lengthSqr() < LEAST_WAY_BLOCKS * LEAST_WAY_BLOCKS) {
            return null;
        }
        Vec3 inland = way.normalize();
        // A body in the middle of the ledge would still have a part of itself over the water.
        Vec3 from = edge.add(inland.scale(this.animal.getBbWidth() / 2.0 + 1));
        BodyFit fit = BodyFit.of(this.animal);
        BlockPos place = null;
        double y = edge.y;
        for (double lengths = LEAST_INLAND_LENGTHS;
                lengths <= MOST_INLAND_LENGTHS;
                lengths += INLAND_LENGTHS_STEP) {
            Vec3 to = edge.add(inland.scale(lengths * length));
            if (!isLoaded(level, from, to, this.animal.getBbWidth())) {
                break;
            }
            y = fit.reachY(level, this.animal, from.x, y, from.z, to.x, to.z);
            if (Double.isNaN(y)) {
                break;
            }
            if (LabHatchling.mayGoTo(this.animal, to.x, to.z)) {
                place = BlockPos.containing(to.x, y, to.z);
            }
            from = to;
        }
        return place;
    }

    /**
     * Whether the land under a straight way is loaded. A long animal looks more than 32 blocks far.
     */
    private static boolean isLoaded(ServerLevel level, Vec3 from, Vec3 to, double width) {
        AABB way = new AABB(from, to).inflate(width, 0, width);
        return level.hasChunksAt(
                BlockPos.containing(way.minX, way.minY, way.minZ),
                BlockPos.containing(way.maxX, way.maxY, way.maxZ));
    }

    /**
     * Returns the length of an animal from its nose to the tip of its tail, in blocks; the width of
     * its body for a species with no such values.
     */
    static double bodyLength(Dinosaur animal) {
        BodySpine spine = animal.bodySpine();
        double length = (spine.noseReach() + spine.tailReach()) * BodyMass.sizeRatio(animal);
        return Math.max(length, animal.getBbWidth());
    }

    /** Notes a path as the way that the animal takes now. */
    private Path take(Path path) {
        this.lastExit = this.findExit(path);
        this.place = this.animal.blockPosition();
        return path;
    }

    /** The nearest ledges that did not fail yet, at most {@value #MAX_LEDGES}. */
    private Set<BlockPos> findNextLedges() {
        Heights heights = Heights.ofBank(this.animal);
        BlockPos middle = this.animal.blockPosition();
        PathNavigationRegion region =
                new PathNavigationRegion(
                        this.animal.level(),
                        middle.offset(-BLOCKS_OUT, -BLOCKS_UP, -BLOCKS_OUT),
                        middle.offset(BLOCKS_OUT, BLOCKS_UP, BLOCKS_OUT));
        Predicate<BlockState> readAsAir = ThinCover.readAsAir(this.animal);
        BlockFilter filter = this.animal.blockFilter();
        Set<BlockPos> ledges = new HashSet<>();
        for (BlockPos pos : BlockPos.withinManhattan(middle, BLOCKS_OUT, BLOCKS_UP, BLOCKS_OUT)) {
            if (isLedge(region, pos, heights, readAsAir, filter)
                    && !this.failedLedges.contains(pos.asLong())
                    && LabHatchling.mayGoTo(this.animal, pos.getX() + 0.5, pos.getZ() + 0.5)) {
                ledges.add(pos.immutable());
                if (ledges.size() == MAX_LEDGES) {
                    break;
                }
            }
        }
        return ledges;
    }

    /**
     * The exit of a path: where the body stands at the first place on a ledge, {@code null} for a
     * path with no such place. A shelf under water counts too when it needs a kick: the way out
     * fails there first, and others wait there.
     */
    private @Nullable Vec3 findExit(Path path) {
        for (int i = 0; i < path.getNodeCount(); i++) {
            if (findLedgeAt(this.animal, path, i) != null) {
                return ProbeGrid.placeOnPath(path, i, this.animal);
            }
        }
        return null;
    }

    private void forget() {
        this.failedLedges.clear();
        this.failedExits.clear();
        this.busyExits.clear();
    }

    /**
     * Notes whether the last path failed. It did when a kick was refused on it, or when the animal
     * did not come away from its place. But an animal beside the exit only waits: others can be
     * climbing out there. Else the way was only too long for one walk: vanilla ends a walk that
     * takes too much time.
     */
    private void noteEndOfLastWay() {
        BlockPos here = this.animal.blockPosition();
        boolean hasMoved = !here.closerThan(this.place, SAME_PLACE_BLOCKS);
        if (this.lastExit != null) {
            Vec3 wayToExit = this.lastExit.subtract(this.animal.position());
            boolean isAtExit =
                    Math.max(Math.abs(wayToExit.x), Math.abs(wayToExit.z)) < AT_EXIT_BLOCKS;
            if (this.wasKickRefused || !hasMoved && !isAtExit) {
                this.failedExits.add(this.lastExit);
            } else if (!hasMoved) {
                this.busyExits.add(this.lastExit);
            }
            // It came here on its way out, so the failures still count.
            this.place = here;
        } else if (hasMoved) {
            this.forget();
            this.place = here;
        }
        this.lastExit = null;
        this.wasKickRefused = false;
    }

    /**
     * Looks for a ledge at a place of a path: a column of blocks under the body there. A wide body
     * stands at such a place with a part of its columns over the water. On a path a shelf under
     * water is a ledge as well, when it is more than one step above the feet of the animal.
     *
     * @param animal a swimmer
     * @param path the path
     * @param index the number of the place on it
     * @return the free block on top of a ledge, one in reach if there is one ({@link
     *     ClimbOut#isInReach}); {@code null} when the place is water, or ground below the surface
     *     that the animal reaches with one step
     */
    static @Nullable BlockPos findLedgeAt(Dinosaur animal, Path path, int index) {
        Node node = path.getNode(index);
        Heights bank = Heights.ofBank(animal);
        Heights shelf = Heights.ofShelf(animal);
        // A layer of snow or a carpet lies in the row of the place, so the body stands in the next.
        int highestRow = node.y + 1;
        if (node.type == PathType.WATER || highestRow < Math.min(bank.lowest, shelf.lowest)) {
            return null;
        }
        Predicate<BlockState> readAsAir = ThinCover.readAsAir(animal);
        BlockFilter filter = animal.blockFilter();
        // The path search counts the columns of the body from the place on.
        int last = BlockReads.cells(animal.getBbWidth()) - 1;
        Vec3 aim = ProbeGrid.placeOnPath(path, index, animal);
        BlockPos ledge = null;
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        node.x, node.y, node.z, node.x + last, highestRow, node.z + last)) {
            if (isLedge(animal.level(), pos, bank, readAsAir, filter)
                    || isLedge(animal.level(), pos, shelf, readAsAir, filter)) {
                ledge = pos.immutable();
                if (ClimbOut.isInReach(animal, ledge, aim)) {
                    return ledge;
                }
            }
        }
        return ledge;
    }

    /**
     * Looks for a ledge that a kick reaches in a direction.
     *
     * @param animal a swimmer
     * @param direction the level direction of the kick, 1 long
     * @return the free block on top of the ledge; {@code null} for none
     */
    static @Nullable BlockPos findLedgeToward(Dinosaur animal, Vec3 direction) {
        Heights bank = Heights.ofBank(animal);
        Heights shelf = Heights.ofShelf(animal);
        double lowest = Math.min(bank.lowest, shelf.lowest);
        Predicate<BlockState> readAsAir = ThinCover.readAsAir(animal);
        BlockFilter filter = animal.blockFilter();
        AABB over = ClimbOut.afterKick(animal.getBoundingBox(), direction);
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        BlockPos.containing(over.minX, lowest, over.minZ),
                        BlockPos.containing(over.maxX, bank.highest + 1, over.maxZ))) {
            if (isLedge(animal.level(), pos, bank, readAsAir, filter)
                    || isLedge(animal.level(), pos, shelf, readAsAir, filter)) {
                return pos.immutable();
            }
        }
        return null;
    }

    /**
     * Whether a path goes on over a ledge out of the water: for a body that touches the bank
     * anywhere before it, and for one that stands in the next places.
     */
    static boolean leadsOntoLedge(Dinosaur animal, Path path) {
        int first = path.getNextNodeIndex();
        int places = animal.horizontalCollision ? PLACES_AHEAD : PLACES_AT_BANK;
        int last = Math.min(first + places, path.getNodeCount() - 1);
        for (int i = first; i <= last; i++) {
            if (findLedgeAt(animal, path, i) != null) {
                return true;
            }
        }
        return false;
    }

    /**
     * The heights of the ground that is a ledge for a swimmer: above the first, up to the second.
     * With no water the second is NaN, and no height passes.
     *
     * @param mayBeWet whether ground under water counts
     */
    private record Heights(double lowest, double highest, boolean mayBeWet) {
        /** Dry ground, for a way out of the water. */
        static Heights ofBank(Dinosaur animal) {
            // Ground below the highest water block is dry only behind a wall, such as in a cave.
            double lowest = Math.max(animal.waterColumn().waterTopY() - 1, animal.getY());
            return new Heights(lowest, ClimbOut.highestLedge(animal), false);
        }

        /** Ground, also under water, that one step does not reach. */
        static Heights ofShelf(Dinosaur animal) {
            double lowest = animal.getY() + animal.maxUpStep() + ClimbOut.TOUCH;
            return new Heights(lowest, ClimbOut.highestLedge(animal), true);
        }
    }

    /**
     * Whether a free block lies on ground at the height of a ledge, with no fence and no other
     * hazard at it or under it. Water is a hazard too, unless the ground may be wet.
     */
    private static boolean isLedge(
            BlockGetter level,
            BlockPos pos,
            Heights heights,
            Predicate<BlockState> readAsAir,
            BlockFilter filter) {
        // The ground lies in the block below, so most of the blocks need no read.
        if (pos.getY() < heights.lowest || !(pos.getY() - 1 < heights.highest)) {
            return false;
        }
        BlockPos below = pos.below();
        double floor = BlockReads.groundTop(level, below, filter);
        if (Double.isNaN(floor) || !Double.isNaN(BlockReads.groundTop(level, pos, filter))) {
            return false;
        }
        AABB stand =
                new AABB(pos.getX(), floor, pos.getZ(), pos.getX() + 1, floor + 1, pos.getZ() + 1);
        return floor > heights.lowest
                && floor <= heights.highest
                && !BlockReads.isBrokenCover(level, below, readAsAir)
                && !(heights.mayBeWet
                        ? BlockReads.touchesHazardInWater(level, stand, filter)
                        : BlockReads.touchesHazard(level, stand, filter));
    }
}
