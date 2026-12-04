package net.dumbcode.projectnublar.block.entity;

import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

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

    /** Creates a fossil's deterministic sample, also when checking output room at load time. */
    static DNAData fossilSample(ItemStack stack) {
        DNAData fossil = DNAData.fromStack(stack);
        DNAData tube = new DNAData();
        tube.setEntityType(fossil.getEntityType());
        tube.setVariant(fossil.getVariant());
        tube.setBiomeGroup(fossil.getBiomeGroup());
        tube.setSource(DnaSource.FOSSIL);
        tube.setDnaPercentage(fossil.getDnaPercentage());
        return tube;
    }

    /** Returns whether this input kind accepts the stack. */
    boolean matches(ItemStack stack);

    /** Creates the sample from a matching stack, before the filter boost. */
    DNAData extract(ItemStack stack, RandomSource random);
}
