package net.dumbcode.projectnublar.machine;

import java.util.Objects;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One part of a machine: a crafted item that the player places on the machine, and the model
 * bone that shows once it is placed.
 *
 * @param name         the part's name; its item id is {@code <machine>_<name>}
 * @param bone         the GeckoLib bone that shows while the part is placed
 * @param requiresMask the parts that must be placed first, one bit per part index
 * @param shape        the part's collision and outline shape, in master-local space for a
 *                     machine that faces north
 * @param painted      true when the part has a surface that takes a dye (its bones have pixels in
 *                     the machine's dye mask): its item then carries the part's own colour. A part
 *                     without paint never carries one, so its item stays plain and stacks
 */
public record MachinePart(String name, String bone, int requiresMask, VoxelShape shape,
        boolean painted) {
    /** Checks that no value is null. The definition checks the bits of {@code requiresMask}. */
    public MachinePart {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(bone, "bone");
        Objects.requireNonNull(shape, "shape");
    }
}
