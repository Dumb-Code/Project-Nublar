package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.DnaState;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotComparisonOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

/**
 * Shows the tooltips of a fossil, a test tube from a fossil and an unidentified test tube from
 * amber, for the backlog lines "Each DNA item shows its state" and "A tube from a fossil shows its
 * species" (Fabric half; the lead checks NeoForge).
 *
 * <p>Code checks, on the tooltip lines the game draws ({@code Screen.getTooltipFromItem}) in the
 * client language: every key used has a translation; the fossil shows its species, piece,
 * quality, biome group and DNA yield, and no state line; the fossil tube is "Tyrannosaurus DNA"
 * and the amber tube is "Unidentified DNA", each with the one line "34.5% DNA"; the amber tube
 * never names the Velociraptor.
 *
 * <p>Each picture shows the item near the centre over the blurred, daytime flat world (the plain
 * screen keeps the world behind it). The game places the tooltip box: to the right of the item,
 * or to its left when the box would not fit on the right. With the genus name all three boxes
 * fit on the right.
 *
 * <ul>
 * <li>{@code f1_1_tooltip_fossil.png} shows one bone item with the tooltip box next to it. The
 * box reads, top to bottom: the name "Common Tyrannosaurus
 * Skull Fossil" in green, then "Tyrannosaurus", "Skull", "Common", "Desert" and
 * "DNA yield: 15%" (Common 10 % times 1.5 for a special piece, at the default config). No line
 * says "Identified", "Unidentified" or "Full". The species name is the genus, the default of
 * the client option {@code names.full_species_names}.</li>
 * <li>{@code f1_1_tooltip_fossil_tube.png} shows a test tube with the tooltip "Tyrannosaurus
 * DNA", then the one line "34.5% DNA".</li>
 * <li>{@code f1_1_tooltip_unidentified_tube.png} shows a test tube with the tooltip
 * "Unidentified DNA", then the one line "34.5% DNA".
 * The word Velociraptor appears nowhere.</li>
 * </ul>
 *
 * <p>Golden templates (renewed for the genus name, both judges passed): after each picture the
 * test compares the tooltip box, inside its rounded corners, with
 * {@code templates/f1_1_tooltip_fossil_box},
 * {@code f1_1_tooltip_fossil_tube_box} or {@code f1_1_tooltip_unidentified_tube_box}. The
 * blurred world and the item, which stands on the world, are left out.
 */
