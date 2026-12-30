package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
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
 * GameTests of an animal at the edge of the loaded land (F2.2): it looks, searches and walks there,
 * and a hunter looks for prey. No chunk loads because of it. Run one with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>Vanilla keeps the animals of an arena inside it, 32 blocks and more from the first land that
 * is not loaded. So the animal lives on the free ground south of a small arena, on chunks that the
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

    /** The row in which the walker starts, in blocks from the north side of the land. */
    private static final int START_BLOCKS = 18;

    /**
     * Each walk goes this near to the last row that ticks. A Gallimimus turns round on a circle 10
     * blocks wide, and arrives up to 3 blocks behind its goal: on land that does not tick it would
     * stop in the middle of its turn, as each animal of vanilla does.
     */
    private static final int GOAL_BLOCKS = 14;

    /**
     * The walker arrives within 3 blocks of its goal. From there a path search reads the land 51
     * blocks round it, its follow range of 35 and 16 more: past the 32 blocks that are loaded.
     */
    private static final double AT_EDGE_BLOCKS = 18;

    private static final int WALK_TICKS = 2_400;

    /** Each later walk goes along the edge, to a place so far east or west of the first goal. */
    private static final int ASIDE_BLOCKS = 15;

    /** The least in that time: one walk to the edge and one along it; 3 or 4 are usual. */
    private static final int LEAST_WALKS = 2;

    private static final double LEAST_WAY = 75;

    /** No walk is so fast, in blocks per tick: a longer step is no walk and counts for nothing. */
    private static final double LONGEST_STEP = 1;

    private static final double WALK_PACE = 0.8;

    /** So near to its goal it has arrived, in blocks. */
    private static final double ARRIVE_BLOCKS = 3;

    /** It stands for so long at its goal before it goes on. */
    private static final int SETTLE_TICKS = 100;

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
     * It goes to the last blocks that tick, and then to and fro along them. A search does not reach
     * from the start to the edge, so it plans on where a path ends too early.
     */
    public static void aGallimimusThatWalksToTheEdgeOfTheLandLoadsNoChunk(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Land land = new Land(helper);
        ChunkLoadWatch[] watch = new ChunkLoadWatch[1];
        helper.startSequence()
                .thenWaitUntil(land::assertTicks)
                .thenExecute(() -> land.spawnWalker(land.first.getMinBlockZ() + START_BLOCKS))
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> watch[0] = ChunkLoadWatch.guard(helper))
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
     * would stand behind it there. Then it may only take lower steps, so each step of the path is
     * measured again.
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

    /** The land and the animal that walks on it. */
    private static final class Land {
        private final GameTestHelper helper;
        private final ServerLevel level;
        private final ChunkPos first;

        /** The first row south of the land, in the world. */
        private final int endZ;

        /** The middle of the land, in the world: the first goal lies there, at the edge. */
        private final int goalX;

        /** The animal that walks, once it is there, and its way. */
        private @Nullable Dinosaur walker;

        private @Nullable Way way;
        private double nearestToEdge = Double.MAX_VALUE;

        /** Where the walker goes, and for how long it has stood there. */
        private @Nullable Vec3 goal;

        private int settledTicks;
        private int walks;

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

        /** Spawns the animal that walks, a Gallimimus, on a row of the world. */
        void spawnWalker(int z) {
            this.walker = this.spawnAlone(EntityInit.GALLIMIMUS.get(), z);
            this.way = new Way(this.walker);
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

        /** The first goal lies straight ahead at the edge, and each later one beside it. */
        private Vec3 nextGoal() {
            int aside = 0;
            if (this.walks > 0) {
                aside = this.walks % 2 == 0 ? ASIDE_BLOCKS : -ASIDE_BLOCKS;
            }
            this.walks++;
            return this.onGround(this.goalX + aside, this.endZ - GOAL_BLOCKS);
        }

        /** Sends the walker on, and to its next goal when it has stood at the last one. */
        void keepWalking() {
            this.follow();
            if (this.goal == null || this.settledTicks == SETTLE_TICKS) {
                this.goal = this.nextGoal();
                this.settledTicks = 0;
            }
            if (this.goal.subtract(this.walker.position()).horizontalDistance() <= ARRIVE_BLOCKS) {
                this.walker.getNavigation().stop();
                this.settledTicks++;
            } else if (this.walker.getNavigation().isDone()) {
                this.walker
                        .getNavigation()
                        .moveTo(this.goal.x, this.goal.y, this.goal.z, WALK_PACE);
            }
        }

        /** Keeps the bars full, and checks that the walker lives and stays on the land. */
        private void follow() {
            Dinosaur animal = this.walker;
            this.helper.assertTrue(animal.isAlive(), "the walker is dead or gone");
            DinoNeedsUtils.setCurrentHunger(animal, DinoNeedsUtils.getMaxHunger(animal));
            DinoNeedsUtils.setCurrentThirst(animal, DinoNeedsUtils.getMaxThirst(animal));
            DinoNeedsUtils.setCurrentStamina(animal, DinoNeedsUtils.getMaxStamina(animal));
            this.helper.assertTrue(
                    this.way.follow(animal) == 0, "the walker does not tick any more");
            double toEdge = this.endZ - animal.getZ();
            this.helper.assertTrue(
                    toEdge > 0, "the walker left the land that ticks by " + -toEdge + " blocks");
            this.nearestToEdge = Math.min(this.nearestToEdge, toEdge);
        }

        /** The run says something only when a read at the edge could have loaded a chunk. */
        void assertWalkedAtTheEdge() {
            this.helper.assertTrue(
                    this.nearestToEdge <= AT_EDGE_BLOCKS,
                    "the walker came only to " + this.nearestToEdge + " blocks before the edge");
            this.assertEnds();
            Constants.LOG.info(
                    "[edge of the land] {} walks of {} blocks", this.walks, this.way.walked);
            this.helper.assertTrue(
                    this.walks >= LEAST_WALKS, "it made only " + this.walks + " walks");
            this.helper.assertTrue(
                    this.way.walked >= LEAST_WAY, "it walked only " + this.way.walked + " blocks");
        }

        /** Behind the edge comes the land that vanilla keeps loaded, and then none. */
        void assertEnds() {
            int beyond = this.first.z() + LAND_CHUNKS + LOADED_BEYOND;
            this.helper.assertFalse(
                    this.level.hasChunk(this.first.x() + LAND_CHUNKS / 2, beyond),
                    "the land goes on behind the edge");
        }

        void end() {
            if (this.walker != null) {
                this.walker.discard();
            }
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
