package net.dumbcode.projectnublar.gametest;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.objects.Object2IntArrayMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.fossil.Band;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.DepthBand;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.api.fossil.FossilTable;
import net.dumbcode.projectnublar.block.AmberOreBlock;
import net.dumbcode.projectnublar.block.FossilBlock;
import net.dumbcode.projectnublar.data.FossilSetReloadListener;
import net.dumbcode.projectnublar.registry.FeatureInit;
import net.dumbcode.projectnublar.worldgen.FossilConfiguration;
import net.dumbcode.projectnublar.worldgen.FossilForm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkPyramid;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.structures.DesertPyramidPiece;
import org.jetbrains.annotations.Nullable;

/**
 * Server tests of the structure rule of the ore features (D929): no fossil and no Amber Ore lies in
 * a structure, and no vein moves to a structure's air.
 *
 * <p>Each test builds its stone above its arena and ends in the tick in which it starts. It then
 * removes its blocks and puts back the biomes and the structure data, so no other test sees them.
 */
public final class OreStructureGameTests {
    private static final int SEEDS = 50;

    /** The margins of D929, written here again, so a changed margin in the mod fails a test. */
    private static final int MARGIN = 1;

    private static final int MARGIN_BELOW = 16;

    /** The exposed-vein chance of a vein that stays where it was picked. */
    private static final double STAYS = 0.0;

    /** The exposed-vein chance of a vein that always looks for a cave wall. */
    private static final double SEEKS_AIR = 1.0;

    private static final List<FossilForm> FORMS = List.of(FossilForm.values());

    private OreStructureGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * Checks a desert pyramid on stone: no ore in its box, in its chamber or in the margins, from
     * veins that start in the pyramid, in the chamber and beside them. The stone beside the pyramid
     * still takes both ores.
     */
    public static void noOreInADesertTempleOrItsChamber(GameTestHelper helper) {
        int west = arenaOf(helper).minX();
        try (var site = new Site(helper, west, west + 33, 24)) {
            var stone = site.stone;
            var pyramid = site.placePyramid(stone.minX() + 2, stone.minZ() + 1);
            var chamber =
                    new BoundingBox(
                            pyramid.minX() + 8,
                            pyramid.minY() - 14,
                            pyramid.minZ() + 8,
                            pyramid.minX() + 12,
                            pyramid.minY() - 1,
                            pyramid.minZ() + 12);
            helper.assertTrue(
                    site.holdsHost(pyramid) && site.holdsHost(chamber),
                    "The pyramid or its chamber holds no block that an ore can replace");
            var beside =
                    new BoundingBox(
                            pyramid.maxX() + 2,
                            stone.minY() + 2,
                            stone.minZ(),
                            stone.maxX(),
                            stone.maxY(),
                            stone.maxZ());
            for (int seed = 0; seed < SEEDS; seed++) {
                for (var area : List.of(pyramid, chamber, beside)) {
                    site.tryBothOres(site.level, seed, site.pick(area), SEEKS_AIR);
                }
            }
            site.checkOresOutside(withMargins(pyramid));
        }
        helper.succeed();
    }

    /**
     * Checks the sandstone with which a pyramid fills a hollow 30 blocks deep below it: it takes no
     * ore at any depth. The stone beside these columns, more than 16 blocks under the pyramid,
     * still takes both ores.
     */
    public static void noFossilInASandstoneColumnUnderThePyramid(GameTestHelper helper) {
        int floor = 3;
        int depth = 30;
        // The pyramid lays its own floor over the four blocks under its box.
        int roof = 4;
        int west = arenaOf(helper).minX();
        try (var site = new Site(helper, west, west + 22, floor + depth + roof)) {
            var stone = site.stone;
            int pyramidX = stone.minX() + 1;
            int pyramidZ = stone.minZ() + 1;
            var hollow =
                    new BoundingBox(
                            pyramidX + 5,
                            stone.minY() + floor,
                            pyramidZ + 5,
                            pyramidX + 15,
                            stone.maxY() - roof,
                            pyramidZ + 15);
            site.fill(hollow, Blocks.AIR);
            var reserved = withMargins(site.placePyramid(pyramidX, pyramidZ));

            var columns =
                    new BoundingBox(
                            hollow.minX(),
                            hollow.minY(),
                            hollow.minZ(),
                            hollow.maxX(),
                            reserved.minY() - 1,
                            hollow.maxZ());
            for (var pos : positionsIn(columns)) {
                helper.assertTrue(
                        site.level.getBlockState(pos).is(Blocks.SANDSTONE),
                        "Expected a sandstone column at " + pos);
            }
            for (int seed = 0; seed < SEEDS; seed++) {
                var origin = site.pick(columns);
                if (seed % 2 == 0) {
                    // A vein from the side of the columns reaches the stone beside them.
                    origin = new BlockPos(columns.minX(), origin.getY(), origin.getZ());
                }
                site.tryBothOres(site.level, seed, origin, SEEKS_AIR);
            }
            site.checkOresOutside(reserved, columns);
        }
        helper.succeed();
    }

