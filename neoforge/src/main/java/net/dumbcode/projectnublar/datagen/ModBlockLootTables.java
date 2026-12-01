package net.dumbcode.projectnublar.datagen;

import dev.architectury.registry.registries.DeferredSupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.loot.functions.AmberItemFunction;
import net.dumbcode.projectnublar.api.loot.functions.FossilItemFunction;
import net.dumbcode.projectnublar.block.AmberOreBlock;
import net.dumbcode.projectnublar.block.FossilBlock;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyBlockState;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.Set;
import java.util.stream.Stream;

/**
 * The block loot tables: fossil and amber blocks drop their item with its data; the machines,
 * fence posts, feeder and generators drop themselves.
 */
public class ModBlockLootTables extends BlockLootSubProvider {
    protected ModBlockLootTables(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {

        this.getBlockStream().filter(this::shouldDropSelf).filter(b -> b instanceof FossilBlock).map(b -> (FossilBlock) b).forEach(this::fossilDrops);
        Stream.of(
                        BlockInit.PROCESSOR,
                        BlockInit.SEQUENCER,
                        BlockInit.EGG_PRINTER,
                        BlockInit.INCUBATOR,
                        BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST,
                        BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST,
                BlockInit.CARNIVORE_FEEDER_ONE,
                BlockInit.COAL_GENERATOR,
                BlockInit.CREATIVE_GENERATOR
                )
                .map(DeferredSupplier::get)
                .forEach(this::dropSelf);
        FossilBlocks.amberOres().forEach(this::amberDrops);
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return this.getBlockStream().filter(this::shouldGenerateLoot).toList();
    }


    protected Stream<Block> getBlockStream() {
        return BuiltInRegistries.BLOCK.stream().filter(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(Constants.MODID));
    }

    protected boolean shouldDropSelf(Block block) {
        return shouldGenerateLoot(block);
    }

    protected void fossilDrops(FossilBlock block) {
        ItemLike pItem = block.asItem();
        this.add(block, LootTable.lootTable().withPool(
                this.applyExplosionCondition(pItem, LootPool.lootPool()
                        .apply(FossilItemFunction.fossilItem())
                        .setRolls(ConstantValue.exactly(1.0F)).add(LootItem.lootTableItem(pItem)))));
    }
    protected boolean shouldGenerateLoot(Block block) {
        return block.asItem() != Items.AIR;
    }

    private void amberDrops(Block block) {
        var amber = LootItem.lootTableItem(ItemInit.AMBER_ITEM.get())
                .apply(AmberItemFunction.amberItem());
        add(block, createSilkTouchDispatchTable(block, applyExplosionCondition(block, amber))
                .apply(CopyBlockState.copyState(block).copy(AmberOreBlock.DEPTH_BAND)
                        .copy(AmberOreBlock.BIOME_GROUP).when(hasSilkTouch())));
    }

}
