package net.dumbcode.projectnublar.client.vehicle;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.util.EnumMap;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.rule.LightPool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * The picture of a light that {@link GroundLight} lays on the road: one colour, and the strength of
 * the light as its alpha. It has no file. The code works it out from {@link LightPool} once per
 * kind of vehicle, when the first light of that kind is drawn, and it stays until the game ends.
 *
 * <p>Client render thread only.
 */
final class LightPicture extends DynamicTexture {
    private static final int HEADLIGHT_COLOUR = 0xFFD98F;
    private static final int TAIL_COLOUR = 0xFF2010;

    private static final Map<VehicleKind, RenderType> HEADLIGHTS = new EnumMap<>(VehicleKind.class);
    private static final Map<VehicleKind, RenderType> TAILS = new EnumMap<>(VehicleKind.class);

    private LightPicture(Identifier name, LightPool light, int colour) {
        super(name::toString, LightPool.PICTURE_WIDTH, LightPool.PICTURE_LENGTH, true);
        // The game would show each pixel as a square and repeat the picture beyond its edges.
        sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        paint(getPixels(), light, colour);
        upload();
    }

    /** Returns how the light of the headlights of a kind of vehicle is drawn. */
    static RenderType headlight(VehicleKind kind) {
        return HEADLIGHTS.computeIfAbsent(
                kind,
                asked ->
                        make(
                                asked,
                                "headlight",
                                LightPool.headlight(asked.spec().headlight().left()),
                                HEADLIGHT_COLOUR));
    }

    /** Returns how the red shine of a kind of vehicle is drawn. */
    static RenderType tail(VehicleKind kind) {
        return TAILS.computeIfAbsent(
                kind,
                asked ->
                        make(
                                asked,
                                "tail",
                                LightPool.tail(GroundLight.outerTailLamp(asked.spec()).left()),
                                TAIL_COLOUR));
    }

    /**
     * A shadow of the game mixes the colour of its picture into the ground, writes no depth and
     * lies in the fog. That is what a light needs too, so it is drawn as one.
     */
    private static RenderType make(VehicleKind kind, String use, LightPool light, int colour) {
        Identifier name =
                Constants.modLoc("dynamic/vehicle_light_" + kind.configName() + "_" + use);
        Minecraft.getInstance()
                .getTextureManager()
                .register(name, new LightPicture(name, light, colour));
        return RenderTypes.entityShadow(name);
    }

    private static void paint(NativeImage pixels, LightPool light, int colour) {
        for (int row = 0; row < LightPool.PICTURE_LENGTH; row++) {
            for (int column = 0; column < LightPool.PICTURE_WIDTH; column++) {
                pixels.setPixel(column, row, pixel(light, colour, column, row));
            }
        }
    }

    /** Returns one pixel. A clear one has the colour too, so that no edge of the light is dark. */
    static int pixel(LightPool light, int colour, int column, int row) {
        return ARGB.color((int) Math.round(255.0 * light.pixel(column, row)), colour);
    }
}