    /**
     * Checks a vein in solid stone beside a hollow. The vein moves to the hollow's wall; once the
     * hollow is the inside of a structure piece, the same vein stays buried.
     */
    public static void aVeinDoesNotMoveToStructureAir(GameTestHelper helper) {
        int chunkX = middleChunkOf(helper).getMinBlockX();
        try (var site = new Site(helper, chunkX - 2, chunkX + 28, 23)) {
            var stone = site.stone;
            var start = site.pyramidStart(chunkX + 6, stone.minZ() + 1);
            var piece = start.getPieces().getFirst();
            piece.move(0, stone.minY() + 4 - piece.getBoundingBox().minY(), 0);
            var box = piece.getBoundingBox();
            site.fill(box.inflatedBy(-1), Blocks.AIR);
            var origin = new BlockPos(chunkX + 2, stone.minY() + 11, box.getCenter().getZ());

            for (int seed = 0; seed < SEEDS; seed++) {
                var fossil = site.fossilVein(seed, origin, STAYS);
                var amber = site.amberVein(seed, origin, STAYS);
                helper.assertTrue(
                        !site.fossilVein(seed, origin, SEEKS_AIR).equals(fossil)
                                && !site.amberVein(seed, origin, SEEKS_AIR).equals(amber),
                        "A vein missed the hollow that is no structure, seed " + seed);
            }
            site.addToChunks(start);
            for (int seed = 0; seed < SEEDS; seed++) {
                var fossil = site.fossilVein(seed, origin, STAYS);
                var amber = site.amberVein(seed, origin, STAYS);
                helper.assertTrue(
                        !fossil.isEmpty() && !amber.isEmpty(), "Expected two veins, seed " + seed);
                helper.assertTrue(
                        site.fossilVein(seed, origin, SEEKS_AIR).equals(fossil)
                                && site.amberVein(seed, origin, SEEKS_AIR).equals(amber),
                        "A vein moved to the air of a structure, seed " + seed);
            }
        }
        helper.succeed();
    }

    /** Checks that a chunk that the level does not hold takes no ore and gets no read. */
    public static void anUnloadedNeighbourCountsAsAStructure(GameTestHelper helper) {
        var chunk = middleChunkOf(helper);
        var east = new ChunkPos(chunk.x() + 1, chunk.z());
        try (var site = Site.acrossTheEastBorder(helper, chunk)) {
            var view = new PartialRegion(site.level, chunk, Set.of(east));
            site.tryVeinsAtTheEastBorder(view, chunk);
            view.checkNoMissingChunkWasRead(helper);
            site.checkOresOutside(wholeChunk(site, east));
        }
        helper.succeed();
    }

