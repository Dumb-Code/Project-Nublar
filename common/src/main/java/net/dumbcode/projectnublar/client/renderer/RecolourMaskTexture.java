package net.dumbcode.projectnublar.client.renderer;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.renderer.layer.RecolourMask;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * The grey mask of one layer texture ({@link RecolourMask}), which a coloured layer draws while a
 * shader pack is in use (F1.5 Task 8c). Vanilla's own reloadable texture: the texture manager loads
 * it from the layer texture the first time a pack draws the layer, and again on each resource
 * reload, so a resource pack's texture gets its own mask. It costs as much memory as the layer
 * texture, once per texture, whatever the number of animals.
 */
final class RecolourMaskTexture extends ReloadableTexture {
    private final Identifier source;

    private RecolourMaskTexture(Identifier maskId, Identifier source) {
        super(maskId);
        this.source = source;
    }

    /**
     * Registers and loads the mask of {@code source}, render thread only.
     *
     * @param source the layer texture
     * @return the mask's texture id
     */
    static Identifier register(Identifier source) {
        Identifier mask =
                Constants.modLoc("recolour_mask/" + source.getNamespace() + "/" + source.getPath());
        Minecraft.getInstance()
                .getTextureManager()
                .registerAndLoad(mask, new RecolourMaskTexture(mask, source));
        return mask;
    }

    @Override
    public TextureContents loadContents(ResourceManager resourceManager) throws IOException {
        TextureContents contents = TextureContents.load(resourceManager, this.source);
        NativeImage image = contents.image();
        int[] histogram = new int[RecolourMask.HISTOGRAM_BINS];
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int texel = image.getPixel(x, y);
                if (texel >>> 24 >= RecolourMask.MIN_ALPHA) {
                    histogram[RecolourMask.valueOf(texel)]++;
                }
            }
        }
        int median = RecolourMask.medianOf(histogram);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                image.setPixel(x, y, RecolourMask.maskTexel(image.getPixel(x, y), median));
            }
        }
        return contents;
    }
}
