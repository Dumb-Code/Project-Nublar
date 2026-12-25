package net.dumbcode.projectnublar.gametest.power;

import java.util.List;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.gametest.machine.DyedItemGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

/** The Advanced Generator recipe as loaded by the server. */
public final class AdvancedGeneratorRecipeGameTests {
    private AdvancedGeneratorRecipeGameTests() {
        throw new AssertionError();
    }

    /**
     * Checks that the full grid crafts one Advanced Generator and a missing gold ingot stops it.
     */
    public static void advancedGeneratorCraftsInAGrid(GameTestHelper helper) {
        var level = helper.getLevel();
        var recipes = level.recipeAccess();
        CraftingInput full = grid(new ItemStack(Items.GOLD_INGOT));
        var match = recipes.getRecipeFor(RecipeType.CRAFTING, full, level);
        var noMatch = Component.literal("No recipe matched the full Advanced Generator grid");
        var recipe = match.orElseThrow(() -> helper.assertionException(noMatch));
        ItemStack result = recipe.value().assemble(full);
        helper.assertValueEqual(
                result.getItem(), BlockInit.ADVANCED_GENERATOR.get().asItem(), "crafted item");
        helper.assertValueEqual(result.getCount(), 1, "Advanced Generator count");
        var core = AdvancedGeneratorFixtures.CORE;
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, core);
        player.setYRot(Direction.NORTH.toYRot());
        DyedItemGameTests.useItem(helper, player, core.below(), result);
        helper.assertValueEqual(
                helper.getBlockState(core).getValue(AdvancedGeneratorBlock.PARTS),
                31,
                "parts from the recipe");

        CraftingInput missingGold = grid(ItemStack.EMPTY);
        helper.assertTrue(
                recipes.getRecipeFor(RecipeType.CRAFTING, missingGold, level).isEmpty(),
                "A recipe matched without the middle gold ingot");
        helper.succeed();
    }

    private static CraftingInput grid(ItemStack topMiddle) {
        return CraftingInput.of(
                3,
                3,
                List.of(
                        new ItemStack(Items.GOLD_INGOT),
                        topMiddle,
                        new ItemStack(Items.GOLD_INGOT),
                        new ItemStack(BlockInit.BASIC_GENERATOR.get()),
                        new ItemStack(Items.REDSTONE_BLOCK),
                        new ItemStack(BlockInit.BASIC_GENERATOR.get()),
                        new ItemStack(Items.IRON_INGOT),
                        new ItemStack(Items.IRON_INGOT),
                        new ItemStack(Items.IRON_INGOT)));
    }
}
