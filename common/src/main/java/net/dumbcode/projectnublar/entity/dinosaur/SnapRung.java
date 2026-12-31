package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.SweptBody;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The last rung of the {@link StuckLadder}: finds the spot onto which a stuck animal is set, the
 * middle of the nearest free block top. The animal is never set to the other side of a fence, a
 * wall or a closed gate, through it or over it: what stands between it and the spot refuses the
 * spot. An open gate and a cut wire have no shape, so they do not.
 *
 * <p>Each block is read in the tick of the question, in loaded chunks only, and never through the
 * stand cache of {@link BodyFit}.
 *
 * <p>Cost: with the reach of 1.5 blocks at most 9 columns, of 5 or 6 blocks each, and for each top
 * the blocks of the box. It is asked at most once in an order that gets no farther.
 */
final class SnapRung {
    /** The body is this much smaller on each side, so that a block that it touches is not in it. */
    private static final double TOUCH = 0.001;

    /** An animal so near a spot stands on it already, and going there would not free it. */
    private static final double SAME_SPOT_BLOCKS = 0.1;

    /** Of spots whose ways differ by less than about this, the one ahead comes first (a guess). */
    private static final double TIE_BLOCKS = 0.25;

    /**
     * A spot is at most so far above the feet, also with a longer reach, in blocks. A step up is no
     * way over a wall: the top of a high one would be a spot, and from there the animal would leave
     * its pen.
     */
    private static final double MOST_UP_BLOCKS = 1.5;

    /** Half the side of the small box under the middle of the body that has to meet the block. */
    private static final double MIDDLE_BLOCKS = 0.05;

    /** The height of that box. */
    private static final double MIDDLE_DEPTH = 0.01;

    /**
     * The body to set down, and what the blocks are for it.
     *
     * @param width the width of the box, in blocks
     * @param height the height of the box, in blocks
     * @param filter what blocks are for the body
     * @param isFree whether the body may stand in a box, whose bottom is at the feet
     * @param isFence whether a block is a fence, a wall, a gate or a part of an electric fence
     */
    record Body(
            double width,
            double height,
            BlockFilter filter,
            Predicate<AABB> isFree,
            BiPredicate<BlockGetter, BlockPos> isFence) {
        /** The body of an animal as it is now. */
        static Body of(ServerLevel level, Dinosaur animal) {
            return new Body(
                    animal.getBbWidth(),
                    animal.getBbHeight(),
                    animal.blockFilter(),
                    box -> mayStand(level, animal, box),
                    BlockReads::isFenceLike);
        }

        AABB boxAt(Vec3 feet) {
            double half = this.width / 2;
            return new AABB(
                            feet.x - half,
                            feet.y,
                            feet.z - half,
                            feet.x + half,
                            feet.y + this.height,
                            feet.z + half)
                    .deflate(TOUCH);
        }
    }

    private SnapRung() {
        throw new AssertionError("no instances");
    }

    /**
     * Whether a box is free for an animal, with its head room over it, with no other dinosaur and
     * no hazard in it but the patch in which the animal stands, and inside its home. For vanilla's
     * test a dinosaur is no solid body, and two in one place stay there: a push needs a direction.
     * The trunks of the two stay apart too. A player near by is no hindrance.
     */
    private static boolean mayStand(ServerLevel level, Dinosaur animal, AABB box) {
        BlockFilter filter = animal.blockFilter();
        Vec3 middle = box.getCenter();
        double headRoom = BodyRoom.headRoom(animal, animal.getX(), animal.getY(), animal.getZ());
        double top = BodyRoom.topOver(box.minY, animal.getBbHeight(), headRoom) - 2 * TOUCH;
        AABB room = box.setMaxY(Math.max(box.maxY, top));
        if (LabHatchling.blocksMove(animal, middle.x, middle.z)
                || !BlockReads.isFreeFor(level, animal, room, ThinCover.readAsAir(animal), filter)
                || level.hasEntities(
                        EntityTypeTest.forClass(Dinosaur.class),
                        box,
                        other -> other != animal && other.isAlive())
                || !SweptBody.isApartAt(animal, new Vec3(middle.x, box.minY, middle.z))) {
            return false;
        }
        // The box is free, so a fence can only stand beside it. That is no hazard: else a wide body
        // would get no spot between two fences. An animal that wades stays in its water.
        boolean isInWater = animal.isInWater();
        return !BlockReads.entersHazard(
                level,
                animal.getBoundingBox(),
                box,
                filter,
                state -> {
                    Hazard kind = BlockReads.hazardOf(state);
                    return kind == Hazard.FENCE || (isInWater && kind == Hazard.WATER)
                            ? null
                            : kind;
                });
    }

