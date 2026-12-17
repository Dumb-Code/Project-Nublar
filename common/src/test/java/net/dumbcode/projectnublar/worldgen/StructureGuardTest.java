package net.dumbcode.projectnublar.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.registry.TagInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The structure rule of the ore features (D929), on guards made from their parts. */
class StructureGuardTest {
    /** Blocks x 64 to 79 and z -48 to -33. */
    private static final ChunkPos CENTRE = new ChunkPos(4, -3);

    /** A piece inside the centre chunk, at least 4 blocks from its border. */
    private static final BoundingBox PIECE = new BoundingBox(68, 40, -44, 74, 50, -38);

    private static final int MIDDLE_X = 71;
    private static final int MIDDLE_Y = 45;
    private static final int MIDDLE_Z = -41;

    private static Map<TagKey<Block>, List<Holder<Block>>> tagsBefore = Map.of();

    /** Binds the hosts of two ores, because a unit test loads no data pack. */
    @BeforeAll
    static void bindTheHosts() {
        TestBootstrap.ensure();
        tagsBefore =
                BuiltInRegistries.BLOCK
                        .getTags()
                        .collect(
                                Collectors.toMap(
                                        HolderSet.Named::key, tag -> tag.stream().toList()));
        var tags = new HashMap<>(tagsBefore);
        tags.put(BlockTags.STONE_ORE_REPLACEABLES, List.of(holder(Blocks.STONE)));
        tags.put(TagInit.SANDSTONE_ORE_REPLACEABLES, List.of(holder(Blocks.SANDSTONE)));
        bindTags(tags);
    }

    @AfterAll
    static void putTheTagsBack() {
        bindTags(tagsBefore);
    }

    private static Holder<Block> holder(Block block) {
        return BuiltInRegistries.BLOCK.wrapAsHolder(block);
    }

    private static void bindTags(Map<TagKey<Block>, List<Holder<Block>>> tags) {
        BuiltInRegistries.BLOCK
                .prepareTagReload(new TagLoader.LoadResult<>(Registries.BLOCK, tags))
                .apply();
    }

    @Test
    void aPositionInAPieceBoxIsInAStructure() {
        var guard = guardOf(PIECE);
        assertTrue(guard.isInStructure(new BlockPos(MIDDLE_X, MIDDLE_Y, MIDDLE_Z)));
        assertTrue(guard.isInStructure(new BlockPos(68, 40, -44)));
        assertTrue(guard.isInStructure(new BlockPos(74, 50, -38)));
    }

    @Test
    void aPositionOneBlockBesideItIsToo() {
        var guard = guardOf(PIECE);
        assertTrue(guard.isInStructure(new BlockPos(67, MIDDLE_Y, MIDDLE_Z)));
        assertTrue(guard.isInStructure(new BlockPos(75, MIDDLE_Y, MIDDLE_Z)));
        assertTrue(guard.isInStructure(new BlockPos(MIDDLE_X, MIDDLE_Y, -45)));
        assertTrue(guard.isInStructure(new BlockPos(MIDDLE_X, MIDDLE_Y, -37)));
        assertTrue(guard.isInStructure(new BlockPos(MIDDLE_X, 51, MIDDLE_Z)));
    }

    @Test
    void aPositionTwoBlocksBesideItIsNot() {
        var guard = guardOf(PIECE);
        assertFalse(guard.isInStructure(new BlockPos(66, MIDDLE_Y, MIDDLE_Z)));
        assertFalse(guard.isInStructure(new BlockPos(76, MIDDLE_Y, MIDDLE_Z)));
        assertFalse(guard.isInStructure(new BlockPos(MIDDLE_X, MIDDLE_Y, -46)));
        assertFalse(guard.isInStructure(new BlockPos(MIDDLE_X, MIDDLE_Y, -36)));
        assertFalse(guard.isInStructure(new BlockPos(MIDDLE_X, 52, MIDDLE_Z)));
    }

    @Test
    void sixteenBlocksUnderTheBoxIsInAndSeventeenIsNot() {
        var guard = guardOf(PIECE);
        assertTrue(guard.isInStructure(new BlockPos(MIDDLE_X, 24, MIDDLE_Z)));
        assertFalse(guard.isInStructure(new BlockPos(MIDDLE_X, 23, MIDDLE_Z)));
        // The margin below is as wide as the one beside the box.
        assertTrue(guard.isInStructure(new BlockPos(67, 24, MIDDLE_Z)));
        assertFalse(guard.isInStructure(new BlockPos(66, 24, MIDDLE_Z)));
    }

    @Test
    void aMarkedChunkIsAllStructure() {
        var marked = new ChunkPos(CENTRE.x() + 1, CENTRE.z() - 1);
        var guard =
                StructureGuard.ofParts(
                        CENTRE, List.of(PIECE), Set.of(marked), StructureGuardTest::air);
        for (int y : new int[] {-64, 0, 319}) {
            assertTrue(guard.isInStructure(marked.getBlockAt(0, y, 0)));
            assertTrue(guard.isInStructure(marked.getBlockAt(15, y, 0)));
            assertTrue(guard.isInStructure(marked.getBlockAt(0, y, 15)));
            assertTrue(guard.isInStructure(marked.getBlockAt(15, y, 15)));
        }
        // The chunks beside it are free up to the shared border.
        assertFalse(guard.isInStructure(marked.getBlockAt(-1, 0, 8)));
        assertFalse(guard.isInStructure(marked.getBlockAt(8, 0, 16)));
        assertTrue(guard.isInStructure(new BlockPos(MIDDLE_X, MIDDLE_Y, MIDDLE_Z)));
    }

