package net.dumbcode.projectnublar.entity.vehicle;

import java.util.function.Function;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling.GroundTable;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling.Surface;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The kinds of ground that change how fast a vehicle drives and how well its tyres hold. */
public enum GroundKind {
    /** Stone, planks, concrete, bricks, paths, slabs and stairs. */
    ROAD(GroundTable::road),
    /** Grass and moss, and every block that is of no other kind. */
    GRASS(GroundTable::grass),
    /** Dirt, farmland and gravel. */
    DIRT(GroundTable::dirt),
    /** Sand and snow. */
    SAND(GroundTable::sand),
    /** Mud and clay. */
    MUD(GroundTable::mud),
    /** Every kind of ice. */
    ICE(GroundTable::ice);

    private final Function<GroundTable, Surface> surface;

    GroundKind(Function<GroundTable, Surface> surface) {
        this.surface = surface;
    }

    /**
     * Returns the kind of ground that a block is. The block tags {@code projectnublar:ground_...}
     * say it; a block in none of them is grass.
     *
     * @param state the block
     */
    public static GroundKind of(BlockState state) {
        GroundKind tagged = tagged(state);
        return tagged == null ? GRASS : tagged;
    }

    /**
     * Returns the kind that a tag gives a block, or null for a block in no tag. A block can be in
     * two of them: mud is dirt too, and a slab of anything is road. So the kinds that slow a car
     * most come first and the road last.
     */
    static @Nullable GroundKind tagged(BlockState state) {
        if (state.is(VehicleInit.GROUND_ICE)) {
            return ICE;
        }
        if (state.is(VehicleInit.GROUND_MUD)) {
            return MUD;
        }
        if (state.is(VehicleInit.GROUND_SAND)) {
            return SAND;
        }
        if (state.is(VehicleInit.GROUND_DIRT)) {
            return DIRT;
        }
        if (state.is(VehicleInit.GROUND_GRASS)) {
            return GRASS;
        }
        return state.is(VehicleInit.GROUND_ROAD) ? ROAD : null;
    }

    /**
     * Returns the speed and the grip of a vehicle on this ground.
     *
     * @param table the ground values of the vehicle
     */
    public Surface on(GroundTable table) {
        return surface.apply(table);
    }

    /**
     * What the ground under a vehicle does to it. One object is reused, so a tick makes no new one.
     */
    public static final class Factors {
        /** The share of the top speed that the ground allows. */
        public double speed = 1.0;

        /** The share of the grip that the tyres have. */
        public double grip = 1.0;

        /** The share of the brake that works: 1, or the grip factor on ice. */
        public double brake = 1.0;

        /**
         * Sets all three factors.
         *
         * @param speed the share of the top speed
         * @param grip the share of the grip
         * @param brake the share of the brake
         */
        public void set(double speed, double grip, double brake) {
            this.speed = speed;
            this.grip = grip;
            this.brake = brake;
        }
    }
}
