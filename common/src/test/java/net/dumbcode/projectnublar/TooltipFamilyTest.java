package net.dumbcode.projectnublar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The set B palette, item assignments and visible name colours (D592). */
final class TooltipFamilyTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        // The game binds the stick's default components during data loading.
        for (var defaults :
                BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(
                        VanillaRegistries.createLookup())) {
            defaults.apply();
        }
    }

    @Test
    void theNameColoursAreSetB() {
        assertEquals(8, TooltipFamily.values().length);
        checkFamily(TooltipFamily.FOSSILS, "fossils", 0xBF_A2_7A);
        checkFamily(TooltipFamily.AMBER, "amber", 0xFF_96_3A);
        checkFamily(TooltipFamily.DNA, "dna", 0x4C_D9_8E);
        checkFamily(TooltipFamily.SYRINGES, "syringes", 0xF0_5A_3C);
        checkFamily(TooltipFamily.EGGS, "eggs", 0xA9_D3_8A);
        checkFamily(TooltipFamily.MACHINES, "machines", 0x8C_9D_B5);
        checkFamily(TooltipFamily.UPGRADES, "upgrades", 0xE0_50_7C);
        checkFamily(TooltipFamily.POWER, "power", 0x4F_86_FF);
    }

    private static void checkFamily(TooltipFamily family, String id, int rgb) {
        assertEquals(id, family.id());
        assertEquals(Constants.modLoc(id), family.styleId());
        assertEquals(rgb, family.nameColour().getValue(), id);
        assertSame(family, TooltipFamily.ofStack(stick(family)));
    }

    @Test
    void noNameColourIsAVanillaRarityColour() {
        var rarities = Set.of(0xFF_FF_FF, 0xFF_FF_55, 0x55_FF_FF, 0xFF_55_FF);
        for (TooltipFamily family : TooltipFamily.values()) {
            assertFalse(rarities.contains(family.nameColour().getValue()), family.id());
        }
    }

    @Test
    void everyListedItemIdHasItsFamily() {
        checkItems(TooltipFamily.FOSSILS, "fossil", "fossil_pouch", "stone_velociraptor_fossil");
        checkItems(TooltipFamily.AMBER, "amber", "deepslate_amber_ore");
        checkItems(TooltipFamily.DNA, "test_tube");
        checkItems(TooltipFamily.SYRINGES, "syringe");
        checkItems(
                TooltipFamily.EGGS, "cracked_artificial_egg", "unincubated_egg", "incubated_egg");
        checkItems(TooltipFamily.MACHINES, "carnivore_feeder_one", "leveling_sensor", "dev_stick");
        checkUpgrades();
        checkItems(
                TooltipFamily.POWER,
                "basic_generator",
                "advanced_generator",
                "advanced_generator_chassis",
                "advanced_generator_housing",
                "advanced_generator_power_rack",
                "advanced_generator_breaker_unit",
                "advanced_generator_control_console",
                "creative_generator",
                "power_cable",
                "gold_power_cable",
                "low_security_electric_fence_post",
                "high_security_electric_fence_post",
                "electric_fence",
                "wire_spool");
    }

    private static void checkUpgrades() {
        checkItems(
                TooltipFamily.UPGRADES,
                "iron_filter",
                "gold_filter",
                "diamond_filter",
                "dev_filter",
                "iron_tank_upgrade",
                "gold_tank_upgrade",
                "diamond_tank_upgrade",
                "netherite_tank_upgrade",
                "iron_computer_chip",
                "gold_computer_chip",
                "diamond_computer_chip",
                "dev_computer_chip",
                "hard_drive",
                "ssd",
                "dev_ssd",
                "small_container_upgrade",
                "large_container_upgrade",
                "warm_bulb",
                "warmer_bulb",
                "hot_bulb",
                "dev_bulb");
    }

    private static void checkItems(TooltipFamily expected, String... paths) {
        for (String path : paths) {
            assertSame(expected, TooltipFamily.ofItemId(path).orElse(null), path);
        }
    }

    @Test
    void anUnknownIdHasNoFamily() {
        assertTrue(TooltipFamily.ofItemId("unknown").isEmpty());
        assertTrue(TooltipFamily.ofItemId("unknown_filter").isEmpty());
    }

    @Test
    void eachIncubatorUpgradeShowsItsOneWhiteLine() {
        checkEffectLine("warm_bulb", "tooltip.projectnublar.warm_bulb");
        checkEffectLine("warmer_bulb", "tooltip.projectnublar.warmer_bulb");
        checkEffectLine("hot_bulb", "tooltip.projectnublar.hot_bulb");
        checkEffectLine("small_container_upgrade", "tooltip.projectnublar.small_container_upgrade");
        checkEffectLine("large_container_upgrade", "tooltip.projectnublar.large_container_upgrade");
    }

    private static void checkEffectLine(String path, String key) {
        ItemStack stack = stick(TooltipFamily.UPGRADES);
        stack.set(DataComponents.LORE, TooltipFamily.effectLineOfItemId(path).orElseThrow());
        List<Component> lines =
                stack.getTooltipLines(Item.TooltipContext.EMPTY, null, TooltipFlag.NORMAL);
        assertEquals(2, lines.size(), path);
        Component line = lines.getLast();
        assertEquals(Component.translatable(key).getContents(), line.getContents());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.WHITE), visibleColour(line));
        assertFalse(line.getStyle().isItalic(), path);
    }

    @Test
    void theOtherUpgradesHaveNoEffectLine() {
        for (String path :
                List.of(
                        "iron_computer_chip",
                        "gold_computer_chip",
                        "diamond_computer_chip",
                        "dev_computer_chip",
                        "iron_tank_upgrade",
                        "gold_tank_upgrade",
                        "diamond_tank_upgrade",
                        "netherite_tank_upgrade",
                        "leveling_sensor",
                        "dev_bulb")) {
            assertTrue(TooltipFamily.effectLineOfItemId(path).isEmpty(), path);
        }
    }

    @Test
    void aPlainNameTakesTheFamilyColourAndKeepsItsText() {
        for (TooltipFamily family : TooltipFamily.values()) {
            ItemStack stack = stick(family);
            Component name = stack.getStyledHoverName();
            Component coloured = TooltipFamily.colourName(stack, name);
            assertEquals(stack.getHoverName().getString(), coloured.getString());
            assertEquals(family.nameColour(), coloured.getStyle().getColor());
            assertEquals(family.nameColour(), visibleColour(coloured));
        }
    }

    @Test
    void aNameWithItsOwnColourKeepsIt() {
        ItemStack stack = stick(TooltipFamily.FOSSILS);
        for (ChatFormatting quality :
                List.of(
                        ChatFormatting.GREEN,
                        ChatFormatting.GRAY,
                        ChatFormatting.WHITE,
                        ChatFormatting.DARK_PURPLE)) {
            stack.set(DataComponents.ITEM_NAME, Component.literal("Skull").withStyle(quality));
            Component coloured = TooltipFamily.colourName(stack, stack.getStyledHoverName());
            assertEquals(TooltipFamily.FOSSILS.nameColour(), coloured.getStyle().getColor());
            assertEquals(TextColor.fromLegacyFormat(quality), visibleColour(coloured));
        }
    }

    @Test
    void aRenamedItemKeepsItsItalics() {
        ItemStack stack = stick(TooltipFamily.AMBER);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("My amber"));
        Component coloured = TooltipFamily.colourName(stack, stack.getStyledHoverName());
        assertEquals("My amber", coloured.getString());
        assertTrue(coloured.getStyle().isItalic());
        assertEquals(TooltipFamily.AMBER.nameColour(), visibleColour(coloured));
    }

    @Test
    void theLinesUnderTheNameStay() {
        ItemStack stack = stick(TooltipFamily.SYRINGES);
        Component detail = Component.literal("100% Cow DNA").withStyle(ChatFormatting.GRAY);
        Component extra = Component.literal("Extra");
        var lines = new ArrayList<>(List.of(stack.getStyledHoverName(), detail, extra));
        TooltipFamily.colourTooltip(stack, lines, Item.TooltipContext.EMPTY, TooltipFlag.NORMAL);
        assertEquals(TooltipFamily.SYRINGES.nameColour(), visibleColour(lines.getFirst()));
        assertEquals(
                List.of(
                        Component.literal("100% Cow DNA").withStyle(ChatFormatting.GRAY),
                        Component.literal("Extra")),
                lines.subList(1, lines.size()));
        TooltipFamily.colourTooltip(
                stack, List.of(), Item.TooltipContext.EMPTY, TooltipFlag.NORMAL);
    }

    @Test
    void aStackWithNoFamilyKeepsItsName() {
        var stick = new ItemStack(Items.STICK);
        Component name = stick.getStyledHoverName();
        assertNull(TooltipFamily.ofStack(stick));
        assertSame(name, TooltipFamily.colourName(stick, name));
        TooltipFamily.colourTooltip(
                stick, List.of(name), Item.TooltipContext.EMPTY, TooltipFlag.NORMAL);
        stick.set(DataComponents.TOOLTIP_STYLE, Identifier.withDefaultNamespace("fossils"));
        assertNull(TooltipFamily.ofStack(stick));
        assertSame(name, TooltipFamily.colourName(stick, name));
    }

    @Test
    void theHotbarNameTakesTheFamilyColour() {
        for (TooltipFamily family : TooltipFamily.values()) {
            ItemStack stack = stick(family);
            Component name = hotbarName(stack);
            Component coloured = TooltipFamily.colourName(stack, name);
            assertEquals(name.getString(), coloured.getString());
            assertEquals(family.nameColour(), visibleColour(coloured));
        }
    }

    @Test
    void theHotbarNameOfAnIdentifiedFossilKeepsItsQualityColour() {
        ItemStack stack = stick(TooltipFamily.FOSSILS);
        for (Quality quality : Quality.values()) {
            stack.set(
                    DataComponents.ITEM_NAME,
                    Component.literal("Skull").withStyle(quality.getColor()));
            Component coloured = TooltipFamily.colourName(stack, hotbarName(stack));
            assertEquals(TooltipFamily.FOSSILS.nameColour(), coloured.getStyle().getColor());
            assertEquals(TextColor.fromLegacyFormat(quality.getColor()), visibleColour(coloured));
        }
    }

    @Test
    void aVanillaHotbarNameStays() {
        var stack = new ItemStack(Items.STICK);
        Component name = hotbarName(stack);
        assertSame(name, TooltipFamily.colourName(stack, name));
    }

    private static Component hotbarName(ItemStack stack) {
        return Component.empty().append(stack.getHoverName()).withStyle(stack.getRarity().color());
    }

    private static ItemStack stick(TooltipFamily family) {
        var stack = new ItemStack(Items.STICK);
        stack.set(DataComponents.TOOLTIP_STYLE, family.styleId());
        return stack;
    }

    private static TextColor visibleColour(Component name) {
        return name.toFlatList().getFirst().getStyle().getColor();
    }
}
