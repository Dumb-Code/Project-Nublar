package net.dumbcode.projectnublar.item;

import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.DnaState;
import net.dumbcode.projectnublar.api.fossil.AmberOrigin;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.DepthBand;
import net.dumbcode.projectnublar.api.fossil.FossilTable;
import net.dumbcode.projectnublar.api.fossil.PigmentBiomes;
import net.dumbcode.projectnublar.api.fossil.SpeciesSelector;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jetbrains.annotations.Nullable;

/** Unidentified amber, optionally carrying the origin of its deposit. */
public final class AmberItem extends Item {
    /** Creates the registered amber item. */
    public AmberItem(Properties properties) {
        super(properties);
    }

    /** Creates one piece of amber with the supplied origin. */
    public static ItemStack create(DepthBand depthBand, BiomeGroup biomeGroup) {
        var stack = new ItemStack(ItemInit.AMBER_ITEM.get());
        stack.set(DataComponentInit.AMBER_ORIGIN.get(), new AmberOrigin(depthBand, biomeGroup));
        return stack;
    }

    /** Returns whether the current fossil table can supply a species for amber. */
    public static boolean hasSpecies() {
        return !FossilTable.current().species().isEmpty();
    }

    /**
     * Rolls an unidentified sample at extraction time, or returns null for an empty fossil table.
     * Amber without a deposit origin gives each species an equal chance.
     */
    public static @Nullable DNAData rollSample(ItemStack amber, RandomSource random,
                                               double maxYieldPercent) {
        FossilTable table = FossilTable.current();
        var species = table.species();
        if (species.isEmpty()) {
            return null;
        }
        AmberOrigin origin = amber.get(DataComponentInit.AMBER_ORIGIN.get());
        var sample = new DNAData();
        Identifier selected;
        if (origin == null) {
            selected = species.get(random.nextInt(species.size())).species();
        } else {
            selected = SpeciesSelector.rollAmber(origin.depthBand(), origin.biomeGroup(),
                    random.nextDouble(), table);
            sample.setBiomeGroup(origin.biomeGroup());
            sample.setBiome(origin.biome().orElse(null));
        }
        sample.setEntityType(BuiltInRegistries.ENTITY_TYPE.getValue(selected));
        sample.setDnaPercentage(rollYieldFraction(random, maxYieldPercent));
        sample.setState(DnaState.UNIDENTIFIED);
        sample.setSource(DnaSource.AMBER);
        return sample;
    }

    /** Rolls the unfiltered amber DNA fraction for the supplied maximum percentage. */
    public static double rollYieldFraction(RandomSource random, double maxYieldPercent) {
        return random.nextDouble() * maxYieldPercent / 100.0;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltips, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltips, flag);
        tooltips.accept(Component.translatable("tooltip.projectnublar.unknown_species"));
        AmberOrigin origin = stack.get(DataComponentInit.AMBER_ORIGIN.get());
        if (origin != null) {
            tooltips.accept(
                    PigmentBiomes.originLine(origin.biomeGroup(), origin.biome().orElse(null)));
        }
    }
}
