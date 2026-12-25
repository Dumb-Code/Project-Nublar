package net.dumbcode.projectnublar.clientgametest;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.WorldTypeEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * The regular world of the vehicle scenes: hills, trees, water and caves, and every graphics option
 * at its most. The system property {@code nublar.clientgametest.regular} switches it on, which
 * {@code -PclientGameTestRegular=true} sets; without it the scenes have their flat world. GameTest
 * thread only, but for {@link #level}, which runs on the server thread.
 */
final class RegularWorld {
    /** Whether the scenes run in the regular world. */
    static final boolean IS_ON = Boolean.getBoolean("nublar.clientgametest.regular");

    /**
     * The height of what stands on the ground: 128 blocks above that of the flat world, so each
     * block has the same place in its chunk section.
     */
    static final int GROUND_Y = 68;

    /** The land of this seed is nearly level at this height where the scenes have their roads. */
    private static final String SEED = "298";

    private static final int CHUNK_LIMIT_TICKS = 24_000;

    /** Water and holes below the ground are filled up to this depth. */
    private static final int DEPTH = 24;

    /** No drops and no updates of the neighbours. */
    private static final int BLOCK_FLAGS =
            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

    private RegularWorld() {
        throw new AssertionError("No instances");
    }

    /** Makes the creative world of the seed, with a day that stands still and no new mobs. */
    static TestSingleplayerContext create(ClientGameTestContext context) {
        return context.worldBuilder()
                .setUseConsistentSettings(false)
                .adjustSettings(RegularWorld::configure)
                .create();
    }

    private static void configure(WorldCreationUiState settings) {
        ClientGameTestScreenshots.configureWorld(settings);
        settings.setSeed(SEED);
        var presets =
                settings.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET);
        settings.setWorldType(new WorldTypeEntry(presets.getOrThrow(WorldPresets.NORMAL)));
        GameRules rules = settings.getGameRules();
        rules.set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, null);
        rules.set(GameRules.ADVANCE_TIME, false, null);
        rules.set(GameRules.ADVANCE_WEATHER, false, null);
        rules.set(GameRules.SPAWN_MOBS, false, null);
    }

    /** Sets every graphics option to its most until the restore. */
    static Restore graphics(ClientGameTestContext context) {
        Restore before = FramePerformance.mostGraphics(context);
        FramePerformance.logSettings(context, "the regular world");
        return before;
    }

    /** Waits until the client has the land up to the horizon and has drawn what is in view. */
    static void settle(ClientGameTestContext context, TestSingleplayerContext world) {
        FramePerformance.awaitChunks(context, world, CHUNK_LIMIT_TICKS);
    }

    /**
     * Makes a level lawn: cuts off what is higher, trees too, and fills water and holes. Its chunks
     * are loaded afterwards.
     */
    static void level(ServerLevel level, int x0, int z0, int x1, int z1) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        int cut = 0;
        int filled = 0;
        var place = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                level.getChunk(x >> 4, z >> 4);
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = top; y >= GROUND_Y; y--) {
                    if (!level.getBlockState(place.set(x, y, z)).isAir()) {
                        level.setBlock(place, air, BLOCK_FLAGS);
                        cut++;
                    }
                }
                level.setBlock(place.set(x, GROUND_Y - 1, z), grass, BLOCK_FLAGS);
                for (int y = GROUND_Y - 2; y >= GROUND_Y - DEPTH; y--) {
                    if (level.getBlockState(place.set(x, y, z)).isSolidRender()) {
                        break;
                    }
                    level.setBlock(place, dirt, BLOCK_FLAGS);
                    filled++;
                }
            }
        }
        Constants.LOG.info(
                "Playtest: the lawn from {} {} to {} {}: {} blocks cut, {} filled",
                x0,
                z0,
                x1,
                z1,
                cut,
                filled);
    }
}
