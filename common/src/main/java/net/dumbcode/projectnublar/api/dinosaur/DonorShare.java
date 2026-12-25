package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;

/**
 * How much DNA of one animal a clone has, as the rolls of a pigment look count it: the DNA of a
 * pink axolotl or of a black cat, but not that of a brown axolotl or of a tabby cat.
 */
public final class DonorShare {
    private DonorShare() {
        throw new AssertionError("No DonorShare instances");
    }

    /**
     * Returns how far a donor raises a chance: its share of the DNA ÷ the most share that one donor
     * can have, at most 1. The entries of one donor add up.
     *
     * @param genome the genome of the egg
     * @param donor the donor
     * @param gates the most share of one donor
     * @return 0 for a genome with none of this donor, up to 1
     * @throws NullPointerException if an argument is null
     */
    public static double factor(DinoData genome, Donor donor, EditGates gates) {
        Objects.requireNonNull(donor, "donor");
        double share = 0;
        for (Map.Entry<DinoData.EntityInfo, Double> entry :
                genome.getEntityPercentages().entrySet()) {
            DinoData.EntityInfo animal = entry.getKey();
            if (donor.is(animal) && CloneRoll.isDonor(genome, animal.type())) {
                share += entry.getValue();
            }
        }
        // A broken save can hold a share below 0 or one that is no number: it raises nothing.
        return share > 0 ? CloneRoll.shareFactor(share, gates) : 0;
    }

    /** An animal whose DNA raises the chance of one look. */
    public enum Donor {
        /** A rabbit with any coat. */
        RABBIT(EntityTypes.RABBIT, null),
        /** The pink axolotl. */
        AXOLOTL(EntityTypes.AXOLOTL, "lucy"),
        /** The all-black cat. */
        BLACK_CAT(EntityTypes.CAT, "minecraft:all_black"),
        /** The blue parrot. */
        BLUE_PARROT(EntityTypes.PARROT, "blue"),
        /** A horse with any coat. */
        HORSE(EntityTypes.HORSE, null),
        /** The calico cat. */
        CALICO_CAT(EntityTypes.CAT, "minecraft:calico");

        private final EntityType<?> type;

        /** The whole saved id ({@link AnimalVariants}), so a data pack's cat is another one. */
        private final @Nullable String variant;

        Donor(EntityType<?> type, @Nullable String variant) {
            this.type = type;
            this.variant = variant;
        }

        private boolean is(DinoData.EntityInfo animal) {
            return animal.type() == type && (variant == null || variant.equals(animal.variant()));
        }
    }
}