    /**
     * Returns where to set the feet of a body: the middle of a block top on which it has room, with
     * the nearest column first, and in a column the nearest top. Of columns that are about equally
     * near, the one ahead comes first: on a narrow top the body has no room to turn round. Null
     * when there is none.
     *
     * @param level the blocks to read
     * @param body the body
     * @param feet where its feet are now
     * @param heading the way that it looks, one block long
     * @param reach how far away the middle of the top may be, across, and up or down. In blocks. Up
     *     it is at most {@value #MOST_UP_BLOCKS}
     */
    static @Nullable Vec3 find(
            CollisionGetter level, Body body, Vec3 feet, Vec3 heading, double reach) {
        for (Vec3 spot : tops(level, body.filter(), feet, heading, reach)) {
            AABB box = body.boxAt(spot);
            if (isLoaded(level, box)
                    && body.isFree().test(box)
                    && !isCutOff(level, body, feet, spot)) {
                return spot;
            }
        }
        return null;
    }

    /** The middles of the block tops in reach, in the order in which they are tried. */
    private static List<Vec3> tops(
            CollisionGetter level, BlockFilter filter, Vec3 feet, Vec3 heading, double reach) {
        List<Vec3> tops = new ArrayList<>();
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        for (int bx = Mth.floor(feet.x - reach); bx <= Mth.floor(feet.x + reach); bx++) {
            for (int bz = Mth.floor(feet.z - reach); bz <= Mth.floor(feet.z + reach); bz++) {
                double x = bx + 0.5;
                double z = bz + 0.5;
                if (Math.hypot(x - feet.x, z - feet.z) > reach + TOUCH
                        || !isLoaded(level, bx, bz)) {
                    continue;
                }
                // From one row lower: the top of a fence lies half a block above its own row.
                for (int by = Mth.floor(feet.y - reach) - 1;
                        by <= Mth.floor(feet.y + reach);
                        by++) {
                    double top = topUnderMiddle(level, cell.set(bx, by, bz), filter);
                    Vec3 spot = new Vec3(x, top, z);
                    if (Math.abs(top - feet.y) <= reach + TOUCH
                            && top - feet.y <= MOST_UP_BLOCKS + TOUCH
                            && spot.distanceTo(feet) > SAME_SPOT_BLOCKS) {
                        tops.add(spot);
                    }
                }
            }
        }
        tops.sort(
                Comparator.comparingLong((Vec3 spot) -> nearness(spot, feet))
                        .thenComparingDouble(spot -> feet.subtract(spot).dot(heading))
                        .thenComparingDouble(spot -> Math.abs(spot.y - feet.y)));
        return tops;
    }

    /** How near the column of a spot is, in parts of {@link #TIE_BLOCKS}. That of the feet is 0. */
    private static long nearness(Vec3 spot, Vec3 feet) {
        boolean isOwn =
                Mth.floor(spot.x) == Mth.floor(feet.x) && Mth.floor(spot.z) == Mth.floor(feet.z);
        double blocks = Math.hypot(spot.x - feet.x, spot.z - feet.z);
        return isOwn ? 0 : 1 + Math.round(blocks / TIE_BLOCKS);
    }

    /**
     * The height of the top of a block, or NaN when it does not hold what stands on its middle: it
     * has no shape, or none there.
     */
    private static double topUnderMiddle(BlockGetter level, BlockPos pos, BlockFilter filter) {
        BlockState state = level.getBlockState(pos);
        double top = BlockReads.groundTop(level, pos, filter);
        if (Double.isNaN(top)) {
            return Double.NaN;
        }
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        AABB middle =
                new AABB(
                        x - MIDDLE_BLOCKS,
                        top - MIDDLE_DEPTH,
                        z - MIDDLE_BLOCKS,
                        x + MIDDLE_BLOCKS,
                        top,
                        z + MIDDLE_BLOCKS);
        return BodyFit.meets(BlockReads.shape(level, pos, state, filter), pos, middle)
                ? top
                : Double.NaN;
    }