    /**
     * Checks a chunk with a reference to a start in a chunk that the level does not hold: first in
     * a region, 9 chunks from its centre, then on the live level. All of the referencing chunk
     * counts as a structure, and no chunk is loaded to find the start.
     */
    public static void aReferenceToAStartThatIsNotHeldCountsAsAStructure(GameTestHelper helper) {
        var chunk = middleChunkOf(helper);
        var east = new ChunkPos(chunk.x() + 1, chunk.z());
        try (var site = Site.acrossTheEastBorder(helper, chunk)) {
            var view = new PartialRegion(site.level, chunk, Set.of());
            site.tryVeinsAtTheEastBorder(view, chunk);
            helper.assertTrue(
                    site.takeOres().stream().anyMatch(east::contains),
                    "Expected ore across the border before the reference");

            site.addReference(east, new ChunkPos(chunk.x() + 9, chunk.z()));
            site.tryVeinsAtTheEastBorder(view, chunk);
            view.checkNoMissingChunkWasRead(helper);
            site.checkOresOutside(wholeChunk(site, east));
            site.takeOres();

            var farAway = new ChunkPos(chunk.x() + 1000, chunk.z());
            site.addReference(east, farAway);
            site.tryVeinsAtTheEastBorder(site.level, chunk);
            site.checkOresOutside(wholeChunk(site, east));
            helper.assertTrue(
                    site.level.getChunkSource().getChunkNow(farAway.x(), farAway.z()) == null,
                    "The search for a structure start loaded the chunk " + farAway);
        }
        helper.succeed();
    }

    /**
     * Checks the discard rule at the border of the held chunks. The air in the missing chunk is not
     * read, so it does not throw the fossil away. The air in a held chunk does.
     */
    public static void aFossilAtAnUnloadedBorderReadsNoNeighbour(GameTestHelper helper) {
        var chunk = middleChunkOf(helper);
        var east = new ChunkPos(chunk.x() + 1, chunk.z());
        try (var site = Site.acrossTheEastBorder(helper, chunk)) {
            var view = new PartialRegion(site.level, chunk, Set.of(east));
            var host = site.eastBorderOf(chunk);
            site.fill(new BoundingBox(host.east()), Blocks.AIR);
            helper.assertTrue(
                    site.placeSingleFossil(view, host)
                            && site.level.getBlockState(host).getBlock() instanceof FossilBlock,
                    "A fossil with air only in the missing chunk was thrown away");
            view.checkNoMissingChunkWasRead(helper);

            site.fill(new BoundingBox(host), Blocks.STONE);
            site.fill(new BoundingBox(host.west()), Blocks.AIR);
            helper.assertTrue(
                    !site.placeSingleFossil(view, host)
                            && site.level.getBlockState(host).is(Blocks.STONE),
                    "A fossil beside the air of a held chunk was kept");
            view.checkNoMissingChunkWasRead(helper);
        }
        helper.succeed();
    }

    /**
     * Checks veins at the last block of a chunk with a pyramid in the next chunk. The vein's own
     * chunk has no reference to the pyramid.
     */
    public static void aVeinAtAChunkBorderIsChecked(GameTestHelper helper) {
        var arena = arenaOf(helper);
        // The first chunk that leaves 8 columns of the arena before it.
        var next = ChunkPos.containing(new BlockPos(arena.minX() + 8 + 15, 0, arena.minZ()));
        int border = next.getMinBlockX();
        try (var site = new Site(helper, border - 8, border + 21, 24)) {
            var stone = site.stone;
            var pyramid = site.placePyramid(border, stone.minZ() + 1);
            var origins =
                    new BoundingBox(
                            border - 1,
                            stone.maxY() - 11,
                            pyramid.minZ() + 2,
                            border - 1,
                            stone.maxY() - 4,
                            pyramid.maxZ() - 2);
            for (int seed = 0; seed < SEEDS; seed++) {
                site.tryBothOres(site.level, seed, site.pick(origins), SEEKS_AIR);
            }
            site.checkOresOutside(withMargins(pyramid));
        }
        helper.succeed();
    }

    private static BoundingBox arenaOf(GameTestHelper helper) {
        var bounds = helper.getBounds();
        return new BoundingBox(
                (int) bounds.minX,
                (int) bounds.minY,
                (int) bounds.minZ,
                (int) bounds.maxX - 1,
                (int) bounds.maxY - 1,
                (int) bounds.maxZ - 1);
    }

    private static ChunkPos middleChunkOf(GameTestHelper helper) {
        return ChunkPos.containing(arenaOf(helper).getCenter());
    }

