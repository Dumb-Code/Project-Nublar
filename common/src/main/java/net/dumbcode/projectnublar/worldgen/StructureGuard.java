package net.dumbcode.projectnublar.worldgen;

import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jetbrains.annotations.Nullable;

/**
 * The one rule that keeps fossils and Amber Ore out of structures (D929), and the only block read
 * of the two ore features. In a structure {@link #stateAt} gives a block that is no host and no
 * air, so a vein does not start there, does not move there and loses its positions there.
 *
 * <p>One vein makes one guard. It covers the nine chunks around the vein: all that the generation
 * of a chunk can write to. It never loads a chunk and never waits for one. A chunk that the level
 * does not hold counts as a structure, so no read of a vein leaves the held chunks.
 *
 * <p>Immutable: the guard copies the piece boxes, because the placement of a structure on another
 * worker can move them. One worldgen worker makes it, uses it for one vein and drops it.
 */
final class StructureGuard {
    /** What {@link #stateAt} gives where no ore may be: no host of an ore, and no air. */
    static final BlockState BLOCKED = Blocks.BEDROCK.defaultBlockState();

    /** The blocks beside and above a piece's box that count as its structure. */
    private static final int MARGIN = 1;

    /**
     * The blocks below a piece's box that count as its structure. Some pieces build below their
     * box: the chamber of a desert pyramid goes 14 blocks down.
     */
    private static final int MARGIN_BELOW = 16;

    /** The chunks on each side of the centre chunk that the guard covers. */
    private static final int CHUNK_RADIUS = 1;

    private static final int CHUNKS_ACROSS = 2 * CHUNK_RADIUS + 1;
    private static final int CHUNK_WIDTH = SectionPos.SECTION_SIZE;
    private static final BoundingBox[] NO_PIECES = {};

    private final ChunkPos centre;

    /** One bit for each covered chunk that counts as a structure as a whole. */
    private final int markedChunks;

    /** The boxes without their margins. An array: a cave search asks for 20,000 positions. */
    private final BoundingBox[] pieces;

    private final Function<BlockPos, BlockState> blocks;

    private StructureGuard(
            ChunkPos centre,
            int markedChunks,
            BoundingBox[] pieces,
            Function<BlockPos, BlockState> blocks) {
        this.centre = centre;
        this.markedChunks = markedChunks;
        this.pieces = pieces;
        this.blocks = blocks;
    }

    /**
     * Returns the guard of a vein at {@code origin}. It covers the centre chunk of a region, or the
     * chunk of {@code origin} on a live level, and the eight chunks around it.
     */
    static StructureGuard of(WorldGenLevel level, BlockPos origin) {
        var centre =
                level instanceof WorldGenRegion region
                        ? region.getCenter()
                        : ChunkPos.containing(origin);
        int marked = 0;
        // Nearly every vein has no structure near it and needs no set.
        Set<StructureStart> starts = null;
        for (int dz = -CHUNK_RADIUS; dz <= CHUNK_RADIUS; dz++) {
            for (int dx = -CHUNK_RADIUS; dx <= CHUNK_RADIUS; dx++) {
                var chunk =
                        heldChunk(
                                level,
                                centre.x() + dx,
                                centre.z() + dz,
                                ChunkStatus.STRUCTURE_REFERENCES);
                if (chunk == null) {
                    marked |= bitOf(dx, dz);
                    continue;
                }
                var references = chunk.getAllReferences();
                if (references.isEmpty()) {
                    continue;
                }
                if (starts == null) {
                    starts = new HashSet<>();
                }
                if (!addStarts(level, references, starts)) {
                    marked |= bitOf(dx, dz);
                }
            }
        }
        var pieces = starts == null ? NO_PIECES : piecesNear(centre, starts);
        return new StructureGuard(centre, marked, pieces, level::getBlockState);
    }

    /**
     * Returns a guard made from its parts, for tests.
     *
     * @param centre the centre of the nine chunks
     * @param pieces the boxes of the structure pieces, without their margins
     * @param marked the chunks that count as a structure as a whole
     * @param blocks the block read outside structures
     * @throws IllegalArgumentException if a marked chunk is not one of the nine chunks
     */
    static StructureGuard ofParts(
            ChunkPos centre,
            List<BoundingBox> pieces,
            Set<ChunkPos> marked,
            Function<BlockPos, BlockState> blocks) {
        int markedChunks = 0;
        for (var chunk : marked) {
            if (centre.getChessboardDistance(chunk) > CHUNK_RADIUS) {
                throw new IllegalArgumentException(chunk + " is not near " + centre);
            }
            markedChunks |= bitOf(chunk.x() - centre.x(), chunk.z() - centre.z());
        }
        return new StructureGuard(centre, markedChunks, pieces.toArray(NO_PIECES), blocks);
    }

