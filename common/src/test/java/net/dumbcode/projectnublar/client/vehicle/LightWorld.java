package net.dumbcode.projectnublar.client.vehicle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LightChunk;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.ChunkSkyLightSources;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;

/**
 * A small world for {@link HeadlightField} with the game's own light engine: block light spreads,
 * goes out and gets lost here as it does on a client. Every chunk is loaded until {@link #unload}.
 */
final class LightWorld implements HeadlightField.World, LightChunkGetter {
    private static final int LOWEST = 0;
    private static final int HEIGHT = 128;

    /** The blocks that are not air. */
    private final Map<BlockPos, BlockState> blocks = new HashMap<>();

    private final Map<Long, Integer> blocksOfSection = new HashMap<>();
    private final Map<Long, Chunk> chunks = new HashMap<>();
    private final Set<Long> unloaded = new HashSet<>();
    private final Level level = new Level();
    private final LevelLightEngine engine = new LevelLightEngine(this, true, false);

    /** The sections that have to be drawn anew, in the order of the client. */
    final Set<Long> dirtySections = new HashSet<>();

    /** The sections that the field lets the game draw once more, one entry for each time. */
    final List<Long> drawnAgain = new ArrayList<>();

    /** What the field has written. */
    int writes;

    /** How often the field has let the light of a place be worked out anew. */
    int checks;

    // ---- What a test does to the world ----

    /** Puts a block into the world as a packet of the server does, and lets the light follow. */
    void serverPuts(BlockPos pos, BlockState block) {
        change(pos, block);
        engine.runLightUpdates();
    }

    /** Lays stone from one corner to the other. */
    void fill(int x0, int y0, int z0, int x1, int y1, int z1) {
        for (BlockPos pos : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) {
            change(pos.immutable(), Blocks.STONE.defaultBlockState());
        }
        engine.runLightUpdates();
    }

    /** Gives a section the light that the server knows: that of a world with no cell. */
    void serverSendsLight(SectionPos section, LightWorld server) {
        DataLayer known =
                server.engine.getLayerListener(LightLayer.BLOCK).getDataLayerData(section);
        engine.queueSectionData(
                LightLayer.BLOCK, section, known == null ? new DataLayer() : known.copy());
        engine.runLightUpdates();
    }

    /** Sends a chunk again: its blocks at once, its light a little later. */
    void serverSendsChunk(int chunkX, int chunkZ, LightWorld server) {
        chunks.remove(ChunkPos.pack(chunkX, chunkZ));
        unloaded.remove(ChunkPos.pack(chunkX, chunkZ));
        blocks.keySet().removeIf(pos -> isIn(pos, chunkX, chunkZ));
        server.blocks.forEach((pos, block) -> {
            if (isIn(pos, chunkX, chunkZ)) {
                blocks.put(pos, block);
            }
        });
        for (int y = LOWEST >> 4; y < LOWEST + HEIGHT >> 4; y++) {
            long section = SectionPos.asLong(chunkX, y, chunkZ);
            blocksOfSection.put(section, server.blocksOfSection.getOrDefault(section, 0));
        }
    }

    /** The second half of {@link #serverSendsChunk}: the light of the chunk. */
    void serverSendsChunkLight(int chunkX, int chunkZ, LightWorld server) {
        for (int y = (LOWEST >> 4) - 1; y <= LOWEST + HEIGHT >> 4; y++) {
            SectionPos section = SectionPos.of(chunkX, y, chunkZ);
            engine.updateSectionStatus(
                    section, blocksOfSection.getOrDefault(section.asLong(), 0) == 0);
            DataLayer known =
                    server.engine.getLayerListener(LightLayer.BLOCK).getDataLayerData(section);
            engine.queueSectionData(
                    LightLayer.BLOCK, section, known == null ? new DataLayer() : known.copy());
        }
        engine.runLightUpdates();
    }

    /** Takes a chunk out of view: its blocks at once, its light with {@link #unloadLight}. */
    void unload(int chunkX, int chunkZ) {
        chunks.remove(ChunkPos.pack(chunkX, chunkZ));
        unloaded.add(ChunkPos.pack(chunkX, chunkZ));
        blocks.keySet().removeIf(pos -> isIn(pos, chunkX, chunkZ));
    }

