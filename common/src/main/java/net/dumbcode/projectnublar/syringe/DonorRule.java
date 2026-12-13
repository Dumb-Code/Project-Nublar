package net.dumbcode.projectnublar.syringe;

import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

/** The gene data row used by a sample on either side of the game. */
public final class DonorRule {
    private DonorRule() {
        throw new AssertionError();
    }

    /** Returns whether the currently loaded or synced table has a row for this donor. */
    public static boolean isDonor(EntityType<?> type) {
        return GeneTable.current().of(donorType(type)) != null;
    }

    /** Returns the sample species, counting a trader llama as a llama. */
    public static EntityType<?> donorType(EntityType<?> type) {
        return type == EntityTypes.TRADER_LLAMA ? EntityTypes.LLAMA : type;
    }
}
