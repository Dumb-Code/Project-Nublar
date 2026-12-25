package net.dumbcode.projectnublar.clientgametest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.DepthBand;
import net.dumbcode.projectnublar.api.fossil.FossilTable;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.api.fossil.SpeciesPieces;
import net.dumbcode.projectnublar.block.AmberOreBlock;
import net.dumbcode.projectnublar.block.FossilBlock;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.worldgen.FossilForm;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.WorldTypeEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Generates seven worlds with one fixed seed (default, then single-biome desert, badlands,
 * jungle, forest, taiga and swamp), counts every fossil and amber ore in the same 100 chunks of
 * each (chunks 0 to 9 on x and z), and writes the ore amount report (lead answer G1). The default
 * world's 100 chunks hold only plains and hills chunks, so the forest, taiga and swamp worlds
 * give those biome groups (backlog D543). Lines: "100
 * chunks in a listed biome at the right depth ... an unlisted biome gives zero" and "A debug count
 * over a badlands column: Dilophosaurus only from y -20 to 30, no fossil from y 31 to 34".
 *
 * <p>Code checks, per world: all 100 chunks generate in full; every fossil ore lies in its
 * species' depth band and carries a biome group its species lists; every amber ore carries the
 * period of its layer. Desert: more than zero fossil ores, all of the desert group. Badlands:
 * from y -20 to 30 only Dilophosaurus, Dilophosaurus only there, none from y 31 to 34, and at
 * least one Dilophosaurus. Jungle: zero fossil and zero amber ores, in chunks that hold stone.
 * Forest, taiga and swamp: every ore carries that world's group.
 * The report is written before the checks fail, so its numbers survive a failed run.
 *
 * <p>Report: {@code build/playtest/F1.1/ore-amount.txt} in the repository (found from the run
 * folder {@code fabric/build/run/clientGameTest}). Its first line says that only the default world
 * shows what a player sees. Per world, default first, with the world's name on every line, in
 * all, per species and per biome group (with the chunks of each group), and for amber ore: the
 * blocks per chunk (mean over the 100 chunks), the chunks that hold at least one such block that
 * touches air ("N of M chunks (1 in K)"), and the blocks that touch air per chunk; then the config
 * values of the run (backlog D541, D542, D543). A chunk's biome group is the fossil group of the
 * biome at the surface of its centre column, the biome a player sees there. The log and
 * {@code screenshots/fossil-counts.txt} in the run folder give each world's total and air-exposed
 * blocks per chunk for both ores.
 *
 * <p>The report also counts each chunk with a fossil or amber ore touching air once, even if
 * both ores touch air there. It gives the number of chunks already loaded before
 * {@code forceload} and the rough time from the command until all 100 are loaded. The test
 * cannot tell which chunks were generated during world creation. No check depends on the time.
 *
 * <ul>
 * <li>{@code f15b_desert_temple.png} shows a generated sandstone desert temple from above
 * and to one side. The block scan checks its blocks and buried chamber for both ores.</li>
 * <li>{@code f1_1_desert_exposed_vein.png} shows an underground pocket in a desert world, lit as
 * by night vision, with the HUD hidden: the stone, sandstone or deepslate in front of a fossil
 * vein is cut away, so several fossil ores (host stone with a bone overlay) of one vein stand in
 * or on the back wall near the centre of the picture; some may float in the open pocket. The
 * camera is in air (checked), and its line to the centre block first meets a fossil ore
 * (checked). No block shows the magenta and black missing texture.</li>
 * <li>{@code f14c_default_cave_fossil.png} (F1.4c P5): a natural cave of the default world, lit as
 * by night vision, with the HUD hidden: a fossil ore (host stone with a bone overlay) in the cave
 * wall near the centre of the picture. The camera is in the cave's air (checked) and its line to
 * the ore first meets the ore (checked); the test changed no block of this world (checked: the
 * blocks around the ore and the camera are the same before and after the picture).</li>
 * <li>{@code f14c_default_cave_amber.png} (F1.4c P5): the same for an Amber Ore block in a cave
 * wall.</li>
 * </ul>
 *
 * <p>In the default world, 37 to 43 of the 100 chunks show a fossil or Amber Ore beside air. The
 * fossil count stays within 3% of F1.4c, and the amber count within 10% of 127. F1.14 (P18) doubled
 * the chance of an amber vein. The first run after it counted 127 here, where F1.4c had 52, and
 * 1.16 amber blocks per chunk over the six worlds that have ore. A hundred chunks hold only about
 * 50 veins, so this one world is not exactly twice the old one.
 *
 * <p>F1.14 P18: amber is twice as common, so 94 to 114 amber blocks are in the 100 chunks, twice
 * the F1.4c count of 52 within 10%. More chunks show an ore than before. The first run measures
 * both numbers: write them here as the new count and the new limits of the chunks.
 */
public final class FossilWorldCountClientGameTest implements FabricClientGameTest {
    // GUESS: the plan asks for "a fixed seed" and names none; any fixed number serves.
    private static final String SEED = "20261130";
    private static final int TEMPLE_SEARCH_RADIUS = 32;
    private static final int TEMPLE_MARGIN = 1;
    private static final int TEMPLE_BELOW = 16;