    /** The second half of {@link #unload}. */
    void unloadLight(int chunkX, int chunkZ) {
        engine.setLightEnabled(new ChunkPos(chunkX, chunkZ), false);
        for (int y = (LOWEST >> 4) - 1; y <= LOWEST + HEIGHT >> 4; y++) {
            SectionPos section = SectionPos.of(chunkX, y, chunkZ);
            engine.queueSectionData(LightLayer.BLOCK, section, null);
            engine.updateSectionStatus(section, true);
            blocksOfSection.remove(section.asLong());
        }
        engine.runLightUpdates();
    }

    /** Returns the places of all light blocks. */
    Set<BlockPos> lightBlocks() {
        Set<BlockPos> places = new HashSet<>();
        blocks.forEach((pos, block) -> {
            if (block.is(Blocks.LIGHT)) {
                places.add(pos);
            }
        });
        return places;
    }

    private static boolean isIn(BlockPos pos, int chunkX, int chunkZ) {
        return pos.getX() >> 4 == chunkX && pos.getZ() >> 4 == chunkZ;
    }

    private void change(BlockPos pos, BlockState block) {
        if (unloaded.contains(ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4))) {
            return;
        }
        BlockState before = level.getBlockState(pos);
        if (before == block) {
            return;
        }
        long section = SectionPos.asLong(pos);
        chunk(pos.getX() >> 4, pos.getZ() >> 4);
        int count = blocksOfSection.getOrDefault(section, 0);
        int newCount = count + (block.isAir() ? 0 : 1) - (before.isAir() ? 0 : 1);
        if (block.is(Blocks.AIR)) {
            blocks.remove(pos);
        } else {
            blocks.put(pos.immutable(), block);
        }
        blocksOfSection.put(section, newCount);
        if ((count == 0) != (newCount == 0)) {
            engine.updateSectionStatus(SectionPos.of(section), newCount == 0);
        }
        engine.checkBlock(pos);
    }

    // ---- HeadlightField.World ----

    @Override
    public BlockState block(BlockPos pos) {
        boolean known = !unloaded.contains(ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4));
        return known ? level.getBlockState(pos) : Blocks.VOID_AIR.defaultBlockState();
    }

    @Override
    public void put(BlockPos pos, BlockState block) {
        writes++;
        change(pos, block);
    }

    @Override
    public int light(BlockPos pos) {
        return engine.getLayerListener(LightLayer.BLOCK).getLightValue(pos);
    }

    @Override
    public void checkLight(BlockPos pos) {
        checks++;
        engine.getLayerListener(LightLayer.BLOCK).checkBlock(pos);
    }

    @Override
    public void spreadLight() {
        engine.runLightUpdates();
    }

    @Override
    public void drawAgain(long section) {
        drawnAgain.add(section);
    }

    // ---- LightChunkGetter ----

    @Override
    public @Nullable LightChunk getChunkForLighting(int x, int z) {
        return unloaded.contains(ChunkPos.pack(x, z)) ? null : chunk(x, z);
    }

    private Chunk chunk(int x, int z) {
        return chunks.computeIfAbsent(
                ChunkPos.pack(x, z),
                _ -> {
                    engine.setLightEnabled(new ChunkPos(x, z), true);
                    return new Chunk();
                });
    }

    @Override
    public BlockGetter getLevel() {
        return level;
    }

    @Override
    public void onLightUpdate(LightLayer layer, SectionPos pos) {
        dirtySections.add(pos.asLong());
    }

    private class Level implements BlockGetter {
        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            if (pos.getY() < LOWEST || pos.getY() >= LOWEST + HEIGHT) {
                return Blocks.VOID_AIR.defaultBlockState();
            }
            return blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState());
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        public int getHeight() {
            return HEIGHT;
        }

        @Override
        public int getMinY() {
            return LOWEST;
        }
    }

    /** All chunks read the same blocks. */
    private final class Chunk extends Level implements LightChunk {
        @Override
        public void findBlockLightSources(BiConsumer<BlockPos, BlockState> consumer) {}

        @Override
        public ChunkSkyLightSources getSkyLightSources() {
            throw new UnsupportedOperationException("This world has no sky light");
        }
    }
}
