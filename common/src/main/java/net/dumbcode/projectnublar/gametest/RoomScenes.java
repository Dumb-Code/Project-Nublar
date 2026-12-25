package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdLeading;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JourneyState.Phase;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.RoomRecord;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.RoomRecord.Result;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.RoomRecords;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/** The pens, the herds and the checks of the GameTests of the measured ground (F2.2). */
final class RoomScenes {
    static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** The middle block of the field, on both axes. */
    static final int MIDDLE = 56;

    /** The first and the last fence row of the pen in the small arena. */
    static final int FIRST = 4;

    static final int LAST = 18;

    /** The middle row of the small arena. */
    static final int ROW = 11;

    private static final float FULL = 100;

    /** The length of a leg, and a half block for the middle of the goal block. */
    private static final double NEAR = 24.8;

    /** The target in the line that the Debug Stick shows for a roaming journey. */
    private static final Pattern TARGET = Pattern.compile("journey ROAM to (-?\\d+) (-?\\d+)");

    private RoomScenes() {}

    // Pens and herds.

    /**
     * Builds a second floor over a part of the field, 4 blocks up, with 3 steps along its west
     * side. It has 6,500 cells more, and with them the field has more than a measure takes.
     */
    static void addStorey(GameTestHelper helper) {
        int height = 4;
        int west = 14;
        for (int z = 2; z <= 69; z++) {
            for (int x = west; x < HerdScenes.FIELD_BLOCKS - 2; x++) {
                helper.setBlock(new BlockPos(x, FLOOR_Y + height - 1, z), Blocks.STONE);
            }
            for (int step = 1; step < height; step++) {
                for (int up = 0; up < step; up++) {
                    BlockPos place = new BlockPos(west - height + step, FLOOR_Y + up, z);
                    helper.setBlock(place, Blocks.STONE);
                }
            }
        }
    }

    /** A square pen on the floor of an arena. Its fence stands on the outer row. */
    static final class Pen {
        private final GameTestHelper helper;
        final int middleX;
        final int middleZ;
        private final int reach;

        /**
         * A pen that is not built yet.
         *
         * @param reach the blocks from its middle to its fence
         */
        Pen(GameTestHelper helper, int middleX, int middleZ, int reach) {
            this.helper = helper;
            this.middleX = middleX;
            this.middleZ = middleZ;
            this.reach = reach;
        }

        /** A pen of oak fence in the middle of the field, on a morning. */
        static Pen oak(GameTestHelper helper, int reach) {
            LandPathGameTests.setMorning(helper);
            Pen pen = new Pen(helper, MIDDLE, MIDDLE, reach);
            pen.build(Blocks.OAK_FENCE);
            return pen;
        }

        /** Builds the wall of panes or bars, 3 blocks high, and connects them. */
        void buildOfPanes(Block pane) {
            ServerLevel level = this.helper.getLevel();
            for (int up = 0; up < 3; up++) {
                this.forWall(up, place -> this.helper.setBlock(place, pane));
                this.forWall(
                        up,
                        place -> {
                            BlockPos pos = this.helper.absolutePos(place);
                            BlockState state = level.getBlockState(pos);
                            level.setBlockAndUpdate(
                                    pos, Block.updateFromNeighbourShapes(state, level, pos));
                        });
            }
        }

        void build(Block wall) {
            this.forWall(0, place -> this.helper.setBlock(place, wall));
        }

        private void forWall(int up, Consumer<BlockPos> builder) {
            for (int dx = -this.reach; dx <= this.reach; dx++) {
                for (int dz = -this.reach; dz <= this.reach; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == this.reach) {
                        builder.accept(
                                new BlockPos(this.middleX + dx, FLOOR_Y + up, this.middleZ + dz));
                    }
                }
            }
        }

