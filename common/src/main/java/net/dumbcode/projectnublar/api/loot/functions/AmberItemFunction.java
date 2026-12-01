package net.dumbcode.projectnublar.api.loot.functions;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.fossil.AmberOrigin;
import net.dumbcode.projectnublar.block.AmberOreBlock;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Copies the mined amber ore's origin to the amber loot entry. */
public final class AmberItemFunction extends LootItemConditionalFunction {
    public static final MapCodec<AmberItemFunction> MAP_CODEC =
            RecordCodecBuilder.mapCodec(i -> commonFields(i).apply(i, AmberItemFunction::new));

    private static final Set<Identifier> warnedBlocks = ConcurrentHashMap.newKeySet();

    private AmberItemFunction(List<LootItemCondition> conditions) {
        super(conditions);
    }

    /** Builds the origin function for an amber ore loot table. */
    public static Builder<?> amberItem() {
        return simpleBuilder(AmberItemFunction::new);
    }

    @Override
    public Set<ContextKey<?>> getReferencedContextParams() {
        return Set.of(LootContextParams.BLOCK_STATE);
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        var state = context.getParameter(LootContextParams.BLOCK_STATE);
        if (!state.hasProperty(AmberOreBlock.DEPTH_BAND)
                || !state.hasProperty(AmberOreBlock.BIOME_GROUP)) {
            var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            warnMissingOrigin(id, block -> Constants.LOG.warn(
                    "Skipping amber origin for {} (missing depth_band or biome_group)", block));
            return stack;
        }
        stack.set(DataComponentInit.AMBER_ORIGIN.get(), new AmberOrigin(
                state.getValue(AmberOreBlock.DEPTH_BAND),
                state.getValue(AmberOreBlock.BIOME_GROUP)));
        return stack;
    }

    static void warnMissingOrigin(Identifier block, Consumer<Identifier> warn) {
        if (warnedBlocks.add(block)) {
            warn.accept(block);
        }
    }

    @Override
    public MapCodec<AmberItemFunction> codec() {
        return MAP_CODEC;
    }
}