public final class DnaLabelClientGameTest implements FabricClientGameTest {
    /** The T. rex tube of the plan's GameTest {@code aFossilTubeShowsSpeciesPercentAndState}. */
    private static final double TUBE_DNA = 0.345D;
    private static final String TUBE_PERCENT = "34.5";
    private static final String UNIDENTIFIED = "dna_state.projectnublar.unidentified";
    private static final String FULL = "dna_state.projectnublar.full";
    private static final String DNA_PERCENT = "tooltip.projectnublar.dna_percent";
    private static final String DNA_YIELD = "tooltip.projectnublar.dna_yield";
    private static final String TUBE = "item.projectnublar.test_tube2";
    private static final String UNIDENTIFIED_TUBE = "item.projectnublar.test_tube_unidentified";
    /** The window size of the round-2 pictures the golden templates were cut from. */
    private static final int TEMPLATE_WINDOW_WIDTH = 854;
    private static final int TEMPLATE_WINDOW_HEIGHT = 480;
    private static final Template FOSSIL_BOX =
            new Template("f1_1_tooltip_fossil_box", 460, 194, 368, 132);
    private static final Template FOSSIL_TUBE_BOX =
            new Template("f1_1_tooltip_fossil_tube_box", 460, 194, 212, 52);
    private static final Template AMBER_TUBE_BOX =
            new Template("f1_1_tooltip_unidentified_tube_box", 460, 194, 170, 52);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(DnaLabelClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder()
                .adjustSettings(ClientGameTestScreenshots::configureWorld)
                .create()) {
            world.getConnection().waitForChunksRender();
            context.runOnClient(DnaLabelClientGameTest::checkKeys);

            ItemStack fossil = FossilItem.create(EntityInit.TYRANNOSAURUS_REX.getId(),
                    FossilPiece.TYRANNOSAURUS_SKULL, Quality.COMMON, BiomeGroup.DESERT);
            context.runOnClient(client -> checkFossil(client, fossil));
            show(context, fossil, "f1_1_tooltip_fossil", FOSSIL_BOX);

            ItemStack fossilTube = tube(EntityInit.TYRANNOSAURUS_REX.get(), DnaSource.FOSSIL,
                    DnaState.IDENTIFIED);
            context.runOnClient(client -> checkFossilTube(client, fossilTube));
            show(context, fossilTube, "f1_1_tooltip_fossil_tube", FOSSIL_TUBE_BOX);

            ItemStack amberTube = tube(EntityInit.VELOCIRAPTOR.get(), DnaSource.AMBER,
                    DnaState.UNIDENTIFIED);
            context.runOnClient(client -> checkAmberTube(client, amberTube));
            show(context, amberTube, "f1_1_tooltip_unidentified_tube", AMBER_TUBE_BOX);
        }
    }

    private static void checkKeys(Minecraft client) {
        List<String> keys = List.of(UNIDENTIFIED, FULL, DNA_PERCENT, DNA_YIELD, TUBE,
                UNIDENTIFIED_TUBE, "item.projectnublar.fossil",
                "piece.projectnublar.tyrannosaurus_skull", "quality.projectnublar.common",
                "biome_group.projectnublar.desert");
        for (String key : keys) {
            require(Language.getInstance().has(key), "No translation for " + key);
        }
        require(TUBE_PERCENT.equals(DNAData.percentText(TUBE_DNA)),
                "0.345 shows as " + DNAData.percentText(TUBE_DNA) + ", not " + TUBE_PERCENT);
    }

    private static ItemStack tube(EntityType<?> species, DnaSource source, DnaState state) {
        DNAData data = new DNAData();
        data.setEntityType(species);
        data.setDnaPercentage(TUBE_DNA);
        data.setSource(source);
        data.setState(state);
        ItemStack stack = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        data.saveTo(stack);
        return stack;
    }

    private static void checkFossil(Minecraft client, ItemStack fossil) {
        List<String> lines = lines(client, fossil);
        String species = EntityInit.TYRANNOSAURUS_REX.get().getDescription().getString();
        String piece = text("piece.projectnublar.tyrannosaurus_skull");
        String quality = text("quality.projectnublar.common");
        String name = lines.getFirst();
        require(name.contains(species) && name.contains(piece) && name.contains(quality),
                "Fossil name " + name + " lacks the species, piece or quality");
        String yield = Component.translatable(DNA_YIELD,
                DNAData.percentText(DNAData.fromStack(fossil).getDnaPercentage())).getString();
        List<String> body = lines.subList(1, lines.size());
        for (String expected : List.of(species, piece, quality,
                text("biome_group.projectnublar.desert"), yield)) {
            require(body.contains(expected), "Fossil tooltip " + lines + " lacks " + expected);
        }
        for (String state : List.of(text(UNIDENTIFIED), text(FULL))) {
            require(!body.contains(state), "Fossil tooltip shows a state line " + state);
        }
    }

    private static void checkFossilTube(Minecraft client, ItemStack tube) {
        List<String> lines = lines(client, tube);
        require(lines.equals(List.of("Tyrannosaurus DNA", "34.5% DNA")),
                "Fossil tube tooltip reads " + lines);
    }

    private static void checkAmberTube(Minecraft client, ItemStack tube) {
        List<String> lines = lines(client, tube);
        String hidden = EntityInit.VELOCIRAPTOR.get().getDescription().getString();
        for (String line : lines) {
            require(!line.contains(hidden), "Amber tube tooltip names its species: " + line);
        }
        require(lines.equals(List.of("Unidentified DNA", "34.5% DNA")),
                "Amber tube tooltip reads " + lines);
    }

    private static List<String> lines(Minecraft client, ItemStack stack) {
        List<Component> components = Screen.getTooltipFromItem(client, stack);
        List<String> lines = new ArrayList<>(components.size());
        for (Component component : components) {
            lines.add(component.getString());
        }
        return lines;
    }

    private static String text(String key) {
        return Component.translatable(key).getString();
    }

    private static void show(ClientGameTestContext context, ItemStack stack, String screenshot,
                             Template box) {
        context.runOnClient(client -> client.gui.setScreen(new TooltipStage(stack)));
        context.waitForScreen(TooltipStage.class);
        context.getInput().setCursorPos(2D, 2D);
        context.waitTicks(2);
        ClientGameTestScreenshots.capture(context, screenshot);
        assertTemplate(context, box);
        context.runOnClient(client -> client.gui.setScreen(null));
    }

    /**
     * Compares one part of the screen with its golden template, a crop of a picture both judges
     * passed. The template is {@code templates/<name>.png} in the mod resources; it is the size of
     * the region, and the default comparison allows a mean squared difference of 0.005.
     */
    private static void assertTemplate(ClientGameTestContext context, Template template) {
        boolean sameWindow = context.computeOnClient(
                client -> client.getWindow().getWidth() == TEMPLATE_WINDOW_WIDTH
                        && client.getWindow().getHeight() == TEMPLATE_WINDOW_HEIGHT);
        require(sameWindow, "The window is not " + TEMPLATE_WINDOW_WIDTH + " by "
                + TEMPLATE_WINDOW_HEIGHT + ", the size the template " + template.name()
                + " was cut from");
        context.assertScreenshotEquals(TestScreenshotComparisonOptions.of(template.name())
                .withRegion(template.x(), template.y(), template.width(), template.height()));
    }

    private static void require(boolean passed, String message) {
        if (!passed) {
            throw new IllegalStateException(message);
        }
    }

    /**
     * A plain screen that draws one item at its centre and the item's tooltip beside it, through
     * the same call a container screen makes for the hovered slot.
     */
    private static final class TooltipStage extends Screen {
        private final ItemStack stack;

        private TooltipStage(ItemStack stack) {
            super(Component.empty());
            this.stack = stack;
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                       float partialTick) {
            super.extractRenderState(graphics, mouseX, mouseY, partialTick);
            int x = width / 2 - 8;
            int y = height / 2 - 8;
            graphics.item(stack, x, y);
            graphics.setTooltipForNextFrame(font, stack, x + 16, y);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }

    /** A golden template and the screenshot region, in window pixels, that it covers. */
    private record Template(String name, int x, int y, int width, int height) {
    }
}
