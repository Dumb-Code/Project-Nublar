package net.dumbcode.projectnublar.worldgen;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Exact-size, face-connected ore blob. Each calling worldgen worker owns its scratch space. */
public final class VeinShape {
    private static final Direction[] FACES = Direction.values();
    private static final LongPredicate EVERY_POSITION = packed -> true;

    private VeinShape() {
        throw new AssertionError("No instances");
    }

    /** Grows exactly the requested number of face-connected positions from the origin. */
    public static List<BlockPos> positions(BlockPos origin, int size, RandomSource random) {
        return positions(origin, size, random, EVERY_POSITION);
    }

    /**
     * Grows up to the requested number of face-connected positions from the origin, through
     * positions that {@code fillable} accepts only. The origin is always the first position; the
     * caller checks it. The vein grows inside the same cube as an unrestricted one, so it stops
     * short when that cube holds too few connected fillable positions. It draws from
     * {@code random} as an unrestricted vein does until it stops.
     *
     * @param fillable tests a position packed by {@link BlockPos#asLong()}
     */
    public static List<BlockPos> positions(BlockPos origin, int size, RandomSource random,
                                           LongPredicate fillable) {
        if (size <= 0) {
            return List.of();
        }
        if (size == 1) {
            return List.of(origin.immutable());
        }

        float angle = random.nextFloat() * (float) Math.PI;
        double halfLength = size / 8.0;
        double dx = Math.sin(angle) * halfLength;
        double dz = Math.cos(angle) * halfLength;
        int startY = origin.getY() + random.nextInt(3) - 2;
        int endY = origin.getY() + random.nextInt(3) - 2;
        double[] spheres = new double[size * 4];
        for (int i = 0; i < size; i++) {
            float progress = (float) i / size;
            int index = i * 4;
            spheres[index] = Mth.lerp(progress, origin.getX() + dx, origin.getX() - dx);
            spheres[index + 1] = Mth.lerp((double) progress, startY, endY);
            spheres[index + 2] = Mth.lerp(progress, origin.getZ() + dz, origin.getZ() - dz);
            double scale = random.nextDouble() * size / 16.0;
            spheres[index + 3] = ((Mth.sin((float) Math.PI * progress) + 1) * scale + 1) / 2;
        }
        cullContained(spheres);

        var chain = new LongOpenHashSet(size);
        for (int i = 0; i < spheres.length; i += 4) {
            double r = spheres[i + 3];
            if (r <= 0) {
                continue;
            }
            double cx = spheres[i];
            double cy = spheres[i + 1];
            double cz = spheres[i + 2];
            for (int x = Mth.floor(cx - r); x <= Mth.floor(cx + r); x++) {
                double nx = (x + 0.5 - cx) / r;
                for (int y = Mth.floor(cy - r); y <= Mth.floor(cy + r); y++) {
                    double ny = (y + 0.5 - cy) / r;
                    double xy = nx * nx + ny * ny;
                    if (xy >= 1) {
                        continue;
                    }
                    for (int z = Mth.floor(cz - r); z <= Mth.floor(cz + r); z++) {
                        double nz = (z + 0.5 - cz) / r;
                        if (xy + nz * nz < 1) {
                            chain.add(BlockPos.asLong(x, y, z));
                        }
                    }
                }
            }
        }
        return grow(origin, size, random, chain, fillable);
    }

    private static List<BlockPos> grow(BlockPos origin, int size, RandomSource random,
                                       LongOpenHashSet chain, LongPredicate fillable) {
        // This cube has room for the whole vein even if the spheres contain no block centers.
        int radius = Mth.ceil(size / 16.0 + 0.5);
        var seen = new LongOpenHashSet(size);
        var inside = new LongArrayList();
        var outside = new LongArrayList();
        var result = new ArrayList<BlockPos>(size);
        BlockPos current = origin.immutable();
        seen.add(current.asLong());
        result.add(current);
        while (result.size() < size) {
            for (var face : FACES) {
                long neighbor = BlockPos.offset(current.asLong(), face);
                if (!seen.add(neighbor)) {
                    continue;
                }
                boolean inChain = chain.contains(neighbor);
                // The fillable test may read the world, so it runs last.
                if ((inChain || isInCube(neighbor, origin, radius)) && fillable.test(neighbor)) {
                    (inChain ? inside : outside).add(neighbor);
                }
            }
            var frontier = inside.isEmpty() ? outside : inside;
            if (frontier.isEmpty()) {
                break;
            }
            int index = random.nextInt(frontier.size());
            current = BlockPos.of(frontier.getLong(index));
            frontier.set(index, frontier.getLong(frontier.size() - 1));
            frontier.removeLong(frontier.size() - 1);
            result.add(current);
        }
        return result;
    }

    private static boolean isInCube(long packed, BlockPos center, int radius) {
        return Math.abs(BlockPos.getX(packed) - center.getX()) <= radius
                && Math.abs(BlockPos.getY(packed) - center.getY()) <= radius
                && Math.abs(BlockPos.getZ(packed) - center.getZ()) <= radius;
    }

    private static void cullContained(double[] spheres) {
        for (int a = 0; a < spheres.length; a += 4) {
            if (spheres[a + 3] <= 0) {
                continue;
            }
            for (int b = a + 4; b < spheres.length; b += 4) {
                if (spheres[b + 3] <= 0) {
                    continue;
                }
                double dx = spheres[a] - spheres[b];
                double dy = spheres[a + 1] - spheres[b + 1];
                double dz = spheres[a + 2] - spheres[b + 2];
                double difference = spheres[a + 3] - spheres[b + 3];
                if (difference * difference > dx * dx + dy * dy + dz * dz) {
                    if (difference > 0) {
                        spheres[b + 3] = -1;
                    } else {
                        spheres[a + 3] = -1;
                        break;
                    }
                }
            }
        }
    }
}