    @Test
    void aGuardWithOnlyAMarkedChunkStillBlocksIt() {
        for (int markedChunk = 0; markedChunk < 9; markedChunk++) {
            var marked = chunkAround(markedChunk);
            var guard =
                    StructureGuard.ofParts(
                            CENTRE, List.of(), Set.of(marked), StructureGuardTest::stone);
            for (int chunk = 0; chunk < 9; chunk++) {
                var pos = chunkAround(chunk).getMiddleBlockPosition(MIDDLE_Y);
                assertEquals(
                        chunk == markedChunk, guard.isInStructure(pos), marked + " and " + pos);
                assertSame(
                        chunk == markedChunk ? StructureGuard.BLOCKED : stone(pos),
                        guard.stateAt(pos));
            }
        }
    }

    @Test
    void aPositionOutsideTheNineChunksIsInAStructure() {
        var guard = StructureGuard.ofParts(CENTRE, List.of(), Set.of(), StructureGuardTest::stone);
        assertFalse(guard.isInStructure(new BlockPos(48, MIDDLE_Y, -64)));
        assertFalse(guard.isInStructure(new BlockPos(95, MIDDLE_Y, -17)));
        assertTrue(guard.isInStructure(new BlockPos(47, MIDDLE_Y, MIDDLE_Z)));
        assertTrue(guard.isInStructure(new BlockPos(96, MIDDLE_Y, MIDDLE_Z)));
        assertTrue(guard.isInStructure(new BlockPos(MIDDLE_X, MIDDLE_Y, -65)));
        assertTrue(guard.isInStructure(new BlockPos(MIDDLE_X, MIDDLE_Y, -16)));
    }

    @Test
    void sandstoneUnderAPieceIsBlockedAtAnyDepthAndStoneIsNot() {
        var sandstone = guardOver(pos -> Blocks.SANDSTONE.defaultBlockState());
        var stone = guardOver(StructureGuardTest::stone);
        var air = guardOver(StructureGuardTest::air);
        var deep = new BlockPos(MIDDLE_X, PIECE.minY() - 40, MIDDLE_Z);
        assertSame(StructureGuard.BLOCKED, sandstone.stateAt(deep));
        assertSame(stone(deep), stone.stateAt(deep));
        assertSame(air(deep), air.stateAt(deep));

        // Only the columns of the piece: not the sandstone beside them and not the one above.
        var beside = new BlockPos(PIECE.maxX() + 1, deep.getY(), MIDDLE_Z);
        assertSame(Blocks.SANDSTONE.defaultBlockState(), sandstone.stateAt(beside));
        var above = new BlockPos(MIDDLE_X, PIECE.maxY() + 2, MIDDLE_Z);
        assertSame(Blocks.SANDSTONE.defaultBlockState(), sandstone.stateAt(above));
    }

    @Test
    void stateAtReadsNoBlockInAStructure() {
        var marked = new ChunkPos(CENTRE.x() - 1, CENTRE.z());
        var guard =
                StructureGuard.ofParts(
                        CENTRE,
                        List.of(PIECE),
                        Set.of(marked),
                        pos -> {
                            throw new IllegalStateException("Read " + pos);
                        });
        for (var pos :
                List.of(
                        new BlockPos(MIDDLE_X, MIDDLE_Y, MIDDLE_Z),
                        new BlockPos(MIDDLE_X, 24, MIDDLE_Z),
                        marked.getMiddleBlockPosition(MIDDLE_Y),
                        new BlockPos(MIDDLE_X, MIDDLE_Y, -65))) {
            assertSame(StructureGuard.BLOCKED, guard.stateAt(pos));
        }
        assertThrows(
                IllegalStateException.class,
                () -> guard.stateAt(new BlockPos(MIDDLE_X, 23, MIDDLE_Z)));
    }

    private static StructureGuard guardOf(BoundingBox piece) {
        return StructureGuard.ofParts(CENTRE, List.of(piece), Set.of(), StructureGuardTest::stone);
    }

    private static StructureGuard guardOver(Function<BlockPos, BlockState> blocks) {
        return StructureGuard.ofParts(CENTRE, List.of(PIECE), Set.of(), blocks);
    }

    /** One of the nine chunks around the centre, 0 to 8. */
    private static ChunkPos chunkAround(int index) {
        return new ChunkPos(CENTRE.x() - 1 + index % 3, CENTRE.z() - 1 + index / 3);
    }

    private static BlockState stone(BlockPos pos) {
        return Blocks.STONE.defaultBlockState();
    }

    private static BlockState air(BlockPos pos) {
        return Blocks.AIR.defaultBlockState();
    }
}
