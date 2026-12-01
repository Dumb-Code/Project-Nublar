package net.dumbcode.projectnublar.api.loot.functions;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.api.fossil.AmberOrigin;
import net.dumbcode.projectnublar.block.AmberOreBlock;
import net.dumbcode.projectnublar.registry.DataComponentInit;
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
        stack.set(DataComponentInit.AMBER_ORIGIN.get(), new AmberOrigin(
                state.getValue(AmberOreBlock.DEPTH_BAND),
                state.getValue(AmberOreBlock.BIOME_GROUP)));
        return stack;
    }

    @Override
    public MapCodec<AmberItemFunction> codec() {
        return MAP_CODEC;
    }
}
