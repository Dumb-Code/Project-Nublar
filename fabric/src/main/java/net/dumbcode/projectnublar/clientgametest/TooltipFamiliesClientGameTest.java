package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import org.jetbrains.annotations.Nullable;

/**
 * F1.4c P4 (D592). A survival player holds one item of each of the eight tooltip families in the
 * inventory, opens the inventory with its key and points the mouse at each item, then at an
 * identified Common Tyrannosaurus skull fossil and at a vanilla stick.
 *
 * <p>Code checks, per family item: the stack's {@code minecraft:tooltip_style} is the family's
 * style id; both sprites of the style ({@code tooltip/<id>_frame} and {@code
 * tooltip/<id>_background}) are in the GUI atlas and are not the missing texture; the first tooltip
 * line's text takes the family's name colour of set B (the colours are written in this test, not
 * read from the code under test); the screen draws the item's name at the mouse with the family's
 * frame and background sprites, and not with vanilla's. The identified fossil: its style is {@code
 * projectnublar:fossils}, the first glyph of its name keeps the quality's green, and no glyph of
 * the lines under the name takes the Fossils colour. A fossil with no data: its name has the
 * Fossils colour. Every item of the mod's creative tabs carries the style of one of the eight
 * families. A vanilla stick has no style, a name with no colour of its own (white), and the screen
 * draws vanilla's tooltip frame.
 *
 * <p>Pictures, each the survival inventory over the flat daytime world with one tooltip beside the
 * mouse. The frame, the background and the name line take the family colour, as in its cell of the
 * set B mock-up ({@code docs/mockups/2026-12-12-tooltip-families-set-b.png}); grey lines under the
 * name stay grey:
 *
 * <ul>
 *   <li>{@code f14c_p04_fossils.png}: "Fossil Pouch", a tan name in a tan frame on a dark brown
 *       background.
 *   <li>{@code f14c_p04_amber.png}: "Amber", an orange name in an orange frame.
 *   <li>{@code f14c_p04_dna.png}: the Velociraptor test tube, a green name in a green frame, its
 *       grey DNA lines under it.
 *   <li>{@code f14c_p04_syringes.png}: "DNA Filled Syringe", a red-orange name in a red-orange
 *       frame, with the grey line "NN% Cow DNA" under it.
 *   <li>{@code f14c_p04_eggs.png}: "Cracked Artificial Egg", a pale green name in a pale green
 *       frame.
 *   <li>{@code f14c_p04_machines.png}: "Fossil Processor Tanks", a blue-grey name in a blue-grey
 *       frame.
 *   <li>{@code f14c_p04_upgrades.png}: "Diamond Filter", a pink name in a pink frame.
 *   <li>{@code f14c_p04_power.png}: "Wire Spool", a blue name in a blue frame.
 *   <li>{@code f14c_p04_identified_fossil.png}: the fossil's name in the quality's green, inside
 *       the tan Fossils frame and dark brown background, with its grey lines under it.
 *   <li>{@code f14c_p04_stick.png}: "Stick" in white, in vanilla's violet frame on the dark
 *       background.
 * </ul>
 */
public final class TooltipFamiliesClientGameTest implements FabricClientGameTest {
    private static final Identifier VANILLA_FRAME =
            Identifier.withDefaultNamespace("tooltip/frame");
    private static final int GREEN = 0x55_FF_55;
    private static final int WHITE = 0xFF_FF_FF;
    private static final int TOOLTIP_TICKS = 5;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            PlayerInput input = new PlayerInput(context, world);
            input.gameMode(GameType.SURVIVAL);
            List<Family> families = families();
            Map<Integer, ItemStack> stacks = new HashMap<>();
            for (int index = 0; index < families.size(); index++) {
                stacks.put(index, families.get(index).stack());
            }
            ItemStack identified =
                    FossilItem.create(
                            EntityInit.TYRANNOSAURUS_REX.getId(),
                            FossilPiece.TYRANNOSAURUS_SKULL,
                            Quality.COMMON,
                            // A mined fossil always has the biome group of its ore.
                            BiomeGroup.DESERT);
            int fossilSlot = families.size();
            int stickSlot = fossilSlot + 1;
            stacks.put(fossilSlot, identified);
            stacks.put(stickSlot, new ItemStack(Items.STICK));
            input.give(stacks);
            context.runOnClient(TooltipFamiliesClientGameTest::checkCreativeTabs);
            context.runOnClient(TooltipFamiliesClientGameTest::checkPlainFossil);

