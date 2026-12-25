package net.dumbcode.projectnublar.client.renderer.bake;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import java.nio.IntBuffer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * The texture of one skin slot: the finished skin of the dinosaurs that share a look. It draws as a
 * texture file does (hard texels, repeated, no smaller copies for far animals).
 *
 * <p>It is no {@code ReloadableTexture}, because the texture manager would load that from a file at
 * each resource reload. The pixels lie on the graphics card only. Render thread only.
 */
final class BakedSkinTexture extends AbstractTexture {
    /** The client tests copy the picture back, and Vulkan allows that only with COPY_SRC. */
    static final int USAGE =
            GpuTexture.USAGE_COPY_DST
                    | GpuTexture.USAGE_COPY_SRC
                    | GpuTexture.USAGE_TEXTURE_BINDING;

    private final Identifier name;

    /**
     * Creates the texture with no picture. {@link #upload} gives it one; until then it must not be
     * drawn.
     *
     * @param name the name that the texture manager knows it by
     */
    BakedSkinTexture(Identifier name) {
        this.name = name;
        this.sampler =
                RenderSystem.getSamplerCache()
                        .getSampler(
                                AddressMode.REPEAT,
                                AddressMode.REPEAT,
                                FilterMode.NEAREST,
                                FilterMode.NEAREST,
                                false);
    }

    /**
     * Writes a skin into the texture, in place of the one before.
     *
     * @param argb the texels, ARGB, row by row; not kept and not changed
     * @param width the width of the skin in texels
     * @param height the height of the skin in texels
     */
    void upload(int[] argb, int width, int height) {
        RenderSystem.assertOnRenderThread();
        if (this.texture == null
                || this.texture.getWidth(0) != width
                || this.texture.getHeight(0) != height) {
            create(width, height);
        }
        try (NativeImage image = new NativeImage(width, height, false)) {
            fill(image, argb);
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(this.texture, image);
        }
    }

    private void create(int width, int height) {
        close();
        GpuDevice device = RenderSystem.getDevice();
        this.texture =
                device.createTexture(
                        this.name::toString, USAGE, GpuFormat.RGBA8_UNORM, width, height, 1, 1);
        this.textureView = device.createTextureView(this.texture);
    }

    /** Writes whole rows: a call per texel takes many times as long for a million texels. */
    private static void fill(NativeImage image, int[] argb) {
        IntBuffer pixels = image.getPixelBytes().asIntBuffer();
        int[] row = new int[image.getWidth()];
        for (int start = 0; start < argb.length; start += row.length) {
            for (int x = 0; x < row.length; x++) {
                row[x] = ARGB.toABGR(argb[start + x]);
            }
            pixels.put(row);
        }
    }
}
