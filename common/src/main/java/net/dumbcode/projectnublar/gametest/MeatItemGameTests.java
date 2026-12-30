package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.registry.CreativeTabInit;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;

/** The raw and cooked meat of each dinosaur: cooking, food values, tags and the creative tab. */
public final class MeatItemGameTests {
    private static final List<String> SPECIES =
            List.of(
                    "brachiosaurus",
                    "dilophosaurus",
                    "gallimimus",
                    "parasaurolophus",
                    "triceratops",
                    "tyrannosaurus_rex",
                    "velociraptor");
    private static final TagKey<Item> RAW_MEAT = conventionTag("foods/raw_meat");
    private static final TagKey<Item> COOKED_MEAT = conventionTag("foods/cooked_meat");

    private MeatItemGameTests() {
        throw new AssertionError("No instances");
    }

    /** Checks the furnace, smoker and campfire recipe of each raw meat. */
    public static void rawMeatSmeltsToCookedMeatOfTheSameSpecies(GameTestHelper helper) {
        for (String species : SPECIES) {
            checkCooking(helper, RecipeType.SMELTING, species, 200);
            checkCooking(helper, RecipeType.SMOKING, species, 100);
            checkCooking(helper, RecipeType.CAMPFIRE_COOKING, species, 600);
        }
        helper.succeed();
    }

    /** Checks that raw meat has the food values of raw beef, and cooked meat those of steak. */
    public static void rawMeatFeedsThreeAndCookedMeatEight(GameTestHelper helper) {
        for (String species : SPECIES) {
            // The component holds nutrition x modifier x 2: 3 x 0.3 x 2 and 8 x 0.8 x 2.
            checkFood(helper, meat(helper, species + "_raw_meat"), 3, 1.8F);
            checkFood(helper, meat(helper, species + "_cooked_meat"), 8, 12.8F);
        }
        helper.succeed();
    }

    /** Checks the tags of each meat, and that the Misc tab holds each meat once. */
    public static void theMeatsAreInTheThreeTagsAndTheCreativeTab(GameTestHelper helper) {
        var tab = AllVariantTubeGameTests.contents(helper, CreativeTabInit.MISC_TAB.get());
        var wrong = new ArrayList<String>();
        for (String species : SPECIES) {
            for (boolean cooked : new boolean[] {false, true}) {
                ItemStack stack = meat(helper, species + (cooked ? "_cooked_meat" : "_raw_meat"));
                if (stack.is(RAW_MEAT) == cooked
                        || stack.is(COOKED_MEAT) != cooked
                        || !stack.is(ItemTags.MEAT)) {
                    wrong.add("tags of " + stack);
                }
                if (tab.stream().filter(shown -> shown.is(stack.getItem())).count() != 1) {
                    wrong.add("creative tab entry of " + stack);
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), "Wrong meats: " + wrong);
        helper.succeed();
    }

    private static <T extends AbstractCookingRecipe> void checkCooking(
            GameTestHelper helper, RecipeType<T> type, String species, int ticks) {
        var input = new SingleRecipeInput(meat(helper, species + "_raw_meat"));
        var level = helper.getLevel();
        var holder = level.recipeAccess().getRecipeFor(type, input, level).orElse(null);
        String name = species + " " + type;
        helper.assertTrue(holder != null, "No recipe: " + name);
        T recipe = holder.value();
        ItemStack result = recipe.assemble(input);
        helper.assertTrue(
                ItemStack.matches(result, meat(helper, species + "_cooked_meat")),
                "Wrong result of " + name + ": " + result);
        helper.assertValueEqual(recipe.cookingTime(), ticks, "ticks of " + name);
        helper.assertValueEqual(recipe.experience(), 0.35F, "experience of " + name);
    }

    private static void checkFood(
            GameTestHelper helper, ItemStack stack, int nutrition, float saturation) {
        var food = stack.get(DataComponents.FOOD);
        helper.assertTrue(
                food != null
                        && food.nutrition() == nutrition
                        && Math.abs(food.saturation() - saturation) < 1e-4F,
                "Wrong food values of " + stack + ": " + food);
        helper.assertTrue(stack.has(DataComponents.CONSUMABLE), stack + " cannot be eaten");
    }

    private static ItemStack meat(GameTestHelper helper, String path) {
        Identifier id = Constants.modLoc(path);
        helper.assertTrue(BuiltInRegistries.ITEM.containsKey(id), "No item " + id);
        return new ItemStack(BuiltInRegistries.ITEM.getValue(id));
    }

    private static TagKey<Item> conventionTag(String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
    }
}