    /**
     * Whether the position counts as part of a structure: in a piece's box with its margins, in a
     * chunk that counts as a whole, or outside the nine chunks. Reads no chunk and no block.
     */
    boolean isInStructure(BlockPos pos) {
        int dx = SectionPos.blockToSectionCoord(pos.getX()) - centre.x();
        int dz = SectionPos.blockToSectionCoord(pos.getZ()) - centre.z();
        if (Math.abs(dx) > CHUNK_RADIUS
                || Math.abs(dz) > CHUNK_RADIUS
                || (markedChunks & bitOf(dx, dz)) != 0) {
            return true;
        }
        for (var piece : pieces) {
            if (pos.getY() >= piece.minY() - MARGIN_BELOW
                    && pos.getY() <= piece.maxY() + MARGIN
                    && isInFootprint(piece, pos, MARGIN)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the block at the position, or {@link #BLOCKED} where no ore may be: in a structure,
     * where it reads nothing, and for sandstone at any depth under a piece. A desert pyramid fills
     * the air below it with sandstone down to the ground, and sandstone is a host.
     */
    BlockState stateAt(BlockPos pos) {
        if (isInStructure(pos)) {
            return BLOCKED;
        }
        var state = blocks.apply(pos);
        return isUnderPiece(pos) && FossilBase.hostOf(state) == FossilBase.SANDSTONE
                ? BLOCKED
                : state;
    }

    private boolean isUnderPiece(BlockPos pos) {
        for (var piece : pieces) {
            if (pos.getY() < piece.minY() && isInFootprint(piece, pos, 0)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isInFootprint(BoundingBox piece, BlockPos pos, int margin) {
        return piece.intersects(
                pos.getX() - margin, pos.getZ() - margin, pos.getX() + margin, pos.getZ() + margin);
    }

    private static int bitOf(int dx, int dz) {
        return 1 << ((dz + CHUNK_RADIUS) * CHUNKS_ACROSS + dx + CHUNK_RADIUS);
    }

    /**
     * Returns the chunk if the level holds it now at {@code status}, else null. A region throws for
     * a chunk that it does not hold, so it is asked first. {@code StructureManager} is no help
     * here: it finds a structure's start with a read that loads chunks.
     */
    private static @Nullable ChunkAccess heldChunk(
            WorldGenLevel level, int x, int z, ChunkStatus status) {
        if (level instanceof WorldGenRegion region) {
            return region.hasChunk(x, z) ? region.getChunk(x, z, status, false) : null;
        }
        return level.getChunkSource().getChunkNow(x, z);
    }

    /**
     * Adds each structure start that a chunk refers to. Returns false if the level does not hold
     * the chunk of one of them; the others are added all the same, because a piece's margin can
     * reach into a chunk that has no reference of its own.
     */
    private static boolean addStarts(
            WorldGenLevel level, Map<Structure, LongSet> references, Set<StructureStart> starts) {
        boolean allHeld = true;
        for (var reference : references.entrySet()) {
            for (var keys = reference.getValue().iterator(); keys.hasNext(); ) {
                long key = keys.nextLong();
                var chunk =
                        heldChunk(
                                level,
                                ChunkPos.getX(key),
                                ChunkPos.getZ(key),
                                ChunkStatus.STRUCTURE_STARTS);
                if (chunk == null) {
                    allHeld = false;
                    continue;
                }
                var start = chunk.getStartForStructure(reference.getKey());
                if (start != null && start.isValid()) {
                    starts.add(start);
                }
            }
        }
        return allHeld;
    }

    /**
     * Returns a copy of each piece box that reaches into the nine chunks with its margin. A vein
     * can read all of them, and nothing outside them.
     */
    private static BoundingBox[] piecesNear(ChunkPos centre, Set<StructureStart> starts) {
        int reach = CHUNK_RADIUS * CHUNK_WIDTH + MARGIN;
        int minX = centre.getMinBlockX() - reach;
        int minZ = centre.getMinBlockZ() - reach;
        int maxX = centre.getMaxBlockX() + reach;
        int maxZ = centre.getMaxBlockZ() + reach;
        var near = new ArrayList<BoundingBox>();
        for (var start : starts) {
            for (var piece : start.getPieces()) {
                var box = piece.getBoundingBox();
                if (box.intersects(minX, minZ, maxX, maxZ)) {
                    near.add(box.moved(0, 0, 0));
                }
            }
        }
        return near.toArray(NO_PIECES);
    }
}
