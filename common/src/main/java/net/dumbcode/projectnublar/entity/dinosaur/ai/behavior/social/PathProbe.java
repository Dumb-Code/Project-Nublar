package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * The path node test of one herd member for one path computation (playtest 1 fix P6). Made by
 * {@link BodyFit#pathProbe} in {@code FenceAwareNodeEvaluator.prepare} and dropped in its {@code
 * done()}, so the group, box and cache are looked up once per path, not per node. Vanilla's own
 * node check accepts gaps between the hitbox height and the box height (a top-half trapdoor is
 * "TRAPDOOR", malus 0, with no collision test; a carpet under a 3-high roof is "OPEN"), and the
 * guard then stops the body there.
 */
public final class PathProbe {

    private final BodyFit fit;
    private final ServerLevel level;
    private final Dinosaur dinosaur;
    final ClearanceBox box;

    /** The body does not move while its path is computed, so one context serves every node. */
    final CollisionContext context;

    final double width;
    final Predicate<BlockState> readAsAir;

    PathProbe(
            BodyFit fit,
            ServerLevel level,
            Dinosaur dinosaur,
            ClearanceBox box,
            Predicate<BlockState> readAsAir) {
        this.fit = fit;
        this.level = level;
        this.dinosaur = dinosaur;
        this.box = box;
        this.context = CollisionContext.of(dinosaur);
        this.width = dinosaur.getBbWidth();
        this.readAsAir = readAsAir;
    }

    /**
     * Does the box fit where the body stands at the node (nodeX, nodeY, nodeZ)? The guard's test
     * ({@link BodyFit#fits}: same box, same herd cache, same 0.25 rounding) at the position vanilla
     * walks the body to ({@link ClearanceBox#nodeCentre}), with the feet where they rest there
     * ({@link BodyFit#feetAt}: on a slab under the node, on a carpet in it). Blocks are read
     * through {@code region}, the path's own chunk view, which never loads a chunk; an unloaded
     * chunk reads as air there, as it does for vanilla's typing, so the answer is "fits" and
     * vanilla's type stands. Cells without a collision shape settle it without the collision query
     * ({@link BodyFit#boxCellsEmpty}).
     */
    public boolean fitsAt(BlockGetter region, int nodeX, int nodeY, int nodeZ) {
        double x = ClearanceBox.nodeCentre(nodeX, this.width);
        double z = ClearanceBox.nodeCentre(nodeZ, this.width);
        double feetY = ClearanceBox.quantise(this.fit.feetAt(region, this, x, nodeY, z));
        return this.fit.boxCellsEmpty(region, this, x, feetY, z)
                || this.fit.fits(this.level, this.dinosaur, this.box, x, feetY, z);
    }
}
