package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.Optional;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The room that the body of a dinosaur needs to stand and to walk. A model can be higher than its
 * body box (the Gallimimus has a body box of 2.6 blocks and a head at 3.3), and an animal walks by
 * a movement box that is lower still, so a place that holds a box can have a roof inside the neck
 * or the head. Growth asks this class, and so does each rule that puts an animal in a place. The
 * boxes themselves do not change.
 *
 * <p>To walk, a body needs head room ({@link #headRoom}): in its gaits it holds its head and neck
 * higher or lower than when it stands, so this is a height of its own.
 */
public final class BodyRoom {
    /**
     * How far a body may touch a block, in blocks, as in vanilla's {@code Player}: a place that
     * vanilla's search finds has a side of the body exactly on a side of a block, and the rounding
     * can put it a hair inside.
     */
    private static final double TOUCH = 1.0E-7;

    /** The size ratio is a float, so the head room of an adult is a hair more than its number. */
    private static final double RATIO_ROUNDING = 1.0E-5;

    /**
     * A cover on the ground, such as a carpet, is at most this thick, in blocks: a lily pad is
     * 3/32.
     */
    public static final double COVER = 0.1;

    /**
     * A body is under a roof when it is more than this under its edge, in blocks. That is a hair
     * more than the test of a way leaves out on each side ({@code SweptBody}), or a body that went
     * right up to a low roof would count as one under it, and walk on.
     */
    private static final double ROOF_EDGE = 0.0051;

    /** For {@link #isUnderRoof}: each column counts. */
    public static final ColumnTest ANY_COLUMN = (x, z) -> true;

    private BodyRoom() {
        throw new AssertionError("No BodyRoom instances");
    }

    /**
     * Returns the box of the standing body at a size ratio: the width of the body box, and the
     * larger of the height of that box and the top of the drawn model.
     *
     * @param animal the animal; its species gives the adult body
     * @param sizeRatio the size ratio, such as {@link BodyMass#sizeRatio}; 1 for an adult of the
     *     species' base height
     * @return the box
     */
    public static EntityDimensions standingBox(Dinosaur animal, double sizeRatio) {
        EntityDimensions body = animal.adultBodyBox();
        double modelTop = (double) animal.standingTop() * animal.adultScaleOffset();
        return EntityDimensions.scalable(
                (float) (body.width() * sizeRatio),
                (float) (Math.max(body.height(), modelTop) * sizeRatio));
    }

    /**
     * Returns whether the standing body fits at a place: no block, no solid entity and no world
     * border in its box ({@link #standingBox}). False for a size ratio that is not a number.
     *
     * @param animal the animal; its own body is not in the way
     * @param sizeRatio the size ratio of the body to test
     * @param feet the place of the feet, the middle of the bottom of the box
     * @return whether the body fits
     */
    public static boolean hasRoom(Dinosaur animal, double sizeRatio, Vec3 feet) {
        if (Double.isNaN(sizeRatio)) {
            return false;
        }
        AABB body = standingBox(animal, sizeRatio).makeBoundingBox(feet).deflate(TOUCH);
        return animal.level().noCollision(animal, body);
    }

    /**
     * Returns the head room of an animal that walks on from a place (F2.2, rule 1): over its whole
     * footprint no block may reach lower than this above its floor ({@link #topOver}). It is its
     * {@link #walkHeight}. The path search, the test of a way, the free run and the last step of a
     * stuck animal all take this height for the room that they look for, with the {@link
     * BlockFilter} of the animal: leaves that it passes are no roof.
     *
     * <p>An animal that stands under a lower roof already, also with one side only, needs the
     * height of its movement box only. Somebody built that roof over it, and it has to get out.
     *
     * @param animal the animal, on the server
     * @param x the middle of its body at the place from which it goes
     * @param feet the height of its feet there
     * @param z the middle of its body there
     * @return the height, in blocks
     */
    public static double headRoom(Dinosaur animal, double x, double feet, double z) {
        double box = animal.getBbHeight();
        double walk = walkHeight(animal);
        return walk > box
                        && isUnderRoof(
                                animal.level(),
                                animal.blockFilter(),
                                ThinCover.readAsAir(animal),
                                roofZone(x, feet, z, animal.getBbWidth(), box, walk),
                                ANY_COLUMN)
                ? box
                : walk;
    }

    /**
     * Returns the free height above its floor that an animal needs to walk: the {@code
     * movement.heights.walk} of the species × the size ratio, and at least the height of the
     * movement box.
     */
    public static double walkHeight(Dinosaur animal) {
        double box = animal.getBbHeight();
        Optional<SpeciesData.Heights> heights = animal.getSpeciesData().movement().heights();
        double ratio = BodyMass.sizeRatio(animal);
        return heights.isEmpty() || Double.isNaN(ratio)
                ? box
                : Math.max(box, heights.get().walk() * ratio - RATIO_ROUNDING);
    }

    /**
     * Returns the height of an adult in its low pose, in blocks; empty for one that never ducks.
     */
    public static Optional<Double> duckHeight(Dinosaur animal) {
        return animal.getSpeciesData().movement().heights().flatMap(SpeciesData.Heights::duck);
    }

    /**
     * Returns the height up to which the space over a body must be free. A cover on the floor, up
     * to {@link #COVER} thick, takes nothing off the head room: it counts from the row in which the
     * cover lies.
     *
     * @param feet the height of the feet
     * @param box the height of the movement box, in blocks
     * @param headRoom the head room of the body; no more than the height of the box for a body that
     *     needs its box only
     */
    public static double topOver(double feet, double box, double headRoom) {
        if (headRoom <= box) {
            return feet + box;
        }
        double row = Math.floor(feet + RATIO_ROUNDING);
        return Math.max(feet + box, (feet - row <= COVER ? row : feet) + headRoom);
    }

    /**
     * Returns the space in which a block is a low roof for a body at a place: from the top of its
     * movement box up to the top of its head room, over the footprint.
     *
     * @param width the width of the movement box, in blocks
     * @param box the height of the movement box, in blocks
     * @param headRoom the head room of the body, in blocks
     */
    public static AABB roofZone(
            double x, double feet, double z, double width, double box, double headRoom) {
        double half = width / 2 - ROOF_EDGE;
        double top = topOver(feet, box, headRoom);
        return new AABB(x - half, feet + box, z - half, x + half, top, z + half);
    }

    /**
     * Returns whether a block hangs in a space over a body.
     *
     * @param level the blocks to read
     * @param filter what blocks are for the body
     * @param covers the blocks that count as air when they lie on water, over the back of a wader
     * @param zone the space ({@link #roofZone})
     * @param columns the block columns whose blocks count
     */
    public static boolean isUnderRoof(
            BlockGetter level,
            BlockFilter filter,
            Predicate<BlockState> covers,
            AABB zone,
            ColumnTest columns) {
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        for (int x = Mth.floor(zone.minX); x <= Mth.floor(zone.maxX); x++) {
            for (int z = Mth.floor(zone.minZ); z <= Mth.floor(zone.maxZ); z++) {
                for (int y = Mth.floor(zone.minY); y <= Mth.floor(zone.maxY); y++) {
                    BlockState state = level.getBlockState(cell.set(x, y, z));
                    if (!state.isAir()
                            && BodyFit.meets(
                                    BlockReads.shape(level, cell, state, filter), cell, zone)
                            && !BlockReads.isBrokenCover(level, cell, state, covers)
                            && columns.counts(x, z)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Tells which block columns count in a test of the space over a body. */
    @FunctionalInterface
    public interface ColumnTest {
        /** Returns whether the blocks of a column count. */
        boolean counts(int x, int z);
    }
}