    /** "100 chunks" (plan, playtest row 3): chunks 0 to 9 on x and on z. */
    private static final int CHUNKS_PER_SIDE = 10;
    private static final int CHUNK_COUNT = CHUNKS_PER_SIDE * CHUNKS_PER_SIDE;
    private static final List<Direction> FACES = List.of(Direction.values());
    // GUESS: 6,000 ticks (5 minutes) for 100 new chunks; a player PC generates them well within it.
    private static final int GENERATION_TIMEOUT_TICKS = 6_000;
    /** The badlands column of the backlog line: Dilophosaurus layers, then the empty gap. */
    private static final int DILOPHOSAURUS_MIN_Y = -20;
    private static final int DILOPHOSAURUS_MAX_Y = 30;
    private static final int GAP_MIN_Y = 31;
    private static final int GAP_MAX_Y = 34;
    private static final Identifier DILOPHOSAURUS = Constants.modLoc("dilophosaurus");
    /** Half the side of the cube around a fossil in which the vein for the picture is counted. */
    private static final int VEIN_RADIUS = 2;
    /** Half the side of the pocket cut in front of the vein. */
    private static final int POCKET_RADIUS = 3;
    private static final int POCKET_DEPTH = 5;
    /** One second for anything that would fall or flow back into the pocket to show itself. */
    private static final int POCKET_SETTLE_TICKS = 20;
    private static final int MAX_LISTED_VIOLATIONS = 20;
    private static final int MIN_CHUNKS_SHOWING_ORE = 37;
    private static final int MAX_CHUNKS_SHOWING_ORE = 43;
    // F1.4c totals for the same 100 chunks of the default world.
    private static final int FOSSIL_BLOCK_BASELINE = 584;
    /** Measured on 2026-12-24, after F1.14 doubled the chance of a vein (P18). */
    private static final int AMBER_BLOCK_BASELINE = 127;
    private static final int FOSSIL_TOLERANCE_PERCENT = 3;
    private static final int AMBER_TOLERANCE_PERCENT = 10;
    /** The most cave exposures of each ore kept as camera candidates. */
    private static final int MAX_CAVE_CANDIDATES = 200;
    /** The farthest the camera stands from the ore, in blocks of cave air. */
    private static final int MAX_CAMERA_BLOCKS = 4;
    private static final int MIN_CAMERA_BLOCKS = 2;
    /** Half the side of the box whose blocks must not change for a cave picture. */
    private static final int UNCHANGED_RADIUS = 6;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(FossilWorldCountClientGameTest.class)) {
            return;
        }
        List<WorldCount> counts = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        for (Scene scene : Scene.values()) {
            try (TestSingleplayerContext world = context.worldBuilder()
                    .setUseConsistentSettings(false)
                    .adjustSettings(settings(scene))
                    .create()) {
                counts.add(generateAndCount(world, scene));
                if (scene == Scene.DEFAULT) {
                    addProblem(failures, "cave fossil picture", photographCave(context, world,
                            counts.getLast().caveFossils(), "f14c_default_cave_fossil"));
                    addProblem(failures, "cave amber picture", photographCave(context, world,
                            counts.getLast().caveAmber(), "f14c_default_cave_amber"));
                }
                if (scene == Scene.DESERT) {
                    try {
                        photographTemple(context, world);
                    } catch (IllegalStateException failure) {
                        failures.add("Desert temple: " + failure.getMessage());
                    }
                    String pictureProblem = photographVein(context, world, counts.getLast());
                    if (pictureProblem != null) {
                        failures.add(scene.label + " picture: " + pictureProblem);
                    }
                }
            }
        }
        Path root = context.computeOnClient(
                client -> repositoryRoot(client.gameDirectory.toPath()));
        writeReport(root.resolve("build/playtest/F1.1/ore-amount.txt"), counts);
        writeRates(root.resolve("fabric/build/run/clientGameTest/screenshots/fossil-counts.txt"),
                counts);
        for (WorldCount count : counts) {
            failures.addAll(count.violations());
        }
        if (!failures.isEmpty()) {
            throw new IllegalStateException(failures.size() + " fossil world checks failed: "
                    + String.join("; ", failures.subList(0,
                    Math.min(failures.size(), MAX_LISTED_VIOLATIONS))));
        }
    }

    private static void photographTemple(ClientGameTestContext context, TestSingleplayerContext world) {
        BlockPos centre = world.getServer().computeOnServer(server -> inspectTemple(server.overworld()));
        world.getServer().runCommand("gamemode spectator @p");
        world.getServer().runCommand(String.format(Locale.ROOT,
                "tp @p %d %d %d facing %d %d %d",
                centre.getX() - 22, centre.getY() + 17, centre.getZ() - 22,
                centre.getX(), centre.getY(), centre.getZ()));
        world.getConnection().waitForClientboundPackets();
        world.getConnection().waitForChunksRender();
        setHudHidden(context, true);
        try {
            ClientGameTestScreenshots.capture(context, "f15b_desert_temple");
        } finally {
            setHudHidden(context, false);
            world.getServer().runCommand("gamemode creative @p");
        }
    }

    private static BlockPos inspectTemple(ServerLevel level) {
        var pyramid = level.registryAccess().lookupOrThrow(Registries.STRUCTURE)
                .getOrThrow(BuiltinStructures.DESERT_PYRAMID);
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(
                level, HolderSet.direct(pyramid), BlockPos.ZERO, TEMPLE_SEARCH_RADIUS, false);
        require(found != null, "No desert temple found in the desert world");
        var chunk = ChunkPos.containing(found.getFirst());
        level.getChunk(chunk.x(), chunk.z());
        var starts = level.structureManager().startsForStructure(
                chunk, structure -> structure == pyramid.value());
        require(!starts.isEmpty(), "The located desert temple has no structure start");
        var temple = starts.getFirst();
        require(temple.isValid(), "The located desert temple has no pieces");
        // The start keeps the box that it had before the temple was built, with its floor at y 64.
        // Only the temple's one piece has the height at which it stands.
        var box = temple.getPieces().getFirst().getBoundingBox();
        var from = new BlockPos(box.minX() - TEMPLE_MARGIN, box.minY() - TEMPLE_BELOW,
                box.minZ() - TEMPLE_MARGIN);
        var to = new BlockPos(box.maxX() + TEMPLE_MARGIN, box.maxY() + TEMPLE_MARGIN,
                box.maxZ() + TEMPLE_MARGIN);
        // Finish all touching chunks first so across-chunk veins have already generated.
        for (int x = from.getX() >> 4; x <= to.getX() >> 4; x++) {
            for (int z = from.getZ() >> 4; z <= to.getZ() >> 4; z++) {
                level.getChunk(x, z);
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            if (isOre(level.getBlockState(pos))) {
                throw new IllegalStateException("Ore at " + pos + " in the desert temple");
            }
        }
        return box.getCenter();
    }

    private static Consumer<WorldCreationUiState> settings(Scene scene) {
        return settings -> {
            settings.setGameMode(SelectedGameMode.CREATIVE);
            settings.getGameRules().set(GameRules.SEND_COMMAND_FEEDBACK, false, null);
            settings.setSeed(SEED);
            Registry<WorldPreset> presets = settings.getSettings().worldgenLoadContext()
                    .lookupOrThrow(Registries.WORLD_PRESET);
            if (scene.biome == null) {
                settings.setWorldType(new WorldTypeEntry(presets.getOrThrow(WorldPresets.NORMAL)));
                return;
            }
            settings.setWorldType(new WorldTypeEntry(
                    presets.getOrThrow(WorldPresets.SINGLE_BIOME_SURFACE)));
            // What the Single Biome preset's editor does when a player picks the biome.
            settings.updateDimensions((registries, dimensions) -> dimensions
                    .replaceOverworldGenerator(registries, new NoiseBasedChunkGenerator(
                            new FixedBiomeSource(registries.lookupOrThrow(Registries.BIOME)
                                    .getOrThrow(scene.biome)),
                            registries.lookupOrThrow(Registries.NOISE_SETTINGS)
                                    .getOrThrow(NoiseGeneratorSettings.OVERWORLD))));
        };
    }

    // --- Generation and count ----------------------------------------------------------------

    private static WorldCount generateAndCount(TestSingleplayerContext world, Scene scene) {
        int lastBlock = CHUNKS_PER_SIDE * SectionPos.SECTION_SIZE - 1;
        String command = "forceload add 0 0 " + lastBlock + " " + lastBlock;
        int loadedBefore = world.getServer().computeOnServer(
                server -> loadedChunks(server.overworld()));
        long startNanos = System.nanoTime();
        world.getServer().runCommand(command);
        world.getServer().waitFor(server -> loadedChunks(server.overworld()) == CHUNK_COUNT,
                GENERATION_TIMEOUT_TICKS);
        long elapsedNanos = System.nanoTime() - startNanos;
        ChunkLoad load = new ChunkLoad(loadedBefore,
                (double) elapsedNanos / TimeUnit.SECONDS.toNanos(1));
        return world.getServer().computeOnServer(server -> count(server.overworld(), scene, load));
    }

    private static int loadedChunks(ServerLevel level) {
        int loaded = 0;
        for (int x = 0; x < CHUNKS_PER_SIDE; x++) {
            for (int z = 0; z < CHUNKS_PER_SIDE; z++) {
                if (level.getChunkSource().getChunkNow(x, z) != null) {
                    loaded++;
                }
            }
        }
        return loaded;
    }

    private static WorldCount count(ServerLevel level, Scene scene, ChunkLoad load) {
        FossilTable table = FossilTable.current();
        Map<Identifier, FossilTable.Entry> entries = new HashMap<>();
        for (FossilTable.Entry entry : table.species()) {
            entries.put(entry.species(), entry);
        }
        Tally tally = new Tally(scene, table, entries);
        for (int chunkX = 0; chunkX < CHUNKS_PER_SIDE; chunkX++) {
            for (int chunkZ = 0; chunkZ < CHUNKS_PER_SIDE; chunkZ++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) {
                    tally.violation("Chunk " + chunkX + ", " + chunkZ + " is not loaded");
                    continue;
                }
                tally.startChunk(surfaceGroup(level, chunk));
                scanChunk(level, chunk, tally);
                tally.finishChunk();
            }
        }
        tally.finish();
        return tally.result(load);
    }

    /**
     * The fossil group of the biome at the surface of the chunk's centre column, or null for a
     * biome in no group. This is the biome a player sees above the chunk's fossils.
     */
    private static @Nullable BiomeGroup surfaceGroup(ServerLevel level, LevelChunk chunk) {
        int x = chunk.getPos().getMiddleBlockX();
        int z = chunk.getPos().getMiddleBlockZ();
        int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        return BiomeGroup.of(level.getBiome(new BlockPos(x, y, z)));
    }

    private static void scanChunk(ServerLevel level, LevelChunk chunk, Tally tally) {
        LevelChunkSection[] sections = chunk.getSections();
        int baseX = chunk.getPos().getMinBlockX();
        int baseZ = chunk.getPos().getMinBlockZ();
        for (int index = 0; index < sections.length; index++) {
            LevelChunkSection section = sections[index];
            if (section.hasOnlyAir()) {
                continue;
            }
            if (section.maybeHas(state -> state.is(Blocks.STONE))) {
                tally.stoneSections++;
            }
            if (!section.maybeHas(FossilWorldCountClientGameTest::isOre)) {
                continue;
            }
            int baseY = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index));
            for (int y = 0; y < SectionPos.SECTION_SIZE; y++) {
                for (int z = 0; z < SectionPos.SECTION_SIZE; z++) {
                    for (int x = 0; x < SectionPos.SECTION_SIZE; x++) {
                        BlockState state = section.getBlockState(x, y, z);
                        if (isOre(state)) {
                            BlockPos pos = new BlockPos(baseX + x, baseY + y, baseZ + z);
                            boolean exposed = touchesAir(level, pos);
                            tally.add(pos, state, exposed);
                            if (exposed) {
                                tally.addCave(pos, state, caveFace(level, pos));
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean isOre(BlockState state) {
        Block block = state.getBlock();
        return block instanceof FossilBlock || block instanceof AmberOreBlock;
    }

    private static boolean touchesAir(ServerLevel level, BlockPos pos) {
        for (Direction face : FACES) {
            BlockState neighbor = level.getBlockState(pos.relative(face));
            if (neighbor.is(Blocks.AIR) || neighbor.is(Blocks.CAVE_AIR)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns a face of the ore that touches cave air: air below the surface of its column, as
     * the world surface heightmap has it. Null when no face does.
     */
    private static @Nullable Direction caveFace(ServerLevel level, BlockPos pos) {
        for (Direction face : FACES) {
            BlockPos next = pos.relative(face);
            BlockState neighbor = level.getBlockState(next);
            if ((neighbor.is(Blocks.AIR) || neighbor.is(Blocks.CAVE_AIR))
                    && next.getY() < level.getHeight(Heightmap.Types.WORLD_SURFACE, next.getX(),
                    next.getZ()) - 1) {
                return face;
            }
        }
        return null;
    }

    // --- The default world's cave pictures (F1.4c P5) -------------------------------------------

    private static void addProblem(List<String> failures, String what, @Nullable String problem) {
        if (problem != null) {
            failures.add(Scene.DEFAULT.label + " " + what + ": " + problem);
        }
    }

    /**
     * Photographs the first ore of the list that a camera in its cave can see, with no block
     * changed. Returns why no picture could be taken, or null once it is taken.
     */
    private static @Nullable String photographCave(ClientGameTestContext context,
                                                   TestSingleplayerContext world,
                                                   List<Exposure> exposures, String picture) {
        if (exposures.isEmpty()) {
            return "no ore of the 100 chunks touches cave air";
        }
        world.getServer().runCommand("gamemode spectator @p");
        world.getServer().runCommand("effect give @p minecraft:night_vision infinite 0 true");
        String last = null;
        for (Exposure exposure : exposures) {
            BlockPos eye = world.getServer().computeOnServer(
                    server -> cameraBlock(server.overworld(), exposure));
            if (eye == null) {
                last = "no room for the camera in front of " + exposure.pos();
                continue;
            }
            Map<BlockPos, BlockState> before = world.getServer().computeOnServer(
                    server -> blocksAround(server.overworld(), exposure.pos()));
            double eyeHeight = world.getServer().computeOnServer(server -> (double) world
                    .getConnection().getServerPlayer().getEyeHeight());
            Vec3 target = Vec3.atCenterOf(exposure.pos());
            world.getServer().runCommand(String.format(Locale.ROOT,
                    "execute anchored eyes run tp @p %.2f %.2f %.2f facing %.2f %.2f %.2f",
                    eye.getX() + 0.5D, eye.getY() + 0.5D - eyeHeight, eye.getZ() + 0.5D,
                    target.x, target.y, target.z));
            world.getConnection().waitForClientboundPackets();
            world.getConnection().waitForChunksRender();
            context.waitTicks(2);
            String blocked = context.computeOnClient(client -> caveViewProblem(client, exposure));
            if (blocked != null) {
                last = blocked;
                continue;
            }
            setHudHidden(context, true);
            try {
                ClientGameTestScreenshots.capture(context, picture);
            } finally {
                setHudHidden(context, false);
            }
            Map<BlockPos, BlockState> after = world.getServer().computeOnServer(
                    server -> blocksAround(server.overworld(), exposure.pos()));
            return before.equals(after) ? null
                    : "a block near the ore at " + exposure.pos() + " changed during the picture";
        }
        return last;
    }

    /** Returns the farthest cave air block in front of the ore's open face, or null. */
    private static @Nullable BlockPos cameraBlock(ServerLevel level, Exposure exposure) {
        BlockPos camera = null;
        for (int blocks = 1; blocks <= MAX_CAMERA_BLOCKS; blocks++) {
            BlockPos pos = exposure.pos().relative(exposure.face(), blocks);
            if (!level.getBlockState(pos).isAir()) {
                break;
            }
            if (blocks >= MIN_CAMERA_BLOCKS) {
                camera = pos.immutable();
            }
        }
        return camera;
    }

    private static Map<BlockPos, BlockState> blocksAround(ServerLevel level, BlockPos centre) {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-UNCHANGED_RADIUS,
                -UNCHANGED_RADIUS, -UNCHANGED_RADIUS), centre.offset(UNCHANGED_RADIUS,
                UNCHANGED_RADIUS, UNCHANGED_RADIUS))) {
            blocks.put(pos.immutable(), level.getBlockState(pos));
        }
        return blocks;
    }

    /** Says why the camera cannot see the ore, or null when it is in air and sees the ore first. */
    private static @Nullable String caveViewProblem(Minecraft client, Exposure exposure) {
        Vec3 eye = client.player.getEyePosition();
        BlockState atEye = client.level.getBlockState(BlockPos.containing(eye));
        if (!atEye.isAir()) {
            return "the camera at " + eye + " is inside " + atEye;
        }
        BlockHitResult hit = client.level.clip(new ClipContext(eye, Vec3.atCenterOf(exposure.pos()),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, client.player));
        if (hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(exposure.pos())) {
            return "the line from the camera to the ore at " + exposure.pos() + " first meets "
                    + client.level.getBlockState(hit.getBlockPos()) + " at " + hit.getBlockPos();
        }
        return null;
    }

    // --- The desert picture --------------------------------------------------------------------

    /**
     * Opens a pocket in front of the densest desert vein and photographs it. Returns why the
     * picture could not show the vein, or null once it is taken; the report is written either way.
     */
    private static @Nullable String photographVein(ClientGameTestContext context,
                                                   TestSingleplayerContext world,
                                                   WorldCount desert) {
        BlockPos vein = desert.showcase();
        if (vein == null) {
            // The desert check already fails on zero fossils; there is nothing to show.
            return null;
        }
        world.getServer().runOnServer(server -> {
            cutPocket(server.overworld(), vein);
            ServerPlayer player = world.getConnection().getServerPlayer();
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        });
        world.getServer().runCommand("effect give @p minecraft:night_vision infinite 0 true");
        double eyeHeight = world.getServer().computeOnServer(server -> (double) world
                .getConnection().getServerPlayer().getEyeHeight());
        double x = vein.getX() + 0.5D;
        double z = vein.getZ() - POCKET_DEPTH + 0.5D;
        double feetY = vein.getY() + 0.5D - eyeHeight;
        world.getServer().runCommand(String.format(Locale.ROOT,
                "execute anchored eyes run tp @p %.2f %.2f %.2f facing %.2f %.2f %.2f", x, feetY,
                z, x, vein.getY() + 0.5D, vein.getZ() + 0.5D));
        context.waitTicks(POCKET_SETTLE_TICKS);
        String refilled = world.getServer().computeOnServer(
                server -> pocketProblem(server.overworld(), vein));
        if (refilled != null) {
            return refilled;
        }
        world.getConnection().waitForClientboundPackets();
        world.getConnection().waitForChunksRender();
        context.waitTicks(2);
        String blocked = context.computeOnClient(client -> viewProblem(client, vein));
        if (blocked != null) {
            return blocked;
        }
        setHudHidden(context, true);
        try {
            ClientGameTestScreenshots.capture(context, "f1_1_desert_exposed_vein");
        } finally {
            setHudHidden(context, false);
        }
        return null;
    }

    /**
     * Clears every block that is not a fossil ore in a box that runs from the vein's own layer
     * {@value #POCKET_DEPTH} blocks to the north, so the vein faces an open pocket. The flags
     * send the change to the client but skip the neighbours' shape updates, so no sand or gravel
     * starts to fall and no fluid starts to flow into the pocket.
     */
    private static void cutPocket(ServerLevel level, BlockPos vein) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos pos : pocket(vein)) {
            if (!(level.getBlockState(pos).getBlock() instanceof FossilBlock)) {
                level.setBlock(pos, air, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    private static Iterable<BlockPos> pocket(BlockPos vein) {
        return BlockPos.betweenClosed(vein.offset(-POCKET_RADIUS, -POCKET_RADIUS, -POCKET_DEPTH),
                vein.offset(POCKET_RADIUS, POCKET_RADIUS, -1));
    }

    /** Names a block other than air or fossil ore that came back into the pocket, or null. */
    private static @Nullable String pocketProblem(ServerLevel level, BlockPos vein) {
        for (BlockPos pos : pocket(vein)) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && !(state.getBlock() instanceof FossilBlock)) {
                return "the pocket in front of the vein at " + vein + " holds " + state + " at "
                        + pos.immutable() + " after " + POCKET_SETTLE_TICKS + " ticks";
            }
        }
        return null;
    }

    /**
     * Says why the camera cannot see the vein, or null when it sits in air and its line to the
     * vein first meets a fossil ore.
     */
    private static @Nullable String viewProblem(Minecraft client, BlockPos vein) {
        Vec3 eye = client.player.getEyePosition();
        BlockState atEye = client.level.getBlockState(BlockPos.containing(eye));
        if (!atEye.isAir()) {
            return "the camera at " + eye + " is inside " + atEye;
        }
        BlockHitResult hit = client.level.clip(new ClipContext(eye, Vec3.atCenterOf(vein),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, client.player));
        BlockState first = client.level.getBlockState(hit.getBlockPos());
        if (hit.getType() != HitResult.Type.BLOCK || !(first.getBlock() instanceof FossilBlock)) {
            return "the line from the camera to the vein at " + vein + " first meets " + first
                    + " at " + hit.getBlockPos();
        }
        return null;
    }

    private static void setHudHidden(ClientGameTestContext context, boolean hidden) {
        context.runOnClient(client -> {
            if (client.gui.hud.isHidden() != hidden) {
                client.gui.hud.toggle();
            }
        });
        context.waitTicks(1);
    }

    // --- The report ----------------------------------------------------------------------------

    private static Path repositoryRoot(Path gameDirectory) {
        // The run folder is <repository>/fabric/build/run/clientGameTest.
        Path root = gameDirectory.toAbsolutePath().normalize().getParent().getParent()
                .getParent().getParent();
        require(Files.isRegularFile(root.resolve("settings.gradle")), "No repository at " + root
                + " above the run folder " + gameDirectory);
        return root;
    }

    private static void writeReport(Path file, List<WorldCount> counts) {
        StringBuilder text = new StringBuilder();
        text.append("Only the default world shows what a player sees. Every world named")
                .append(" \"test world\" has one biome only and does not.\n");
        text.append("Fossil count report (FossilWorldCountClientGameTest, Fabric client)\n");
        text.append("Seed ").append(SEED).append("; chunks 0 to 9 on x and z (")
                .append(CHUNK_COUNT).append(" chunks per world); per chunk = mean over the")
                .append(" chunks.\n");
        text.append("Touches air = one of the six faces meets air or cave air. \"Chunks with a")
                .append(" block touching air\" counts each chunk once, however many such blocks")
                .append(" it holds.\n");
        text.append("A chunk's biome")
                .append(" group = the fossil group of the biome at the surface of its centre")
                .append(" column.\n");
        text.append("The default world's chunks at this seed hold no forest, taiga or swamp")
                .append(" chunk, so the all-forest, all-taiga and all-swamp test worlds give")
                .append(" those groups.\n\n");
        for (WorldCount count : counts) {
            appendWorld(text, count);
        }
        appendConfig(text);
        writeText(file, text);
        Constants.LOG.info("Wrote the F1.1 ore amount report to {}", file);
    }

    private static void writeRates(Path file, List<WorldCount> counts) {
        StringBuilder text = new StringBuilder();
        for (WorldCount count : counts) {
            String line = String.format(Locale.ROOT,
                    "%s (%d chunks) blocks per chunk: fossil %s, fossil touching air %s, "
                            + "amber %s, amber touching air %s",
                    count.name(), count.chunks(), perChunk(count.fossils(), count),
                    perChunk(count.fossilAir().blocks(), count), perChunk(count.amber(), count),
                    perChunk(count.amberAir().blocks(), count));
            Constants.LOG.info("{}", line);
            text.append(line).append('\n');
        }
        writeText(file, text);
    }

    private static void writeText(Path file, CharSequence text) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, text);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write ore counts to " + file, e);
        }
    }

    private static void appendWorld(StringBuilder text, WorldCount count) {
        String world = count.name() + " | ";
        text.append(world).append(count.chunks()).append(" chunks\n");
        text.append(world).append(String.format(Locale.ROOT,
                "all %d chunks loaded after %.1f s (%d were loaded before the command)\n",
                CHUNK_COUNT, count.load().elapsedSeconds(), count.load().loadedBefore()));
        text.append(world).append("all fossils | ")
                .append(blocksAndAir(count.fossils(), count.fossilAir(), count.chunks()))
                .append('\n');
        text.append(world).append("fossil or amber ore | chunks with a block touching air: ")
                .append(chunksOf(count.chunksWithExposedOre(), count.chunks())).append('\n');
        for (Map.Entry<Identifier, Integer> species : count.bySpecies().entrySet()) {
            AirCount air = count.airBySpecies().getOrDefault(species.getKey(), AirCount.NONE);
            text.append(world).append("species ").append(species.getKey().getPath())
                    .append(" | ").append(blocksAndAir(species.getValue(), air, count.chunks()))
                    .append('\n');
        }
        for (BiomeGroup group : BiomeGroup.values()) {
            appendGroup(text, world, group.getSerializedName(),
                    count.byGroup().getOrDefault(group, GroupCount.EMPTY));
        }
        appendGroup(text, world, "no fossil group (biomes no species lists)",
                count.noGroup());
        text.append(world).append("amber ore | ")
                .append(blocksAndAir(count.amber(), count.amberAir(), count.chunks()))
                .append('\n');
        text.append(world).append("checks: ").append(count.violations().isEmpty() ? "pass"
                : count.violations().size() + " failed").append("\n\n");
    }

    private static void appendGroup(StringBuilder text, String world, String name,
                                    GroupCount group) {
        text.append(world).append("biome group ").append(name).append(" | ");
        if (group.chunks() == 0) {
            text.append("not in the sample\n");
            return;
        }
        text.append(group.chunks()).append(" chunks | ")
                .append(blocksAndAir(group.fossils(), group.air(), group.chunks()))
                .append('\n');
    }

    /**
     * "0.77 blocks per chunk (77) | chunks with a block touching air: 3 of 100 chunks (1 in 33)
     * | blocks touching air: 0.05 per chunk (5)".
     */
    private static String blocksAndAir(int blocks, AirCount air, int chunks) {
        return perChunk(blocks, chunks) + " blocks per chunk (" + blocks
                + ") | chunks with a block touching air: " + chunksOf(air.chunks(), chunks)
                + " | blocks touching air: " + perChunk(air.blocks(), chunks) + " per chunk ("
                + air.blocks() + ")";
    }

    private static String perChunk(int blocks, WorldCount count) {
        return perChunk(blocks, count.chunks());
    }

    private static String perChunk(int blocks, int chunks) {
        return chunks == 0 ? "n/a"
                : String.format(Locale.ROOT, "%.2f", (double) blocks / chunks);
    }

    /** "N of M chunks (1 in K)", K rounded, for the reader who thinks in chunks dug. */
    private static String chunksOf(int hits, int chunks) {
        String share = hits + " of " + chunks + " chunks";
        if (hits == 0) {
            return share;
        }
        if (hits == chunks) {
            return share + " (every chunk)";
        }
        return share + " (1 in " + Math.round((double) chunks / hits) + ")";
    }

    private static void appendConfig(StringBuilder text) {
        text.append("Config values of this run (the same in every world)\n");
        List<String> keys = new ArrayList<>();
        for (FossilForm form : FossilForm.values()) {
            keys.add(form.configKey());
        }
        keys.add("amber");
        for (String key : keys) {
            text.append("  fossils.ore_rarity.").append(key).append(" = ")
                    .append(NublarConfig.oreRarity(key)).append('\n');
            text.append("  fossils.vein_size.").append(key).append(" = ")
                    .append(NublarConfig.veinSize(key)).append('\n');
        }
        for (Map.Entry<String, Integer> period : NublarConfig.periodLengthsOldestFirst()) {
            text.append("  fossils.periods.").append(period.getKey()).append(".rarity = ")
                    .append(NublarConfig.periodRarity(period.getKey())).append('\n');
        }
        for (Quality quality : Quality.values()) {
            NublarConfig.QualityWeights values = NublarConfig.getQuality(quality.getName());
            text.append("  fossils.qualities.").append(quality.getName()).append(".weight = ")
                    .append(values == null ? "missing" : values.weight().getAsInt()).append('\n');
        }
        text.append("  fossils.quality_spread same / up / down = ")
                .append(NublarConfig.qualitySpreadSame()).append(" / ")
                .append(NublarConfig.qualitySpreadUp()).append(" / ")
                .append(NublarConfig.qualitySpreadDown()).append('\n');
        text.append("  fossils.column_bottom_y / column_top_y = ")
                .append(NublarConfig.fossilColumnBottomY()).append(" / ")
                .append(NublarConfig.fossilColumnTopY()).append('\n');
        text.append("  fossils.exposed_vein_chance = ")
                .append(NublarConfig.fossilExposedVeinChance()).append('\n');
    }

    private static void require(boolean passed, String message) {
        if (!passed) {
            throw new IllegalStateException(message);
        }
    }

    // --- Types ---------------------------------------------------------------------------------

    /**
     * The four worlds of playtest row 3, then one test world for each biome group of backlog
     * D543 that the default world's 100 chunks do not hold (forest, taiga, swamp), with the group
     * each single-biome world must give. The default world comes first: only it shows what a
     * player sees; the others are test worlds.
     */
    private enum Scene {
        DEFAULT("default world (what a player sees)", null, null),
        DESERT("all-desert test world", Biomes.DESERT, BiomeGroup.DESERT),
        BADLANDS("all-badlands test world", Biomes.BADLANDS, BiomeGroup.BADLANDS),
        JUNGLE("all-jungle test world", Biomes.JUNGLE, null),
        FOREST("all-forest test world", Biomes.FOREST, BiomeGroup.FOREST),
        TAIGA("all-taiga test world", Biomes.TAIGA, BiomeGroup.TAIGA),
        SWAMP("all-swamp test world", Biomes.SWAMP, BiomeGroup.SWAMP);

        private final String label;
        private final @Nullable ResourceKey<Biome> biome;
        private final @Nullable BiomeGroup group;

        Scene(String label, @Nullable ResourceKey<Biome> biome, @Nullable BiomeGroup group) {
            this.label = label;
            this.biome = biome;
            this.group = group;
        }
    }

    /** The loaded chunk count before the command and the wait until all chunks are loaded. */
    private record ChunkLoad(int loadedBefore, double elapsedSeconds) {
    }

    /** The counts, loading time and failed checks of one world. */
    private record WorldCount(String name, int chunks, int fossils, AirCount fossilAir,
                              Map<Identifier, Integer> bySpecies,
                              Map<Identifier, AirCount> airBySpecies,
                              Map<BiomeGroup, GroupCount> byGroup, GroupCount noGroup,
                              int amber, AirCount amberAir, int chunksWithExposedOre,
                              ChunkLoad load, List<String> violations,
                              @Nullable BlockPos showcase, List<Exposure> caveFossils,
                              List<Exposure> caveAmber) {
    }

    /** An ore block that touches cave air, and the face that touches it. */
    private record Exposure(BlockPos pos, Direction face) {
    }

    /** Ore blocks that touch air, and the chunks that hold at least one of them. */
    private record AirCount(int blocks, int chunks) {
        static final AirCount NONE = new AirCount(0, 0);

        /** The count of one chunk that holds {@code blocks} such blocks. */
        static AirCount ofChunk(int blocks) {
            return blocks == 0 ? NONE : new AirCount(blocks, 1);
        }

        AirCount plus(AirCount other) {
            return new AirCount(blocks + other.blocks, chunks + other.chunks);
        }
    }

    /** The chunks of one biome group in a world, and the fossil blocks in those chunks. */
    private record GroupCount(int chunks, int fossils, AirCount air) {
        static final GroupCount EMPTY = new GroupCount(0, 0, AirCount.NONE);
        static final GroupCount ONE_FOSSIL = new GroupCount(0, 1, AirCount.NONE);

        GroupCount plus(GroupCount other) {
            return new GroupCount(chunks + other.chunks, fossils + other.fossils,
                    air.plus(other.air));
        }
    }

    /** Counts and checks the ores of one world while its chunks are scanned. Server thread only. */
    private static final class Tally {
        private final Scene scene;
        private final FossilTable table;
        private final Map<Identifier, FossilTable.Entry> entries;
        private final Map<Identifier, Integer> bySpecies = new LinkedHashMap<>();
        private final Map<Identifier, AirCount> airBySpecies = new HashMap<>();
        /** The fossil blocks that touch air in the chunk being scanned, by species. */
        private final Map<Identifier, Integer> chunkAirBySpecies = new HashMap<>();
        private final Map<BiomeGroup, GroupCount> byGroup = new EnumMap<>(BiomeGroup.class);
        private final List<BlockPos> fossilPositions = new ArrayList<>();
        private final List<String> violations = new ArrayList<>();
        private GroupCount noGroup = GroupCount.EMPTY;
        /** The surface group of the chunk being scanned; null for a biome in no group. */
        private @Nullable BiomeGroup chunkGroup;
        private int chunks;
        private int stoneSections;
        private int fossils;
        private AirCount fossilAir = AirCount.NONE;
        private int amber;
        private AirCount amberAir = AirCount.NONE;
        private int chunkFossilAir;
        private int chunkAmberAir;
        private int chunksWithExposedOre;
        private int dilophosaurus;
        private final List<Exposure> caveFossils = new ArrayList<>();
        private final List<Exposure> caveAmber = new ArrayList<>();

        private Tally(Scene scene, FossilTable table, Map<Identifier, FossilTable.Entry> entries) {
            this.scene = scene;
            this.table = table;
            this.entries = entries;
            for (Identifier species : SpeciesPieces.species()) {
                bySpecies.put(species, 0);
            }
        }

        void violation(String message) {
            violations.add(scene.label + ": " + message);
        }

        /** Counts one more chunk; the ores added next lie in it, under its surface group. */
        void startChunk(@Nullable BiomeGroup group) {
            chunks++;
            chunkGroup = group;
        }

        /** Adds the chunk's blocks that touch air, and whether it holds any, to every count. */
        void finishChunk() {
            if (chunkFossilAir > 0 || chunkAmberAir > 0) {
                chunksWithExposedOre++;
            }
            AirCount air = AirCount.ofChunk(chunkFossilAir);
            fossilAir = fossilAir.plus(air);
            addToChunkGroup(new GroupCount(1, 0, air));
            amberAir = amberAir.plus(AirCount.ofChunk(chunkAmberAir));
            for (Map.Entry<Identifier, Integer> species : chunkAirBySpecies.entrySet()) {
                airBySpecies.merge(species.getKey(), AirCount.ofChunk(species.getValue()),
                        AirCount::plus);
            }
            chunkFossilAir = 0;
            chunkAmberAir = 0;
            chunkAirBySpecies.clear();
        }

        private void addToChunkGroup(GroupCount delta) {
            if (chunkGroup == null) {
                noGroup = noGroup.plus(delta);
            } else {
                byGroup.merge(chunkGroup, delta, GroupCount::plus);
            }
        }

        void add(BlockPos pos, BlockState state, boolean exposed) {
            if (state.getBlock() instanceof FossilBlock block) {
                if (exposed) {
                    chunkFossilAir++;
                    chunkAirBySpecies.merge(block.species(), 1, Integer::sum);
                }
                addToChunkGroup(GroupCount.ONE_FOSSIL);
                addFossil(pos, state, block);
            } else {
                if (exposed) {
                    chunkAmberAir++;
                }
                addAmber(pos, state);
            }
        }

        /** Keeps a default-world ore that touches cave air as a camera candidate. */
        void addCave(BlockPos pos, BlockState state, @Nullable Direction face) {
            if (scene != Scene.DEFAULT || face == null) {
                return;
            }
            List<Exposure> list = state.getBlock() instanceof FossilBlock ? caveFossils : caveAmber;
            if (list.size() < MAX_CAVE_CANDIDATES) {
                list.add(new Exposure(pos.immutable(), face));
            }
        }

        private void addFossil(BlockPos pos, BlockState state, FossilBlock block) {
            fossils++;
            fossilPositions.add(pos);
            Identifier species = block.species();
            bySpecies.merge(species, 1, Integer::sum);
            BiomeGroup group = state.getValue(FossilBlock.BIOME_GROUP);
            FossilTable.Entry entry = entries.get(species);
            int y = pos.getY();
            if (entry == null) {
                violation(species + " fossil at " + pos + " has no fossil table entry");
            } else if (y < entry.depth().minY() || y > entry.depth().maxY()) {
                violation(species + " fossil at " + pos + " is outside its depth " + entry.depth());
            } else if (entry.biomePercent().getOrDefault(group, 0) <= 0) {
                violation(species + " fossil at " + pos + " has unlisted group " + group);
            }
            if (scene.group != null && group != scene.group) {
                violation("Fossil at " + pos + " has group " + group + ", not " + scene.group);
            }
            if (scene == Scene.BADLANDS) {
                checkBadlandsColumn(pos, species);
            }
        }

        private void checkBadlandsColumn(BlockPos pos, Identifier species) {
            int y = pos.getY();
            boolean isDilophosaurus = species.equals(DILOPHOSAURUS);
            boolean inDilophosaurusLayers = y >= DILOPHOSAURUS_MIN_Y && y <= DILOPHOSAURUS_MAX_Y;
            if (isDilophosaurus) {
                dilophosaurus++;
            }
            if (y >= GAP_MIN_Y && y <= GAP_MAX_Y) {
                violation(species + " fossil at " + pos + " lies in the empty layers 31 to 34");
            } else if (inDilophosaurusLayers != isDilophosaurus) {
                violation(species + " fossil at " + pos
                        + " breaks the rule: only Dilophosaurus from y -20 to 30");
            }
        }

        private void addAmber(BlockPos pos, BlockState state) {
            amber++;
            DepthBand layer = table.depthBandAt(pos.getY());
            DepthBand saved = state.getValue(AmberOreBlock.DEPTH_BAND);
            if (layer != saved) {
                violation("Amber at " + pos + " records " + saved + " in the " + layer + " layer");
            }
            BiomeGroup group = state.getValue(AmberOreBlock.BIOME_GROUP);
            if (scene.group != null && group != scene.group) {
                violation("Amber at " + pos + " has group " + group + ", not " + scene.group);
            }
        }

        void finish() {
            if (chunks != CHUNK_COUNT) {
                violation("Counted " + chunks + " chunks, not " + CHUNK_COUNT);
            }
            switch (scene) {
                case DEFAULT -> {
                    if (chunksWithExposedOre < MIN_CHUNKS_SHOWING_ORE
                            || chunksWithExposedOre > MAX_CHUNKS_SHOWING_ORE) {
                        violation(chunksWithExposedOre + " of " + CHUNK_COUNT
                                + " chunks show a fossil or Amber Ore, expected "
                                + MIN_CHUNKS_SHOWING_ORE + " to " + MAX_CHUNKS_SHOWING_ORE);
                    }
                    checkOreCount("fossil", fossils, FOSSIL_BLOCK_BASELINE,
                            FOSSIL_TOLERANCE_PERCENT);
                    checkOreCount("Amber Ore", amber, AMBER_BLOCK_BASELINE,
                            AMBER_TOLERANCE_PERCENT);
                }
                case FOREST, TAIGA, SWAMP -> {
                    // A world for the report only: the per-block checks apply.
                }
                case DESERT -> {
                    if (fossils == 0) {
                        violation("No fossil ore in 100 desert chunks");
                    }
                }
                case BADLANDS -> {
                    // GUESS: at least one Dilophosaurus in 100 badlands chunks. N6 puts about 2
                    // fossil blocks per desert chunk; D542 gives it about a quarter of the tries.
                    if (dilophosaurus == 0) {
                        violation("No Dilophosaurus fossil in 100 badlands chunks");
                    }
                }
                case JUNGLE -> {
                    if (fossils != 0 || amber != 0) {
                        violation(fossils + " fossil and " + amber + " amber ores in the jungle");
                    }
                    if (stoneSections == 0) {
                        violation("The jungle chunks hold no stone to test");
                    }
                }
            }
        }

        private void checkOreCount(String ore, int blocks, int baseline, int percent) {
            int allowedDifference = baseline * percent / 100;
            if (Math.abs(blocks - baseline) > allowedDifference) {
                violation(blocks + " " + ore + " blocks, expected "
                        + (baseline - allowedDifference) + " to " + (baseline + allowedDifference)
                        + " (within " + percent + "% of " + baseline + ")");
            }
        }

        WorldCount result(ChunkLoad load) {
            return new WorldCount(scene.label, chunks, fossils, fossilAir,
                    Collections.unmodifiableMap(new LinkedHashMap<>(bySpecies)),
                    Map.copyOf(airBySpecies),
                    Collections.unmodifiableMap(new EnumMap<>(byGroup)), noGroup, amber,
                    amberAir, chunksWithExposedOre, load, List.copyOf(violations),
                    scene == Scene.DESERT ? densestVein() : null, List.copyOf(caveFossils),
                    List.copyOf(caveAmber));
        }

        /** The fossil with the most fossils within {@value #VEIN_RADIUS} blocks, or null. */
        private @Nullable BlockPos densestVein() {
            BlockPos best = null;
            int bestCount = 0;
            for (BlockPos center : fossilPositions) {
                int near = 0;
                for (BlockPos other : fossilPositions) {
                    if (Math.abs(other.getX() - center.getX()) <= VEIN_RADIUS
                            && Math.abs(other.getY() - center.getY()) <= VEIN_RADIUS
                            && Math.abs(other.getZ() - center.getZ()) <= VEIN_RADIUS) {
                        near++;
                    }
                }
                if (near > bestCount) {
                    best = center;
                    bestCount = near;
                }
            }
            return best;
        }
    }
}