        /** Whether a place, relative to the test, is inside. The middle of a fence is not. */
        boolean holds(Vec3 place) {
            return Math.abs(place.x - this.middleX - 0.5) < this.reach
                    && Math.abs(place.z - this.middleZ - 0.5) < this.reach;
        }
    }

    /** A herd of adults that want for nothing, in the middle of its pen. */
    static final class Herd {
        private final GameTestHelper helper;
        private final Pen pen;
        private final List<Dinosaur> animals = new ArrayList<>();
        private float leaderThirst = FULL;
        private boolean wasUnderWay;

        Herd(GameTestHelper helper, EntityType<? extends Dinosaur> type, int count, Pen pen) {
            this.helper = helper;
            this.pen = pen;
            Vec3 middle = new Vec3(pen.middleX + 0.5, FLOOR_Y, pen.middleZ + 0.5);
            for (int i = 0; i < count; i++) {
                // The first one leads: it is the boldest. The others stand round it.
                double way = 2 * Math.PI * i / Math.max(1, count - 1);
                Vec3 place = i == 0 ? middle : middle.add(2 * Math.cos(way), 0, 2 * Math.sin(way));
                this.animals.add(HerdGameTests.hatch(helper, type, place, i == 0 ? 1 : 0));
            }
            helper.onEachTick(this::keepBars);
        }

        /** Makes the animals one herd, and fails until they are. */
        void join() {
            ServerLevel level = this.helper.getLevel();
            if (HerdScenes.herdOf(this.animals) == null) {
                for (Dinosaur animal : this.animals) {
                    if (!animal.hasGroup()) {
                        new JoinGroup<Dinosaur>().tryStart(level, animal, level.getGameTime());
                    }
                }
            }
            HerdScenes.assertOneHerd(this.helper, this.animals);
            this.helper.assertTrue(GroupManager.isLeader(this.leader()), "another one leads");
        }

        private void keepBars() {
            for (Dinosaur animal : this.animals) {
                if (!animal.isAlive() || animal.isRemoved()) {
                    continue;
                }
                DinoNeedsUtils.setCurrentHunger(animal, DinoNeedsUtils.getMaxHunger(animal));
                DinoNeedsUtils.updateHungryFlag(animal);
                DinoNeedsUtils.setCurrentStamina(animal, DinoNeedsUtils.getMaxStamina(animal));
                float thirst = animal == this.leader() ? this.leaderThirst : FULL;
                DinoNeedsUtils.setCurrentThirst(
                        animal, thirst / FULL * DinoNeedsUtils.getMaxThirst(animal));
                if (thirst < FULL) {
                    BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
                }
            }
        }

        /** Holds the thirst of the leader at a share of its bar, in percent. */
        void setThirst(float percent) {
            this.leaderThirst = percent;
        }

        DinoGroup group() {
            return GroupManager.groupOf(this.leader());
        }

        Dinosaur leader() {
            return this.animals.getFirst();
        }

        List<Dinosaur> animals() {
            return this.animals;
        }

        List<Dinosaur> followers() {
            return this.animals.subList(1, this.animals.size());
        }

        Dinosaur follower(int index) {
            return this.animals.get(index + 1);
        }

        /** Puts an animal on the floor in the middle of a block. */
        void putAt(Dinosaur animal, int x, int z) {
            animal.setPos(
                    this.helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(x, FLOOR_Y, z))));
        }

        Vec3 place(Dinosaur animal) {
            return this.helper.relativeVec(animal.position());
        }

        Phase phase() {
            return this.group().journeyPhase();
        }

        void assertPhase(Phase... expected) {
            Phase now = this.phase();
            this.helper.assertTrue(
                    List.of(expected).contains(now), "the phase of the journey is " + now);
        }

        /** Makes a journey due, and fails until the herd is on it. */
        void setOff() {
            if (this.phase() == Phase.NONE) {
                LeaderJourney.makeJourneyDue(this.leader());
                this.helper.fail("the herd grazes");
            }
        }

        /** Whether the herd has begun a journey since the last question. */
        boolean hasSetOff() {
            boolean isUnderWay = this.phase() != Phase.NONE;
            boolean hasSetOff = isUnderWay && !this.wasUnderWay;
            this.wasUnderWay = isUnderWay;
            return hasSetOff;
        }

        /** The target of the roaming journey, relative to the test, in the height of the floor. */
        Vec3 target() {
            String line = this.group().describe(this.leader().getUUID());
            Matcher matcher = TARGET.matcher(line);
            this.helper.assertTrue(matcher.find(), "no roaming journey: " + line);
            Vec3 target =
                    new Vec3(
                            Double.parseDouble(matcher.group(1)),
                            0,
                            Double.parseDouble(matcher.group(2)));
            Vec3 place = this.helper.relativeVec(target);
            return new Vec3(place.x, FLOOR_Y, place.z);
        }

        /** Fails until the leader has a leg to walk. */
        void assertWalks() {
            this.helper.assertTrue(
                    this.phase() != Phase.NONE,
                    "the journey is over: " + HerdLeading.lastJourneyEnd(this.leader()));
            this.helper.assertTrue(
                    BrainUtil.hasMemory(this.leader(), MemoryModuleType.WALK_TARGET),
                    "the leader does not walk");
        }

        /** The leader walks to a place in the pen that is at most one leg away. */
        void assertWalksNear() {
            WalkTarget walk = BrainUtil.getMemory(this.leader(), MemoryModuleType.WALK_TARGET);
            Vec3 goal = this.helper.relativeVec(walk.getTarget().currentPosition());
            double way = goal.distanceTo(this.place(this.leader()));
            this.helper.assertTrue(way < NEAR, "it walks to a place " + way + " blocks away");
            this.helper.assertTrue(this.pen.holds(goal), "it walks out of the pen, to " + goal);
            Vec3 target = this.target();
            this.helper.assertTrue(target.distanceTo(goal) < 2, "the journey goes on to " + target);
        }

        /**
         * Checks what is known of the ground of the leader. It asks for a measure.
         *
         * @param floorCells the cells of the pen; 0 for any number
         */
        void assertReads(Result expected, int floorCells) {
            RoomRecord record = RoomRecords.recordFor(this.leader());
            this.helper.assertTrue(record != null && !record.stale(), "the pen is not measured");
            this.helper.assertValueEqual(record.result(), expected, "the pen");
            if (floorCells > 0) {
                this.helper.assertValueEqual(record.floorCells(), floorCells, "its floor");
            }
        }

        void assertKnows(BlockPos place, boolean isExpected) {
            RoomScenes.assertKnows(this.helper, this.leader(), place, isExpected);
        }

        @Nullable
        Vec3 spotOf(Dinosaur member) {
            DinoGroup group = GroupManager.groupOf(member);
            double x = group == null ? Double.NaN : group.spotX(member.getUUID());
            double z = group == null ? Double.NaN : group.spotZ(member.getUUID());
            return Double.isNaN(x) ? null : this.helper.relativeVec(new Vec3(x, member.getY(), z));
        }

        void assertInside() {
            for (Dinosaur animal : this.animals) {
                if (!animal.isRemoved()) {
                    this.helper.assertTrue(animal.isAlive(), "an animal died");
                    Vec3 place = this.place(animal);
                    this.helper.assertTrue(this.pen.holds(place), "an animal is at " + place);
                }
            }
        }

        void end() {
            this.animals.forEach(Dinosaur::discard);
        }
    }

    /**
     * A pen of 16 by 17 blocks of stone, with a floor of its own, over the line to the first chunk
     * that is loaded and does not tick, south of the arena. An animal with no behaviours stands in
     * the half that ticks.
     */
    static final class EdgePen {
        /** Floor cells: 14 columns and the 7 rows that tick, or all 15 rows. */
        static final int HALF_CELLS = 14 * 7;

        static final int ALL_CELLS = 14 * 15;

        private static final int REACH = 8;

        /** The blocks of the wall, the floor counted. */
        private static final int HEIGHT = 4;

        private final GameTestHelper helper;
        private final ServerLevel level;
        private final ChunkPos rest;
        final Dinosaur animal;

        /** The west end of the first row over the line, in the height of the floor blocks. */
        private final BlockPos first;

        private @Nullable RoomRecord last;

        EdgePen(GameTestHelper helper) {
            LandPathGameTests.setMorning(helper);
            this.helper = helper;
            this.level = helper.getLevel();
            this.rest = this.firstThatDoesNotTick();
            this.first = this.placeOverTheLand();
            for (int x = 0; x <= 15; x++) {
                for (int z = -REACH; z <= REACH; z++) {
                    boolean isWall = x == 0 || x == 15 || Math.abs(z) == REACH;
                    this.pile(this.first.offset(x, 0, z), isWall ? HEIGHT : 1);
                }
            }
            helper.runBeforeTestEnd(this::end);
            this.animal =
                    HerdGameTests.hatch(
                            helper, EntityInit.GALLIMIMUS.get(), new BlockPos(12, FLOOR_Y, 12), 0);
            this.animal.setAlone(true);
            this.animal.setPos(Vec3.atBottomCenterOf(this.first.offset(8, 1, -4)));
            this.animal.removeFreeWill();
        }

        private ChunkPos firstThatDoesNotTick() {
            BlockPos middle = this.helper.absolutePos(new BlockPos(12, FLOOR_Y, 12));
            ChunkPos chunk = ChunkPos.containing(middle);
            while (this.ticks(chunk)) {
                chunk = new ChunkPos(chunk.x(), chunk.z() + 1);
            }
            this.helper.assertTrue(
                    this.level.getChunkSource().hasChunk(chunk.x(), chunk.z()),
                    "the land ends right behind the land that ticks");
            return chunk;
        }

        /** Over the highest block there: the arena can reach into the place. */
        private BlockPos placeOverTheLand() {
            int minX = this.rest.getMinBlockX();
            int minZ = this.rest.getMinBlockZ();
            int y = this.level.getMinY();
            for (int x = 0; x <= 15; x++) {
                for (int z = -REACH; z <= REACH; z++) {
                    Heightmap.Types land = Heightmap.Types.MOTION_BLOCKING;
                    y = Math.max(y, this.level.getHeight(land, minX + x, minZ + z));
                }
            }
            return new BlockPos(minX, y, minZ);
        }

        private void pile(BlockPos foot, int blocks) {
            for (int up = 0; up < blocks; up++) {
                this.level.setBlockAndUpdate(foot.above(up), Blocks.STONE.defaultBlockState());
            }
        }

        private boolean ticks(ChunkPos chunk) {
            return this.level.isPositionEntityTicking(chunk.getMiddleBlockPosition(FLOOR_Y));
        }

        /**
         * The record of the pen. When the time of the test is over, the animal is gone before the
         * last check. The last record stays the answer then, so that the message names it.
         */
        @Nullable
        RoomRecord record() {
            if (!this.animal.isRemoved()) {
                this.last = RoomRecords.recordFor(this.animal);
            }
            return this.last;
        }

        void loadRest() {
            this.level.setChunkForced(this.rest.x(), this.rest.z(), true);
        }

        boolean restTicks() {
            return this.ticks(this.rest);
        }

        void end() {
            this.animal.discard();
            this.level.setChunkForced(this.rest.x(), this.rest.z(), false);
            for (BlockPos pos :
                    BlockPos.betweenClosed(
                            this.first.offset(0, 0, -REACH),
                            this.first.offset(15, HEIGHT - 1, REACH))) {
                this.level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }
    }

    // One animal in the small arena.

    /** An adult Gallimimus with no herd and no behaviours, in the middle of the small pen. */
    static Dinosaur loner(GameTestHelper helper) {
        return LandPathGameTests.walker(
                helper, EntityInit.GALLIMIMUS.get(), new BlockPos(ROW, FLOOR_Y, ROW), 1);
    }

    /** A pen of Low Security fence with no power, in place of the oak fence. */
    static List<BlockPos> electricPen(GameTestHelper helper) {
        List<BlockPos> posts =
                List.of(
                        new BlockPos(FIRST, FLOOR_Y, FIRST),
                        new BlockPos(LAST, FLOOR_Y, FIRST),
                        new BlockPos(LAST, FLOOR_Y, LAST),
                        new BlockPos(FIRST, FLOOR_Y, LAST));
        posts.forEach(
                post -> helper.setBlock(post, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get()));
        List<BlockPos> round = new ArrayList<>(posts);
        round.add(posts.getFirst());
        stringWires(helper, round);
        for (int at = FIRST + 1; at < LAST; at++) {
            helper.assertBlockPresent(
                    BlockInit.ELECTRIC_FENCE.get(), new BlockPos(FIRST, FLOOR_Y, at));
            helper.assertBlockPresent(
                    BlockInit.ELECTRIC_FENCE.get(), new BlockPos(at, FLOOR_Y, LAST));
        }
        return posts;
    }

    /** Strings the wires from each post to the next, as a player does. */
    static void stringWires(GameTestHelper helper, List<BlockPos> posts) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(ItemInit.WIRE_SPOOL.get(), 64));
        for (BlockPos post : posts) {
            BlockPos place = helper.absolutePos(post);
            BlockHitResult hit =
                    new BlockHitResult(Vec3.atCenterOf(place), Direction.NORTH, place, false);
            helper.getLevel()
                    .getBlockState(place)
                    .useItemOn(
                            player.getMainHandItem(),
                            helper.getLevel(),
                            player,
                            InteractionHand.MAIN_HAND,
                            hit);
        }
    }

    /**
     * Loads the species records again with another step for one species. The environment of the
     * test puts them back ({@link HerdScenes.SpeciesRecordsEnvironment}).
     */
    static void swapStep(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double adultStepBlocks) {
        SpeciesRecordSwap.require(helper);
        SpeciesData record = withStep(SpeciesRegistry.get(type), adultStepBlocks);
        SpeciesRegistry.replace(HerdGameTests.withRecord(SpeciesRegistry.records(), type, record));
    }

    private static SpeciesData withStep(SpeciesData data, double adultStepBlocks) {
        SpeciesData.Movement movement = data.movement();
        SpeciesData.Movement changed =
                new SpeciesData.Movement(
                        movement.walkSpeed(),
                        movement.runSpeed(),
                        movement.walkToRunSwitchSpeed(),
                        movement.turnRateDegPerTick(),
                        movement.hatchlingTurnRateDegPerTick(),
                        movement.twoBlockJump(),
                        movement.turnRadiusBlocks(),
                        movement.walkTurnRadiusBlocks(),
                        Optional.of(adultStepBlocks),
                        movement.pathNodeCap(),
                        movement.leaves(),
                        movement.breaksLogsOnCharge());
        return new SpeciesData(
                data.entityType(),
                data.clade(),
                data.stats(),
                data.group(),
                data.breeding(),
                data.growth(),
                data.behaviour(),
                data.diet(),
                data.fossil(),
                changed,
                data.look(),
                data.carriedOver(),
                data.body(),
                data.mouth(),
                data.bodyProfile());
    }

    static void assertPower(GameTestHelper helper, List<BlockPos> posts, boolean isPowered) {
        for (BlockPos post : posts) {
            helper.assertValueEqual(
                    helper.getBlockState(post).getValue(ElectricFencePostBlock.POWERED_PROPERTY),
                    isPowered,
                    "the power of a post");
        }
    }

    /** Fails until the ground of an animal is measured and closed, with so many floor cells. */
    static void assertClosed(GameTestHelper helper, Dinosaur animal, int floorCells) {
        RoomRecord record = RoomRecords.recordFor(animal);
        helper.assertTrue(record != null && !record.stale(), "the pen is not measured");
        helper.assertValueEqual(record.result(), Result.COMPLETE, "the pen");
        helper.assertValueEqual(record.floorCells(), floorCells, "its floor");
    }

    static void assertStale(GameTestHelper helper, Dinosaur animal) {
        RoomRecord record = RoomRecords.peek(animal);
        helper.assertTrue(record != null && record.stale(), "the pen reads as before");
    }

    /** Fails until the ground of an animal is measured and a place is a part of it, or is not. */
    static void assertKnows(
            GameTestHelper helper, Dinosaur animal, BlockPos place, boolean isExpected) {
        RoomRecord record = RoomRecords.recordFor(animal);
        helper.assertTrue(record != null && !record.stale(), "the pen is not measured");
        helper.assertValueEqual(
                record.contains(helper.absolutePos(place)), isExpected, "a way to " + place);
    }
}
