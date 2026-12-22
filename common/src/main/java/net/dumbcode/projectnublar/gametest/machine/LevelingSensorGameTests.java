package net.dumbcode.projectnublar.gametest.machine;

import java.util.Collections;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.machine.TieredUpgradeItem;
import net.dumbcode.projectnublar.machine.UpgradeKind;
import net.dumbcode.projectnublar.registry.CreativeTabInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The Leveling Sensor upgrade and the eggs available in creative mode. */
public final class LevelingSensorGameTests {
    private LevelingSensorGameTests() {
        throw new AssertionError("No instances");
    }

    /** Checks that the Leveling Sensor follows the three computer chips in the same tab. */
    public static void theLevelingSensorIsInTheCreativeMenuAfterTheChips(GameTestHelper helper) {
        List<Item> items = tabItems(helper, CreativeTabInit.MISC_TAB.get());
        List<Item> upgrades =
                List.of(
                        ItemInit.IRON_COMPUTER_CHIP.get(),
                        ItemInit.GOLD_COMPUTER_CHIP.get(),
                        ItemInit.DIAMOND_COMPUTER_CHIP.get(),
                        ItemInit.LEVELING_SENSOR.get());
        helper.assertTrue(
                Collections.indexOfSubList(items, upgrades) >= 0,
                "Expected the iron, gold and diamond chips followed by the Leveling Sensor");
        helper.succeed();
    }

    /** Checks the sensor's upgrade slot, tier, power cost and stack limit. */
    public static void theSensorIsAnUpgradeOfItsOwnKindAtTierOne(GameTestHelper helper) {
        if (!(ItemInit.LEVELING_SENSOR.get() instanceof TieredUpgradeItem sensor)) {
            helper.fail("The Leveling Sensor is not a tiered upgrade");
            return;
        }
        helper.assertValueEqual(sensor.kind(), UpgradeKind.LEVELING_SENSOR, "sensor kind");
        helper.assertValueEqual(sensor.tier(), 1, "sensor tier");
        helper.assertFalse(sensor.kind().raisesRunCost(), "The sensor raises the run cost");
        helper.assertValueEqual(
                sensor.kind().translationKey(),
                "upgrade_kind.projectnublar.leveling_sensor",
                "sensor kind name key");
        helper.assertValueEqual(sensor.getDefaultMaxStackSize(), 64, "sensor stack limit");
        helper.succeed();
    }

    /** Checks that the uncracked Artificial Egg has no item id. */
    public static void noItemIsNamedArtificialEgg(GameTestHelper helper) {
        helper.assertFalse(
                BuiltInRegistries.ITEM.containsKey(Constants.modLoc("artificial_egg")),
                "The item registry still contains projectnublar:artificial_egg");
        helper.succeed();
    }

    /** Checks the icon and the first item of the eggs tab. */
    public static void theCrackedArtificialEggIsInTheCreativeMenu(GameTestHelper helper) {
        CreativeModeTab tab = CreativeTabInit.EGG_TAB.get();
        List<Item> items = tabItems(helper, tab);
        helper.assertValueEqual(
                tab.getIconItem().getItem(), ItemInit.UNINCUBATED_EGG.get(), "egg tab icon");
        helper.assertFalse(items.isEmpty(), "The eggs tab is empty");
        helper.assertValueEqual(
                items.getFirst(), ItemInit.CRACKED_ARTIFICIAL_EGG.get(), "first egg");
        helper.succeed();
    }

    private static List<Item> tabItems(GameTestHelper helper, CreativeModeTab tab) {
        var level = helper.getLevel();
        tab.buildContents(
                new CreativeModeTab.ItemDisplayParameters(
                        level.enabledFeatures(), false, level.registryAccess()));
        return tab.getDisplayItems().stream().map(ItemStack::getItem).toList();
    }
}
