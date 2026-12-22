package net.dumbcode.projectnublar.item;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.FossilSet;
import net.dumbcode.projectnublar.api.fossil.FossilTable;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Rolls the remains that a carcass leaves when its meat is gone. */
public final class RemainsRoll {
    /** The chance of each bone of the species' fossil set. */
    public static final double BONE_CHANCE = 0.9;

    private RemainsRoll() {
        throw new AssertionError("No instances");
    }

    /**
     * Rolls the remains of one animal, one bone per stack.
     *
     * @param species the species entity id
     * @param growthFraction the animal's growth at its death, 0 to 1
     * @param minGrowth the growth that the animal must be above; 0 lets every animal leave remains
     * @param random the random source of the roll
     * @return an unmodifiable list; empty for an animal at or below the limit, for a species with
     *     no loaded fossil set, and for a species that {@link FossilTable} leaves out because it
     *     has no fossil depth or no fossil block pieces
     */
    public static List<ItemStack> roll(
            Identifier species, double growthFraction, double minGrowth, RandomSource random) {
        return rollBones(species, growthFraction, minGrowth, random).stream()
                .map(piece -> RemainsItem.freshBone(species, piece))
                .toList();
    }

    /** Rolls the pieces only, so a unit test needs no registered item. */
    static List<FossilPiece> rollBones(
            Identifier species, double growthFraction, double minGrowth, RandomSource random) {
        if (minGrowth > 0 && growthFraction <= minGrowth) {
            return List.of();
        }
        FossilSet set = loadedSet(species);
        if (set == null) {
            return List.of();
        }

        List<FossilPiece> bones = new ArrayList<>();
        for (FossilSet.Entry entry : set.pieces()) {
            FossilPiece piece = FossilPiece.byName(entry.piece());
            if (piece == null) {
                // A data pack can name a piece that the mod does not have.
                continue;
            }
            for (int i = 0; i < entry.quantityMax(); i++) {
                if (random.nextDouble() < BONE_CHANCE) {
                    bones.add(piece);
                }
            }
        }
        return List.copyOf(bones);
    }

    /** Reads the table that joins each species with its loaded set, as fossil generation does. */
    private static @Nullable FossilSet loadedSet(Identifier species) {
        for (FossilTable.Entry entry : FossilTable.current().species()) {
            if (entry.species().equals(species)) {
                return entry.set();
            }
        }
        return null;
    }
}
