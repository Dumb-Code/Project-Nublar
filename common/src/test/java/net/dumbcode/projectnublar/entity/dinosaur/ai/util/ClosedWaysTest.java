package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress.Closure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.Target;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The closed ways of an order, with the finder of the mod over a small map. The start, A and B are
 * on the near side of the corner C; both A and B lead to it, and B is the longer way. The goal lies
 * behind C, and D is the first place behind it.
 */
class ClosedWaysTest {
    private static final BlockPos START = new BlockPos(0, 0, 0);
    private static final BlockPos A = new BlockPos(1, 0, 0);
    private static final BlockPos B = new BlockPos(1, 0, 2);
    private static final BlockPos C = new BlockPos(2, 0, 0);
    private static final BlockPos D = new BlockPos(3, 0, 0);
    private static final BlockPos GOAL = new BlockPos(4, 0, 0);

    /** Another first place behind C, and the goal behind that one. */
    private static final BlockPos E = new BlockPos(2, 0, -1);

    private static final BlockPos OTHER_GOAL = new BlockPos(2, 0, -2);

    private static final AABB SPACE = new AABB(0, 0, 0, 1, 1, 1);
    private static final int SOUTH = 0;
    private static final int EAST = OrderProgress.headingOf(Math.toRadians(-90));

    private final OrderProgress order = new OrderProgress();
    private final Places map = new Places();

    @BeforeEach
    void drawTheMap() {
        this.order.begin("target", null, GOAL, 0);
        this.map.link(START, A);
        this.map.link(START, B);
        this.map.link(A, C);
        this.map.link(B, C);
        this.map.link(C, D);
        this.map.link(D, GOAL);
    }

    private void close(
            @Nullable BlockPos from, int heading, BlockPos corner, @Nullable BlockPos to) {
        this.order.close(new Closure(from, heading, corner, to, SPACE));
    }

    /** Returns the places of the path to a goal, for a body that looks to the south. */
    private List<BlockPos> wayTo(BlockPos goal) {
        Path path = this.map.search(this.order, SOUTH, goal);
        assertTrue(path.canReach(), () -> "no way to " + goal + ": " + placesOf(path));
        return placesOf(path);
    }

    private static List<BlockPos> placesOf(Path path) {
        List<BlockPos> places = new ArrayList<>();
        for (int i = 0; i < path.getNodeCount(); i++) {
            places.add(path.getNodePos(i));
        }
        return places;
    }

    @Test
    void theOnlyWayReachesTheCornerFromAnotherSideAfterTheCheaperOneFailed() {
        assertEquals(List.of(START, A, C, D, GOAL), this.wayTo(GOAL));

        this.close(A, SOUTH, C, D);
        assertEquals(List.of(START, B, C, D, GOAL), this.wayTo(GOAL));
    }

    @Test
    void aClosedFirstStepLeavesTheOtherHeadingsOpen() {
        this.close(null, SOUTH, START, A);
        assertEquals(List.of(START, B, C, D, GOAL), this.wayTo(GOAL));

        Path east = this.map.search(this.order, EAST, GOAL);
        assertEquals(List.of(START, A, C, D, GOAL), placesOf(east));
    }

    @Test
    void aClosedLastStepLeavesTheOtherWaysIntoTheGoal() {
        this.order.begin("target", null, C, 1);
        this.close(A, SOUTH, C, null);
        assertEquals(List.of(START, B, C), this.wayTo(C));
    }

    /** With no closure, and with one that lies nowhere near, a search looks at the same places. */
    @Test
    void aCellWithNoClosureHasOneNode() {
        OrderProgress far = new OrderProgress();
        far.begin("target", null, GOAL, 0);
        far.close(new Closure(A.above(50), SOUTH, C.above(50), D.above(50), SPACE));
        for (int seed = 0; seed < 20; seed++) {
            Places grid = Places.grid(12, new Random(seed));
            BlockPos goal = new BlockPos(11, 0, 11);
            List<BlockPos> plain = placesOf(grid.search(null, SOUTH, goal));
            int looks = grid.looks;
            assertTrue(looks > 11, "a search of its own");

            for (OrderProgress one : List.of(this.order, far)) {
                assertEquals(plain, placesOf(grid.search(one, SOUTH, goal)), "map " + seed);
                assertEquals(looks, grid.looks, "map " + seed);
            }
        }
    }

