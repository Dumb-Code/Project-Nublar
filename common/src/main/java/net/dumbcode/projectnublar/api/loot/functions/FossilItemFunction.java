package net.dumbcode.projectnublar.api.loot.functions;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.block.FossilBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Copies the mined ore's species, piece and quality to the fossil loot entry. */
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
        return Set.of(LootContextParams.BLOCK_STATE);
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        var state = context.getParameter(LootContextParams.BLOCK_STATE);
        if (state.getBlock() instanceof FossilBlock block) {
            DNAData data = new DNAData();
            data.setEntityType(BuiltInRegistries.ENTITY_TYPE.getValue(block.species()));
            data.setFossilPiece(state.getValue(block.PIECE));
            data.setQuality(state.getValue(FossilBlock.QUALITY));
            data.saveTo(stack);
        }
        return stack;
    }

    @Override
    public MapCodec<FossilItemFunction> codec() {
        return MAP_CODEC;
    }
}
