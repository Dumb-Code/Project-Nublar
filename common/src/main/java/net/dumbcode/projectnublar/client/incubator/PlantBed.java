package net.dumbcode.projectnublar.client.incubator;

import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.PANE_HEIGHT;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.PANE_WIDTH;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.BitSet;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The texture with the plants on the bed of one open Incubator screen: clear where the bed is bare.
 * It is drawn again only when the fill changes. Render thread only; {@link #close} frees it.
 */
final class PlantBed implements AutoCloseable {
    private static final Identifier TEXTURE = Constants.modLoc("dynamic/incubator_plants");

    /** The outline of the bed. */
    private static final int BORDER = 4;

    private static final int OUTLINE = 0xFF_18_10_16;
    private static final int NOTCH_EDGE = 0xFF_5A_54_55;

    private final BitSet surface;
    private final LeafPattern pattern;
    private @Nullable DynamicTexture texture;
    private float shownShare;

    /**
     * Works out the bed of one Incubator.
     *
     * @param incubator the place of the Incubator, which gives it its own pattern
     * @param screen the texture of the screen art
     * @param artWidth the width of the whole screen art in GUI pixels
     * @param artHeight the height of the whole screen art in GUI pixels
     * @param bedX the x of the bare bed in the art; its y is 0
     */
    PlantBed(BlockPos incubator, Identifier screen, int artWidth, int artHeight, int bedX) {
        surface = readSurface(screen, artWidth, artHeight, bedX);
        pattern = LeafPattern.of(incubator);
    }

    /** Draws the plants of a fill when it changed, and returns the texture. */
    Identifier show(float share) {
        if (texture == null) {
            texture = new DynamicTexture(TEXTURE::toString, PANE_WIDTH, PANE_HEIGHT, true);
            Minecraft.getInstance().getTextureManager().register(TEXTURE, texture);
        } else if (share == shownShare) {
            return TEXTURE;
        }
        shownShare = share;
        NativeImage pixels = texture.getPixels();
        for (int y = 0; y < PANE_HEIGHT; y++) {
            for (int x = 0; x < PANE_WIDTH; x++) {
                boolean plants = surface.get(y * PANE_WIDTH + x);
                pixels.setPixel(x, y, plants ? pattern.colour(x, y, share) : 0);
            }
        }
        texture.upload();
        return TEXTURE;
    }

    @Override
    public void close() {
        if (texture != null) {
            // The texture manager closes it too.
            Minecraft.getInstance().getTextureManager().release(TEXTURE);
            texture = null;
        }
    }

    /** Returns the pixels where plants can lie. A resource pack's art can have another scale. */
    private static BitSet readSurface(Identifier screen, int artWidth, int artHeight, int bedX) {
        BitSet surface = new BitSet(PANE_WIDTH * PANE_HEIGHT);
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(screen);
                NativeImage art = NativeImage.read(in)) {
            for (int y = 0; y < PANE_HEIGHT; y++) {
                for (int x = 0; x < PANE_WIDTH; x++) {
                    int pixel =
                            art.getPixel(
                                    (bedX + x) * art.getWidth() / artWidth,
                                    y * art.getHeight() / artHeight);
                    surface.set(y * PANE_WIDTH + x, holdsPlants(x, y, pixel));
                }
            }
        } catch (IOException e) {
            Constants.LOG.warn("The Incubator screen shows no plants: cannot read {}", screen, e);
        }
        return surface;
    }

    /** The outline and the notch for the plant controls belong to the frame. */
    static boolean holdsPlants(int x, int y, int pixel) {
        return x >= BORDER
                && x < PANE_WIDTH - BORDER
                && y >= BORDER
                && y < PANE_HEIGHT - BORDER
                && pixel >>> 24 != 0
                && pixel != OUTLINE
                && pixel != NOTCH_EDGE;
    }
}
