package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe.DrawnText;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/**
 * The tooltip of an egg with 15 edits, 10 colours and 6 donors in the smallest GUI, 320 x 240
 * pixels (F1.14 scene S4, audit 720).
 *
 * <p>{@code f114_egg_tooltip} has the font of the game and {@code f114_egg_tooltip_wide} the wide
 * font of {@link MachineWideFontClientGameTest}. In both pictures the whole frame of the tooltip
 * lies inside the picture, and no line is cut at an edge. From the top it shows the name of the
 * egg, the species, the sex, the chance that the incubation fails, the progress and the time that
 * is left. The strongest edits, some colours and the largest donors follow, and each of the three
 * lists ends with "and N more…".
 *
 * <p>In code: the frame draws exactly these lines in this order, each line lies inside the window
 * with the border of the frame, and each count is the number of entries that its list leaves out.
 */
public final class EggTooltipFitClientGameTest implements FabricClientGameTest {
    private static final String EGG = "tooltip.projectnublar.egg.";
    private static final int SLOT = 9;
    private static final int TOOLTIP_TICKS = 5;

    /** The frame of a tooltip reaches this far out from its text. */
    private static final int BORDER = 4;

    private static final int EDITS = 15;
    private static final int COLOURS = 10;
    private static final int LAYER_RGB = 0xAB_CD_EF;
    private static final int WEAK_EDIT = -5;
    private static final int BASE_PERCENT = 75;
    private static final double PROGRESS = 0.4;
    private static final int TICKS_LEFT = 21_600;

    /** The lines over the lists: the species, the sex, the failure, the progress, the time. */
    private static final int FIXED_LINES = 5;