    /** The box of a piece with the margins in which no ore may lie. */
    private static BoundingBox withMargins(BoundingBox piece) {
        return new BoundingBox(
                piece.minX() - MARGIN,
                piece.minY() - MARGIN_BELOW,
                piece.minZ() - MARGIN,
                piece.maxX() + MARGIN,
                piece.maxY() + MARGIN,
                piece.maxZ() + MARGIN);
    }

    private static BoundingBox wholeChunk(Site site, ChunkPos chunk) {
        return new BoundingBox(
                chunk.getMinBlockX(),
                site.level.getMinY(),
                chunk.getMinBlockZ(),
                chunk.getMaxBlockX(),
                site.level.getMaxY(),
                chunk.getMaxBlockZ());
    }

    private static Iterable<BlockPos> positionsIn(BoundingBox box) {
        return BlockPos.betweenClosed(
                box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
    }

    private static FossilTable.Entry rexIn(Band depth) {
        var id = Constants.modLoc("tyrannosaurus_rex");
        return new FossilTable.Entry(
                id,
                "cretaceous",
                depth,
                1,
                new Object2IntArrayMap<>(Map.of(BiomeGroup.DESERT, 100)),
                FossilSetReloadListener.sets().get(id),
                0);
    }

    /** The layer of the position and the one on each side of it. */
    private static Band layersAround(BlockPos pos) {
        return new Band(pos.getY() - 1, pos.getY() + 1);
    }

    /**
     * Solid stone in a desert, as wide as the arena from north to south, with nothing over it. An
     * origin keeps 2 blocks to the bottom of the stone: the air below the stone is cave air.
     */
    private static final class Site implements AutoCloseable {
        private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

        /** The blocks between the arena and the stone. */
        private static final int CLEARANCE = 8;

        /** The stone on each side of a chunk border, and its height. */
        private static final int BORDER_HALF_WIDTH = 8;

        private static final int BORDER_HEIGHT = 12;

        /** The layers over the stone that a pyramid fills. */
        private static final int PYRAMID_HEIGHT = 15;

        private final GameTestHelper helper;
        private final ServerLevel level;
        private final BoundingBox stone;
        private final RandomSource random = RandomSource.create(0);
        private final RandomSource origins = RandomSource.create(1);
        private final Map<ChunkPos, StructureData> before = new HashMap<>();

        /** The biome of each four-block cell that the desert takes, by the place of the cell. */
        private final Map<BlockPos, Holder<Biome>> biomesBefore = new HashMap<>();

        Site(GameTestHelper helper, int minX, int maxX, int height) {
            this.helper = helper;
            level = helper.getLevel();
            var arena = arenaOf(helper);
            helper.assertTrue(
                    minX >= arena.minX() && maxX <= arena.maxX(),
                    "The stone is wider than the arena");
            int bottom = arena.maxY() + CLEARANCE;
            stone =
                    new BoundingBox(
                            minX, bottom, arena.minZ(), maxX, bottom + height - 1, arena.maxZ());
            fillBiome();
            fill(stone, Blocks.STONE);
        }

        static Site acrossTheEastBorder(GameTestHelper helper, ChunkPos chunk) {
            int border = chunk.getMaxBlockX();
            return new Site(
                    helper, border - BORDER_HALF_WIDTH, border + BORDER_HALF_WIDTH, BORDER_HEIGHT);
        }

        /** The middle of the stone, moved to the last column of the chunk. */
        BlockPos eastBorderOf(ChunkPos chunk) {
            var middle = stone.getCenter();
            return new BlockPos(chunk.getMaxBlockX(), middle.getY(), middle.getZ());
        }

        private void fillBiome() {
            for (var cell : biomeCells()) {
                biomesBefore.put(cell.immutable(), biomeOf(cell));
            }
            var desert =
                    level.registryAccess()
                            .lookupOrThrow(Registries.BIOME)
                            .getOrThrow(Biomes.DESERT);
            // The biome lookup of a block can read the next four-block cell. One layer of cells at
            // a time stays below the game's limit for one command.
            int pad = QuartPos.SIZE;
            for (int y = stone.minY() - pad; y <= stone.maxY() + pad; y += QuartPos.SIZE) {
                var filled =
                        FillBiomeCommand.fill(
                                level,
                                new BlockPos(stone.minX() - pad, y, stone.minZ() - pad),
                                new BlockPos(stone.maxX() + pad, y, stone.maxZ() + pad),
                                desert);
                helper.assertTrue(filled.right().isEmpty(), "Could not fill the biome");
            }
        }

        /** The four-block cells of the stone and of the desert around it. */
        private Iterable<BlockPos> biomeCells() {
            var desert = stone.inflatedBy(QuartPos.SIZE);
            return BlockPos.betweenClosed(
                    QuartPos.fromBlock(desert.minX()),
                    QuartPos.fromBlock(desert.minY()),
                    QuartPos.fromBlock(desert.minZ()),
                    QuartPos.fromBlock(desert.maxX()),
                    QuartPos.fromBlock(desert.maxY()),
                    QuartPos.fromBlock(desert.maxZ()));
        }

        private Holder<Biome> biomeOf(BlockPos cell) {
            return level.getNoiseBiome(cell.getX(), cell.getY(), cell.getZ());
        }

        /** Puts each biome back in the way of the game's fillbiome command. */
        private void putBiomesBack() {
            var chunks =
                    stone.inflatedBy(QuartPos.SIZE)
                            .intersectingChunks()
                            .<ChunkAccess>map(pos -> level.getChunk(pos.x(), pos.z()))
                            .toList();
            var sampler = level.getChunkSource().randomState().sampler();
            for (var chunk : chunks) {
                chunk.fillBiomesFromNoise(
                        (x, y, z, unused) ->
                                biomesBefore.getOrDefault(
                                        new BlockPos(x, y, z), chunk.getNoiseBiome(x, y, z)),
                        sampler);
                chunk.markUnsaved();
            }
            level.getChunkSource().chunkMap.resendBiomesForChunks(chunks);
            biomesBefore.forEach((cell, biome) ->
                    helper.assertTrue(
                            biomeOf(cell).equals(biome),
                            "The test left its desert in the biome cell " + cell));
        }

        void fill(BoundingBox box, Block block) {
            for (var pos : positionsIn(box)) {
                level.setBlock(pos, block.defaultBlockState(), FLAGS);
            }
        }

        /** A random place in the box. */
        BlockPos pick(BoundingBox box) {
            return new BlockPos(
                    box.minX() + origins.nextInt(box.getXSpan()),
                    box.minY() + origins.nextInt(box.getYSpan()),
                    box.minZ() + origins.nextInt(box.getZSpan()));
        }

        boolean holdsHost(BoundingBox box) {
            for (var pos : positionsIn(box)) {
                if (FossilBase.hostOf(level.getBlockState(pos)) != null) {
                    return true;
                }
            }
            return false;
        }

        /** The start of one desert pyramid, not built and in no chunk, with its box at y 64. */
        StructureStart pyramidStart(int west, int north) {
            var piece = new DesertPyramidPiece(random, west, north);
            return new StructureStart(
                    pyramid(),
                    ChunkPos.containing(new BlockPos(west, 0, north)),
                    0,
                    new PiecesContainer(List.of(piece)));
        }

        private Structure pyramid() {
            return level.registryAccess()
                    .lookupOrThrow(Registries.STRUCTURE)
                    .getValueOrThrow(BuiltinStructures.DESERT_PYRAMID);
        }

        /**
         * Builds a desert pyramid on the stone as world generation does, and returns the box of its
         * one piece.
         */
        BoundingBox placePyramid(int west, int north) {
            var start = pyramidStart(west, north);
            var columns =
                    new BoundingBox(
                            west,
                            level.getMinY(),
                            north,
                            west + DesertPyramidPiece.WIDTH - 1,
                            level.getMaxY(),
                            north + DesertPyramidPiece.DEPTH - 1);
            start.placeInChunk(
                    level,
                    level.structureManager(),
                    level.getChunkSource().getGenerator(),
                    random,
                    columns,
                    start.getChunkPos());
            addToChunks(start);
            return start.getPieces().getFirst().getBoundingBox();
        }

        /** Gives the start to its chunk, and the reference to each chunk that the piece lies in. */
        void addToChunks(StructureStart start) {
            chunkAt(start.getChunkPos()).setStartForStructure(start.getStructure(), start);
            start.getPieces()
                    .getFirst()
                    .getBoundingBox()
                    .intersectingChunks()
                    .forEach(chunk -> addReference(chunk, start.getChunkPos()));
        }

        /** Gives a chunk the reference to a desert pyramid that starts in {@code startChunk}. */
        void addReference(ChunkPos chunk, ChunkPos startChunk) {
            chunkAt(chunk).addReferenceForStructure(pyramid(), startChunk.pack());
        }

        private ChunkAccess chunkAt(ChunkPos pos) {
            var chunk = level.getChunk(pos.x(), pos.z());
            before.computeIfAbsent(pos, key -> StructureData.of(chunk));
            return chunk;
        }

        /** Tries a fossil vein and an amber vein in the layers around {@code origin}. */
        void tryBothOres(WorldGenLevel view, int seed, BlockPos origin, double exposedVeinChance) {
            tryFossil(view, seed, origin, exposedVeinChance);
            tryAmber(view, seed, origin, exposedVeinChance);
        }

        private void tryFossil(
                WorldGenLevel view, int seed, BlockPos origin, double exposedVeinChance) {
            random.setSeed(seed);
            var table = new FossilTable(List.of(rexIn(layersAround(origin))), Map.of(), 1);
            var config = new FossilConfiguration(FORMS.get(seed % FORMS.size()), 0);
            FeatureInit.FOSSIL_FEATURE
                    .get()
                    .tryVein(
                            view,
                            random,
                            origin,
                            BiomeGroup.DESERT,
                            table,
                            config,
                            exposedVeinChance);
        }

        private void tryAmber(
                WorldGenLevel view, int seed, BlockPos origin, double exposedVeinChance) {
            random.setSeed(seed);
            FeatureInit.AMBER_ORE
                    .get()
                    .tryVein(
                            view,
                            random,
                            origin,
                            DepthBand.JURASSIC,
                            layersAround(origin),
                            exposedVeinChance);
        }

        void tryVeinsAtTheEastBorder(WorldGenLevel view, ChunkPos chunk) {
            for (int seed = 0; seed < SEEDS; seed++) {
                tryBothOres(view, seed, eastBorderOf(chunk), SEEKS_AIR);
            }
        }

        /** Places a one-block fossil that a block of air beside it always throws away. */
        boolean placeSingleFossil(WorldGenLevel view, BlockPos pos) {
            return FeatureInit.FOSSIL_FEATURE
                    .get()
                    .placeVein(
                            view,
                            random,
                            pos,
                            BiomeGroup.DESERT,
                            rexIn(layersAround(pos)),
                            1,
                            new FossilConfiguration(FossilForm.SINGLE_ORE, 1));
        }

        /** The places of one fossil vein. Its blocks are stone again afterwards. */
        Set<BlockPos> fossilVein(int seed, BlockPos origin, double exposedVeinChance) {
            tryFossil(level, seed, origin, exposedVeinChance);
            return takeOres();
        }

        /** The places of one amber vein. Its blocks are stone again afterwards. */
        Set<BlockPos> amberVein(int seed, BlockPos origin, double exposedVeinChance) {
            tryAmber(level, seed, origin, exposedVeinChance);
            return takeOres();
        }

        /** Turns each ore in the stone back into stone and returns the places. */
        Set<BlockPos> takeOres() {
            var places = new HashSet<BlockPos>();
            for (var pos : positionsIn(stone)) {
                if (isOre(level.getBlockState(pos).getBlock())) {
                    places.add(pos.immutable());
                    level.setBlock(pos, Blocks.STONE.defaultBlockState(), FLAGS);
                }
            }
            return places;
        }

        /** Checks that no ore lies in the boxes, and that the site holds both ores beside them. */
        void checkOresOutside(BoundingBox... boxes) {
            int fossils = 0;
            int ambers = 0;
            for (var pos : positionsIn(built())) {
                var block = level.getBlockState(pos).getBlock();
                if (!isOre(block)) {
                    continue;
                }
                for (var box : boxes) {
                    helper.assertTrue(!box.isInside(pos), block + " at " + pos + " lies in " + box);
                }
                if (block instanceof AmberOreBlock) {
                    ambers++;
                } else {
                    fossils++;
                }
            }
            helper.assertTrue(
                    fossils > 0 && ambers > 0,
                    "Expected both ores in the free stone, got "
                            + fossils
                            + " fossils and "
                            + ambers
                            + " Amber Ore");
        }

        private static boolean isOre(Block block) {
            return block instanceof FossilBlock || block instanceof AmberOreBlock;
        }

        private BoundingBox built() {
            return new BoundingBox(
                    stone.minX(),
                    stone.minY(),
                    stone.minZ(),
                    stone.maxX(),
                    stone.maxY() + PYRAMID_HEIGHT,
                    stone.maxZ());
        }

        /** Removes the blocks, and puts back the structure data and the biomes. */
        @Override
        public void close() {
            before.forEach((pos, data) -> data.putBack(level.getChunk(pos.x(), pos.z())));
            fill(built(), Blocks.AIR);
            putBiomesBack();
        }
    }

    /** A copy of the structure starts and references of one chunk. */
    private record StructureData(
            Map<Structure, StructureStart> starts, Map<Structure, LongSet> references) {
        static StructureData of(ChunkAccess chunk) {
            var references = new HashMap<Structure, LongSet>();
            chunk.getAllReferences()
                    .forEach((structure, keys) ->
                            references.put(structure, new LongOpenHashSet(keys)));
            return new StructureData(Map.copyOf(chunk.getAllStarts()), references);
        }

        void putBack(ChunkAccess chunk) {
            chunk.setAllStarts(starts);
            chunk.setAllReferences(references);
        }
    }

    /**
     * The region of one chunk at the features step, over the live chunks of the test area. It holds
     * the chunks that such a region holds, without those that a test takes away, and records each
     * read of another chunk.
     */
    private static final class PartialRegion extends WorldGenRegion {
        private final ServerLevel level;
        private final Set<ChunkPos> missing;
        private final List<ChunkPos> missingReads = new ArrayList<>();

        PartialRegion(ServerLevel level, ChunkPos centre, Set<ChunkPos> missing) {
            // The cache stays unused: getChunk below answers from the live level.
            super(
                    level,
                    StaticCache2D.create(centre.x(), centre.z(), 0, (x, z) -> null),
                    ChunkPyramid.GENERATION_PYRAMID.getStepTo(ChunkStatus.FEATURES),
                    level.getChunk(centre.x(), centre.z()));
            this.level = level;
            this.missing = missing;
        }

        @Override
        public boolean hasChunk(int chunkX, int chunkZ) {
            return super.hasChunk(chunkX, chunkZ)
                    && !missing.contains(new ChunkPos(chunkX, chunkZ));
        }

        @Override
        public @Nullable ChunkAccess getChunk(
                int chunkX, int chunkZ, ChunkStatus targetStatus, boolean loadOrGenerate) {
            if (hasChunk(chunkX, chunkZ)) {
                return level.getChunkSource().getChunkNow(chunkX, chunkZ);
            }
            var pos = new ChunkPos(chunkX, chunkZ);
            missingReads.add(pos);
            if (loadOrGenerate) {
                throw new IllegalStateException("The region does not hold the chunk " + pos);
            }
            return null;
        }

        /**
         * Reads the live level. The game's biome lookup at a chunk border can ask for the next
         * chunk, with loading off, and the tests leave that read out.
         */
        @Override
        public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ) {
            return level.getNoiseBiome(quartX, quartY, quartZ);
        }

        void checkNoMissingChunkWasRead(GameTestHelper helper) {
            helper.assertTrue(missingReads.isEmpty(), "Read the missing chunks " + missingReads);
        }
    }
}
