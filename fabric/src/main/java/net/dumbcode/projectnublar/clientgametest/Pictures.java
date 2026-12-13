package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Pixel reads of saved pictures, and the items that a block entity's renderer submits in one frame.
 * The pictures are the files that {@code takeScreenshot} wrote.
 */
final class Pictures {
    /** A channel difference above this counts as a changed pixel. */
    static final int CHANGE = 24;

    private Pictures() {
        throw new AssertionError("No instances");
    }

    /** Reads a saved picture. */
    static BufferedImage read(Path picture) {
        try {
            BufferedImage image = ImageIO.read(picture.toFile());
            require(image != null, "No image in " + picture);
            return image;
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + picture, exception);
        }
    }

    /**
     * Returns the pixels of the middle part of {@code after} (a {@code share} of each side) that
     * differ from {@code before}, as {@code 0xRRGGBB} values.
     */
    static List<Integer> changed(BufferedImage before, BufferedImage after, double share) {
        require(
                before.getWidth() == after.getWidth() && before.getHeight() == after.getHeight(),
                "The pictures have different sizes");
        int marginX = (int) (before.getWidth() * (1 - share) / 2);
        int marginY = (int) (before.getHeight() * (1 - share) / 2);
        List<Integer> changed = new ArrayList<>();
        for (int y = marginY; y < before.getHeight() - marginY; y++) {
            for (int x = marginX; x < before.getWidth() - marginX; x++) {
                int a = before.getRGB(x, y) & 0xFF_FF_FF;
                int b = after.getRGB(x, y) & 0xFF_FF_FF;
                if (differs(a, b, CHANGE)) {
                    changed.add(b);
                }
            }
        }
        return changed;
    }

    /** Returns true when a channel of the two colours differs by more than {@code slack}. */
    static boolean differs(int a, int b, int slack) {
        for (int shift = 0; shift <= 16; shift += 8) {
            if (Math.abs(((a >> shift) & 0xFF) - ((b >> shift) & 0xFF)) > slack) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the opaque colours of a sprite's texture file, as {@code 0xRRGGBB}. Client thread
     * only.
     */
    static Set<Integer> spriteColours(Minecraft client, Identifier sprite) {
        Identifier file = sprite.withPath(path -> "textures/" + path + ".png");
        Set<Integer> colours = new HashSet<>();
        try (InputStream stream = client.getResourceManager().getResourceOrThrow(file).open()) {
            BufferedImage image = ImageIO.read(stream);
            require(image != null, "No image in " + file);
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int argb = image.getRGB(x, y);
                    if ((argb >>> 24) > 0) {
                        colours.add(argb & 0xFF_FF_FF);
                    }
                }
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + file, exception);
        }
        return Set.copyOf(colours);
    }

    /**
     * Returns true when the pixel equals one of the colours, darkened by a shade of 50 to 100 % as
     * the game's face shading and light can make it, within a small slack.
     */
    static boolean isShadeOf(int pixel, Set<Integer> colours) {
        for (int colour : colours) {
            for (int percent = 50; percent <= 100; percent += 5) {
                int shaded = scale(colour, percent);
                if (!differs(pixel, shaded, 10)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int scale(int colour, int percent) {
        int red = ((colour >> 16) & 0xFF) * percent / 100;
        int green = ((colour >> 8) & 0xFF) * percent / 100;
        int blue = (colour & 0xFF) * percent / 100;
        return (red << 16) | (green << 8) | blue;
    }

    /**
     * Returns the sprites of the items that the block entity's renderer submits in this frame.
     * Client thread only.
     */
    static Set<Identifier> submittedItemSprites(Minecraft client, BlockPos pos) {
        BlockEntity entity = client.level.getBlockEntity(pos);
        require(entity != null, "No block entity at " + pos);
        var dispatcher = client.getBlockEntityRenderDispatcher();
        var state =
                dispatcher.tryExtractRenderState(
                        entity,
                        client.getDeltaTracker().getGameTimeDeltaPartialTick(false),
                        null,
                        true);
        ItemCollector items = new ItemCollector();
        if (state != null) {
            var camera = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
            dispatcher.submit(state, new PoseStack(), items, camera);
        }
        return ItemQuads.sprites(items.quads);
    }

    /** Keeps the faces of every submitted item. */
    private static final class ItemCollector extends SubmitNodeStorage {
        private final List<BakedQuad> quads = new ArrayList<>();

        @Override
        public void submitItem(
                PoseStack pose,
                ItemDisplayContext display,
                int light,
                int overlay,
                int outlineColour,
                int[] tints,
                List<BakedQuad> submitted,
                ItemStackRenderState.FoilType foil) {
            this.quads.addAll(submitted);
        }
    }
}
