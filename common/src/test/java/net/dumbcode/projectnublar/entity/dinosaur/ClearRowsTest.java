package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What {@link ClearRows} says of boxes over a floor of stone, whose top is at height 0. */
class ClearRowsTest {
    private static final AABB BODY = new AABB(0.1, 0.01, 0.1, 1.9, 2.9, 1.9);

    private final Map<BlockPos, BlockState> blocks = new HashMap<>();
    private final ClearRows rows =
            new ClearRows((x, section, z) ->
                    ClearRows.rowsOf(row -> this.at(new BlockPos(x, section * 16 + row, z))));

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private BlockState at(BlockPos pos) {
        BlockState floor = (pos.getY() < 0 ? Blocks.STONE : Blocks.AIR).defaultBlockState();
        return this.blocks.getOrDefault(pos, floor);
    }

    private void put(int x, int y, int z, BlockState state) {
        BlockPos pos = new BlockPos(x, y, z);
        this.blocks.put(pos, state);
        this.rows.forget(pos);
    }

    @Test
    void openGroundIsClearAndTheGroundItselfIsNot() {
        assertTrue(this.rows.isClear(BODY, 0));
        assertFalse(this.rows.isClear(BODY.move(0, -0.1, 0), 0));
    }

    @Test
    void grassAndAWallBesideTheBodyLeaveItClear() {
        this.put(0, 0, 0, Blocks.SHORT_GRASS.defaultBlockState());
        this.put(2, 0, 0, Blocks.STONE.defaultBlockState());
        assertTrue(this.rows.isClear(BODY, 0));
        assertFalse(this.rows.isClear(BODY.move(0.2, 0, 0), 0));
    }

    /** A fence reaches half a block into the cell over it. */
    @Test
    void aFenceUnderTheFeetIsNotClear() {
        this.put(0, -1, 0, Blocks.OAK_FENCE.defaultBlockState());
        assertFalse(this.rows.isClear(BODY, 0));
    }

    @Test
    void aChangedBlockCountsAtOnce() {
        assertTrue(this.rows.isClear(BODY, 0));
        this.put(1, 1, 1, Blocks.STONE.defaultBlockState());
        assertFalse(this.rows.isClear(BODY, 0));
        this.put(1, 1, 1, Blocks.AIR.defaultBlockState());
        assertTrue(this.rows.isClear(BODY, 0));
    }

    /** A berry bush has no shape, and a cactus hurts also from under the feet. */
    @Test
    void aBlockThatHurtsIsNotHarmless() {
        assertTrue(this.rows.isHarmless(BODY, 0));
        this.put(1, 1, 1, Blocks.SWEET_BERRY_BUSH.defaultBlockState());
        assertTrue(this.rows.isClear(BODY, 0));
        assertFalse(this.rows.isHarmless(BODY, 0));
        this.put(1, 1, 1, Blocks.AIR.defaultBlockState());
        assertTrue(this.rows.isHarmless(BODY, 0));
        this.put(1, -1, 1, Blocks.CACTUS.defaultBlockState());
        assertFalse(this.rows.isHarmless(BODY, 0));
    }

    /** The land can change with no call to the level. */
    @Test
    void aColumnIsReadAgainAfterAWhile() {
        assertTrue(this.rows.isClear(BODY, 0));
        this.blocks.put(new BlockPos(1, 1, 1), Blocks.STONE.defaultBlockState());
        assertFalse(this.rows.isClear(BODY, 100));
    }

    /** Among random blocks a box is never called clear when the shape of one reaches into it. */
    @Test
    void aClearBoxMeetsNoShape() {
        List<BlockState> kinds =
                List.of(
                        Blocks.STONE.defaultBlockState(),
                        Blocks.OAK_FENCE.defaultBlockState(),
                        Blocks.COBBLESTONE_WALL.defaultBlockState(),
                        Blocks.STONE_SLAB.defaultBlockState(),
                        Blocks.MOSS_CARPET.defaultBlockState(),
                        Blocks.SHORT_GRASS.defaultBlockState(),
                        Blocks.WATER.defaultBlockState(),
                        Blocks.CHEST.defaultBlockState(),
                        Blocks.SCAFFOLDING.defaultBlockState(),
                        Blocks.LADDER.defaultBlockState());
        Random random = new Random(1);
        int clear = 0;
        for (int round = 0; round < 3_000; round++) {
            for (int i = 0; i < 3; i++) {
                BlockState kind = kinds.get(random.nextInt(kinds.size()));
                this.put(
                        random.nextInt(-20, 20),
                        random.nextInt(-1, 20),
                        random.nextInt(-20, 20),
                        kind);
            }
            if (round % 100 == 0) {
                List.copyOf(this.blocks.keySet())
                        .forEach(pos -> {
                            this.blocks.remove(pos);
                            this.rows.forget(pos);
                        });
            }
            double x = random.nextDouble(-18, 14);
            double y = random.nextDouble(0, 15);
            double z = random.nextDouble(-18, 14);
            double width = random.nextDouble(0.5, 4);
            AABB box = new AABB(x, y, z, x + width, y + random.nextDouble(1, 4), z + width);
            if (this.rows.isClear(box, round)) {
                clear++;
                assertFalse(this.meetsAShape(box), box + " meets a block");
            }
        }
        assertTrue(clear > 500, "only " + clear + " boxes were clear");
    }

    private boolean meetsAShape(AABB box) {
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        BlockPos.containing(box.getMinPosition()).offset(-1, -2, -1),
                        BlockPos.containing(box.getMaxPosition()).offset(1, 1, 1))) {
            var shape = this.at(pos.immutable()).getCollisionShape(EmptyBlockGetter.INSTANCE, pos);
            if (Shapes.joinIsNotEmpty(
                    shape.move(pos.getX(), pos.getY(), pos.getZ()),
                    Shapes.create(box),
                    net.minecraft.world.phys.shapes.BooleanOp.AND)) {
                return true;
            }
        }
        return false;
    }
}
