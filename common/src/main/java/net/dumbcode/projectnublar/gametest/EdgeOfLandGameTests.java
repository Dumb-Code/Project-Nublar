package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdState;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of animals at the edge of the loaded land (F2.2): a herd looks, searches and walks
 * there, a herd grazes there, and a hunter looks for prey. No chunk loads because of it, and nobody
 * goes to graze where the land does not tick. Run one with {@code /test run projectnublar:<name>},
 * where the name is the method name in lower case.
 *
 * <p>Vanilla keeps the animals of an arena inside it, 32 blocks and more from the first land that
 * is not loaded. So the herd lives on the free ground south of a small arena, on chunks that the
 * test itself keeps ticking.
 */
public final class EdgeOfLandGameTests {
    /** The side of the land that ticks, in chunks: 80 blocks. */
    private static final int LAND_CHUNKS = 5;

    /** Free chunks between the arena and that land. */
    private static final int CHUNKS_FROM_ARENA = 2;

    /** Vanilla keeps so many more chunks loaded round land that ticks. */
    private static final int LOADED_BEYOND = 2;

    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    private static final int HERD = 12;
    private static final int START_COLUMNS = 4;
    private static final double START_STEP = 3;

    /** The first row of the herd, in blocks from the north side of the land. */
    private static final int START_BLOCKS = 12;

    /** The first journey goes this near to the last row that ticks. */
    private static final int GOAL_BLOCKS = 3;

    /**
     * A leader arrives within 3 blocks of its goal. From there a path search reads the land 51
     * blocks round it, its follow range of 35 and 16 more: past the 32 blocks that are loaded.
     */
    private static final double AT_EDGE_BLOCKS = 7;

    private static final int WALK_TICKS = 2_400;

    /** Each later journey goes along the edge, to a place so far east or west of the first goal. */
    private static final int ASIDE_BLOCKS = 15;

    /** The least in that time: one journey to the edge and one along it; 3 or 4 are usual. */
    private static final int LEAST_JOURNEYS = 2;

    private static final double LEAST_WAY = 75;

    /** The least of each other member: it goes to the edge with its leader. */
    private static final double LEAST_WAY_OF_MEMBER = 25;

    /** No walk is so fast, in blocks per tick: a longer step is no walk and counts for nothing. */
    private static final double LONGEST_STEP = 1;

    private static final double LEADER_AGGRESSION = 50;

    /** The pace of a leader on its journey. A lone animal walks to the edge with it. */
    private static final double JOURNEY_PACE = 0.8;

    /** So near to its goal a leader arrives, in blocks. */
    private static final double ARRIVE_BLOCKS = 3;

    /** A herd settles for so long at its goal before its journey is over. */
    private static final int SETTLE_TICKS = 100;

    /** From the first row of the herd to the last one, where the leader stands. */
    private static final int HERD_ROWS_BLOCKS = 6;

    /** So many animals have a spot when a grazing herd has settled at the edge. */
    private static final int LEAST_SPOTS = 6;

    private static final int LEADER_PICKS = 200;

    /** An animal comes to its spot on a curve, the widest one with this radius. */
    private static final double CURVE_BLOCKS = 3.1;

    /** A leader makes its graze moves up to 8 blocks far. */
    private static final double GRAZE_MOVE_BLOCKS = 8;

    /** The reach of a hunter that looks for prey, as in the brain of a dinosaur. */
    private static final int HUNT_BLOCKS = 40;

    /** Its reach where not all of that is loaded: 32 blocks are, and a look reads one beside. */
    private static final int HUNT_BLOCKS_AT_EDGE = 31;

    /**
     * The farthest of {@value #HUNT_LOOKS} looks where all land is loaded goes at least so far: a
     * look goes to any place within {@link #HUNT_BLOCKS}, so nearly one in five goes farther.
     */
    private static final int FARTHEST_LOOK = 36;

    private static final int HUNT_LOOKS = 100;