    /**
     * Whether something stands between a body and a spot. A fence, a wall and a closed gate count
     * on the straight way ({@link #crossesFence}), so the top of a fence is no spot either. Every
     * other block counts when it is in the way of a step: first up to the higher of the two places,
     * then across. So the block onto which the body goes does not count, and a wall of full blocks
     * does.
     */
    private static boolean isCutOff(CollisionGetter level, Body body, Vec3 feet, Vec3 spot) {
        AABB here = body.boxAt(feet);
        double rise = Math.max(spot.y - feet.y, 0);
        AABB lift = here.expandTowards(0, rise, 0);
        AABB raised = here.move(0, rise, 0);
        Vec3 across = spot.subtract(feet).multiply(1, 0, 1);
        AABB zone = here.minmax(body.boxAt(spot));
        if (crossesFence(level, body, feet, spot, body.isFence())) {
            return true;
        }
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        // From one row lower: a fence is half a block higher than its row.
                        BlockPos.containing(zone.minX, zone.minY - 1, zone.minZ),
                        BlockPos.containing(zone.maxX, zone.maxY, zone.maxZ))) {
            BlockState state = level.getBlockState(pos);
            VoxelShape shape = BlockReads.shape(level, pos, state, body.filter());
            if (shape.isEmpty()) {
                continue;
            }
            List<AABB> parts = shape.move(pos).toAabbs();
            // A block in which the body lies already, such as fallen sand, does not hold it back.
            parts.removeIf(part -> part.intersects(here));
            if (parts.stream().anyMatch(lift::intersects)
                    || raised.collidedAlongVector(across, parts)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns whether a straight move takes a body through a fence, under it or over it. A fence
     * counts as a barrier from the bottom of its block up to the sky, as thick as its shape: a
     * small body would fit under a wire. For a body that stands under a wire each move counts,
     * because nothing tells on which side it belongs.
     *
     * @param level the blocks to read; a place that is not loaded counts as a fence
     * @param body the body
     * @param from where its feet are before the move
     * @param to where they are after it
     * @param isFence the blocks that count
     */
    static boolean crossesFence(
            CollisionGetter level,
            Body body,
            Vec3 from,
            Vec3 to,
            BiPredicate<BlockGetter, BlockPos> isFence) {
        AABB here = body.boxAt(from);
        Vec3 way = to.subtract(from);
        AABB zone = here.minmax(body.boxAt(to));
        if (!isLoaded(level, zone)) {
            return true;
        }
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        // From one row lower: a fence is half a block higher than its row.
                        BlockPos.containing(zone.minX, zone.minY - 1, zone.minZ),
                        BlockPos.containing(zone.maxX, zone.maxY, zone.maxZ))) {
            if (!isFence.test(level, pos)) {
                continue;
            }
            VoxelShape shape =
                    BlockReads.shape(level, pos, level.getBlockState(pos), body.filter());
            if (!shape.isEmpty()
                    && here.collidedAlongVector(
                            way, barrier(shape.move(pos).toAabbs(), pos.getY(), zone.maxY + 1))) {
                return true;
            }
        }
        return false;
    }

    /** The parts of a fence, each with the height of a barrier. */
    private static List<AABB> barrier(List<AABB> parts, double bottom, double top) {
        List<AABB> barrier = new ArrayList<>(parts.size());
        for (AABB part : parts) {
            barrier.add(part.setMinY(bottom).setMaxY(top));
        }
        return barrier;
    }

    private static boolean isLoaded(CollisionGetter level, AABB box) {
        return isLoaded(level, Mth.floor(box.minX), Mth.floor(box.minZ))
                && isLoaded(level, Mth.floor(box.minX), Mth.floor(box.maxZ))
                && isLoaded(level, Mth.floor(box.maxX), Mth.floor(box.minZ))
                && isLoaded(level, Mth.floor(box.maxX), Mth.floor(box.maxZ));
    }

    /** Whether a block column can be read without loading its chunk. No box is a chunk wide. */
    private static boolean isLoaded(CollisionGetter level, int bx, int bz) {
        return level.getChunkForCollisions(
                        SectionPos.blockToSectionCoord(bx), SectionPos.blockToSectionCoord(bz))
                != null;
    }
}