    private static final List<String> WEAK_GENES =
            List.of(
                    "aggression",
                    "defense",
                    "eat_rate",
                    "health",
                    "health_regen",
                    "social",
                    "immunity",
                    "intelligence",
                    "nocturnal",
                    "fertility",
                    "size",
                    "speed");
    private static final Map<String, Integer> STRONG_GENES =
            Map.of("tamability", -30, "heat_resistance", 26, "agility", -20);
    private static final Map<EntityType<?>, Integer> DONORS =
            Map.of(
                    EntityTypes.TURTLE, 10,
                    EntityTypes.SHEEP, 6,
                    EntityTypes.PIG, 4,
                    EntityTypes.RABBIT, 3,
                    EntityTypes.FROG, 1,
                    EntityTypes.CHICKEN, 1);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            PlayerInput input = new PlayerInput(context, world);
            input.gameMode(GameType.SURVIVAL);
            input.give(Map.of(SLOT, editedEgg()));
            try (Restore _ = scene.window(ProcessorScene.LARGE_ICONS)) {
                int plain = checkTooltip(scene, input, "f114_egg_tooltip");
                int wide = withWideFont(context, scene, input);
                require(wide > plain, "The wide font did not make the tooltip wider");
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot write the font resource pack", exception);
        }
    }

    private static int withWideFont(
            ClientGameTestContext context, ProcessorScene scene, PlayerInput input)
            throws IOException {
        List<String> before =
                context.computeOnClient(
                        client -> List.copyOf(client.getResourcePackRepository().getSelectedIds()));
        Path pack = context.computeOnClient(MachineWideFontClientGameTest::writePack);
        try {
            MachineWideFontClientGameTest.reload(context, before, "file/" + pack.getFileName());
            return checkTooltip(scene, input, "f114_egg_tooltip_wide");
        } finally {
            try {
                MachineWideFontClientGameTest.reload(context, before, "");
            } finally {
                Files.deleteIfExists(pack);
            }
        }
    }

    /** The genome of the unit test of the tooltip, on a dinosaur of the mod. */
    private static ItemStack editedEgg() {
        Map<VariantLayer, LayerColour> colours = new HashMap<>();
        List<VariantLayer> order = new ArrayList<>();
        for (int layer = 0; layer < COLOURS; layer++) {
            VariantLayer id = VariantLayer.ownSet("layer-" + (char) ('a' + layer));
            order.add(id);
            colours.put(id, LayerColour.of(LAYER_RGB));
        }
        Phenotype look = Phenotype.NONE.withLayers(new LayerPicks(Map.of(), order));
        DinoData genome =
                DefaultBase.cleanGenome(EntityInit.TYRANNOSAURUS_REX.get())
                        .withGenderChoice(GenderChoice.FEMALE, true)
                        .withLookChoices(
                                new LookChoices(
                                        look, Optional.empty(), Optional.empty(), List.of()));
        genome.setLayerColours(colours);
        WEAK_GENES.forEach(gene -> genome.setGeneValue(Genes.byName(gene), WEAK_EDIT));
        STRONG_GENES.forEach((gene, value) -> genome.setGeneValue(Genes.byName(gene), value));
        genome.setBasePercentage(BASE_PERCENT);
        DONORS.forEach(
                (donor, share) -> genome.addEntity(new DinoData.EntityInfo(donor, null), share));
        genome.setIncubationProgress(PROGRESS);
        genome.setIncubationTimeLeft(TICKS_LEFT);
        ItemStack egg = new ItemStack(ItemInit.UNINCUBATED_EGG.get());
        genome.saveTo(egg);
        return egg;
    }

    /** Shows the tooltip in the inventory, checks it and saves its picture; its text's width. */
    private static int checkTooltip(ProcessorScene scene, PlayerInput input, String picture) {
        input.openInventory();
        input.pointAtSlot(input.inventorySlot(SLOT));
        scene.context.waitTicks(TOOLTIP_TICKS);
        int width = scene.context.computeOnClient(EggTooltipFitClientGameTest::checkFrame);
        scene.capture(picture);
        input.closeScreen();
        return width;
    }

    private static int checkFrame(Minecraft client) {
        ItemStack egg = client.player.getInventory().getItem(SLOT);
        List<Component> tooltip = Screen.getTooltipFromItem(client, egg);
        checkCounts(egg, tooltip);

        Screen screen = client.gui.screen();
        require(
                screen.width == 320 && screen.height == 240,
                "The GUI is " + screen.width + " x " + screen.height);
        var window = client.getWindow();
        List<DrawnText> drawn =
                GuiProbe.text(
                        GuiProbe.screen(
                                client,
                                screen,
                                (int) client.mouseHandler.getScaledXPos(window),
                                (int) client.mouseHandler.getScaledYPos(window)));
        List<String> texts = drawn.stream().map(DrawnText::value).toList();
        List<String> lines = tooltip.stream().map(Component::getString).toList();
        int first = texts.indexOf(lines.getFirst());
        require(
                first >= 0
                        && first + lines.size() <= texts.size()
                        && texts.subList(first, first + lines.size()).equals(lines),
                "The frame draws " + texts + ", not the tooltip " + lines);
        int widest = 0;
        for (DrawnText line : drawn.subList(first, first + lines.size())) {
            int width = client.font.width(line.value());
            widest = Math.max(widest, width);
            require(
                    line.x() >= BORDER
                            && line.y() >= BORDER
                            && line.x() + width <= screen.width - BORDER
                            && line.y() + client.font.lineHeight <= screen.height,
                    "The line " + line + ", " + width + " pixels wide, leaves the window");
        }
        return widest;
    }

    /** Requires the name, the five fixed lines and three lists that end with their right counts. */
    private static void checkCounts(ItemStack egg, List<Component> tooltip) {
        DinoData genome = DinoData.fromStack(egg);
        int edits = genome.eggValues().effects().size();
        require(
                edits >= EDITS && genome.layerColours().size() == COLOURS,
                "The egg lost a part of its genome: " + edits + " edits");
        require(
                tooltip.getFirst().getString().equals(egg.getHoverName().getString())
                        && tooltip.get(1)
                                .getString()
                                .equals(genome.getBaseDino().getDescription().getString())
                        && key(tooltip.get(3)).equals(EGG + "incubation_failure")
                        && key(tooltip.get(4)).equals(EGG + "progress")
                        && key(tooltip.get(5)).equals(EGG + "time_left"),
                "A fixed line is missing: " + tooltip);
        int next = 1 + FIXED_LINES;
        next = checkList(tooltip, next, "edit", edits);
        next = checkList(tooltip, next, "colour", COLOURS);
        next = checkList(tooltip, next, "donor", DONORS.size());
        require(next == tooltip.size(), "Lines after the three lists: " + tooltip);
    }

    /** Checks the list that starts at a line and returns the line after its count. */
    private static int checkList(List<Component> tooltip, int start, String entry, int total) {
        int line = start;
        while (line < tooltip.size() && key(tooltip.get(line)).equals(EGG + entry)) {
            line++;
        }
        int shown = line - start;
        String more = Component.translatable(EGG + "more", total - shown).getString();
        require(
                shown > 0
                        && shown < total
                        && line < tooltip.size()
                        && tooltip.get(line).getString().equals(more),
                "The list of "
                        + total
                        + " \""
                        + entry
                        + "\" lines shows "
                        + shown
                        + " without the"
                        + " right count: "
                        + tooltip);
        return line + 1;
    }

    private static String key(Component line) {
        return line.getContents() instanceof TranslatableContents text ? text.getKey() : "";
    }
}
