package net.dumbcode.projectnublar.gametest;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.ToLongFunction;
import java.util.stream.LongStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.RouteReport;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchResult;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WalkCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WalkCount.Look;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WalkCount.Work;
import net.dumbcode.projectnublar.gametest.WalkMeasureGameTests.Bodies;
import net.dumbcode.projectnublar.gametest.WalkMeasureGameTests.Body;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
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
 * <p>Three more scenes measure 20, 50 and 100 adults of one species that stroll from their own
 * brains in one paddock, and one more a crowd of 140 in a clearing. Each scene also writes the work
 * of the walks ({@link WalkCount}).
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

    /** 20 adults of one species, each with its own brain. */
    public static void twentyGallimimusStrollInOnePaddock(GameTestHelper helper) {
        stroll(helper, 20);
    }

    /** As {@link #twentyGallimimusStrollInOnePaddock} with 50. */
    public static void fiftyGallimimusStrollInOnePaddock(GameTestHelper helper) {
        stroll(helper, 50);
    }

    /** As {@link #twentyGallimimusStrollInOnePaddock} with 100. */
    public static void oneHundredGallimimusStrollInOnePaddock(GameTestHelper helper) {
        stroll(helper, 100);
    }

    /**
     * 140 adults of one species walk about in one clearing, as in the client scene of the frame
     * rate: nearly all of them stand in one another's way.
     */
    public static void oneHundredFortyGallimimusWalkAboutInAClearing(GameTestHelper helper) {
        if (!Boolean.getBoolean(PROPERTY)) {
            helper.succeed();
            return;
        }
        new Clearing(helper, body("gallimimus")).run();
    }

    private static void run(GameTestHelper helper, String name, List<String> species) {
        if (!Boolean.getBoolean(PROPERTY)) {
            helper.succeed();
            return;
        }
        List<Body> bodies = new ArrayList<>();
        for (String id : species) {
            bodies.add(body(id));
        }
        new Scene(helper, name, bodies).run();
    }

    private static void stroll(GameTestHelper helper, int count) {
        if (!Boolean.getBoolean(PROPERTY)) {
            helper.succeed();
            return;
        }
        new Paddock(helper, body("gallimimus"), count).run();
    }

    private static Body body(String id) {
        return Bodies.ALL.stream().filter(body -> body.name().equals(id)).findFirst().orElseThrow();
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
        private final Meter meter;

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
            this.meter = new Meter(helper, name, INTERVAL_TICKS);
        }

        void run() {
            WalkScenes.removeLeftoverDinosaurs(this.helper);
            // Vanilla clears only the arena, and the bed of the pond lies below it.
            for (BlockPos pos : BlockPos.betweenClosed(POND_FIRST.below(), POND_LAST)) {
                this.dugUp.put(pos.immutable(), this.helper.getBlockState(pos));
            }
            TestCleanup.atEnd(this.helper, this::clear);
            this.meter.start();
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
            this.meter.note(now);
            if (now == INTERVAL_TICKS) {
                this.endInterval();
            }
            if (now >= 0) {
                this.tickWalkers(now);
            }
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
            long[] nanos = this.meter.sortedTickNanos();
            int[] waited = this.waits.toIntArray();
            Arrays.sort(waited);
            double mean = Arrays.stream(nanos).average().orElseThrow() / NANOS_PER_MILLISECOND;
            log(
                    "{\"scene\":\"%s\",\"ticks\":%d,\"tick_ms_mean\":%.3f,\"tick_ms_median\":%.3f,"
                            + "\"tick_ms_p95\":%.3f,\"tick_ms_max\":%.3f,\"ticks_over_50_ms\":%d,"
                            + "\"waits\":%d,\"wait_median\":%d,\"wait_p95\":%d,\"wait_max\":%d}",
                    this.name,
                    INTERVAL_TICKS,
                    mean,
                    milliseconds(nanos, 0.5),
                    milliseconds(nanos, 0.95),
                    milliseconds(nanos, 1),
                    ticksOver50(nanos),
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
            this.meter.report();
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
            log(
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
            log(
                    "{\"scene\":\"%s\",\"animal\":%d,\"species\":\"%s\",\"orders\":[%s]}",
                    this.name, number, walker.body.name(), orders);
        }
    }

    /**
     * One paddock: the field with a wall round it, and in it adults of one species with full needs
     * that go where their own brains send them.
     */
    private static final class Paddock {
        private final GameTestHelper helper;
        private final Body body;
        private final int count;
        private final List<Dinosaur> animals = new ArrayList<>();
        private final Meter meter;
        private int ticks;

        /** In how many ticks of an animal it was on its way, all animals together. */
        private int walkingTicks;

        Paddock(GameTestHelper helper, Body body, int count) {
            this.helper = helper;
            this.body = body;
            this.count = count;
            this.meter = new Meter(helper, "paddock_" + count, INTERVAL_TICKS);
        }

        void run() {
            LandPathGameTests.setMorning(this.helper);
            TestCleanup.atEnd(this.helper, () -> this.animals.forEach(Dinosaur::discard));
            this.meter.start();
            BlockState stone = Blocks.STONE.defaultBlockState();
            int last = FIELD_BLOCKS - 1;
            fill(this.helper, 0, 0, last, 0, stone);
            fill(this.helper, 0, last, last, last, stone);
            fill(this.helper, 0, 0, 0, last, stone);
            fill(this.helper, last, 0, last, last, stone);
            for (int i = 0; i < this.count; i++) {
                // The same grid as in the cost scene, with even gaps.
                int number = i * SIDE * SIDE / this.count;
                BlockPos place = place(number % SIDE, number / SIDE);
                this.animals.add(WalkScenes.hatch(this.helper, this.body.species().type(), place));
            }
            this.helper.onEachTick(this::tick);
        }

        private void tick() {
            int now = this.ticks++ - LandPathGameTests.STAND_TICKS;
            this.meter.note(now);
            if (now > 0 && now <= INTERVAL_TICKS) {
                for (Dinosaur animal : this.animals) {
                    this.walkingTicks += animal.getNavigation().isDone() ? 0 : 1;
                }
            }
            if (now == INTERVAL_TICKS) {
                this.report();
                this.helper.succeed();
            }
        }

        private void report() {
            long[] nanos = this.meter.sortedTickNanos();
            log(
                    "{\"scene\":\"paddock_%d\",\"ticks\":%d,\"tick_ms_mean\":%.3f,"
                            + "\"tick_ms_median\":%.3f,\"tick_ms_p95\":%.3f,"
                            + "\"tick_ms_max\":%.3f,\"ticks_over_50_ms\":%d,"
                            + "\"walking_share\":%.3f}",
                    this.count,
                    INTERVAL_TICKS,
                    Arrays.stream(nanos).average().orElseThrow() / NANOS_PER_MILLISECOND,
                    milliseconds(nanos, 0.5),
                    milliseconds(nanos, 0.95),
                    milliseconds(nanos, 1),
                    ticksOver50(nanos),
                    (double) this.walkingTicks / this.count / INTERVAL_TICKS);
            this.meter.report();
        }
    }

    /** A crowd in a clearing. An animal with no place to go to gets a new one there at once. */
    private static final class Clearing {
        private static final int COLUMNS = 14;
        private static final int ROWS = 10;
        private static final int MIDDLE = FIELD_BLOCKS / 2;
        private static final double SPACING_BLOCKS = 3.3;

        // The clearing of the client scene.
        private static final double EAST_WEST = 25;
        private static final double NORTH = 8;
        private static final double SOUTH = 25;

        private static final int CLEARING_TICKS = 600;

        /** An order that ends this near to its place, in blocks, led there. */
        private static final double THERE = 3;

        private final GameTestHelper helper;
        private final Body body;
        private final Map<Dinosaur, Vec3> places = new LinkedHashMap<>();
        private final Random random = new Random(1);
        private final Meter meter;
        private int ticks;
        private int arrived;
        private int givenUp;
        private double walkedBlocks;

        Clearing(GameTestHelper helper, Body body) {
            this.helper = helper;
            this.body = body;
            this.meter = new Meter(helper, "clearing", CLEARING_TICKS);
        }

        void run() {
            LandPathGameTests.setMorning(this.helper);
            TestCleanup.atEnd(this.helper, () -> this.places.keySet().forEach(Dinosaur::discard));
            this.meter.start();
            for (int i = 0; i < COLUMNS * ROWS; i++) {
                double x = MIDDLE + (i % COLUMNS - COLUMNS / 2) * SPACING_BLOCKS;
                double z = MIDDLE - NORTH + i / COLUMNS * SPACING_BLOCKS;
                BlockPos place = BlockPos.containing(x, FLOOR_Y, z);
                this.places.put(
                        WalkScenes.hatch(this.helper, this.body.species().type(), place), null);
            }
            this.helper.onEachTick(this::tick);
        }

        private void tick() {
            int now = this.ticks++ - LandPathGameTests.STAND_TICKS;
            this.meter.note(now);
            if (now == CLEARING_TICKS) {
                this.report();
                this.helper.succeed();
            } else {
                this.places.replaceAll(this::sendOn);
            }
        }

        private Vec3 sendOn(Dinosaur animal, @Nullable Vec3 place) {
            this.walkedBlocks +=
                    animal.position().subtract(animal.oldPosition()).horizontalDistance();
            if (place != null && animal.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
                return place;
            }
            if (place != null) {
                boolean isThere =
                        place.subtract(animal.position()).horizontalDistance()
                                <= THERE + animal.getBbWidth() / 2;
                this.arrived += isThere ? 1 : 0;
                this.givenUp += isThere ? 0 : 1;
            }
            double x = MIDDLE + this.random.nextDouble(-EAST_WEST, EAST_WEST);
            double z = MIDDLE + this.random.nextDouble(-NORTH, SOUTH);
            Vec3 next = this.helper.absoluteVec(new Vec3(x, FLOOR_Y, z));
            animal.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(next, 1, 1));
            return next;
        }

        private void report() {
            long[] nanos = this.meter.sortedTickNanos();
            log(
                    "{\"scene\":\"clearing\",\"ticks\":%d,\"tick_ms_mean\":%.3f,"
                            + "\"tick_ms_median\":%.3f,\"tick_ms_p95\":%.3f,"
                            + "\"tick_ms_max\":%.3f,\"ticks_over_50_ms\":%d,"
                            + "\"arrived\":%d,\"given_up\":%d,\"walked_blocks\":%.0f}",
                    CLEARING_TICKS,
                    Arrays.stream(nanos).average().orElseThrow() / NANOS_PER_MILLISECOND,
                    milliseconds(nanos, 0.5),
                    milliseconds(nanos, 0.95),
                    milliseconds(nanos, 1),
                    ticksOver50(nanos),
                    this.arrived,
                    this.givenUp,
                    this.walkedBlocks);
            this.meter.report();
        }
    }

    // The measure.

    /**
     * The server time and the work of the walks ({@link WalkCount}) in each tick of the interval.
     */
    private static final class Meter {
        private final GameTestHelper helper;
        private final String scene;
        private final int interval;
        private final long[] tickNanos;
        private final Work[] works;
        private final int[] otherEntitySearches;
        private final List<Look> looks = new ArrayList<>();
        private long firstGameTime;

        Meter(GameTestHelper helper, String scene, int interval) {
            this.helper = helper;
            this.scene = scene;
            this.interval = interval;
            this.tickNanos = new long[interval];
            this.works = new Work[interval];
            this.otherEntitySearches = new int[interval];
        }

        /** Turns the counts on until the test is over. Do not call it from a tick of the test. */
        void start() {
            WalkCount.enable(true);
            TestCleanup.atEnd(this.helper, () -> WalkCount.enable(false));
            TestCleanup.countSearches(this.helper);
        }

        /**
         * Notes a tick.
         *
         * @param now the ticks since the interval began; what lies outside it is forgotten
         */
        void note(int now) {
            Work work = WalkCount.takeWork();
            int others = WalkCount.takeOtherEntitySearches();
            List<Look> ended = WalkCount.takeLooks();
            if (now <= 0 || now > this.interval) {
                return;
            }
            if (now == 1) {
                this.firstGameTime = this.helper.getLevel().getGameTime();
            }
            this.tickNanos[now - 1] = this.lastTickNanos();
            this.works[now - 1] = work;
            this.otherEntitySearches[now - 1] = others;
            this.looks.addAll(ended);
        }

        /** The time of the tick that runs now is not known yet, so this is that of the last one. */
        private long lastTickNanos() {
            MinecraftServer server = this.helper.getLevel().getServer();
            long[] times = server.getTickTimesNanos();
            return times[(server.getTickCount() - 1) % times.length];
        }

        long[] sortedTickNanos() {
            return Arrays.stream(this.tickNanos).sorted().toArray();
        }

        void report() {
            long walks = this.sum(Work::walks);
            this.log(
                    "\"walks\":%d,\"walk_us_mean\":%.1f,\"walk_share_of_tick\":%.3f",
                    walks,
                    this.sum(Work::nanos) / 1.0E3 / walks,
                    (double) this.sum(Work::nanos) / Arrays.stream(this.tickNanos).sum());
            this.logPerTick(
                    "walk_us_of_all",
                    Arrays.stream(this.works).mapToLong(work -> work.nanos() / 1_000));
            this.logPerTick("interval_tests", Arrays.stream(this.works).mapToLong(Work::intervals));
            this.logPerTick(
                    "interval_tests_of_one",
                    Arrays.stream(this.works).mapToLong(Work::mostIntervals));
            this.logPerTick("played_ticks", Arrays.stream(this.works).mapToLong(Work::playedTicks));
            this.logPerTick("box_tests", Arrays.stream(this.works).mapToLong(Work::boxes));
            this.logPerTick(
                    "entity_searches_of_walks",
                    Arrays.stream(this.works).mapToLong(Work::entitySearches));
            this.logPerTick(
                    "entity_searches_of_others",
                    Arrays.stream(this.otherEntitySearches).asLongStream());
            this.reportSearches();
            this.reportLooks();
        }

        private long sum(ToLongFunction<Work> part) {
            return Arrays.stream(this.works).mapToLong(part).sum();
        }

        /** Writes the path searches of each tick, and how many requests were refused. */
        private void reportSearches() {
            long[] searches = new long[this.interval];
            int refused = 0;
            for (SearchCount.Search search : SearchCount.searches()) {
                long tick = search.gameTime() - this.firstGameTime;
                if (tick < 0 || tick >= this.interval) {
                    continue;
                }
                if (search.outcome() == SearchCount.Outcome.REFUSED) {
                    refused++;
                } else {
                    searches[(int) tick]++;
                }
            }
            this.logPerTick("path_searches", Arrays.stream(searches));
            this.log("\"refused_requests\":%d", refused);
        }

        private void logPerTick(String count, LongStream values) {
            long[] sorted = values.sorted().toArray();
            this.log(
                    "\"per_tick\":\"%s\",\"mean\":%.2f,\"median\":%d,\"p95\":%d,\"max\":%d",
                    count,
                    Arrays.stream(sorted).average().orElseThrow(),
                    at(sorted, 0.5),
                    at(sorted, 0.95),
                    at(sorted, 1));
        }

        /** Writes the numbers of the looks of each species, and its look with the most ticks. */
        private void reportLooks() {
            Map<EntityType<?>, List<Look>> bySpecies = new LinkedHashMap<>();
            for (Look look : this.looks) {
                bySpecies.computeIfAbsent(look.species(), type -> new ArrayList<>()).add(look);
            }
            bySpecies.forEach(this::reportLooksOf);
        }

        private void reportLooksOf(EntityType<?> species, List<Look> all) {
            long[] ticks = all.stream().mapToLong(Look::ticks).sorted().toArray();
            Look longest = Collections.max(all, Comparator.comparingInt(Look::ticks));
            this.log(
                    "\"looks_of\":\"%s\",\"looks\":%d,\"ticks_mean\":%.2f,\"ticks_median\":%d,"
                            + "\"ticks_p95\":%d,\"ticks_max\":%d,\"intervals_mean\":%.1f,"
                            + "\"intervals_max\":%d,\"boxes_mean\":%.1f,\"boxes_max\":%d,"
                            + "\"longest_intervals\":%d,\"longest_boxes\":%d",
                    EntityType.getKey(species).getPath(),
                    all.size(),
                    Arrays.stream(ticks).average().orElseThrow(),
                    at(ticks, 0.5),
                    at(ticks, 0.95),
                    at(ticks, 1),
                    all.stream().mapToInt(Look::intervals).average().orElseThrow(),
                    all.stream().mapToInt(Look::intervals).max().orElseThrow(),
                    all.stream().mapToLong(Look::boxes).average().orElseThrow(),
                    all.stream().mapToLong(Look::boxes).max().orElseThrow(),
                    longest.intervals(),
                    longest.boxes());
        }

        private void log(String format, Object... values) {
            WalkCostGameTests.log(
                    "{\"scene\":\"%s\",%s}",
                    this.scene, String.format(Locale.ROOT, format, values));
        }
    }

    private static void log(String format, Object... values) {
        Constants.LOG.info("{} {}", LOG_PREFIX, String.format(Locale.ROOT, format, values));
    }

    /** Returns the time under which a share of the sorted times lies. */
    private static double milliseconds(long[] sortedNanos, double share) {
        return at(sortedNanos, share) / NANOS_PER_MILLISECOND;
    }

    private static long ticksOver50(long[] nanos) {
        return Arrays.stream(nanos).filter(time -> time > 50 * NANOS_PER_MILLISECOND).count();
    }

    private static int waitAt(int[] sorted, double share) {
        return sorted.length == 0 ? 0 : sorted[indexAt(sorted.length, share)];
    }

    private static long at(long[] sorted, double share) {
        return sorted[indexAt(sorted.length, share)];
    }

    private static int indexAt(int length, double share) {
        return Math.max(0, Mth.ceil(length * share) - 1);
    }
}
