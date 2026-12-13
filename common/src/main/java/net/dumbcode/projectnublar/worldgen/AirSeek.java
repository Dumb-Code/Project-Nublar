package net.dumbcode.projectnublar.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * Finds the nearest cave wall in a vein's chunk and depth band (D591). Cave air just beyond the
 * band or chunk can expose a site on its edge. Open sky never exposes a site.
 *
 * <p>Stateless and thread-safe. Each worldgen worker supplies its own ground and search origin.
 */
public final class AirSeek {
    private static final int LAST_IN_CHUNK = SectionPos.SECTION_SIZE - 1;

    private AirSeek() {
        throw new AssertionError("No instances");
    }

    /** World reads for one search. Positions are reused and must not be retained. */
    interface Ground {
        /** Whether the position holds air below its column's surface inside the build height. */
        boolean isCaveAir(BlockPos pos);

        /** Whether the vein may start at the position inside the search area. */
        boolean isSite(BlockPos pos);
    }

    /**
     * Returns all columns of the chunk containing {@code origin} from {@code minY} through {@code
     * maxY}, both included.
     *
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
                chunkMinX,
                minY,
                chunkMinZ,
                chunkMinX + LAST_IN_CHUNK,
                maxY,
                chunkMinZ + LAST_IN_CHUNK);
    }

    /**
     * Returns the site nearest to {@code origin} by squared distance, or null if none touches cave
     * air. Ties keep the first site in the air scan (x fastest, then y, then z), then in direction
     * order.
     */
    static @Nullable BlockPos find(Ground ground, BoundingBox area, BlockPos origin) {
        var shell = area.inflatedBy(1);
        var faces = Direction.values();
        var neighbor = new BlockPos.MutableBlockPos();
        var best = new BlockPos.MutableBlockPos();
        double nearest = Double.POSITIVE_INFINITY;
        for (var air :
                BlockPos.betweenClosed(
                        shell.minX(),
                        shell.minY(),
                        shell.minZ(),
                        shell.maxX(),
                        shell.maxY(),
                        shell.maxZ())) {
            if (!ground.isCaveAir(air)) {
                continue;
            }
            for (var face : faces) {
                neighbor.setWithOffset(air, face);
                double distance = neighbor.distSqr(origin);
                if (distance < nearest && area.isInside(neighbor) && ground.isSite(neighbor)) {
                    best.set(neighbor);
                    nearest = distance;
                }
            }
        }
        return nearest == Double.POSITIVE_INFINITY ? null : best.immutable();
    }
}
