package net.dumbcode.projectnublar.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * The search that moves a fossil vein to a block that touches air: a cave wall, a ravine or the
 * surface (D553). A vein that finds such a block starts there, so players see more fossils.
 *
 * <p>The search looks inside an {@link #area}: the square of {@value #RADIUS_BLOCKS} blocks on each
 * side of the vein's first block, cut to that block's chunk, through the given layers. It reads
 * {@value #PROBES} random positions of the area and of the one-block shell around it, so air just
 * past the area counts too. A probe in air returns a face neighbour that is a site inside the area,
 * starting at a random face. The first probe that finds a site ends the search.
 *
 * <p>Pure and stateless: it reads blocks only through {@link Ground} and draws only from the random
 * source it gets, so worldgen workers can call it and a unit test can run it with no world.
 */
public final class AirSeek {
    /** How far the vein may move on x and z, in blocks: half a chunk. */
    static final int RADIUS_BLOCKS = 8;

    /**
     * The random positions that one search reads. A probe that misses air costs one block read;
     * caves are rare at fossil depths, so most probes miss.
     */
    static final int PROBES = 512;

    private static final Direction[] FACES = Direction.values();
    private static final int LAST_IN_CHUNK = SectionPos.SECTION_SIZE - 1;

    private AirSeek() {
        throw new AssertionError("No instances");
    }

    /** The blocks that the search reads. */
    interface Ground {
        /** Whether the position holds air. */
        boolean isAir(BlockPos pos);

        /** Whether the vein may start at the position: a host block of the vein's biome group. */
        boolean isSite(BlockPos pos);
    }

    /**
     * Returns the area of a search for a vein that starts at {@code origin}.
     *
     * @param origin the vein's first block
     * @param minY the lowest layer of the area
     * @param maxY the highest layer of the area
     * @return the columns within {@value #RADIUS_BLOCKS} blocks of {@code origin} on x and z,
     *     inside its chunk, through the layers {@code minY} to {@code maxY}, both included
     * @throws IllegalArgumentException if {@code minY} is above {@code maxY}
     */
    public static BoundingBox area(BlockPos origin, int minY, int maxY) {
        if (minY > maxY) {
            throw new IllegalArgumentException("No layer from y " + minY + " to " + maxY);
        }
        int chunkMinX =
                SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getX()));
        int chunkMinZ =
                SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getZ()));
        return new BoundingBox(
                Math.max(chunkMinX, origin.getX() - RADIUS_BLOCKS),
                minY,
                Math.max(chunkMinZ, origin.getZ() - RADIUS_BLOCKS),
                Math.min(chunkMinX + LAST_IN_CHUNK, origin.getX() + RADIUS_BLOCKS),
                maxY,
                Math.min(chunkMinZ + LAST_IN_CHUNK, origin.getZ() + RADIUS_BLOCKS));
    }

    /**
     * Returns a site inside {@code area} that touches air, or null when no probe finds one. The air
     * may lie outside the area. The same random state gives the same answer.
     */
    static @Nullable BlockPos find(Ground ground, BoundingBox area, RandomSource random) {
        var probes = area.inflatedBy(1);
        for (int i = 0; i < PROBES; i++) {
            var probe =
                    new BlockPos(
                            probes.minX() + random.nextInt(probes.getXSpan()),
                            probes.minY() + random.nextInt(probes.getYSpan()),
                            probes.minZ() + random.nextInt(probes.getZSpan()));
            if (ground.isAir(probe)) {
                var site = siteBeside(ground, area, probe, random);
                if (site != null) {
                    return site;
                }
            }
        }
        return null;
    }

    /** A face neighbour of the air probe that is a site inside the area. */
    private static @Nullable BlockPos siteBeside(
            Ground ground, BoundingBox area, BlockPos air, RandomSource random) {
        int start = random.nextInt(FACES.length);
        for (int i = 0; i < FACES.length; i++) {
            var neighbor = air.relative(FACES[(start + i) % FACES.length]);
            if (area.isInside(neighbor) && ground.isSite(neighbor)) {
                return neighbor;
            }
        }
        return null;
    }
}
