package net.dumbcode.projectnublar.block.entity;

import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.item.AmberItem;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** An input kind and the unfiltered DNA it supplies to a Processor. */
public interface ProcessorInput {
    /** A fossil preserves its species, variant and biome on its identified sample. */
    ProcessorInput FOSSIL =
            new ProcessorInput() {
                @Override
                public boolean matches(ItemStack stack) {
                    return stack.is(ItemInit.FOSSIL_ITEM.get());
                }

                @Override
                public DNAData extract(ItemStack stack, RandomSource random) {
                    return fossilSample(stack);
                }
            };

    /** Amber always matches its slot, but an empty fossil table holds the run at NO_INPUT. */
    ProcessorInput AMBER =
            new ProcessorInput() {
                @Override
                public boolean matches(ItemStack stack) {
                    return stack.is(ItemInit.AMBER_ITEM.get());
                }

                @Override
                public boolean canExtract() {
                    return AmberItem.hasSpecies();
                }

                @Override
                public @Nullable DNAData extract(ItemStack stack, RandomSource random) {
                    return AmberItem.rollSample(stack, random, NublarConfig.amberMaxYieldPercent());
                }
            };

    /** Returns the input kind accepted by the slot, or null for any other item. */
    static @Nullable ProcessorInput matching(ItemStack stack) {
        if (FOSSIL.matches(stack)) {
            return FOSSIL;
        }
        return AMBER.matches(stack) ? AMBER : null;
    }

    /** Creates a fossil's deterministic sample, also when checking output room at load time. */
    static DNAData fossilSample(ItemStack stack) {
        DNAData fossil = DNAData.fromStack(stack);
        DNAData tube = new DNAData();
        tube.setEntityType(fossil.getEntityType());
        tube.setVariant(fossil.getVariant());
        tube.setBiomeGroup(fossil.getBiomeGroup());
        tube.setBiome(fossil.getBiome());
        tube.setSource(DnaSource.FOSSIL);
        tube.setDnaPercentage(fossil.getDnaPercentage());
        return tube;
    }

    /** Returns whether this input kind accepts the stack. */
    boolean matches(ItemStack stack);

    /** Returns whether a matching stack can currently supply a sample. */
    default boolean canExtract() {
        return true;
    }

    /** Creates the unfiltered sample, or returns null if the species table is unavailable. */
    @Nullable
    DNAData extract(ItemStack stack, RandomSource random);
}