    /** The reuse of a path asks the order, and the search that follows finds the other way. */
    @Test
    void aReusedPathWithAClosedTripleIsSearchedAnew() {
        Path path = this.map.search(this.order, SOUTH, GOAL);
        path.setNextNodeIndex(1);
        assertTrue(this.order.allows(path, 1));

        this.close(A, SOUTH, C, D);
        assertFalse(this.order.allows(path, 1));
        Path anew = this.map.search(this.order, SOUTH, GOAL);
        assertTrue(this.order.allows(anew, 1));
        // Once the body is behind the corner, the rest of the old path is as good as before.
        assertTrue(this.order.allows(path, 4));
    }

    @Test
    void bothOrdersOfDiscoveryGiveTheSamePath() {
        this.close(A, SOUTH, C, D);
        List<BlockPos> closedFirst = this.wayTo(GOAL);
        assertTrue(this.map.turnOf(A) < this.map.turnOf(B), "it comes to C from A first");

        this.map.price(A, PathType.WALKABLE, 6);
        List<BlockPos> closedLast = this.wayTo(GOAL);
        assertTrue(this.map.turnOf(B) < this.map.turnOf(C), "it comes to C from B first");
        assertEquals(List.of(START, B, C, D, GOAL), closedFirst);
        assertEquals(closedFirst, closedLast);

        // It looks at C from A too, when the way from B leads to no goal.
        this.map.link(C, E);
        this.map.link(E, OTHER_GOAL);
        this.close(B, SOUTH, C, E);
        assertEquals(List.of(START, A, C, E, OTHER_GOAL), this.wayTo(OTHER_GOAL));
    }

    @Test
    void twoClosuresAtOneCornerEachKeepTheirOwnExits() {
        this.map.link(C, E);
        this.map.link(E, OTHER_GOAL);
        this.close(A, SOUTH, C, D);
        this.close(B, SOUTH, C, E);
        assertEquals(List.of(START, B, C, D, GOAL), this.wayTo(GOAL));
        assertEquals(List.of(START, A, C, E, OTHER_GOAL), this.wayTo(OTHER_GOAL));

        this.close(B, SOUTH, C, D);
        Path none = this.map.search(this.order, SOUTH, GOAL);
        assertFalse(none.canReach(), () -> placesOf(none).toString());
    }

    @Test
    void anArrivalNodeStartsWithFreshSearchState() {
        this.close(A, SOUTH, C, D);
        ClosedWays ways = new ClosedWays();
        ways.begin(this.order, SOUTH);
        Node from = new Node(A.getX(), A.getY(), A.getZ());
        Node corner = new Node(C.getX(), C.getY(), C.getZ());
        corner.closed = true;
        corner.cameFrom = from;
        corner.heapIdx = 3;
        corner.g = 7;
        corner.f = 9;
        corner.walkedDistance = 7;

        Node arrival = ways.arriving(from, corner);
        assertNotSame(corner, arrival);
        assertEquals(corner.asBlockPos(), arrival.asBlockPos());
        assertFalse(arrival.closed);
        assertFalse(arrival.inOpenSet());
        assertNull(arrival.cameFrom);
        assertEquals(0, arrival.g + arrival.f + arrival.walkedDistance);
        assertSame(arrival, ways.arriving(from, corner), "one node for one arrival");

        Node other = new Node(B.getX(), B.getY(), B.getZ());
        assertSame(corner, ways.arriving(other, corner));
        ways.end();
        assertSame(corner, ways.arriving(from, corner));
    }

    /** The evaluator keeps its doors and its jumps by place, so the place has to be equal. */
    @Test
    void aDoorOrALandingAtTheCornerKeepsItsData() {
        this.close(A, SOUTH, C, E);
        for (PathType type : new PathType[] {PathType.DOOR_OPEN, PathType.WALKABLE}) {
            this.map.price(C, type, 3);
            Path path = this.map.search(this.order, SOUTH, GOAL);
            Node corner = path.getNode(2);
            assertEquals(List.of(START, A, C, D, GOAL), placesOf(path));
            assertEquals(type, corner.type);
            assertEquals(3, corner.costMalus);
            assertEquals(new Node(C.getX(), C.getY(), C.getZ()), corner);
        }
    }

