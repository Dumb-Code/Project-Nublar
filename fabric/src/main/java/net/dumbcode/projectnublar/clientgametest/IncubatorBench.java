package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreen;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What the later F1.8 Incubator scenes share: a player who opens an Incubator with the mouse, a
 * change of its save data, and sheets of cut and enlarged pictures.
 */
final class IncubatorBench {
    /** Where a player stands, on the floor in front of the pedestal, from the master's corner. */
    static final Vec3 IN_FRONT = new Vec3(-0.5, 0, -2.5);

    /** The middle of the pedestal's front, from the master's corner. */
    static final Vec3 PEDESTAL = new Vec3(-0.5, 0.5, 0.0625);

    private static final int GAP = 12;
    private static final int GAP_COLOUR = 0xFFFFFF;
    private static final int SETTLE_TICKS = 2;

    private IncubatorBench() {
        throw new AssertionError("No instances");
    }

    static IncubatorBlockEntity at(BlockGetter level, BlockPos master) {
        return (IncubatorBlockEntity) ScreenFrames.machine(level, master);
    }

    /** Returns whether the crosshair is on a cell of the north-facing Incubator at a place. */
    static boolean isOn(BlockHitResult hit, BlockPos master) {
        for (int cell = 0; cell < BlockInit.INCUBATOR.definition().cellCount(); cell++) {
            if (IncubatorFixtures.cell(master, cell).equals(hit.getBlockPos())) {
                return true;
            }
        }
        return false;
    }

    /** Walks to an Incubator and opens it with a right click on its pedestal. */
    static void open(PlayerInput input, BlockPos master) {
        Vec3 corner = Vec3.atLowerCornerOf(master);
        input.useAt(corner.add(IN_FRONT), corner.add(PEDESTAL), hit -> isOn(hit, master));
        input.context.waitForScreen(IncubatorScreen.class);
        input.parkMouse();
        input.context.waitFor(client -> {
            var menu = IncubatorScreenClientGameTest.screen(client).getMenu();
            return menu.incubator().getBlockPos().equals(master) && menu.plantCapacity() > 0;
        });
        input.context.waitTicks(SETTLE_TICKS);
    }

    /** Changes the save data of a machine and loads it again. Server thread only. */
    static void edit(IncubatorBlockEntity machine, Consumer<CompoundTag> change) {
        var registries = machine.getLevel().registryAccess();
        CompoundTag save = machine.saveWithFullMetadata(registries);
        change.accept(save);
        machine.loadWithComponents(
                TagValueInput.create(ProblemReporter.DISCARDING, registries, save));
    }

    /** Returns the top-left corner of the open Incubator screen's panel in GUI pixels. */
    static GuiPoint corner(PlayerInput input) {
        return input.context.computeOnClient(
                client -> PlayerInput.corner(IncubatorScreenClientGameTest.screen(client)));
    }

    /** Returns a box of the panel in window pixels. */
    static PixelBox onPicture(GuiPoint corner, int x, int y, int width, int height, int scale) {
        int left = (corner.x() + x) * scale;
        int top = (corner.y() + y) * scale;
        return new PixelBox(left, top, left + width * scale, top + height * scale);
    }

    static BufferedImage crop(BufferedImage image, PixelBox box) {
        return image.getSubimage(
                box.left(), box.top(), box.right() - box.left(), box.bottom() - box.top());
    }

    /** Draws each pixel as a square of {@code factor} by {@code factor} pixels. */
    static BufferedImage enlarge(BufferedImage image, int factor) {
        BufferedImage large =
                new BufferedImage(
                        image.getWidth() * factor,
                        image.getHeight() * factor,
                        BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < large.getHeight(); y++) {
            for (int x = 0; x < large.getWidth(); x++) {
                large.setRGB(x, y, image.getRGB(x / factor, y / factor));
            }
        }
        return large;
    }

    /**
     * Saves pictures of one size in rows, the first at the top left, beside a saved picture.
     *
     * @param picture a saved picture of this run; the sheet goes in its folder
     * @param name the name of the sheet with no ending
     */
    static Path grid(Path picture, String name, int columns, List<BufferedImage> images) {
        require(!images.isEmpty(), "No pictures for " + name);
        int width = images.getFirst().getWidth();
        int height = images.getFirst().getHeight();
        int rows = Math.ceilDiv(images.size(), columns);
        BufferedImage sheet =
                new BufferedImage(
                        columns * (width + GAP) - GAP,
                        rows * (height + GAP) - GAP,
                        BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < sheet.getHeight(); y++) {
            for (int x = 0; x < sheet.getWidth(); x++) {
                sheet.setRGB(x, y, GAP_COLOUR);
            }
        }
        for (int i = 0; i < images.size(); i++) {
            BufferedImage image = images.get(i);
            require(
                    image.getWidth() == width && image.getHeight() == height,
                    name + " has pictures of different sizes");
            int[] pixels = image.getRGB(0, 0, width, height, null, 0, width);
            int left = i % columns * (width + GAP);
            sheet.setRGB(left, i / columns * (height + GAP), width, height, pixels, 0, width);
        }
        Path file = picture.resolveSibling(name + ".png");
        try {
            require(ImageIO.write(sheet, "png", file.toFile()), "No PNG writer for " + file);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot write " + file, exception);
        }
        return file;
    }

    /** Returns the brightness of a colour, from 0 to 255. */
    static double brightness(int rgb) {
        return 0.299 * ((rgb >> 16) & 0xFF) + 0.587 * ((rgb >> 8) & 0xFF) + 0.114 * (rgb & 0xFF);
    }
}
