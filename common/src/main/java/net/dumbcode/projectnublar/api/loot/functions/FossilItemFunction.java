package net.dumbcode.projectnublar.api.loot.functions;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.api.fossil.FortuneTierUp;
import net.dumbcode.projectnublar.api.fossil.PigmentBiomes;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.FossilBlock;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.item.FossilItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * Produces one fossil from the mined ore, applying Fortune to its quality. A fossil from a biome
 * that favours a pigment condition remembers the biome ({@link PigmentBiomes#storedAt}).
 */
public final class FossilItemFunction extends LootItemConditionalFunction {
    public static final MapCodec<FossilItemFunction> MAP_CODEC =
            RecordCodecBuilder.mapCodec(i -> commonFields(i).apply(i, FossilItemFunction::new));

    private FossilItemFunction(List<LootItemCondition> conditions) {
        super(conditions);
    }

    /** Builds the fossil data function for an ore loot table. */
    public static Builder<?> fossilItem() {
        return simpleBuilder(FossilItemFunction::new);
    }

    @Override
    public Set<ContextKey<?>> getReferencedContextParams() {
        return Set.of(LootContextParams.BLOCK_STATE, LootContextParams.ORIGIN,
                LootContextParams.TOOL);
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        var state = context.getParameter(LootContextParams.BLOCK_STATE);
        if (!(state.getBlock() instanceof FossilBlock block)) {
            return stack;
        }
        var tool = context.getOptionalParameter(LootContextParams.TOOL);
        int fortune = tool == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(
                context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                        .getOrThrow(Enchantments.FORTUNE), tool);
        Quality quality = FortuneTierUp.apply(state.getValue(FossilBlock.QUALITY), fortune,
                NublarConfig.fortuneTierUpChancePerLevel(), context.getRandom().nextDouble());
        var group = state.getValue(FossilBlock.BIOME_GROUP);
        var biome = PigmentBiomes.storedAt(context.getLevel(),
                context.getOptionalParameter(LootContextParams.ORIGIN), group);
        return FossilItem.create(block.species(), state.getValue(block.piece()), quality, group,
                biome);
    }

    @Override
    public MapCodec<FossilItemFunction> codec() {
        return MAP_CODEC;
    }
}