    /** The speed of an animal after a hard push, in blocks per tick. */
    private static final double PUSH_BLOCKS = 2;

    private EdgeOfLandGameTests() {
        throw new AssertionError("No EdgeOfLandGameTests instances");
    }

    /**
     * The herd walks to the last blocks that tick, and then to and fro along them. The next journey
     * begins as soon as one is over: a leader that grazes there can walk on to land that does not
     * tick, and then vanilla holds it still.
     */
    public static void aHerdThatWalksToTheEdgeOfTheLandLoadsNoChunk(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Land land = new Land(helper);
        long[] startedAt = new long[1];
        ChunkLoadWatch[] watch = new ChunkLoadWatch[1];
        helper.startSequence()
                .thenWaitUntil(land::assertTicks)
                .thenExecute(() -> land.spawnHerd(land.first.getMinBlockZ() + START_BLOCKS))
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, land::formHerd)
                .thenExecute(() -> {
                    watch[0] = ChunkLoadWatch.guard(helper);
                    land.walkToEdge();
                    startedAt[0] = helper.getTick();
                })
                .thenExecuteFor(WALK_TICKS, land::keepWalking)
                .thenExecute(() -> {
                    land.assertWalkedAtTheEdge();
                    watch[0].assertNoLoads();
                    helper.assertValueEqual(
                            watch[0].otherLoads(),
                            List.of(),
                            "the chunks that something else loaded");
                    land.end();
                })
                .thenSucceed();
    }

    /**
     * One animal goes the way of a herd leader: to the last blocks that tick, and then to and fro
     * along them. A search does not reach from the start to the edge, so it plans on where a path
     * ends too early.
     */
    public static void aGallimimusThatWalksToTheEdgeOfTheLandLoadsNoChunk(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Land land = new Land(helper);
        ChunkLoadWatch[] watch = new ChunkLoadWatch[1];
        helper.startSequence()
                .thenWaitUntil(land::assertTicks)
                .thenExecute(() ->
                        land.spawnWalker(
                                land.first.getMinBlockZ() + START_BLOCKS + HERD_ROWS_BLOCKS))
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> watch[0] = ChunkLoadWatch.guard(helper))
                .thenExecuteFor(WALK_TICKS, land::keepWalkingAlone)
                .thenExecute(() -> {
                    land.assertWalkedAtTheEdge();
                    watch[0].assertNoLoads();
                    helper.assertValueEqual(
                            watch[0].otherLoads(),
                            List.of(),
                            "the chunks that something else loaded");
                    land.end();
                })
                .thenSucceed();
    }

    /**
     * The leader stands 3 blocks before the last row that ticks, so half of the herd area lies
     * behind the edge, on ground where each of them could stand. An animal that goes there gets no
     * more ticks, and with its leader the whole herd would stop its journeys. No spot lies close to
     * the edge either: an animal walks its turns, and a curve led a leader over the edge.
     */
    public static void aHerdThatGrazesAtTheEdgeOfTheLandPicksNoSpotThatDoesNotTick(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Land land = new Land(helper);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    land.assertTicks();
                    land.assertNothingTicksBehind();
                })
                .thenExecute(() -> land.spawnHerd(land.endZ - GOAL_BLOCKS - HERD_ROWS_BLOCKS))
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, land::formHerd)
                .thenExecute(() -> {
                    ChunkLoadWatch.guard(helper);
                    land.group().pinGraze(true);
                    helper.onEachTick(land::assertSpotsTick);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                LeaderJourney.grazeMoveOf(land.leader()) != null,
                                "the leader has no herd area yet"))
                .thenExecute(land::assertLeaderPicksTick)
                .thenWaitUntil(land::assertHasSpots)
                .thenExecute(() -> {
                    land.assertNothingTicksBehind();
                    land.end();
                })
                .thenSucceed();
    }

    /**
     * The leader of a journey comes to stand on land that is loaded but does not tick, as when the
     * player walks away from it. Vanilla holds it still, and its herd ticks on. Another member
     * takes the lead, and the herd grazes. The old leader is still one of them.
     */
    public static void aHerdWhoseLeaderStopsOnLandThatDoesNotTickGetsANewLeader(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Land land = new Land(helper);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    land.assertTicks();
                    land.assertNothingTicksBehind();
                })
                .thenExecute(() -> land.spawnHerd(land.endZ - GOAL_BLOCKS - HERD_ROWS_BLOCKS))
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, land::formHerd)
                .thenExecute(land::walkToEdge)
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, land::putLeaderBehindTheEdge)
                .thenWaitUntil(land::assertHasLeaderThatTicks)
                .thenExecute(() -> {
                    helper.assertTrue(
                            land.group().state() == HerdState.GRAZE,
                            "the journey of the old leader goes on");
                    land.end();
                })
                .thenSucceed();
    }

    /**
     * It looks up to 40 blocks far, and vanilla reads a block at each place that it tries. Near
     * land that is not loaded it looks less far, and elsewhere as far as ever.
     */
    public static void aHunterAtTheEdgeOfTheLandLoadsNoChunk(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Land land = new Land(helper);
        Dinosaur[] hunters = new Dinosaur[2];
        helper.startSequence()
                .thenWaitUntil(land::assertTicks)
                .thenExecute(() -> {
                    hunters[0] = land.spawnHunter(land.endZ - 1);
                    hunters[1] = land.spawnHunter(land.endZ - 8 * LAND_CHUNKS);
                })
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            land.assertEnds();
                            ChunkLoadWatch watch = ChunkLoadWatch.guard(helper);
                            int atEdge = land.farthestLook(hunters[0]);
                            int inTheMiddle = land.farthestLook(hunters[1]);
                            watch.assertNoLoads();
                            helper.assertTrue(
                                    atEdge > HUNT_BLOCKS_AT_EDGE / 2
                                            && atEdge <= HUNT_BLOCKS_AT_EDGE,
                                    "at the edge it looks " + atEdge + " blocks far");
                            helper.assertTrue(
                                    inTheMiddle > FARTHEST_LOOK && inTheMiddle <= HUNT_BLOCKS,
                                    "in the middle it looks " + inTheMiddle + " blocks far");
                            hunters[0].discard();
                            hunters[1].discard();
                            land.end();
                        })
                .thenSucceed();
    }

    /**
     * Something throws a Brachiosaurus sideways while it looks out over the land that is not
     * loaded. It asks how far it rolls on: from such a speed farther than the land is loaded.
     */
    public static void aHardPushAtTheEdgeOfTheLandLoadsNoChunk(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Land land = new Land(helper);
        Dinosaur[] animal = new Dinosaur[1];
        helper.startSequence()
                .thenWaitUntil(land::assertTicks)
                .thenExecute(() ->
                        animal[0] = land.spawnAlone(EntityInit.BRACHIOSAURUS.get(), land.endZ - 2))
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            land.assertEnds();
                            ChunkLoadWatch watch = ChunkLoadWatch.guard(helper);
                            animal[0].setYRot(0);
                            animal[0].setDeltaMovement(PUSH_BLOCKS, 0, 0);
                            animal[0].rollsOffLand();
                            watch.assertNoLoads();
                            animal[0].discard();
                            land.end();
                        })
                .thenSucceed();
    }

    /**
     * The path of a Brachiosaurus ends at the last block that is loaded, and the middle of its body
     * would stand behind it there. Then its herd may only take lower steps, so each step of the
     * path is measured again.
     */
    public static void aLowerStepLimitForAPathToTheEdgeOfTheLandLoadsNoChunk(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Land land = new Land(helper);
        Dinosaur[] animal = new Dinosaur[1];
        helper.startSequence()
                .thenWaitUntil(land::assertTicks)
                .thenExecute(() ->
                        animal[0] = land.spawnAlone(EntityInit.BRACHIOSAURUS.get(), land.endZ - 2))
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            land.assertEnds();
                            Path path = land.pathToLastLoaded(animal[0]);
                            ChunkLoadWatch watch = ChunkLoadWatch.guard(helper);
                            animal[0].getNavigation().moveTo(path, 1);
                            SearchControl.of(animal[0])
                                    .setJourneyLimits(path.getTarget(), 0, 0.5, true);
                            watch.assertNoLoads();
                            animal[0].discard();
                            land.end();
                        })
                .thenSucceed();
    }

    /** The land and its animals: a herd, or one alone. */
    private static final class Land {
        private final GameTestHelper helper;
        private final ServerLevel level;
        private final ChunkPos first;
        private final List<Dinosaur> herd = new ArrayList<>();

        /** The first row south of the land, in the world. */
        private final int endZ;

        /** The middle of the land, in the world: the first goal lies there, at the edge. */
        private final int goalX;

        private final Map<Dinosaur, Way> ways = new HashMap<>();
        private double nearestToEdge = Double.MAX_VALUE;

        /** Where the lone animal goes, and for how long it has stood there. */
        private @Nullable Vec3 goal;

        private int settledTicks;
        private int journeys;

        Land(GameTestHelper helper) {
            this.helper = helper;
            this.level = helper.getLevel();
            BlockPos farthest = BlockPos.containing(helper.getBounds().getMaxPosition());
            ChunkPos corner = ChunkPos.containing(farthest);
            this.first = new ChunkPos(corner.x(), corner.z() + 1 + CHUNKS_FROM_ARENA);
            this.endZ = this.first.getMinBlockZ() + 16 * LAND_CHUNKS;
            this.goalX = this.first.getMinBlockX() + 8 * LAND_CHUNKS;
            this.force(true);
            // The land beyond must be there too, now and not at some later tick: how many ticks a
            // load in the background takes hangs on the machine.
            for (ChunkPos chunk : this.chunksWithin(LOADED_BEYOND)) {
                this.level.getChunk(chunk.x(), chunk.z());
            }
        }

        /** The chunks of the land and so many more on each side. */
        private List<ChunkPos> chunksWithin(int beyond) {
            List<ChunkPos> chunks = new ArrayList<>();
            for (int x = -beyond; x < LAND_CHUNKS + beyond; x++) {
                for (int z = -beyond; z < LAND_CHUNKS + beyond; z++) {
                    chunks.add(new ChunkPos(this.first.x() + x, this.first.z() + z));
                }
            }
            return chunks;
        }

        /** The runner of the tests lets go of every forced chunk when the batch ends, too. */
        private void force(boolean isForced) {
            for (ChunkPos chunk : this.chunksWithin(0)) {
                this.level.setChunkForced(chunk.x(), chunk.z(), isForced);
            }
        }

        /** A chunk ticks some ticks after it was forced. */
        void assertTicks() {
            for (ChunkPos chunk : this.chunksWithin(0)) {
                this.helper.assertTrue(
                        this.level.isPositionEntityTicking(chunk.getMiddleBlockPosition(FLOOR_Y)),
                        "the land does not tick yet");
            }
        }

        /** The land beside a chunk that is forced is loaded and does not tick its animals. */
        void assertNothingTicksBehind() {
            for (int x = 0; x < LAND_CHUNKS; x++) {
                ChunkPos chunk = new ChunkPos(this.first.x() + x, this.first.z() + LAND_CHUNKS);
                this.helper.assertFalse(
                        this.level.isPositionEntityTicking(chunk.getMiddleBlockPosition(FLOOR_Y)),
                        "the land behind the edge ticks, at the chunk " + chunk);
            }
        }

        /** Spawns the herd in rows; the first one is this row of the world. */
        void spawnHerd(int z) {
            int x = this.goalX - 5;
            Vec3 corner = this.onGround(x, z);
            for (Vec3 place :
                    HerdScenes.grid(BlockPos.containing(corner), START_COLUMNS, HERD, START_STEP)) {
                // The last one stands farthest south, so it does not walk through its herd.
                boolean isLeader = this.herd.size() == HERD - 1;
                this.herd.add(
                        HerdGameTests.hatch(
                                this.helper,
                                EntityInit.GALLIMIMUS.get(),
                                this.helper.relativeVec(place),
                                isLeader ? LEADER_AGGRESSION : 0));
            }
        }

        /** Spawns an adult Velociraptor that does nothing by itself, on a row of the world. */
        Dinosaur spawnHunter(int z) {
            return this.spawnAlone(EntityInit.VELOCIRAPTOR.get(), z);
        }

        /** Spawns an adult that does nothing by itself, on a row of the world. */
        Dinosaur spawnAlone(EntityType<? extends Dinosaur> type, int z) {
            Vec3 place = this.helper.relativeVec(this.onGround(this.goalX, z));
            Dinosaur animal = WalkScenes.hatch(this.helper, type, place);
            animal.removeFreeWill();
            return animal;
        }

        /** Spawns the one animal that walks, a Gallimimus, on a row of the world. */
        void spawnWalker(int z) {
            this.herd.add(this.spawnAlone(EntityInit.GALLIMIMUS.get(), z));
        }

        /** Returns a path over the last three rows south of an animal that are loaded. */
        Path pathToLastLoaded(Dinosaur animal) {
            List<Node> places = new ArrayList<>();
            int lastZ = this.endZ + 16 * LOADED_BEYOND - 1;
            for (int z = lastZ - 2; z <= lastZ; z++) {
                places.add(new Node(this.goalX, animal.getBlockY(), z));
            }
            return new Path(places, places.getLast().asBlockPos(), true);
        }

        /**
         * Lets a hunter look for prey {@value #HUNT_LOOKS} times.
         *
         * @return how far the farthest place lies to which it would go, along one axis
         */
        int farthestLook(Dinosaur hunter) {
            BlockPos here = hunter.blockPosition();
            int farthest = 0;
            for (int i = 0; i < HUNT_LOOKS; i++) {
                BrainUtil.clearMemory(hunter, MemoryModuleType.WALK_TARGET);
                BrainUtil.setMemory(hunter, MemoryModuleTypeInit.HUNTING.get(), true);
                boolean isStarted =
                        Dinosaur.lookForPrey()
                                .tryStart(this.level, hunter, this.level.getGameTime());
                this.helper.assertTrue(isStarted, "it does not look for prey");
                WalkTarget walk = BrainUtil.getMemory(hunter, MemoryModuleType.WALK_TARGET);
                if (walk != null) {
                    BlockPos way = walk.getTarget().currentBlockPosition().subtract(here);
                    int blocks = Math.max(Math.abs(way.getX()), Math.abs(way.getZ()));
                    farthest = Math.max(farthest, blocks);
                }
            }
            return farthest;
        }

        private Vec3 onGround(int x, int z) {
            int y = this.level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            return new Vec3(x + 0.5, y, z + 0.5);
        }

        void formHerd() {
            for (int round = 0; round < 4 && HerdScenes.herdOf(this.herd) == null; round++) {
                for (Dinosaur animal : this.herd) {
                    new JoinGroup<Dinosaur>()
                            .tryStart(this.level, animal, this.level.getGameTime());
                }
            }
            HerdScenes.assertOneHerd(this.helper, this.herd);
            this.helper.assertTrue(this.leader().isGroupLeader(), "another animal leads");
        }

        private Dinosaur leader() {
            return this.herd.getLast();
        }

        private DinoGroup group() {
            HerdScenes.assertOneHerd(this.helper, this.herd);
            return HerdScenes.herdOf(this.herd);
        }

        /** Each spot that an animal of the herd has now lies well inside the land that ticks. */
        void assertSpotsTick() {
            for (Dinosaur animal : this.herd) {
                double x = this.spotX(animal);
                if (!Double.isNaN(x)) {
                    this.assertTicksAt(
                            x,
                            this.spotZ(animal) + CURVE_BLOCKS,
                            "the land behind the spot of " + animal.getId());
                }
            }
        }

        private double spotX(Dinosaur animal) {
            DinoGroup group = GroupManager.groupOf(animal);
            return group == null ? Double.NaN : group.spotX(animal.getUUID());
        }

        private double spotZ(Dinosaur animal) {
            return GroupManager.groupOf(animal).spotZ(animal.getUUID());
        }

        private void assertTicksAt(double x, double z, String what) {
            this.helper.assertTrue(
                    this.level.isPositionEntityTicking(
                            BlockPos.containing(x, this.leader().getY(), z)),
                    what + " does not tick: it is " + (z - this.endZ) + " blocks behind the edge");
        }

        void assertHasSpots() {
            int spots = 0;
            for (Dinosaur animal : this.herd) {
                spots += Double.isNaN(this.spotX(animal)) ? 0 : 1;
            }
            this.helper.assertTrue(spots >= LEAST_SPOTS, "only " + spots + " have a spot");
        }

        /** The leader makes a graze move each 400 ticks and later, so the test asks for them. */
        void assertLeaderPicksTick() {
            double toEdge = this.endZ - this.leader().getZ();
            this.helper.assertTrue(
                    toEdge < GRAZE_MOVE_BLOCKS / 2, "the leader is " + toEdge + " from the edge");
            int found = 0;
            for (int i = 0; i < LEADER_PICKS; i++) {
                Vec3 spot = LeaderJourney.grazeMoveOf(this.leader());
                if (spot != null) {
                    found++;
                    this.assertTicksAt(
                            spot.x,
                            spot.z + CURVE_BLOCKS,
                            "the land behind a graze move of the leader");
                }
            }
            this.helper.assertTrue(
                    found > LEADER_PICKS / 2, "the leader found only " + found + " spots");
        }

        /** The goal has a height, so the leader walks straight to it and not in legs. */
        void walkToEdge() {
            this.helper.assertTrue(
                    LeaderJourney.beginRoam(this.leader(), this.nextGoal()),
                    "the leader starts no journey");
        }

        /** The first goal lies straight ahead at the edge, and each later one beside it. */
        private Vec3 nextGoal() {
            int aside = 0;
            if (this.journeys > 0) {
                aside = this.journeys % 2 == 0 ? ASIDE_BLOCKS : -ASIDE_BLOCKS;
            }
            this.journeys++;
            return this.onGround(this.goalX + aside, this.endZ - GOAL_BLOCKS);
        }

        /** Into the middle of the first chunk that does not tick. */
        void putLeaderBehindTheEdge() {
            this.helper.assertTrue(
                    this.group().state() == HerdState.TRAVEL, "the herd is on no journey");
            this.leader().setPos(this.onGround(this.goalX, this.endZ + 8));
        }

        /** The last animal of the list led at the start. */
        void assertHasLeaderThatTicks() {
            this.helper.assertTrue(this.leader().isAlive(), "the old leader is gone");
            Dinosaur now = GroupManager.leaderOf(this.group(), this.level);
            this.helper.assertTrue(
                    now != null && this.level.isPositionEntityTicking(now.blockPosition()),
                    "the leader of the herd stands where nothing ticks");
        }

        void keepWalking() {
            this.follow();
            if (this.group().state() != HerdState.TRAVEL) {
                this.walkToEdge();
            }
        }

        /** Sends the lone animal on, and to its next goal when it has stood at the last one. */
        void keepWalkingAlone() {
            this.follow();
            Dinosaur animal = this.leader();
            if (this.goal == null || this.settledTicks == SETTLE_TICKS) {
                this.goal = this.nextGoal();
                this.settledTicks = 0;
            }
            if (this.goal.subtract(animal.position()).horizontalDistance() <= ARRIVE_BLOCKS) {
                animal.getNavigation().stop();
                this.settledTicks++;
            } else if (animal.getNavigation().isDone()) {
                animal.getNavigation().moveTo(this.goal.x, this.goal.y, this.goal.z, JOURNEY_PACE);
            }
        }

        /** Keeps the bars full, and checks that all live and that the leader stays on the land. */
        private void follow() {
            for (Dinosaur animal : this.herd) {
                this.helper.assertTrue(animal.isAlive(), "a member is dead or gone");
                DinoNeedsUtils.setCurrentHunger(animal, DinoNeedsUtils.getMaxHunger(animal));
                DinoNeedsUtils.setCurrentThirst(animal, DinoNeedsUtils.getMaxThirst(animal));
                DinoNeedsUtils.setCurrentStamina(animal, DinoNeedsUtils.getMaxStamina(animal));
                int rest = this.ways.computeIfAbsent(animal, Way::new).follow(animal);
                // A member that a mate pushes over the edge rests there until the player comes
                // near.
                this.helper.assertTrue(
                        rest == 0 || animal != this.leader(), "the leader does not tick any more");
            }
            Vec3 now = this.leader().position();
            this.helper.assertTrue(
                    now.z < this.endZ,
                    "the leader left the land that ticks by " + (now.z - this.endZ) + " blocks");
            this.nearestToEdge = Math.min(this.nearestToEdge, this.endZ - now.z);
        }

        /** The run says something only when a read at the edge could have loaded a chunk. */
        void assertWalkedAtTheEdge() {
            this.helper.assertTrue(
                    this.nearestToEdge <= AT_EDGE_BLOCKS,
                    "the leader came only to " + this.nearestToEdge + " blocks before the edge");
            this.assertEnds();
            double walked = this.ways.get(this.leader()).walked;
            Constants.LOG.info(
                    "[edge of the land] {} journeys, the leader walked {} blocks",
                    this.journeys,
                    walked);
            this.helper.assertTrue(
                    this.journeys >= LEAST_JOURNEYS,
                    "the leader made only " + this.journeys + " journeys");
            this.helper.assertTrue(
                    walked >= LEAST_WAY, "the leader walked only " + walked + " blocks");
            this.ways.forEach((animal, way) ->
                    this.helper.assertTrue(
                            way.walked >= LEAST_WAY_OF_MEMBER,
                            "a member walked only " + way.walked + " blocks: " + animal));
        }

        /** Behind the edge comes the land that vanilla keeps loaded, and then none. */
        void assertEnds() {
            int beyond = this.first.z() + LAND_CHUNKS + LOADED_BEYOND;
            this.helper.assertFalse(
                    this.level.hasChunk(this.first.x() + LAND_CHUNKS / 2, beyond),
                    "the land goes on behind the edge");
        }

        void end() {
            this.herd.forEach(Dinosaur::discard);
            this.force(false);
        }
    }

    /** What one animal did on the way. */
    private static final class Way {
        private Vec3 lastPlace;
        private int lastTickCount;
        private int restTicks;
        private double walked;

        Way(Dinosaur animal) {
            this.lastPlace = animal.position();
            // The first look is no rest.
            this.lastTickCount = animal.tickCount - 1;
        }

        /**
         * Adds what the animal did since the last tick.
         *
         * @return for how many ticks in a row it has not ticked
         */
        int follow(Dinosaur animal) {
            this.restTicks = animal.tickCount > this.lastTickCount ? 0 : this.restTicks + 1;
            this.lastTickCount = animal.tickCount;
            double step = animal.position().subtract(this.lastPlace).horizontalDistance();
            this.walked += step <= LONGEST_STEP ? step : 0;
            this.lastPlace = animal.position();
            return this.restTicks;
        }
    }
}
