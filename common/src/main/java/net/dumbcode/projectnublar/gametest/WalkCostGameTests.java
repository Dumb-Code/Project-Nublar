package net.dumbcode.projectnublar.gametest;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.RouteReport;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchResult;
import net.dumbcode.projectnublar.gametest.WalkMeasureGameTests.Bodies;
import net.dumbcode.projectnublar.gametest.WalkMeasureGameTests.Body;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The cost scene of F2.2: 100 adults walk fixed journeys through lanes, gates and a pond, with the
 * path budget of a normal world. It measures one interval of {@value #INTERVAL_TICKS} ticks and
 * writes lines that start with {@value #LOG_PREFIX}: the server time of each tick, the wait of each
 * request for a path, and the outcome of each order. P1 runs the same scene on the new code.
 *
 * <p>The starts, the journeys and the deadlines are the same in each run, so that doing less does
 * not look like being faster. It judges no number: after its record it fails when a journey of the
 * list has no way for a lone animal, or when an order has no outcome.
 *
 * <p>It runs only with the system property {@value #PROPERTY} set to true; without it a test passes
 * at once. Each test needs an open sky and an environment of its own that sets {@code
 * ai.path_budget_per_tick} to 4.
 */
public final class WalkCostGameTests {
    /** The time limit of each test here; public for {@code ModGameTestProvider}. */
    public static final int MAX_TICKS = 8_000;

    private static final String PROPERTY = "nublar.walkcost";
    private static final String LOG_PREFIX = "[walk cost]";
    private static final int INTERVAL_TICKS = 2_400;

    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int TICKS_PER_SECOND = 20;
    private static final double NANOS_PER_MILLISECOND = 1.0E6;

    /** The animals stand on ten columns and ten rows, so many blocks apart. */
    private static final int SIDE = 10;

    private static final int SPACING = 11;
    private static final int FIRST_PLACE = 5;

    /**
     * The partner of each column and of each row. An animal walks to the partner column, to the
     * partner row, back to its column and back to its row. So each place is the goal of one animal
     * at a time.
     */
    private static final int[] PARTNERS = {2, 3, 0, 1, 6, 7, 4, 5, 9, 8};

    private static final int LEGS = 4;

    /**
     * The field, and the columns of the walls across it. Each walk to a partner column meets one.
     */
    private static final int FIELD_BLOCKS = WalkScenes.FIELD_BLOCKS;

    private static final int[] WALLS = {22, 66, 99};
    private static final int WALL_BLOCKS = 4;

    /** An opening is so wide, and begins so many rows before the row of the animals. */
    private static final int OPENING_BLOCKS = 4;

    /** A lane reaches so far before and behind its wall. */
    private static final int LANE_REACH = 3;

    /** The pond lies in the way of the fifth column between two rows. It is one block deep. */
    private static final BlockPos POND_FIRST = new BlockPos(46, FLOOR_Y - 1, 65);

    private static final BlockPos POND_LAST = new BlockPos(53, FLOOR_Y - 1, 68);

    /** A deadline allows a way so much longer than the straight line (a guess) ... */
    private static final double DETOUR = 1.5;

    /**
     * ... and so many ticks for the wait for a path, the turn, the start and the stop (a guess).
     */
    private static final int SPARE_TICKS = 200;

    /** The navigation gave an order up when it has no path for so many ticks (a guess). */
    private static final int GIVEN_UP_TICKS = 20;

    /** The check of the journeys takes about 100 ticks at 4 searches in a tick. */
    private static final int MOST_CHECK_TICKS = 1_000;

    private WalkCostGameTests() {
        throw new AssertionError("No WalkCostGameTests instances");
    }

    /** 20 adults each of the five species other than the Gallimimus. */
    public static void oneHundredAdultsOfFiveSpeciesWalkTheirJourneys(GameTestHelper helper) {
        run(
                helper,
                "five_species",
                List.of(
                        "tyrannosaurus_rex",
                        "triceratops",
                        "brachiosaurus",
                        "velociraptor",
                        "dilophosaurus"));
    }

    /** 100 adults of one species. */
    public static void oneHundredGallimimusWalkTheirJourneys(GameTestHelper helper) {
        run(helper, "gallimimus", List.of("gallimimus"));
    }

    private static void run(GameTestHelper helper, String name, List<String> species) {
        if (!Boolean.getBoolean(PROPERTY)) {
            helper.succeed();
            return;
        }
        List<Body> bodies = new ArrayList<>();
        for (String id : species) {
            Bodies.ALL.stream().filter(body -> body.name().equals(id)).forEach(bodies::add);
        }
        new Scene(helper, name, bodies).run();
    }

    // The arena.

    /** Returns the place of a column and a row of the animals. */
    private static BlockPos place(int column, int row) {
        return new BlockPos(FIRST_PLACE + column * SPACING, FLOOR_Y, FIRST_PLACE + row * SPACING);
    }

    /**
     * Builds the walls, each with one opening in each row of animals: a lane in the even rows and
     * four open fence gates in the odd ones. Then it digs the pond.
     */
    private static void build(GameTestHelper helper) {
        for (int wall : WALLS) {
            fill(helper, wall, 0, wall, FIELD_BLOCKS - 1, Blocks.STONE.defaultBlockState());
            for (int row = 0; row < SIDE; row++) {
                int first = FIRST_PLACE + row * SPACING - 1;
                int last = first + OPENING_BLOCKS - 1;
                fill(helper, wall, first, wall, last, Blocks.AIR.defaultBlockState());
                if (row % 2 == 0) {
                    BlockState stone = Blocks.STONE.defaultBlockState();
                    int west = wall - LANE_REACH;
                    int east = wall + LANE_REACH;
                    fill(helper, west, first - 1, east, first - 1, stone);
                    fill(helper, west, last + 1, east, last + 1, stone);
                } else {
                    BlockState gate =
                            Blocks.OAK_FENCE_GATE
                                    .defaultBlockState()
                                    .setValue(FenceGateBlock.FACING, Direction.EAST)
                                    .setValue(FenceGateBlock.OPEN, true);
                    for (int z = first; z <= last; z++) {
                        helper.setBlock(new BlockPos(wall, FLOOR_Y, z), gate);
                    }
                }
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(POND_FIRST, POND_LAST)) {
            helper.setBlock(pos.below(), Blocks.STONE);
            helper.setBlock(pos, Blocks.WATER);
        }
    }

    private static void fill(
            GameTestHelper helper, int fromX, int fromZ, int toX, int toZ, BlockState state) {
        BlockPos from = new BlockPos(fromX, FLOOR_Y, fromZ);
        BlockPos to = new BlockPos(toX, FLOOR_Y + WALL_BLOCKS - 1, toZ);
        BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos, state));
    }

    // The orders.

    private enum Outcome {
        ARRIVED,
        /** No path leads to the goal, or the navigation gave the walk up before the goal. */
        REFUSED,
        EXPIRED,
        /** Still on its way. At the end of the interval that is an outcome of its own. */
        ACTIVE
    }

    /** One order of one animal. */
    private static final class Order {
        private final int leg;
        private final int issuedAt;
        private Outcome outcome = Outcome.ACTIVE;
        private int endedAt;

        /** Its outcome when the interval ended. */
        private Outcome inInterval = Outcome.ACTIVE;

        Order(int leg, int issuedAt) {
            this.leg = leg;
            this.issuedAt = issuedAt;
        }
    }

    /** One place of the grid: its body, its start and its goals, one after the other. */
    private static final class Walker {
        private final Body body;
        private final BlockPos start;
        private final List<BlockPos> goals;
        private final List<Order> orders = new ArrayList<>();
        private Dinosaur animal;
        private double walkBlocksPerTick;
        private @Nullable Order order;
        private boolean hasPath;
        private int idleTicks;

        Walker(Body body, int column, int row) {
            this.body = body;
            this.start = place(column, row);
            this.goals =
                    List.of(
                            place(PARTNERS[column], row),
                            place(PARTNERS[column], PARTNERS[row]),
                            place(column, PARTNERS[row]),
                            this.start);
        }

        /** Returns where a leg begins when each one before it has arrived. */
        BlockPos startOf(int leg) {
            return leg == 0 ? this.start : this.goals.get(leg - 1);
        }

        void spawn(GameTestHelper helper) {
            this.animal = spawnAt(helper, this.body, this.start);
            this.walkBlocksPerTick =
                    this.animal.getSpeciesData().movement().walkSpeed().orElseThrow()
                            / TICKS_PER_SECOND;
        }

        /** Gives the next order, whatever became of the last one. */
        void issue(int now) {
            this.order = new Order(this.orders.size() % LEGS, now);
            this.orders.add(this.order);
            this.hasPath = false;
            this.idleTicks = 0;
        }

        private int deadline(Order given) {
            double line = Math.sqrt(this.startOf(given.leg).distSqr(this.goals.get(given.leg)));
            return Mth.ceil(line * DETOUR / this.walkBlocksPerTick) + SPARE_TICKS;
        }

        /** Goes on with the order: it asks for its path until it has one, and then watches it. */
        void tick(GameTestHelper helper, int now, IntList waits) {
            if (this.order == null) {
                return;
            }
            Order given = this.order;
            BlockPos goal = helper.absolutePos(this.goals.get(given.leg));
            Outcome outcome =
                    this.hasPath ? this.watch(goal) : this.ask(goal, now - given.issuedAt, waits);
            if (outcome == Outcome.ACTIVE && now - given.issuedAt >= this.deadline(given)) {
                outcome = Outcome.EXPIRED;
                if (!this.hasPath) {
                    waits.add(now - given.issuedAt);
                }
            }
            if (outcome != Outcome.ACTIVE) {
                given.outcome = outcome;
                given.endedAt = now;
                this.order = null;
                this.animal.getNavigation().stop();
            }
        }

        /** A request that is refused stays open, and the animal asks again in the next tick. */
        private Outcome ask(BlockPos goal, int waited, IntList waits) {
            Path path = this.animal.getNavigation().createPath(goal, 0);
            if (path == null) {
                return Outcome.ACTIVE;
            }
            waits.add(waited);
            this.hasPath = true;
            if (!path.canReach()) {
                return Outcome.REFUSED;
            }
            this.animal.getNavigation().moveTo(path, 1);
            return Outcome.ACTIVE;
        }

        private Outcome watch(BlockPos goal) {
            if (!this.animal.getNavigation().isDone()) {
                this.idleTicks = 0;
                return Outcome.ACTIVE;
            }
            this.idleTicks++;
            double x = this.body.middle(goal.getX()) - this.animal.getX();
            double z = this.body.middle(goal.getZ()) - this.animal.getZ();
            if (Math.hypot(x, z) <= this.body.arrivalBlocks()) {
                return Outcome.ARRIVED;
            }
            return this.idleTicks >= GIVEN_UP_TICKS ? Outcome.REFUSED : Outcome.ACTIVE;
        }
    }

    private static Dinosaur spawnAt(GameTestHelper helper, Body body, BlockPos place) {
        return WalkMeasureGameTests.spawn(helper, body, middleOf(helper, body, place));
    }

    private static Vec3 middleOf(GameTestHelper helper, Body body, BlockPos place) {
        return helper.absoluteVec(
                new Vec3(body.middle(place.getX()), place.getY(), body.middle(place.getZ())));
    }

    // The check of the journeys.

    /** One journey: from the start of a leg to its goal. */
    private record Journey(Body body, BlockPos from, BlockPos to) {}

    /** Asks for a way of each journey, with one animal of its species alone in the arena. */
    private static final class Check {
        private final GameTestHelper helper;
        private final Deque<Journey> open = new ArrayDeque<>();
        private final List<Journey> withNoWay = new ArrayList<>();
        private @Nullable Dinosaur probe;
        private @Nullable Body probed;
        private int ticks;

        Check(GameTestHelper helper, List<Body> bodies, List<Walker> walkers) {
            this.helper = helper;
            for (Body body : bodies) {
                for (Walker walker : walkers) {
                    for (int leg = 0; walker.body == body && leg < LEGS; leg++) {
                        this.open.add(
                                new Journey(body, walker.startOf(leg), walker.goals.get(leg)));
                    }
                }
            }
        }

        /** Returns whether each journey is checked. */
        boolean tick() {
            this.helper.assertTrue(
                    ++this.ticks < MOST_CHECK_TICKS, this.open.size() + " journeys not checked");
            while (!this.open.isEmpty()) {
                Journey journey = this.open.peek();
                if (this.probed != journey.body) {
                    this.end();
                    this.probe = spawnAt(this.helper, journey.body, journey.from);
                    this.probed = journey.body;
                    return false;
                }
                this.probe.snapTo(middleOf(this.helper, journey.body, journey.from));
                RouteReport report =
                        ((SearchControl) this.probe.getNavigation())
                                .inspect(this.helper.absolutePos(journey.to));
                if (report.result() != SearchResult.PATH) {
                    // The budget of this tick is used up, or the probe has not landed yet.
                    return false;
                }
                this.open.remove();
                if (!report.reaches()) {
                    this.withNoWay.add(journey);
                }
            }
            this.end();
            return true;
        }

        void end() {
            if (this.probe != null) {
                this.probe.discard();
            }
        }
    }

    // The run.

    private static final class Scene {
        private final GameTestHelper helper;
        private final String name;
        private final List<Walker> walkers = new ArrayList<>();
        private final Check check;
        private final Map<BlockPos, BlockState> dugUp = new LinkedHashMap<>();

        /** The server time of each tick of the interval, in nanoseconds. */
        private final long[] tickNanos = new long[INTERVAL_TICKS];

        /**
         * The ticks that the request of each order waited for its path. All orders are issued in
         * the interval; the last requests can get their answer after it.
         */
        private final IntList waits = new IntArrayList();

        private boolean isChecked;

        /** The ticks since the animals stand in the arena. */
        private int ticks;

        Scene(GameTestHelper helper, String name, List<Body> bodies) {
            this.helper = helper;
            this.name = name;
            for (int row = 0; row < SIDE; row++) {
                for (int column = 0; column < SIDE; column++) {
                    // Each row has two animals of each of five species, and no two beside another.
                    Body body = bodies.get((column + 2 * row) % bodies.size());
                    this.walkers.add(new Walker(body, column, row));
                }
            }
            this.check = new Check(helper, bodies, this.walkers);
        }

        void run() {
            WalkScenes.removeLeftoverDinosaurs(this.helper);
            // Vanilla clears only the arena, and the bed of the pond lies below it.
            for (BlockPos pos : BlockPos.betweenClosed(POND_FIRST.below(), POND_LAST)) {
                this.dugUp.put(pos.immutable(), this.helper.getBlockState(pos));
            }
            TestCleanup.atEnd(this.helper, this::clear);
            build(this.helper);
            this.helper.onEachTick(this::tick);
        }

        private void clear() {
            this.check.end();
            for (Walker walker : this.walkers) {
                if (walker.animal != null) {
                    walker.animal.discard();
                }
            }
            this.dugUp.forEach(this.helper::setBlock);
        }

        private void tick() {
            if (!this.isChecked) {
                this.isChecked = this.check.tick();
                if (this.isChecked) {
                    this.walkers.forEach(walker -> walker.spawn(this.helper));
                }
                return;
            }
            int now = this.ticks++ - LandPathGameTests.STAND_TICKS;
            if (now > 0 && now <= INTERVAL_TICKS) {
                this.tickNanos[now - 1] = this.lastTickNanos();
            }
            if (now == INTERVAL_TICKS) {
                this.endInterval();
            }
            if (now >= 0) {
                this.tickWalkers(now);
            }
        }

        /** The time of the tick that runs now is not known yet, so this is that of the last one. */
        private long lastTickNanos() {
            MinecraftServer server = this.helper.getLevel().getServer();
            long[] times = server.getTickTimesNanos();
            return times[(server.getTickCount() - 1) % times.length];
        }

        private void tickWalkers(int now) {
            boolean isInInterval = now < INTERVAL_TICKS;
            boolean isOver = !isInInterval;
            for (Walker walker : this.walkers) {
                if (isInInterval && walker.order == null) {
                    walker.issue(now);
                }
                walker.tick(this.helper, now, this.waits);
                isOver &= walker.order == null;
            }
            if (isOver) {
                this.report();
                this.helper.assertTrue(
                        this.check.withNoWay.isEmpty(), "no way for " + this.check.withNoWay);
                this.helper.succeed();
            }
        }

        private void endInterval() {
            for (Walker walker : this.walkers) {
                walker.orders.forEach(order -> order.inInterval = order.outcome);
            }
        }

        // The record.

        private void report() {
            long[] nanos = this.tickNanos.clone();
            Arrays.sort(nanos);
            int[] waited = this.waits.toIntArray();
            Arrays.sort(waited);
            double mean = Arrays.stream(nanos).average().orElseThrow() / NANOS_PER_MILLISECOND;
            this.log(
                    "{\"scene\":\"%s\",\"ticks\":%d,\"tick_ms_mean\":%.3f,\"tick_ms_median\":%.3f,"
                            + "\"tick_ms_p95\":%.3f,\"tick_ms_max\":%.3f,\"ticks_over_50_ms\":%d,"
                            + "\"waits\":%d,\"wait_median\":%d,\"wait_p95\":%d,\"wait_max\":%d}",
                    this.name,
                    INTERVAL_TICKS,
                    mean,
                    milliseconds(nanos, 0.5),
                    milliseconds(nanos, 0.95),
                    milliseconds(nanos, 1),
                    Arrays.stream(nanos).filter(time -> time > 50 * NANOS_PER_MILLISECOND).count(),
                    waited.length,
                    waitAt(waited, 0.5),
                    waitAt(waited, 0.95),
                    waitAt(waited, 1));
            Map<String, List<Order>> bySpecies = new LinkedHashMap<>();
            for (Walker walker : this.walkers) {
                bySpecies
                        .computeIfAbsent(walker.body.name(), species -> new ArrayList<>())
                        .addAll(walker.orders);
            }
            bySpecies.forEach(this::reportOrders);
            for (int i = 0; i < this.walkers.size(); i++) {
                this.reportJourneys(i, this.walkers.get(i));
            }
        }

        private void reportOrders(String species, List<Order> orders) {
            int[] counts = new int[Outcome.values().length];
            int[] late = new int[counts.length];
            for (Order order : orders) {
                counts[order.inInterval.ordinal()]++;
                if (order.inInterval == Outcome.ACTIVE) {
                    late[order.outcome.ordinal()]++;
                }
            }
            this.helper.assertTrue(
                    late[Outcome.ACTIVE.ordinal()] == 0,
                    "an order of a " + species + " has no end");
            this.log(
                    "{\"scene\":\"%s\",\"species\":\"%s\",\"issued\":%d,\"arrived\":%d,"
                            + "\"refused\":%d,\"expired\":%d,\"active\":%d,\"then_arrived\":%d,"
                            + "\"then_refused\":%d,\"then_expired\":%d}",
                    this.name,
                    species,
                    orders.size(),
                    counts[Outcome.ARRIVED.ordinal()],
                    counts[Outcome.REFUSED.ordinal()],
                    counts[Outcome.EXPIRED.ordinal()],
                    counts[Outcome.ACTIVE.ordinal()],
                    late[Outcome.ARRIVED.ordinal()],
                    late[Outcome.REFUSED.ordinal()],
                    late[Outcome.EXPIRED.ordinal()]);
        }

        /** Writes each order of one animal, so that two runs can be compared journey by journey. */
        private void reportJourneys(int number, Walker walker) {
            StringBuilder orders = new StringBuilder();
            for (Order order : walker.orders) {
                orders.append(orders.isEmpty() ? "" : ",")
                        .append("[\"")
                        .append(order.inInterval)
                        .append("\",\"")
                        .append(order.outcome)
                        .append("\",")
                        .append(order.endedAt - order.issuedAt)
                        .append(']');
            }
            this.log(
                    "{\"scene\":\"%s\",\"animal\":%d,\"species\":\"%s\",\"orders\":[%s]}",
                    this.name, number, walker.body.name(), orders);
        }

        private void log(String format, Object... values) {
            Constants.LOG.info("{} {}", LOG_PREFIX, String.format(Locale.ROOT, format, values));
        }

        /** Returns the time under which a share of the sorted times lies. */
        private static double milliseconds(long[] sorted, double share) {
            return sorted[indexAt(sorted.length, share)] / NANOS_PER_MILLISECOND;
        }

        private static int waitAt(int[] sorted, double share) {
            return sorted.length == 0 ? 0 : sorted[indexAt(sorted.length, share)];
        }

        private static int indexAt(int length, double share) {
            return Math.max(0, Mth.ceil(length * share) - 1);
        }
    }
}
