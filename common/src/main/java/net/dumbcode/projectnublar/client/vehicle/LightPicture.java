package net.dumbcode.projectnublar.client.vehicle;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.IntBinaryOperator;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.rule.LightPool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

/**
 * The picture of a light: one colour, and the strength of the light as its alpha. {@link
 * GroundLight} lays two of them on the road, and {@link TailHalo} holds one before each rear lamp.
 * They have no files. The code works each one out when it is drawn for the first time, those on the
 * road from {@link LightPool} for each kind of vehicle, and it stays until the game ends.
 *
 * <p>Client render thread only.
 */
final class LightPicture extends DynamicTexture {
    private static final int HEADLIGHT_COLOUR = 0xFFD98F;
    private static final int TAIL_COLOUR = 0xFF2010;

    /** The pixels of the round spot of a halo, across and down. */
    static final int SPOT_SIZE = 64;

    private static final Map<VehicleKind, RenderType> HEADLIGHTS = new EnumMap<>(VehicleKind.class);
    private static final Map<VehicleKind, RenderType> TAILS = new EnumMap<>(VehicleKind.class);
    private static @Nullable RenderType halo;

    /**
     * Paints a picture.
     *
     * @param pixel returns the colour of a pixel from its column and its row
     */
    private LightPicture(Identifier name, int width, int height, IntBinaryOperator pixel) {
        super(name::toString, width, height, true);
        // The game would show each pixel as a square and repeat the picture beyond its edges.
        sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        NativeImage pixels = getPixels();
        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) {
                pixels.setPixel(column, row, pixel.applyAsInt(column, row));
            }
        }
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

    /** Returns how the halo of a rear lamp is drawn, as the glowing eyes of an animal. */
    static RenderType halo() {
        if (halo == null) {
            Identifier name = Constants.modLoc("dynamic/vehicle_halo");
            halo =
                    RenderTypes.eyes(
                            register(name, SPOT_SIZE, SPOT_SIZE, LightPicture::spotPixel));
        }
        return halo;
    }

    private static RenderType make(VehicleKind kind, String use, LightPool light, int colour) {
        Identifier name =
                Constants.modLoc("dynamic/vehicle_light_" + kind.configName() + "_" + use);
        return onTheGround(
                register(
                        name,
                        LightPool.PICTURE_WIDTH,
                        LightPool.PICTURE_LENGTH,
                        (column, row) -> pixel(light, colour, column, row)));
    }

    private static Identifier register(
            Identifier name, int width, int height, IntBinaryOperator pixel) {
        Minecraft.getInstance()
                .getTextureManager()
                .register(name, new LightPicture(name, width, height, pixel));
        return name;
    }

    /**
     * Returns how a picture of light lies on the tops of blocks: a little toward the camera, as a
     * shadow of the game, but drawn as the glowing eyes of an animal. Both mix the colour of the
     * picture into what is behind it, write no depth and lie in the fog. In the plain game they
     * look the same. A shader pack cuts all weak parts out of a shadow, and the light would end
     * with a hard edge; it leaves glowing eyes whole.
     */
    static RenderType onTheGround(Identifier picture) {
        return RenderType.create(
                "projectnublar_vehicle_ground_light",
                RenderSetup.builder(RenderPipelines.EYES)
                        .withTexture("Sampler0", picture)
                        .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                        .createRenderSetup());
    }

    /** Returns one pixel. A clear one has the colour too, so that no edge of the light is dark. */
    static int pixel(LightPool light, int colour, int column, int row) {
        return ARGB.color((int) Math.round(255.0 * light.pixel(column, row)), colour);
    }

    /**
     * Returns one pixel of the round spot of a halo. It is white, for the game multiplies it by the
     * colour of the lamp. It is full in the middle and fades to nothing at the rim with no edge.
     */
    static int spotPixel(int column, int row) {
        double across = 2.0 * (column + 0.5) / SPOT_SIZE - 1.0;
        double down = 2.0 * (row + 0.5) / SPOT_SIZE - 1.0;
        double inside = Math.max(1.0 - across * across - down * down, 0.0);
        return ARGB.color((int) Math.round(255.0 * inside * inside), 0xFFFFFF);
    }
}
