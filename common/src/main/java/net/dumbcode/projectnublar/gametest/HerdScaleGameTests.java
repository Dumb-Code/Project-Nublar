package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdCounters;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdState;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The scale scenes of the herd (F2.2): herds of 12, 20, 50 and 100 Gallimimus make one roaming
 * journey and graze after it. Each scene writes its numbers into the log, in lines that start with
 * {@code [herd scale]} ({@link HerdCounterLog}).
 *
 * <p>The strip ({@link #STRIP}) is flat ground of 478 x 16 blocks: 48 blocks of approach, a wall
 * with one corridor that is 2 wide and 140 long, and 290 blocks of exit ground with the journey
 * target at their end. The scene keeps the need bars full, because a leader that lies down on the
 * way pauses the journey and the herd leaves its column.
 *
 * <p>A scene listens to counters that are one per server, so each has an environment of its own.
 * That environment puts the species records and the day time back at its end, and sets {@code
 * ai.path_budget_per_tick} to 4. The scenes run on the GameTest server only.
 *
 * <p>A scene writes its numbers first and judges them after that: the column in the corridor, the
 * last crossing, the slots at the end, the path searches in one tick and the age of a heading. It
 * also fails when it measured something else than its task: the animals form no herd, the journey
 * does not start, the herd travels again in the graze phase, or a counter gives no number.
 */
public final class HerdScaleGameTests {
    /**
     * Template {@code data/projectnublar/structure/herd_strip.nbt}, from {@code
     * tools/gametest-templates/make_templates.py}; public for {@code ModGameTestProvider}.
     */
    public static final String STRIP = "herd_strip";

    /** Ticks for the animals to become one herd. The largest herds need several merges. */
    private static final int FORM_TICKS = 2000;

    /** The herd grazes this long after its journey. */
    private static final int GRAZE_TICKS = 600;

    /** Ticks between the end of the longest run and the time limit of the framework. */
    private static final int SPARE_TICKS = 100;

    /**
     * The longest journey on the strip. The leader walks at most 465 blocks at 0.088 blocks per
     * tick: 5,284 ticks. A walk runs 150 to 249 ticks and each new one costs up to 40, so 35 x 40 =
     * 1,400 more; the start 90, the wait for stragglers 200, the settling 100. That makes 7,074; x
     * 1.3 = 9,196.
     */
    private static final int STRIP_JOURNEY_TICKS = 9200;

    /**
     * As {@link #STRIP_JOURNEY_TICKS}, for 106 blocks: 1,205 + 320 + 390 = 1,915; x 1.3 = 2,490.
     */
    private static final int LANE_JOURNEY_TICKS = 2500;

    /** The time limit of a scene on the strip; public for {@code ModGameTestProvider}. */
    public static final int STRIP_MAX_TICKS =
            FORM_TICKS + STRIP_JOURNEY_TICKS + GRAZE_TICKS + SPARE_TICKS;

    /** The time limit of the five herds; public for {@code ModGameTestProvider}. */
    public static final int LANES_MAX_TICKS =
            FORM_TICKS + LANE_JOURNEY_TICKS + GRAZE_TICKS + SPARE_TICKS;

    /**
     * Free blocks round the strip for a herd of up to 20: more than its herd radius, 27.4 for the
     * 1.2-wide box, so no block of a neighbour test lies in the herd area. Public for {@code
     * ModGameTestProvider}.
     */
    public static final int SMALL_PADDING = 32;

    /** As {@link #SMALL_PADDING} for a herd of up to 100, whose herd radius is 61.3. */
    public static final int LARGE_PADDING = 64;

    /** Free blocks round the small arena of the five herds, for the lanes and the herd areas. */
    public static final int LANES_PADDING = 128;

    /** The first walkable layer: the floor of the arenas is their layer 0. */
    private static final int FLOOR_Y = 1;

    private static final int WIDTH = 16;

    /** The corridor is open from the first x to the second; it lies in the rows 7 and 8. */
    private static final double CORRIDOR_START_X = 48.0;

    private static final int CORRIDOR_END_X = 188;

    /**
     * The end of the corridor that a scene makes 12 blocks longer. A file is longer than its rows
     * at 2.8 blocks: each band walks about 1.4 blocks behind the slots that its lead animal gives
     * it, and the last animals 2 to 4. So 50 animals in 5 bands need about 148 blocks.
     */
    private static final int LONG_CORRIDOR_END_X = 200;

    /** The two free rows of the corridor, and the height of its walls. */
    private static final int CORRIDOR_NORTH_ROW = 7;

    private static final int CORRIDOR_SOUTH_ROW = 8;
    private static final int CORRIDOR_WALL_HEIGHT = 5;

    /** Three blocks before the end of the ground: a leader arrives within 3 blocks. */
    private static final Vec3 STRIP_GOAL = new Vec3(474.5, FLOOR_Y, 8.5);

    /**
     * The north-west cell of a starting grid. Its rows lie even round the middle of the 16 blocks
     * of width.
     */
    private static final BlockPos START = new BlockPos(3, FLOOR_Y, 2);

    /**
     * Blocks between two neighbours at the start. Two trunks in line touch at 1.63 blocks from
     * middle to middle, and the least gap is 1.0 more. The baseline of the old herd code was
     * measured with 2.4.
     */
    private static final double START_STEP = 3.0;

    private static final int START_ROWS = 5;

    /** 100 animals at 3.0 blocks would reach into the corridor, so they stand a little closer. */
    private static final BlockPos LARGE_START = new BlockPos(1, FLOOR_Y, 1);

    private static final double LARGE_START_STEP = 2.7;
    private static final int LARGE_START_ROWS = 6;

    /** The crowded start: 10 x 10 animals half a block apart, on 5 x 5 blocks. */
    private static final BlockPos CROWDED_START = new BlockPos(20, FLOOR_Y, 5);

    private static final int CROWDED_COLUMNS = 10;
    private static final double CROWDED_STEP = 0.5;

    /**
     * So many of the 100 must be in the corridor at one time. Their column is 277 blocks long, and
     * the corridor holds 51 of them.
     */
    private static final int COLUMN_OF_ONE_HUNDRED = 45;

    private static final int LANE_LENGTH = 120;
    private static final int LANE_WALL_HEIGHT = 5;
    private static final int LANE_WEST_X = -48;

    /**
     * The first row of each lane. The lanes lie beside the small arena, which fills the rows 0 to
     * 23, and 28 blocks apart: farther than an animal looks for a herd.
     */
    private static final List<Integer> LANE_NORTH_ROWS = List.of(-106, -62, -18, 26, 70);

    private static final int LANE_HERD = 20;

    /**
     * The day time at the start of a scene and of its journey. The longest run ends 9,800 ticks
     * later, before sunset at 12,000.
     */
    private static final long MORNING = 1000L;

    private static final int FILL_NEEDS_EVERY_TICKS = 100;

    /**
     * The aggression gene of the animal that leads, in percent; the others have 0. The strongest is
     * then the front animal, and it does not have to walk through its herd.
     */
    private static final double LEADER_AGGRESSION = 50.0;

    /** A member that got no farther than this from its start stood for the whole journey. */
    private static final double STOOD_BLOCKS = 1.0;

    /** The leader is at the goal; it stops up to 3 blocks before it. */
    private static final double AT_GOAL_BLOCKS = 6.0;

    /**
     * Two members in the corridor walk side by side when they are closer than this along it. In one
     * lane the hard minimum keeps them at least 1.2 blocks apart along a corridor 2 wide.
     */
    private static final double SIDE_BY_SIDE_BLOCKS = 1.0;

    private static final double SLOT_REACHED_BLOCKS = 1.0;

    /** The single-file column of a herd takes this many blocks per follower. */
    private static final double COLUMN_PITCH = 2.8;

    private static final int OLDEST_HEADING_TICKS = 3;

    /** The searches of one level per tick: {@code ai.path_budget_per_tick} of these scenes. */
    private static final int LEVEL_SEARCHES_PER_TICK = 4;

    /** The fallback paths of the followers of one herd per tick. */
    private static final int HERD_FALLBACKS_PER_TICK = 2;

    private static final long NEVER = -1L;

    private HerdScaleGameTests() {
        throw new AssertionError("no instances");
    }

    /** The smallest herd: 12 animals walk the strip in one column and graze after it. */
    public static void aHerdOfTwelveWalksTheStrip(GameTestHelper helper) {
        walkTheStrip(helper, "12 on the strip", startGrid(12), 12, CORRIDOR_END_X);
    }

    /** Load A: 20 animals walk the strip in one column and graze after it. */
    public static void aHerdOfTwentyWalksTheStrip(GameTestHelper helper) {
        walkTheStrip(helper, "20 on the strip", startGrid(20), 20, CORRIDOR_END_X);
    }

    /** 50 animals: their whole column is inside the longer corridor at one time. */
    public static void aHerdOfFiftyWalksTheStrip(GameTestHelper helper) {
        lengthenCorridor(helper);
        walkTheStrip(helper, "50 on the strip", startGrid(50), 50, LONG_CORRIDOR_END_X);
    }

    /**
     * 100 animals: their column is 277 blocks long, so it is never inside the corridor at one time.
     * The run proves one lane with at least 45 members in it, and a trail that holds the herd.
     */
    public static void aHerdOfOneHundredWalksTheStrip(GameTestHelper helper) {
        List<Vec3> places = grid(LARGE_START, LARGE_START_ROWS, 100, LARGE_START_STEP);
        walkTheStrip(helper, "100 on the strip", places, COLUMN_OF_ONE_HUNDRED, CORRIDOR_END_X);
    }

    /**
     * 100 animals that start on 5 x 5 blocks and walk through the longer corridor. Its environment
     * must set the game rule {@code max_entity_cramming} to 0, else vanilla hurts animals that
     * stand in such a crowd.
     */
    public static void aCrowdedStartOfOneHundredWalksTheStrip(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        helper.assertTrue(
                helper.getLevel().getGameRules().get(GameRules.MAX_ENTITY_CRAMMING) == 0,
                "the environment of this test must set max_entity_cramming to 0");
        List<Vec3> places = HerdScenes.grid(CROWDED_START, CROWDED_COLUMNS, 100, CROWDED_STEP);
        lengthenCorridor(helper);
        walkTheStrip(
                helper,
                "100 from a crowded start",
                places,
                COLUMN_OF_ONE_HUNDRED,
                LONG_CORRIDOR_END_X);
    }

    /**
     * Load B: five herds of 20 walk at the same time, each on flat ground of 120 x 16 blocks of its
     * own, with no corridor. The ground lies round a small arena, inside the padding {@link
     * #LANES_PADDING} of the entry.
     */
    public static void fiveHerdsOfTwentyWalkInOpenGround(GameTestHelper helper) {
        HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), LANE_HERD);
        List<HerdRun> herds = new ArrayList<>();
        for (int northRow : LANE_NORTH_ROWS) {
            buildLane(helper, northRow);
            BlockPos start = START.offset(LANE_WEST_X, 0, northRow);
            Vec3 goal =
                    new Vec3(LANE_WEST_X + LANE_LENGTH - 3.5, FLOOR_Y, northRow + WIDTH / 2 + 0.5);
            herds.add(
                    new HerdRun(
                            helper,
                            grid(start, START_ROWS, LANE_HERD, START_STEP),
                            goal,
                            0,
                            CORRIDOR_END_X));
        }
        new Scene(helper, "5 x 20 in open ground", herds, LANE_JOURNEY_TICKS).run();
    }

    private static void walkTheStrip(
            GameTestHelper helper,
            String name,
            List<Vec3> places,
            int columnSize,
            int corridorEnd) {
        HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), places.size());
        HerdGameTests.removeLeftoverDinosaurs(helper);
        HerdRun herd = new HerdRun(helper, places, STRIP_GOAL, columnSize, corridorEnd);
        new Scene(helper, name, List.of(herd), STRIP_JOURNEY_TICKS).run();
    }

    /** Builds more wall right behind the corridor, with the same two free rows. */
    private static void lengthenCorridor(GameTestHelper helper) {
        BlockPos first = new BlockPos(CORRIDOR_END_X, FLOOR_Y, 0);
        BlockPos last =
                new BlockPos(
                        LONG_CORRIDOR_END_X - 1, FLOOR_Y + CORRIDOR_WALL_HEIGHT - 1, WIDTH - 1);
        for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
            if (pos.getZ() != CORRIDOR_NORTH_ROW && pos.getZ() != CORRIDOR_SOUTH_ROW) {
                helper.setBlock(pos, Blocks.STONE);
            }
        }
    }

    private static List<Vec3> startGrid(int count) {
        return grid(START, START_ROWS, count, START_STEP);
    }

    private static List<Vec3> grid(BlockPos first, int rows, int count, double step) {
        return HerdScenes.grid(first, Math.ceilDiv(count, rows), count, step);
    }

    /** Builds one lane with a wall round it, and keeps its chunks ticking until the batch ends. */
    private static void buildLane(GameTestHelper helper, int northRow) {
        BlockPos first = new BlockPos(LANE_WEST_X - 1, FLOOR_Y - 1, northRow - 1);
        BlockPos last = new BlockPos(LANE_WEST_X + LANE_LENGTH, FLOOR_Y - 1, northRow + WIDTH);
        for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
            boolean edge =
                    pos.getX() == first.getX()
                            || pos.getX() == last.getX()
                            || pos.getZ() == first.getZ()
                            || pos.getZ() == last.getZ();
            Block ground = edge ? Blocks.BARRIER : Blocks.GRASS_BLOCK;
            helper.setBlock(pos, ground);
            for (int y = 1; edge && y <= LANE_WALL_HEIGHT; y++) {
                helper.setBlock(pos.above(y), Blocks.BARRIER);
            }
        }
        // The runner lets go of every forced chunk when the batch ends.
        BoundingBox.fromCorners(helper.absolutePos(first), helper.absolutePos(last))
                .intersectingChunks()
                .forEach(chunk -> helper.getLevel().setChunkForced(chunk.x(), chunk.z(), true));
    }

    /** One run: it waits for the herds, starts their journeys in one tick and measures. */
    private static final class Scene {
        private final GameTestHelper helper;
        private final String name;
        private final List<HerdRun> herds;
        private final List<Dinosaur> animals = new ArrayList<>();
        private final int journeyTicks;
        private long ticks;
        private long startedAt = NEVER;
        private @Nullable HerdCounterLog counters;
        private @Nullable ChunkLoadWatch chunkLoads;

        /** The scene has passed or failed: a test runs its steps once more after a failed one. */
        private boolean over;

        private Scene(GameTestHelper helper, String name, List<HerdRun> herds, int journeyTicks) {
            this.helper = helper;
            this.name = name;
            this.herds = List.copyOf(herds);
            this.journeyTicks = journeyTicks;
            for (HerdRun herd : this.herds) {
                this.animals.addAll(herd.animals);
            }
        }

        private void run() {
            this.helper.setTime(MORNING);
            this.chunkLoads = ChunkLoadWatch.arm(this.helper);
            TestCleanup.atEnd(this.helper, this::stopCounting);
            this.helper.onEachTick(this::tickOrStop);
        }

        /** A failed step ends the test, so it must let go of the counters first. */
        private void tickOrStop() {
            if (this.over) {
                return;
            }
            try {
                this.tick();
            } catch (RuntimeException e) {
                this.over = true;
                this.stopCounting();
                throw e;
            }
        }

        private void stopCounting() {
            if (this.counters != null) {
                this.counters.close();
            }
        }

        private void tick() {
            if (++this.ticks % FILL_NEEDS_EVERY_TICKS == 0) {
                this.animals.forEach(Scene::fillNeeds);
            }
            HerdCounterLog log = this.counters;
            if (log == null) {
                this.startWhenHerdsStand();
                return;
            }
            long since = this.ticks - this.startedAt;
            this.herds.forEach(herd -> herd.measure(since));
            int ticked = log.endTick(this.helper.getLevel().getGameTime(), this.phase());
            this.assertNobodyIsLost(ticked);
            boolean grazed = true;
            for (HerdRun herd : this.herds) {
                grazed &= herd.journeyEnd != NEVER && since - herd.journeyEnd >= GRAZE_TICKS;
            }
            // The time limit counts for the journey; a herd that arrived late still grazes.
            boolean late =
                    since >= this.journeyTicks && this.phase() != HerdCounterLog.Phase.GRAZING;
            if (grazed || late) {
                this.finish(log);
            }
        }

        /** Each number counts for the whole herd, so the run ends when it loses an animal. */
        private void assertNobodyIsLost(int ticked) {
            this.helper.assertTrue(
                    ticked == this.animals.size(),
                    "only " + ticked + " of " + this.animals.size() + " animals still tick");
            for (HerdRun run : this.herds) {
                this.helper.assertTrue(
                        run.herd.size() == run.animals.size(),
                        "a herd of " + run.animals.size() + " has " + run.herd.size() + " members");
            }
        }

        private void startWhenHerdsStand() {
            for (HerdRun herd : this.herds) {
                if (!herd.isOneHerd()) {
                    if (this.ticks > FORM_TICKS) {
                        this.helper.fail(
                                herd.animals.size()
                                        + " animals did not become one herd in "
                                        + FORM_TICKS
                                        + " ticks");
                    }
                    return;
                }
            }
            // Before the counters start: it measures the ground of each herd at once.
            this.herds.forEach(herd -> JourneyScenes.openGround(herd.leader));
            this.helper.setTime(MORNING);
            this.animals.forEach(Scene::fillNeeds);
            this.startedAt = this.ticks;
            this.counters = HerdCounterLog.start(this.animals);
            for (int i = 0; i < this.herds.size(); i++) {
                this.herds.get(i).startJourney(this.name + ", herd " + (i + 1));
            }
        }

        /** The bars stay full, so that nobody lies down or leaves the herd on the way. */
        private static void fillNeeds(Dinosaur animal) {
            DinoNeedsUtils.setCurrentHunger(animal, DinoNeedsUtils.getMaxHunger(animal));
            DinoNeedsUtils.setCurrentThirst(animal, DinoNeedsUtils.getMaxThirst(animal));
            DinoNeedsUtils.setCurrentStamina(animal, DinoNeedsUtils.getMaxStamina(animal));
        }

        /** The phase of all herds together: they graze when the last journey is over. */
        private HerdCounterLog.Phase phase() {
            HerdCounterLog.Phase phase = HerdCounterLog.Phase.GRAZING;
            for (HerdRun herd : this.herds) {
                if (herd.journeyEnd == NEVER) {
                    if (herd.isInCorridor()) {
                        return HerdCounterLog.Phase.CORRIDOR;
                    }
                    phase = HerdCounterLog.Phase.JOURNEY;
                }
            }
            return phase;
        }

        private void finish(HerdCounterLog log) {
            log.close();
            log.write(this.name);
            HerdRun.writeHeader();
            for (HerdRun herd : this.herds) {
                herd.write(this.name);
            }
            this.herds.forEach(HerdRun::assertAtGoal);
            this.herds.forEach(HerdRun::assertMeasured);
            List<String> silent = log.silentReadPoints();
            this.helper.assertTrue(
                    silent.isEmpty(), "these counters gave no number in the whole run: " + silent);
            // Only now, so that a chunk load does not cost the numbers of the run.
            this.chunkLoads.assertNoLoads();
            this.judge(log);
            // The lanes lie outside the arena, which is all that vanilla clears.
            this.animals.forEach(Dinosaur::discard);
            this.over = true;
            this.helper.succeed();
        }

        private void judge(HerdCounterLog log) {
            List<UUID> all = new ArrayList<>();
            for (HerdRun herd : this.herds) {
                herd.judge();
                List<UUID> followers = herd.followerIds();
                int fallbacks = log.mostSearchesInOneTick(followers);
                this.helper.assertTrue(
                        fallbacks <= HERD_FALLBACKS_PER_TICK,
                        fallbacks + " followers of one herd searched a path in one tick");
                all.addAll(followers);
                all.add(herd.leaderId());
            }
            int searches = log.mostSearchesInOneTick(all);
            this.helper.assertTrue(
                    searches <= LEVEL_SEARCHES_PER_TICK,
                    searches + " path searches ran in one tick");
            this.helper.assertTrue(
                    log.oldestHeading() <= OLDEST_HEADING_TICKS,
                    "a member steered by a heading that was " + log.oldestHeading() + " ticks old");
        }
    }

    /** One herd of a scene, and what the scene measures on it from the start of its journey. */
    private static final class HerdRun {
        private final GameTestHelper helper;
        private final List<Dinosaur> animals;

        /** The front animal in the middle: the strongest, so it leads. */
        private final Dinosaur leader;

        private final Vec3 goal;

        /** The members that must be inside the corridor at one time; 0 on ground with none. */
        private final int columnSize;

        /** The first x behind the corridor. */
        private final int corridorEnd;

        private final Vec3[] starts;
        private final double[] farthest;
        private final boolean[] crossed;
        private @Nullable DinoGroup herd;
        private @Nullable MoveMetrics metrics;

        /** Ticks since the start of the journey, or {@link #NEVER}. */
        private long firstInside = NEVER;

        private long columnFormed = NEVER;
        private long lastCrossing = NEVER;
        private long journeyEnd = NEVER;

        /** Since then all stand at their slots; {@link #NEVER} again when one leaves its slot. */
        private long slotsRestored = NEVER;

        /** The most members inside the corridor in one tick, in any way. */
        private int mostInside;

        /** The same, of the members in one lane, in the ticks with nobody side by side. */
        private int mostInOneLane;

        /** The same, of the members that may walk through their mates. */
        private int mostThroughMates;

        private int ticksSideBySide;

        /** The same, with the members on fallback paths: a number for the table, no line. */
        private int ticksWithAnyBeside;

        /** How far the leader is from the goal, until the journey ends. */
        private double leftToGoal;

        private boolean isAtGoal;

        /** The members that are not at their slots, by entity id, with their distance in blocks. */
        private final Map<Integer, Double> lateMembers = new TreeMap<>();

        /** Ticks in which the herd travels again in its graze phase. */
        private int ticksTravelledAgain;

        /** Of the last tick in which the herd travels. */
        private double farthestFromSlot;

        private int withoutSlot;

        private HerdRun(
                GameTestHelper helper,
                List<Vec3> places,
                Vec3 goal,
                int columnSize,
                int corridorEnd) {
            this.corridorEnd = corridorEnd;
            this.helper = helper;
            this.goal = goal;
            this.columnSize = columnSize;
            int front = frontIndex(places, goal.z);
            this.animals = new ArrayList<>(places.size());
            for (int i = 0; i < places.size(); i++) {
                double aggression = i == front ? LEADER_AGGRESSION : 0.0;
                this.animals.add(
                        HerdGameTests.hatch(
                                helper, EntityInit.GALLIMIMUS.get(), places.get(i), aggression));
            }
            this.leader = this.animals.get(front);
            this.starts = new Vec3[places.size()];
            this.farthest = new double[places.size()];
            this.crossed = new boolean[places.size()];
        }

        /** The place farthest ahead along x; of several, the one nearest to the middle row. */
        private static int frontIndex(List<Vec3> places, double middleZ) {
            int front = 0;
            for (int i = 1; i < places.size(); i++) {
                int ahead = Double.compare(places.get(i).x, places.get(front).x);
                double fromMiddle = Math.abs(places.get(i).z - middleZ);
                if (ahead > 0
                        || ahead == 0 && fromMiddle < Math.abs(places.get(front).z - middleZ)) {
                    front = i;
                }
            }
            return front;
        }

        /** Whether all animals are one herd, led by the front animal. */
        private boolean isOneHerd() {
            this.herd = HerdScenes.herdOf(this.animals);
            return this.herd != null
                    && GroupManager.leaderOf(this.herd, this.helper.getLevel()) == this.leader;
        }

        private void startJourney(String name) {
            for (int i = 0; i < this.starts.length; i++) {
                this.starts[i] = this.animals.get(i).position();
            }
            this.metrics = MoveMetrics.start(name, this.animals);
            // The goal has a height, so the leader walks straight to it and not in legs.
            this.helper.assertTrue(
                    LeaderJourney.beginRoam(this.leader, this.helper.absoluteVec(this.goal)),
                    "the herd leader could not start a journey");
            // The journey runs on, and no other one starts after it: the next journey of the leader
            // is due by then. The pin must be on before the journey ends, because the leader's
            // brain ticks after the step that ends it, in the same tick. It stops the start of a
            // journey only: the graze moves, the spots and the herd area stay as they are.
            this.herd.pinGraze(true);
        }

        private void measure(long since) {
            this.metrics.tick();
            if (this.journeyEnd == NEVER) {
                this.leftToGoal =
                        horizontalDistance(
                                this.leader.position(), this.helper.absoluteVec(this.goal));
                if (this.leftToGoal <= AT_GOAL_BLOCKS) {
                    this.metrics.reachedGoal();
                    this.isAtGoal = true;
                }
            }
            if (this.columnSize > 0) {
                this.measureCorridor(since);
            }
            boolean travels = this.herd.state() == HerdState.TRAVEL;
            if (this.journeyEnd != NEVER) {
                this.ticksTravelledAgain += travels ? 1 : 0;
                return;
            }
            // Also in the first tick after the journey: the herd ends it when it finds all members
            // at their slots, and they have made one more step by then.
            this.measureSlots(since);
            if (!travels) {
                this.journeyEnd = since;
                return;
            }
            for (int i = 0; i < this.farthest.length; i++) {
                double blocks = horizontalDistance(this.animals.get(i).position(), this.starts[i]);
                this.farthest[i] = Math.max(this.farthest[i], blocks);
            }
        }

        private void measureCorridor(long since) {
            int inside = 0;
            int crossings = 0;
            double[] all = new double[this.animals.size()];
            double[] inLane = new double[this.animals.size()];
            int counted = 0;
            for (int i = 0; i < this.crossed.length; i++) {
                Dinosaur animal = this.animals.get(i);
                double x = this.helper.relativeVec(animal.position()).x;
                this.crossed[i] |= x >= this.corridorEnd;
                crossings += this.crossed[i] ? 1 : 0;
                if (x < CORRIDOR_START_X || x >= this.corridorEnd) {
                    continue;
                }
                all[inside++] = x;
                if (!passesThroughMates(animal)) {
                    inLane[counted++] = x;
                }
            }
            if (isOneLane(inLane, counted)) {
                this.mostInOneLane = Math.max(this.mostInOneLane, counted);
            } else {
                this.ticksSideBySide++;
            }
            this.ticksWithAnyBeside += isOneLane(all, inside) ? 0 : 1;
            // A member that only grazes into the corridor after the journey did not walk it.
            if (inside > 0 && this.firstInside == NEVER && this.journeyEnd == NEVER) {
                this.firstInside = since;
            }
            if (this.mostInOneLane >= this.columnSize && this.columnFormed == NEVER) {
                this.columnFormed = since;
            }
            if (crossings == this.crossed.length && this.lastCrossing == NEVER) {
                this.lastCrossing = since;
            }
            this.mostInside = Math.max(this.mostInside, inside);
            this.mostThroughMates = Math.max(this.mostThroughMates, inside - counted);
        }

        /**
         * A member on a fallback path, or just off it, may walk through its mates. It is in no lane
         * then, so it counts for no column.
         */
        private static boolean passesThroughMates(Dinosaur animal) {
            return animal.getMoveControl() instanceof HerdMoveControl control
                    && control.ghostExempt();
        }

        private static boolean isOneLane(double[] along, int count) {
            Arrays.sort(along, 0, count);
            for (int i = 1; i < count; i++) {
                if (along[i] - along[i - 1] < SIDE_BY_SIDE_BLOCKS) {
                    return false;
                }
            }
            return true;
        }

        private void measureSlots(long since) {
            this.farthestFromSlot = 0.0;
            this.withoutSlot = 0;
            this.lateMembers.clear();
            for (Dinosaur animal : this.animals) {
                if (animal == this.leader) {
                    continue;
                }
                double blocks = this.herd.blocksFromSlot(animal);
                if (Double.isNaN(blocks)) {
                    this.withoutSlot++;
                } else {
                    this.farthestFromSlot = Math.max(this.farthestFromSlot, blocks);
                    if (blocks > SLOT_REACHED_BLOCKS) {
                        this.lateMembers.put(animal.getId(), blocks);
                    }
                }
            }
            if (this.withoutSlot > 0 || this.farthestFromSlot > SLOT_REACHED_BLOCKS) {
                this.slotsRestored = NEVER;
            } else if (this.slotsRestored == NEVER) {
                this.slotsRestored = since;
            }
        }

        /** From the first member inside the corridor to the last member out of it. */
        private boolean isInCorridor() {
            return this.firstInside != NEVER && this.lastCrossing == NEVER;
        }

        private int countStood() {
            int stood = 0;
            for (double blocks : this.farthest) {
                stood += blocks < STOOD_BLOCKS ? 1 : 0;
            }
            return stood;
        }

        private int countCrossed() {
            int count = 0;
            for (boolean out : this.crossed) {
                count += out ? 1 : 0;
            }
            return count;
        }

        private UUID leaderId() {
            return this.leader.getUUID();
        }

        private List<UUID> followerIds() {
            List<UUID> ids = new ArrayList<>();
            for (Dinosaur animal : this.animals) {
                if (animal != this.leader) {
                    ids.add(animal.getUUID());
                }
            }
            return ids;
        }

        private static void writeHeader() {
            HerdCounterLog.writeLine(
                    "| Scene | Trail capacity | Crossed"
                            + " | Most inside the corridor: all, in one lane, on fallback paths"
                            + " | Ticks side by side: in the lane, with fallback paths | Stood"
                            + " | Column formed, tick"
                            + " | Last crossing, tick"
                            + " | Slots restored, tick | Journey end, tick"
                            + " | At the end: farthest from a slot, members without a slot |");
        }

        /** Writes the results as one row, and the move numbers. */
        private void write(String name) {
            boolean hasCorridor = this.columnSize > 0;
            HerdCounterLog.writeLine(
                    String.format(
                            Locale.ROOT,
                            "| %s | %d | %s | %s | %s | %d | %s | %s | %s | %s | %.2f, %d |",
                            name,
                            HerdCounters.trailCapacity(this.herd),
                            hasCorridor ? this.countCrossed() + " of " + this.animals.size() : "-",
                            hasCorridor ? this.mostInsideText() : "-",
                            hasCorridor
                                    ? this.ticksSideBySide + ", " + this.ticksWithAnyBeside
                                    : "-",
                            this.countStood(),
                            tickOf(this.columnFormed),
                            tickOf(this.lastCrossing),
                            tickOf(this.slotsRestored),
                            tickOf(this.journeyEnd),
                            this.farthestFromSlot,
                            this.withoutSlot));
            HerdCounterLog.writeLine(this.metrics.line());
        }

        private String mostInsideText() {
            return this.mostInside + ", " + this.mostInOneLane + ", " + this.mostThroughMates;
        }

        /** Fails when the run did not measure what its table says. */
        private void assertMeasured() {
            this.helper.assertTrue(
                    this.columnSize == 0 || this.firstInside != NEVER,
                    "no member reached the corridor on the journey, so the run measured no column");
            this.helper.assertTrue(
                    this.ticksTravelledAgain == 0,
                    "the herd travelled again for "
                            + this.ticksTravelledAgain
                            + " ticks of its graze phase");
        }

        private static String tickOf(long tick) {
            return tick == NEVER ? "never" : String.valueOf(tick);
        }

        private void assertAtGoal() {
            this.helper.assertTrue(
                    this.isAtGoal,
                    String.format(
                            Locale.ROOT,
                            "the leader gave up %.1f blocks before the goal",
                            this.leftToGoal));
        }

        private void judge() {
            if (this.columnSize > 0) {
                this.judgeCorridor();
            }
            int stood = this.countStood();
            this.helper.assertTrue(stood == 0, stood + " members stood for the whole journey");
            this.helper.assertTrue(this.journeyEnd != NEVER, "the journey did not end in time");
            this.helper.assertTrue(
                    this.slotsRestored != NEVER,
                    String.format(
                            Locale.ROOT,
                            "at the end of the journey a member stands %.2f blocks from its slot"
                                    + " and %d have none; the late ones: %s",
                            this.farthestFromSlot,
                            this.withoutSlot,
                            this.lateMembers));
        }

        private void judgeCorridor() {
            this.helper.assertTrue(
                    this.columnFormed != NEVER,
                    "the most members inside the corridor at one time (all, in one lane, on"
                            + " fallback paths): "
                            + this.mostInsideText()
                            + "; in one lane it must be "
                            + this.columnSize);
            this.helper.assertTrue(
                    this.ticksSideBySide == 0,
                    "members walked side by side in the corridor for "
                            + this.ticksSideBySide
                            + " ticks, and with the members on fallback paths for "
                            + this.ticksWithAnyBeside);
            double column = (this.animals.size() - 1) * COLUMN_PITCH;
            int capacity = HerdCounters.trailCapacity(this.herd);
            this.helper.assertTrue(
                    capacity >= column,
                    "the trail holds " + capacity + " points; the column needs " + column);
            this.helper.assertTrue(
                    this.lastCrossing != NEVER,
                    this.countCrossed()
                            + " of "
                            + this.animals.size()
                            + " members came out of the corridor");
        }

        private static double horizontalDistance(Vec3 a, Vec3 b) {
            return Math.hypot(a.x - b.x, a.z - b.z);
        }
    }
}