            input.openInventory();
            for (int index = 0; index < families.size(); index++) {
                Family family = families.get(index);
                int slot = index;
                context.runOnClient(client ->
                        checkStack(client, client.player.getInventory().getItem(slot), family));
                show(input, slot, family.styleId(), "f14c_p04_" + family.id());
            }
            context.runOnClient(client ->
                    checkIdentifiedFossil(
                            client, client.player.getInventory().getItem(fossilSlot)));
            show(input, fossilSlot, Constants.modLoc("fossils"), "f14c_p04_identified_fossil");
            context.runOnClient(
                    client -> checkStick(client, client.player.getInventory().getItem(stickSlot)));
            show(input, stickSlot, null, "f14c_p04_stick");
            input.closeScreen();
        }
    }

    /** One item of each family, with the name colour of set B (D592). */
    private static List<Family> families() {
        return List.of(
                new Family("fossils", 0xBF_A2_7A, new ItemStack(ItemInit.FOSSIL_POUCH.get())),
                new Family("amber", 0xFF_96_3A, new ItemStack(ItemInit.AMBER_ITEM.get())),
                new Family("dna", 0x4C_D9_8E, velociraptorTube()),
                new Family("syringes", 0xF0_5A_3C, cowSyringe()),
                new Family(
                        "eggs", 0xA9_D3_8A, new ItemStack(ItemInit.CRACKED_ARTIFICIAL_EGG.get())),
                new Family("machines", 0x8C_9D_B5, new ItemStack(modItem("processor_tanks"))),
                new Family("upgrades", 0xE0_50_7C, new ItemStack(ItemInit.DIAMOND_FILTER.get())),
                new Family("power", 0x4F_86_FF, new ItemStack(ItemInit.WIRE_SPOOL.get())));
    }

    private static Item modItem(String path) {
        return BuiltInRegistries.ITEM
                .getOptional(Constants.modLoc(path))
                .orElseThrow(() -> new IllegalStateException("No item " + path));
    }

    private static ItemStack velociraptorTube() {
        DNAData data = new DNAData();
        data.setEntityType(EntityInit.VELOCIRAPTOR.get());
        data.setDnaPercentage(0.5);
        data.setSource(DnaSource.FOSSIL);
        ItemStack tube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        data.saveTo(tube);
        return tube;
    }

    private static ItemStack cowSyringe() {
        DNAData data = new DNAData();
        data.setEntityType(EntityTypes.COW);
        data.setDnaPercentage(0.5);
        data.setSource(DnaSource.SYRINGE);
        ItemStack syringe = new ItemStack(ItemInit.SYRINGE.get());
        data.saveTo(syringe);
        return syringe;
    }

    /** Points the mouse at an inventory slot, checks the drawn tooltip and saves the picture. */
    private static void show(
            PlayerInput input, int inventoryIndex, @Nullable Identifier style, String picture) {
        input.pointAtSlot(input.inventorySlot(inventoryIndex));
        input.context.waitTicks(TOOLTIP_TICKS);
        input.context.runOnClient(client -> {
            ItemStack stack = client.player.getInventory().getItem(inventoryIndex);
            var window = client.getWindow();
            GuiRenderState state =
                    GuiProbe.screen(
                            client,
                            client.gui.screen(),
                            (int) client.mouseHandler.getScaledXPos(window),
                            (int) client.mouseHandler.getScaledYPos(window));
            String name = stack.getHoverName().getString();
            require(
                    GuiProbe.text(state).stream().anyMatch(line -> line.value().equals(name)),
                    picture + ": the screen draws no tooltip named " + name);
            if (style == null) {
                require(
                        GuiProbe.hasSprite(client, state, VANILLA_FRAME),
                        picture + ": the tooltip has no vanilla frame");
            } else {
                require(
                        GuiProbe.hasSprite(client, state, frameSprite(style))
                                && GuiProbe.hasSprite(client, state, backgroundSprite(style))
                                && !GuiProbe.hasSprite(client, state, VANILLA_FRAME),
                        picture + ": the tooltip does not draw the sprites of " + style);
            }
        });
        input.context.runOnClient(client ->
                require(client.gui.screen() instanceof InventoryScreen, "The inventory closed"));
        ClientGameTestScreenshots.capture(input.context, picture);
    }

    private static void checkStack(Minecraft client, ItemStack stack, Family family) {
        require(
                family.styleId().equals(stack.get(DataComponents.TOOLTIP_STYLE)),
                stack
                        + " has the tooltip style "
                        + stack.get(DataComponents.TOOLTIP_STYLE)
                        + ", not "
                        + family.styleId());
        requireSprites(client, family.styleId());
        TextColor colour = firstColour(nameLine(client, stack));
        require(
                colour != null && colour.getValue() == family.colour(),
                stack
                        + " has the name colour "
                        + colour
                        + ", not "
                        + Integer.toHexString(family.colour()));
    }

    private static void checkIdentifiedFossil(Minecraft client, ItemStack fossil) {
        Identifier fossils = Constants.modLoc("fossils");
        require(
                fossils.equals(fossil.get(DataComponents.TOOLTIP_STYLE)),
                "The identified fossil has the style " + fossil.get(DataComponents.TOOLTIP_STYLE));
        List<Component> lines = Screen.getTooltipFromItem(client, fossil);
        TextColor name = firstColour(lines.getFirst());
        require(
                name != null && name.getValue() == GREEN,
                "The Common fossil's name has the colour " + name + ", not the quality's green");
        require(lines.size() > 1, "The identified fossil has no lines under its name");
        String species = EntityInit.TYRANNOSAURUS_REX.get().getDescription().getString();
        require(
                lines.stream().skip(1).anyMatch(line -> line.getString().contains(species)),
                "The lines under the fossil's name lack the species: " + lines);
        for (Component line : lines.subList(1, lines.size())) {
            for (TextColor colour : colours(line)) {
                require(
                        colour.getValue() != 0xBF_A2_7A,
                        "The line " + line.getString() + " took the Fossils colour");
            }
        }
    }

    private static void checkPlainFossil(Minecraft client) {
        ItemStack plain = new ItemStack(ItemInit.FOSSIL_ITEM.get());
        TextColor colour = firstColour(nameLine(client, plain));
        require(
                colour != null && colour.getValue() == 0xBF_A2_7A,
                "A fossil with no data has the name colour " + colour);
    }

    private static void checkStick(Minecraft client, ItemStack stick) {
        require(
                !stick.has(DataComponents.TOOLTIP_STYLE),
                "The stick has the tooltip style " + stick.get(DataComponents.TOOLTIP_STYLE));
        TextColor colour = firstColour(nameLine(client, stick));
        require(
                colour == null || colour.getValue() == WHITE,
                "The stick's name has the colour " + colour);
    }

    /** Requires that every item of the mod's creative tabs carries one family's style. */
    private static void checkCreativeTabs(Minecraft client) {
        CreativeModeTabs.tryRebuildTabContents(
                client.player.connection.enabledFeatures(), true, client.level.registryAccess());
        Set<Identifier> styles = Set.copyOf(families().stream().map(Family::styleId).toList());
        List<String> missing = new ArrayList<>();
        int checked = 0;
        for (var entry : BuiltInRegistries.CREATIVE_MODE_TAB.entrySet()) {
            if (!entry.getKey().identifier().getNamespace().equals(Constants.MODID)) {
                continue;
            }
            CreativeModeTab tab = entry.getValue();
            for (ItemStack stack : tab.getDisplayItems()) {
                checked++;
                Identifier style = stack.get(DataComponents.TOOLTIP_STYLE);
                if (style == null || !styles.contains(style)) {
                    missing.add(
                            BuiltInRegistries.ITEM.getKey(stack.getItem()) + " (" + style + ")");
                }
            }
        }
        require(checked > 0, "The mod's creative tabs hold no item");
        require(missing.isEmpty(), "Creative tab items with no family: " + missing);
    }

    private static void requireSprites(Minecraft client, Identifier style) {
        var atlas = client.getAtlasManager().getAtlasOrThrow(AtlasIds.GUI);
        for (Identifier sprite : List.of(frameSprite(style), backgroundSprite(style))) {
            Identifier found = atlas.getSprite(sprite).contents().name();
            require(
                    found.equals(sprite) && !found.equals(MissingTextureAtlasSprite.getLocation()),
                    "The GUI atlas lacks " + sprite);
        }
    }

    private static Identifier frameSprite(Identifier style) {
        return style.withPath(path -> "tooltip/" + path + "_frame");
    }

    private static Identifier backgroundSprite(Identifier style) {
        return style.withPath(path -> "tooltip/" + path + "_background");
    }

    private static Component nameLine(Minecraft client, ItemStack stack) {
        List<Component> lines = Screen.getTooltipFromItem(client, stack);
        require(!lines.isEmpty(), stack + " has no tooltip");
        return lines.getFirst();
    }

    /** Returns the colour of the first glyph that the line draws, or null for none. */
    static @Nullable TextColor firstColour(Component line) {
        List<TextColor> found = new ArrayList<>();
        line.getVisualOrderText()
                .accept((index, style, codePoint) -> {
                    found.add(style.getColor());
                    return false;
                });
        return found.isEmpty() ? null : found.getFirst();
    }

    /** Returns the colours of the line's glyphs that have one. */
    private static List<TextColor> colours(Component line) {
        List<TextColor> found = new ArrayList<>();
        line.getVisualOrderText()
                .accept((index, style, codePoint) -> {
                    if (style.getColor() != null) {
                        found.add(style.getColor());
                    }
                    return true;
                });
        return List.copyOf(found);
    }

    /**
     * One tooltip family and the item that shows it.
     *
     * @param id the family's id, the path of its style id
     * @param colour the family's name colour of set B, as {@code 0xRRGGBB}
     * @param stack the item of the family that the player holds
     */
    private record Family(String id, int colour, ItemStack stack) {
        Identifier styleId() {
            return Constants.modLoc(this.id);
        }
    }
}
