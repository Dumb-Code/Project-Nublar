package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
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
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * F1.4c P6. A survival player selects, one after the other with the hotbar keys, a filled syringe,
 * an identified Common Tyrannosaurus skull fossil and a vanilla stick. Each time the name of the
 * selected item shows above the hotbar.
 *
 * <p>Code checks, in each picture: the HUD draws the item's name above the hotbar (its place is
 * read from the HUD's draw), and the test reads the picture's pixels inside the name's box. At
 * least {@value #MIN_TEXT_PIXELS} pixels have the expected text colour, within {@value
 * #COLOUR_SLACK} per channel: the Syringes colour {@code #F05A3C} for the syringe, the quality's
 * green {@code #55FF55} for the fossil, white for the stick. For the syringe and the fossil, no
 * pixel in the box is white, so a name drawn in vanilla's white fails.
 *
 * <p>Pictures, each the survival HUD over the flat daytime world with the name above the hotbar:
 *
 * <ul>
 *   <li>{@code f14c_p06_syringe.png}: "DNA Filled Syringe" in red-orange, the Syringes colour.
 *   <li>{@code f14c_p06_fossil.png}: the fossil's name ("Common Tyrannosaurus ... Skull" or the
 *       like) in green.
 *   <li>{@code f14c_p06_stick.png}: "Stick" in white.
 * </ul>
 */
public final class HotbarNameClientGameTest implements FabricClientGameTest {
    private static final int MIN_TEXT_PIXELS = 10;
    private static final int COLOUR_SLACK = 12;
    private static final int WHITE = 0xFF_FF_FF;
    private static final int LINE_HEIGHT = 9;
    private static final int EMPTY_SLOT = 8;
    private static final int SHOW_TICKS = 3;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            PlayerInput input = new PlayerInput(context, world);
            input.gameMode(GameType.SURVIVAL);
            input.give(Map.of(0, syringe(), 1, fossil(), 2, new ItemStack(Items.STICK)));
            input.select(EMPTY_SLOT);
            List<Shown> shown =
                    List.of(
                            new Shown(0, 0xF0_5A_3C, "f14c_p06_syringe"),
                            new Shown(1, 0x55_FF_55, "f14c_p06_fossil"),
                            new Shown(2, WHITE, "f14c_p06_stick"));
            for (Shown item : shown) {
                input.select(item.slot());
                context.waitTicks(SHOW_TICKS);
                NameBox box = context.computeOnClient(client -> nameBox(client, item.slot()));
                Path picture = ClientGameTestScreenshots.capture(context, item.picture());
                checkPixels(picture, box, item);
            }
        }
    }

    private static ItemStack syringe() {
        DNAData data = new DNAData();
        data.setEntityType(EntityTypes.COW);
        data.setDnaPercentage(0.5);
        data.setSource(DnaSource.SYRINGE);
        ItemStack stack = new ItemStack(ItemInit.SYRINGE.get());
        data.saveTo(stack);
        return stack;
    }

    private static ItemStack fossil() {
        return FossilItem.create(
                EntityInit.TYRANNOSAURUS_REX.getId(),
                FossilPiece.TYRANNOSAURUS_SKULL,
                Quality.COMMON,
                // A mined fossil always has the biome group of its ore.
                BiomeGroup.DESERT);
    }

    /** Finds the name's text in the HUD draw and returns its box in window pixels. */
    private static NameBox nameBox(Minecraft client, int slot) {
        String name = client.player.getInventory().getItem(slot).getHoverName().getString();
        GuiRenderState state = new GuiRenderState();
        client.gui.hud.extractRenderState(
                new GuiGraphicsExtractor(client, state, 0, 0), client.getDeltaTracker());
        var text =
                GuiProbe.text(state).stream()
                        .filter(line -> line.value().equals(name))
                        .findFirst()
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "The HUD draws no name " + name + " above the hotbar"));
        int scale = client.getWindow().getGuiScale();
        int width = client.font.width(name);
        return new NameBox(
                text.x() * scale, text.y() * scale, width * scale, LINE_HEIGHT * scale, name);
    }

    private static void checkPixels(Path picture, NameBox box, Shown item) {
        BufferedImage image;
        try {
            image = ImageIO.read(picture.toFile());
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + picture, exception);
        }
        require(image != null, "No image in " + picture);
        int matching = 0;
        int white = 0;
        for (int y = box.y(); y < box.y() + box.height() && y < image.getHeight(); y++) {
            for (int x = box.x(); x < box.x() + box.width() && x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y) & 0xFF_FF_FF;
                if (near(rgb, item.colour())) {
                    matching++;
                }
                if (near(rgb, WHITE)) {
                    white++;
                }
            }
        }
        require(
                matching >= MIN_TEXT_PIXELS,
                item.picture()
                        + ": "
                        + matching
                        + " pixels of the name "
                        + box.name()
                        + " have the colour "
                        + Integer.toHexString(item.colour()));
        require(
                item.colour() == WHITE || white == 0,
                item.picture() + ": " + white + " pixels of the name " + box.name() + " are white");
    }

    private static boolean near(int rgb, int expected) {
        for (int shift = 0; shift <= 16; shift += 8) {
            int channel = (rgb >> shift) & 0xFF;
            int wanted = (expected >> shift) & 0xFF;
            if (Math.abs(channel - wanted) > COLOUR_SLACK) {
                return false;
            }
        }
        return true;
    }

    /**
     * An item selected in the hotbar and its expected name colour.
     *
     * @param slot the hotbar slot
     * @param colour the name's colour, {@code 0xRRGGBB}
     * @param picture the picture's name
     */
    private record Shown(int slot, int colour, String picture) {}

    /**
     * The box of the name above the hotbar, in window pixels.
     *
     * @param x the left edge
     * @param y the top edge
     * @param width the width
     * @param height the height
     * @param name the name's text
     */
    private record NameBox(int x, int y, int width, int height, String name) {}
}
