package net.dumbcode.projectnublar.datagen;

import java.util.function.BiConsumer;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

/**
 * The harvest tables of a carcass: {@code carcass/<species>/harvest} gives raw meat and {@code
 * carcass/<species>/harvest_cooked} gives cooked meat.
 *
 * <p>The loot context of a harvest has the tool. Each table adds one piece per Looting level of the
 * tool, and a data pack can add rules for other tools.
 */
final class ModCarcassLootTables implements LootTableSubProvider {
    private static final float MIN_MEAT = 1;
    private static final float MAX_MEAT = 2;
    // Each Looting level always adds its piece.
    private static final float LOOTING_CHANCE = 1.0F;
    private static final int EXTRA_ROUNDS = 0;

    private final Holder<Enchantment> looting;

    /**
     * Creates the provider in the form that {@code LootTableProvider.SubProviderEntry} calls.
     *
     * @param registries the data generation's registries, which hold the Looting enchantment
     */
    ModCarcassLootTables(HolderLookup.Provider registries) {
        looting = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING);
    }

    @Override
    public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
        for (ItemInit.Meat meat : ItemInit.MEATS) {
            output.accept(key(meat.species(), "harvest"), meatTable(meat.raw().get()));
            output.accept(key(meat.species(), "harvest_cooked"), meatTable(meat.cooked().get()));
        }
    }

    private static ResourceKey<LootTable> key(Identifier species, String table) {
        return ResourceKey.create(
                Registries.LOOT_TABLE, species.withPath(path -> "carcass/" + path + "/" + table));
    }

    private LootTable.Builder meatTable(Item meat) {
        var count = SetItemCountFunction.setCount(UniformGenerator.between(MIN_MEAT, MAX_MEAT));
        var lootingBonus =
                ApplyBonusCount.addBonusBinomialDistributionCount(
                        looting, LOOTING_CHANCE, EXTRA_ROUNDS);
        // The bonus comes after the count, which would replace it.
        var pieces = LootItem.lootTableItem(meat).apply(count).apply(lootingBonus);
        return LootTable.lootTable().withPool(LootPool.lootPool().add(pieces));
    }
}
