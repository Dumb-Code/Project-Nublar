package net.dumbcode.projectnublar.machine;

import java.util.Objects;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Applies the mining, map and fluid rules to fresh properties that already have a block ID. */
public final class LabBlockProperties {
    /** Start value for the hardness of a machine or generator, the same as a furnace. */
    private static final float MACHINE_HARDNESS = 3.5F;

    /** Start value for the blast resistance of a machine or generator. */
    private static final float MACHINE_BLAST_RESISTANCE = 6.0F;

    /** Start value for both the hardness and the blast resistance of a cable. */
    private static final float CABLE_STRENGTH = 0.5F;

    private LabBlockProperties() {
        throw new AssertionError("No instances");
    }

    /**
     * Makes a machine cell resist fluids and appear grey on a map. A hand can collect its drops.
     *
     * @param properties the properties of a machine or generator cell
     * @return the same properties with the machine values
     */
    public static BlockBehaviour.Properties machine(BlockBehaviour.Properties properties) {
        return Objects.requireNonNull(properties, "properties")
                .strength(MACHINE_HARDNESS, MACHINE_BLAST_RESISTANCE)
                .mapColor(MapColor.METAL)
                .forceSolidOn();
    }

    /**
     * Keeps fluids out of a thin cable without adding a waterlogged state.
     *
     * @param properties the properties of either cable tier
     * @return the same properties with the cable values
     */
    public static BlockBehaviour.Properties cable(BlockBehaviour.Properties properties) {
        return Objects.requireNonNull(properties, "properties")
                .strength(CABLE_STRENGTH)
                .mapColor(MapColor.METAL)
                .forceSolidOn();
    }
}