    /** The first step to the corner goes over a slant, through water, and over two blocks. */
    @Test
    void aDiagonalASwimAndAJumpArrivalAreRestrictedToo() {
        BlockPos slant = C.offset(-1, 0, -1);
        BlockPos water = C.offset(-1, 0, 0);
        BlockPos takeOff = C.offset(-2, 0, 0);
        for (BlockPos before : List.of(slant, water, takeOff)) {
            Places places = new Places();
            BlockPos start = START.offset(-2, 0, 0);
            places.price(water, PathType.WATER, 1);
            places.link(start, before);
            places.link(start, B);
            places.link(before, C);
            places.link(B, C);
            places.link(C, D);
            places.start = start;
            OrderProgress walk = new OrderProgress();
            walk.begin("target", null, D, 0);
            assertEquals(List.of(start, before, C, D), placesOf(places.search(walk, SOUTH, D)));

            walk.close(new Closure(before, SOUTH, C, D, SPACE));
            assertEquals(List.of(start, B, C, D), placesOf(places.search(walk, SOUTH, D)));
        }
    }

    /** Places with one-way steps between them, asked in the order in which they were linked. */
    private static final class Places extends NodeEvaluator {
        private final Map<BlockPos, List<BlockPos>> steps = new LinkedHashMap<>();
        private final Map<BlockPos, PathType> types = new HashMap<>();
        private final Map<BlockPos, Float> prices = new HashMap<>();
        private final ClosedWays ways = new ClosedWays();
        private final List<BlockPos> turns = new ArrayList<>();
        private BlockPos start = START;
        private int looks;

        /** Returns a square of places, of which about one in four is missing. */
        static Places grid(int size, Random random) {
            Set<BlockPos> missing = new HashSet<>();
            for (int i = 0; i < size * size / 4; i++) {
                missing.add(new BlockPos(random.nextInt(size), 0, random.nextInt(size)));
            }
            Places grid = new Places();
            for (BlockPos from : BlockPos.betweenClosed(0, 0, 0, size - 1, 0, size - 1)) {
                BlockPos north = from.offset(-1, 0, -1);
                BlockPos south = from.offset(1, 0, 1);
                for (BlockPos to : BlockPos.betweenClosed(north, south)) {
                    boolean isIn =
                            Math.min(to.getX(), to.getZ()) >= 0
                                    && Math.max(to.getX(), to.getZ()) < size;
                    if (isIn && !to.equals(from) && !missing.contains(to)) {
                        grid.link(from.immutable(), to.immutable());
                    }
                }
            }
            return grid;
        }

        void link(BlockPos from, BlockPos to) {
            this.steps.computeIfAbsent(from, place -> new ArrayList<>()).add(to);
        }

        void price(BlockPos place, PathType type, float price) {
            this.types.put(place, type);
            this.prices.put(place, price);
        }

        /** Returns the path to a goal, or to the nearest place. */
        Path search(@Nullable OrderProgress order, int heading, BlockPos goal) {
            this.nodes.clear();
            this.turns.clear();
            this.looks = 0;
            if (order != null) {
                this.ways.begin(order, heading);
            }
            TollPathFinder finder = new TollPathFinder(this, 10_000, node -> false);
            Path path = finder.findPath(null, null, Set.of(goal), 1_000, 0, 1);
            this.ways.end();
            assertNotNull(path);
            return path;
        }

        /** Returns when the last search looked at the neighbours of a place first. */
        int turnOf(BlockPos place) {
            int turn = this.turns.indexOf(place);
            return turn < 0 ? Integer.MAX_VALUE : turn;
        }

        @Override
        public void prepare(PathNavigationRegion level, Mob entity) {}

        @Override
        public void done() {}

        @Override
        public Node getStart() {
            return this.getNode(this.start);
        }

        @Override
        public Target getTarget(double x, double y, double z) {
            return this.getTargetNodeAt(x, y, z);
        }

        @Override
        public int getNeighbors(Node[] neighbors, Node from) {
            this.looks++;
            this.turns.add(from.asBlockPos());
            int count = 0;
            for (BlockPos place : this.steps.getOrDefault(from.asBlockPos(), List.of())) {
                Node node = this.getNode(place);
                node.type = this.types.getOrDefault(place, PathType.WALKABLE);
                node.costMalus = this.prices.getOrDefault(place, 0F);
                // The three lines of the real evaluator: before its closed test, and in the list.
                if (!this.ways.arriving(from, node).closed && this.ways.isOpen(from, node)) {
                    neighbors[count++] = node;
                }
            }
            this.ways.putArrivals(neighbors, count, from);
            return count;
        }

        @Override
        public PathType getPathTypeOfMob(PathfindingContext context, int x, int y, int z, Mob mob) {
            return PathType.WALKABLE;
        }

        @Override
        public PathType getPathType(PathfindingContext context, int x, int y, int z) {
            return PathType.WALKABLE;
        }
    }
}
