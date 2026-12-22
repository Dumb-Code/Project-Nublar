package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.HashSet;
import java.util.Set;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * The last good culling box of one dinosaur, and the pure rules of its culling and draw distance.
 *
 * <p>Sodium does not test a box above 204,800 cubic blocks against the visible sections, so the
 * animal loses its occlusion culling. A box that is not finite is replaced by vanilla or passes
 * always. For both, {@link #choose} falls back to the box of the tick before and then to the
 * vanilla box.
 *
 * <p>The class names no render class: a unit test and a dedicated server can load it. Not
 * thread-safe: only the render thread uses an instance.
 */
public final class CullingMemory {
    /** The shortest draw distance of a dinosaur at a view scale of 1, in blocks (start value). */
    public static final double MIN_DRAW_DISTANCE = 48;

    /** The volume that a culling box must stay below, in cubic blocks: Sodium's limit. */
    private static final double MAX_VOLUME = 204_800;

    /** Vanilla's draw distance per block of mean box side ({@code shouldRenderAtSqrDistance}). */
    private static final double DISTANCE_PER_BLOCK = 64;

    /** The broken boxes that the log names already. Render thread only. */
    private static final ReportedSpecies REPORTED = new ReportedSpecies();

    /** The last box that passed {@link #fits}; {@code null} before the first one. */
    public @Nullable AABB lastValid;

    /** The client tick of {@link #lastValid}. */
    public long lastValidTick;

    /**
     * Tells if a culling box is finite and its volume is under 204,800 cubic blocks.
     *
     * @param width the larger side of the box's base, in blocks
     * @param height the height of the box, in blocks
     * @return {@code false} also when a side is not a number
     */
    public static boolean fits(double width, double height) {
        // A side that is not a number makes the comparison false.
        return width * width * height < MAX_VOLUME;
    }

    /**
     * Returns how far away a dinosaur is drawn: vanilla's distance, but at least {@link
     * #MIN_DRAW_DISTANCE} times the view scale, so a hatchling does not vanish a few blocks away.
     *
     * @param boxSize the mean side of the hitbox, in blocks; NaN counts as 1, as in vanilla
     * @param viewScale vanilla's entity view scale
     * @return the distance in blocks
     */
    public static double drawDistance(double boxSize, double viewScale) {
        double size = Double.isNaN(boxSize) ? 1.0 : boxSize;
        return Math.max(DISTANCE_PER_BLOCK * size, MIN_DRAW_DISTANCE) * viewScale;
    }

    /**
     * Returns the culling box to use this frame. A valid {@code wanted} box is stored and used. For
     * an invalid one the stored box serves until one tick after its own, then the vanilla box.
     *
     * @param wanted the box that holds the drawn model
     * @param vanilla the box that vanilla uses
     * @param tick the client tick of this frame
     * @return {@code wanted} itself when it is valid
     */
    public AABB choose(AABB wanted, AABB vanilla, long tick) {
        if (fits(Math.max(wanted.getXsize(), wanted.getZsize()), wanted.getYsize())) {
            lastValid = wanted;
            lastValidTick = tick;
            return wanted;
        }
        long age = tick - lastValidTick;
        return lastValid != null && age >= 0 && age <= 1 ? lastValid : vanilla;
    }

    /**
     * Records that an animal of {@code species} has a broken culling box. Render thread only.
     *
     * @param species the entity type id of the animal
     * @return {@code true} once per species until the next species sync: the box needs a log line
     */
    public static boolean firstReport(Identifier species) {
        return REPORTED.add(species, SpeciesRegistry.projectionGeneration());
    }

    /** The species whose broken box is in the log already, since the last species sync. */
    static final class ReportedSpecies {
        private final Set<Identifier> reported = new HashSet<>();
        private int generation;

        /**
         * Records a broken box and tells if it needs a log line.
         *
         * @param species the entity type id of the animal
         * @param syncGeneration the number of the current species sync; a new one starts again
         * @return {@code true} once per species and sync
         */
        boolean add(Identifier species, int syncGeneration) {
            if (syncGeneration != generation) {
                reported.clear();
                generation = syncGeneration;
            }
            return reported.add(species);
        }
    }
}
