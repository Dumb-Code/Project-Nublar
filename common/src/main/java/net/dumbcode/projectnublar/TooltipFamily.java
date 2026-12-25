package net.dumbcode.projectnublar;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemLore;
import org.jetbrains.annotations.Nullable;

/** The set B tooltip sprites and name colour for each item family (D592). */
public enum TooltipFamily {
    FOSSILS("fossils", 0xBF_A2_7A),
    AMBER("amber", 0xFF_96_3A),
    DNA("dna", 0x4C_D9_8E),
    SYRINGES("syringes", 0xF0_5A_3C),
    EGGS("eggs", 0xA9_D3_8A),
    MACHINES("machines", 0x8C_9D_B5),
    UPGRADES("upgrades", 0xE0_50_7C),
    POWER("power", 0x4F_86_FF);

    private static final Map<Identifier, TooltipFamily> BY_STYLE =
            Arrays.stream(values())
                    .collect(
                            Collectors.toUnmodifiableMap(
                                    TooltipFamily::styleId, Function.identity()));

    private final Identifier styleId;
    private final TextColor nameColour;

    TooltipFamily(String id, int rgb) {
        styleId = Constants.modLoc(id);
        nameColour = TextColor.fromRgb(rgb);
    }

    /** Returns the shared stem of the frame and background sprite names. */
    public String id() {
        return styleId.getPath();
    }

    /** Returns the default value of the family's {@code minecraft:tooltip_style} component. */
    public Identifier styleId() {
        return styleId;
    }

    /** Returns the colour inherited by uncoloured parts of the item name. */
    public TextColor nameColour() {
        return nameColour;
    }

    /**
     * Looks up a mod item path at registration. The machine framework assigns its own parts and
     * assembled items directly to {@link #MACHINES}, and the vehicles their parts and the Wrench.
     */
    public static Optional<TooltipFamily> ofItemId(String path) {
        return switch (path) {
            case "fossil", "fossil_pouch" -> Optional.of(FOSSILS);
            case String ore when ore.endsWith("_fossil") -> Optional.of(FOSSILS);
            case "amber" -> Optional.of(AMBER);
            case String ore when ore.endsWith("_amber_ore") -> Optional.of(AMBER);
            case "test_tube" -> Optional.of(DNA);
            case "syringe" -> Optional.of(SYRINGES);
            case "cracked_artificial_egg", "unincubated_egg", "incubated_egg" -> Optional.of(EGGS);
            case "carnivore_feeder_one", "leveling_sensor", "dev_stick" -> Optional.of(MACHINES);
            case "iron_filter",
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
                    "dev_bulb" ->
                    Optional.of(UPGRADES);
            case "basic_generator",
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
                    "wire_spool" ->
                    Optional.of(POWER);
            default -> Optional.empty();
        };
    }

    /**
     * Looks up the line that says what an Incubator bulb or container does, for the item's default
     * {@code minecraft:lore} component. The numbers in the text are the config defaults.
     */
    public static Optional<ItemLore> effectLineOfItemId(String path) {
        return switch (path) {
            case "warm_bulb",
                    "warmer_bulb",
                    "hot_bulb",
                    "small_container_upgrade",
                    "large_container_upgrade" ->
                    Optional.of(new ItemLore(List.of(effectLine(path))));
            default -> Optional.empty();
        };
    }

    private static Component effectLine(String path) {
        // Vanilla draws lore in purple italics unless the line has its own style. The mod's other
        // item lines are plain white.
        return Component.translatable("tooltip." + Constants.MODID + "." + path)
                .withStyle(style -> style.withColor(ChatFormatting.WHITE).withItalic(false));
    }

    /** Returns the family of the stack's current tooltip style, or null for any other style. */
    public static @Nullable TooltipFamily ofStack(ItemStack stack) {
        Identifier style = stack.get(DataComponents.TOOLTIP_STYLE);
        return style == null ? null : BY_STYLE.get(style);
    }

    /**
     * Replaces the rarity colour on vanilla's outer name component, keeping explicit colours such
     * as fossil quality on the enclosed text. Returns the original name for stacks without a
     * family.
     */
    public static Component colourName(ItemStack stack, Component name) {
        TooltipFamily family = ofStack(stack);
        return family == null ? name : name.copy().withColor(family.nameColour);
    }

    /** Colours only the name line of a nonempty item tooltip on either loader. */
    public static void colourTooltip(
            ItemStack stack, List<Component> lines, Item.TooltipContext context, TooltipFlag flag) {
        if (lines.isEmpty()) {
            return;
        }
        Component name = lines.getFirst();
        Component coloured = colourName(stack, name);
        if (coloured != name) {
            lines.set(0, coloured);
        }
    }
}
