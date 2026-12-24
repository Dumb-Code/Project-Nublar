package net.dumbcode.projectnublar.datagen;

import dev.architectury.registry.registries.DeferredSupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.loot.functions.AmberItemFunction;
import net.dumbcode.projectnublar.api.loot.functions.FossilItemFunction;
import net.dumbcode.projectnublar.block.AmberOreBlock;
import net.dumbcode.projectnublar.block.FossilBlock;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.CopyBlockState;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.Set;
import java.util.stream.Stream;

/**
 * The block loot tables: fossil and amber blocks drop their item with its data, and Fortune adds
 * extra fossils by vanilla's ore formula; the fence posts, feeder, generators and the Power
 * Cables drop themselves. A framework machine, such as the Sequencer, has no loot table:
 * its blocks drop its slots and its part items in code.
 */
public class ModBlockLootTables extends BlockLootSubProvider {
    protected ModBlockLootTables(HolderLookup.Provider registries) {
        super(Set.of(BlockInit.LARGE_GENERATOR.get().asItem()),
                FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {

        Stream.of(
                        BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST,
                        BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST,
                BlockInit.CARNIVORE_FEEDER_ONE,
                BlockInit.CREATIVE_GENERATOR,
                BlockInit.POWER_CONDUIT,
                BlockInit.GOLD_POWER_CONDUIT
                )
                .map(DeferredSupplier::get)
                .forEach(this::dropSelf);
        generatorDrops(BlockInit.BASIC_GENERATOR.get());
        generatorDrops(BlockInit.LARGE_GENERATOR.get());
        FossilBlocks.amberOres().forEach(this::amberDrops);
        FossilBlocks.fossilOres().forEach(this::fossilDrops);
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return this.getBlockStream().filter(this::shouldGenerateLoot).toList();
    }


    protected Stream<Block> getBlockStream() {
        return BuiltInRegistries.BLOCK.stream().filter(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(Constants.MODID));
    }

    private void generatorDrops(Block block) {
        // The single-item pool checks explosion resistance. The fuel drops from the container.
        add(block, createSingleItemTable(block).apply(
                CopyComponentsFunction.copyComponentsFromBlockEntity(LootContextParams.BLOCK_ENTITY)
                        .include(DataComponents.CUSTOM_NAME)
                        .include(DataComponentInit.BODY_DYE.get())));
    }

    private void fossilDrops(FossilBlock block) {
        // The bonus comes after the fossil function, which makes a new one-item stack, so the
        // extra fossils copy that one fossil's data and Fortune tier-up roll.
        var fortune = registries.lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.FORTUNE);
        var fossil = LootItem.lootTableItem(ItemInit.FOSSIL_ITEM.get())
                .apply(FossilItemFunction.fossilItem())
                .apply(ApplyBonusCount.addOreBonusCount(fortune));
        add(block, createSilkTouchDispatchTable(block, applyExplosionCondition(block, fossil))
                .apply(CopyBlockState.copyState(block).copy(block.piece()).copy(FossilBlock.QUALITY)
                        .copy(FossilBlock.BIOME_GROUP).when(hasSilkTouch())));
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
