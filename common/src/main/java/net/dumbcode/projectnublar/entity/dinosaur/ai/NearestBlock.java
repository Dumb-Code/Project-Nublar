package net.dumbcode.projectnublar.entity.dinosaur.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The search for the nearest block of a kind around an animal. It asks each 16 x 16 x 16 section
 * whether it can hold such a block, and reads only the sections that can, from near to far. Server
 * thread only.
 */
public final class NearestBlock {
    /** The order in which {@link BlockPos#betweenClosed} goes through a box. */
    private static final Comparator<BlockPos> BOX_ORDER =
            Comparator.<BlockPos>comparingInt(BlockPos::getZ)
                    .thenComparingInt(BlockPos::getY)
                    .thenComparingInt(BlockPos::getX);

    private static final Comparator<Part> NEAR_TO_FAR =
            Comparator.comparingDouble(Part::distanceSqr);

    private final Vec3 from;
    private final Predicate<BlockState> states;
    private final Predicate<BlockPos> places;
    private @Nullable BlockPos nearest;
    private double nearestSqr = Double.MAX_VALUE;

    private NearestBlock(Vec3 from, Predicate<BlockState> states, Predicate<BlockPos> places) {
        this.from = from;
        this.states = states;
        this.places = places;
    }

    /**
     * Returns the block in the box whose centre is nearest to a point. Of two at the same distance
     * it is the first in the order of {@link BlockPos#betweenClosed}. It loads no chunk: a block in
     * land that is not loaded is not found.
     *
     * @param level the level to search
     * @param from the point to measure from
     * @param box the blocks to search
     * @param sections a cheap test that leaves out sections with no such block
     * @param states whether a block state is of the kind
     * @param places whether the block at a place counts; asked only for a block of the kind that is
     *     nearer than the best one so far, with a position that changes after the call
     * @return the nearest block, or null when there is none
     */
    public static @Nullable BlockPos find(
            ServerLevel level,
            Vec3 from,
            BoundingBox box,
            Predicate<LevelChunkSection> sections,
            Predicate<BlockState> states,
            Predicate<BlockPos> places) {
        List<Part> parts =
                parts(level, from, box, sections.and(section -> section.maybeHas(states)));
        parts.sort(NEAR_TO_FAR);

        NearestBlock search = new NearestBlock(from, states, places);
        for (Part part : parts) {
            // A part at the same distance can hold the first of two equally near blocks.
            if (part.distanceSqr > search.nearestSqr) {
                break;
            }
            search.read(part);
        }
        return search.nearest;
    }

    /** Returns the parts of the box, one for each loaded section that passes the test. */
    private static List<Part> parts(
            ServerLevel level, Vec3 from, BoundingBox box, Predicate<LevelChunkSection> sections) {
        List<Part> parts = new ArrayList<>();
        int lowest = SectionPos.blockToSectionCoord(Math.max(box.minY(), level.getMinY()));
        int highest = SectionPos.blockToSectionCoord(Math.min(box.maxY(), level.getMaxY()));
        for (int x = SectionPos.blockToSectionCoord(box.minX());
                x <= SectionPos.blockToSectionCoord(box.maxX());
                x++) {
            for (int z = SectionPos.blockToSectionCoord(box.minZ());
                    z <= SectionPos.blockToSectionCoord(box.maxZ());
                    z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (int y = lowest; y <= highest; y++) {
                    LevelChunkSection section =
                            chunk.getSection(chunk.getSectionIndexFromSectionY(y));
                    if (sections.test(section)) {
                        parts.add(Part.of(section, SectionPos.of(x, y, z), box, from));
                    }
                }
            }
        }
        return parts;
    }

    private void read(Part part) {
        BoundingBox inside = part.inside;
        BrainCount.addSection(inside.getXSpan() * inside.getYSpan() * inside.getZSpan());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int z = inside.minZ(); z <= inside.maxZ(); z++) {
            for (int y = inside.minY(); y <= inside.maxY(); y++) {
                for (int x = inside.minX(); x <= inside.maxX(); x++) {
                    BlockState state =
                            part.section.getBlockState(
                                    SectionPos.sectionRelative(x),
                                    SectionPos.sectionRelative(y),
                                    SectionPos.sectionRelative(z));
                    if (this.states.test(state)) {
                        offer(pos.set(x, y, z));
                    }
                }
            }
        }
    }

    private void offer(BlockPos.MutableBlockPos pos) {
        double distanceSqr = pos.distToCenterSqr(this.from);
        boolean isBetter =
                distanceSqr < this.nearestSqr
                        || distanceSqr == this.nearestSqr
                                && this.nearest != null
                                && BOX_ORDER.compare(pos, this.nearest) < 0;
        if (isBetter && this.places.test(pos)) {
            this.nearest = pos.immutable();
            this.nearestSqr = distanceSqr;
        }
    }

    /** The blocks of one section that lie in the box, and how near the nearest of them can be. */
    private record Part(LevelChunkSection section, BoundingBox inside, double distanceSqr) {
        static Part of(LevelChunkSection section, SectionPos place, BoundingBox box, Vec3 from) {
            BoundingBox inside =
                    new BoundingBox(
                            Math.max(box.minX(), place.minBlockX()),
                            Math.max(box.minY(), place.minBlockY()),
                            Math.max(box.minZ(), place.minBlockZ()),
                            Math.min(box.maxX(), place.maxBlockX()),
                            Math.min(box.maxY(), place.maxBlockY()),
                            Math.min(box.maxZ(), place.maxBlockZ()));
            Vec3 nearest =
                    new Vec3(
                            nearestCentre(from.x, inside.minX(), inside.maxX()),
                            nearestCentre(from.y, inside.minY(), inside.maxY()),
                            nearestCentre(from.z, inside.minZ(), inside.maxZ()));
            return new Part(section, inside, from.distanceToSqr(nearest));
        }

        private static double nearestCentre(double from, int lowest, int highest) {
            return Mth.clamp(from, lowest + 0.5D, highest + 0.5D);
        }
    }
}
