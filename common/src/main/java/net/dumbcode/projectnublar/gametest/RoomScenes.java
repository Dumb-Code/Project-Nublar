package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.RoomRecord;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.RoomRecord.Result;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.RoomRecords;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The pens of the GameTests of the measured ground (F2.2). */
final class RoomScenes {
    static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** The middle block of the field, on both axes. */
    static final int MIDDLE = 56;

    /** The first and the last fence row of the pen in the small arena. */
    static final int FIRST = 4;

    static final int LAST = 18;

    /** The middle row of the small arena. */
    static final int ROW = 11;

    private RoomScenes() {}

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

        void build(Block wall) {
            for (int dx = -this.reach; dx <= this.reach; dx++) {
                for (int dz = -this.reach; dz <= this.reach; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == this.reach) {
                        this.helper.setBlock(
                                new BlockPos(this.middleX + dx, FLOOR_Y, this.middleZ + dz), wall);
                    }
                }
            }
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
                    WalkScenes.hatch(
                            helper, EntityInit.GALLIMIMUS.get(), new BlockPos(12, FLOOR_Y, 12));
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

    /** An adult Gallimimus with no behaviours, in the middle of the small pen. */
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
     * test puts them back ({@link SpeciesRecordsEnvironment}).
     */
    static void swapStep(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double adultStepBlocks) {
        SpeciesRecordsEnvironment.require(helper);
        SpeciesData record = withStep(SpeciesRegistry.get(type), adultStepBlocks);
        SpeciesRegistry.replace(
                SpeciesRecordSwap.withRecord(SpeciesRegistry.records(), type, record));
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
                        movement.breaksLogsOnCharge(),
                        movement.pace(),
                        movement.heights(),
                        movement.gait(),
                        movement.options());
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
