package net.dumbcode.projectnublar.client.ghost;

import com.mojang.blaze3d.platform.NativeImage;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.io.IOException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.function.BiConsumer;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;

/**
 * The one place of the ghost colours (D1209): a machine or its part shows blue, a generator or its
 * part green, a vehicle part orange, and what has no room red. Client render thread only.
 */
public final class GhostTint {
    /** The colour of a lab machine and its parts. */
    public static final int MACHINE_RGB = 0x3399FF;

    /** The colour of every generator and of the parts of the Advanced Generator. */
    public static final int GENERATOR_RGB = 0x55FF55;

    /** The colour of a vehicle's part. */
    public static final int VEHICLE_RGB = 0xFF891C;

    /** The colour of a part or a build that has no room. */
    public static final int BLOCKED_RGB = 0xFF5555;

    /** The share of the ghost's colour in each texel. */
    public static final float MIX = 0.78F;

    /** The opacity of a ghost. */
    public static final float ALPHA = 0.50F;

    /** How bright the ghost's colour is over a black texel. */
    private static final float DARKEST = 0.72F;

    /** How much brighter the ghost's colour is over a white texel. */
    private static final float BRIGHTENING = 0.52F;

    private static final float RED_WEIGHT = 0.2126F;
    private static final float GREEN_WEIGHT = 0.7152F;
    private static final float BLUE_WEIGHT = 0.0722F;
    private static final int MAX_CHANNEL = 255;
    private static final int COLOUR_DIGITS = 6;

    /** The ids of the mixed copies, by the id of the texture and the colour. */
    private static final Map<Identifier, Int2ObjectMap<Identifier>> COPIES = new HashMap<>();

    private GhostTint() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns one texel of a ghost: mostly the ghost's colour, brighter where the texel is bright.
     * A black texel gets colour too, which a multiplied colour cannot give it.
     *
     * @param texelRgb the texel of the model's texture
     * @param colourRgb the colour of the ghost
     */
    public static int mix(int texelRgb, int colourRgb) {
        int red = ARGB.red(texelRgb);
        int green = ARGB.green(texelRgb);
        int blue = ARGB.blue(texelRgb);
        float value = (RED_WEIGHT * red + GREEN_WEIGHT * green + BLUE_WEIGHT * blue) / MAX_CHANNEL;
        float strength = MIX * (DARKEST + BRIGHTENING * value);
        return ARGB.color(
                0,
                channel(red, ARGB.red(colourRgb), strength),
                channel(green, ARGB.green(colourRgb), strength),
                channel(blue, ARGB.blue(colourRgb), strength));
    }

    private static int channel(int texel, int colour, float strength) {
        return Math.min(MAX_CHANNEL, Math.round(texel * (1 - MIX) + colour * strength));
    }

    /**
     * Returns a copy of a texture with every texel mixed toward a colour ({@link #mix}). The first
     * call makes it. A resource reload makes it again from the new texture. A ghost draws it
     * see-through with white at the opacity {@link #ALPHA}.
     *
     * @param texture the file of the texture
     * @param colourRgb the colour of the ghost
     * @return the id of the copy
     */
    public static Identifier texture(Identifier texture, int colourRgb) {
        return texture(texture, colourRgb, GhostTint::load);
    }

    static Identifier texture(
            Identifier texture, int colourRgb, BiConsumer<Identifier, ReloadableTexture> loader) {
        var copies = COPIES.computeIfAbsent(texture, _ -> new Int2ObjectOpenHashMap<>());
        Identifier copy = copies.get(colourRgb);
        if (copy == null) {
            copy = copyId(texture, colourRgb);
            loader.accept(copy, new MixedTexture(texture, colourRgb));
            copies.put(colourRgb, copy);
        }
        return copy;
    }

    private static Identifier copyId(Identifier texture, int colourRgb) {
        String colour = HexFormat.of().toHexDigits(colourRgb, COLOUR_DIGITS);
        return Constants.modLoc(
                "dynamic/ghost_" + colour + "/" + texture.getNamespace() + "/" + texture.getPath());
    }

    private static void load(Identifier copy, ReloadableTexture texture) {
        Minecraft.getInstance().getTextureManager().registerAndLoad(copy, texture);
    }

    /** The texture manager loads it again at each resource reload, as it does with every file. */
    private static final class MixedTexture extends SimpleTexture {
        private final int colourRgb;

        MixedTexture(Identifier source, int colourRgb) {
            super(source);
            this.colourRgb = colourRgb;
        }

        @Override
        public TextureContents loadContents(ResourceManager resources) throws IOException {
            try (TextureContents source = super.loadContents(resources)) {
                NativeImage mixed =
                        source.image()
                                .mappedCopy(texel ->
                                        ARGB.color(ARGB.alpha(texel), mix(texel, colourRgb)));
                return new TextureContents(mixed, source.metadata());
            }
        }
    }
}
