package net.dumbcode.projectnublar.client.machine;

import java.util.Objects;
import java.util.Set;
import java.util.function.ToIntBiFunction;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.MachineDyeCache;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Nullable;

/**
 * A thread-safe tint for the body, glass or a group of lights on an idle machine. Section builds
 * read the client's cache at the master position.
 */
public final class MachineDyeTint implements BlockTintSource {
    private static final int NO_DYE = 0;
    private static final int WHITE = -1;

    private final MachineDyeCache cache;
    private final ToIntBiFunction<MachineDye, BlockState> tint;
    private final Set<Property<?>> properties;

    private MachineDyeTint(
            MachineDyeCache cache,
            @Nullable BooleanProperty powered,
            ToIntBiFunction<MachineDye, BlockState> tint) {
        this.cache = Objects.requireNonNull(cache, "cache");
        this.tint = tint;
        this.properties = powered == null ? Set.of() : Set.of(powered);
    }

    /** Tints the body and darkens it only when the given power property exists and is false. */
    public static MachineDyeTint body(
            MachineDyeCache cache, float unlitShade, @Nullable BooleanProperty powered) {
        return new MachineDyeTint(
                cache,
                powered,
                (dye, state) -> {
                    boolean unlit = powered != null && !state.getValueOrElse(powered, Boolean.TRUE);
                    return bodyTint(dye.body(), unlit, unlitShade);
                });
    }

    /** Tints the glass at the same brightness with or without power. */
    public static MachineDyeTint glass(MachineDyeCache cache) {
        return new MachineDyeTint(cache, null, (dye, _) -> glassTint(dye.glass()));
    }

    /**
     * Shows the light overlay in its own colours only for a matching body dye. The lit and dark
     * block models supply their own textures, so this tint needs no power property.
     *
     * @throws NullPointerException if the cache, set or any dye in the set is null
     */
    public static MachineDyeTint shade(MachineDyeCache cache, Set<DyeColor> bodyDyes) {
        Set<DyeColor> colours = Set.copyOf(bodyDyes);
        return new MachineDyeTint(
                cache,
                null,
                (dye, _) -> dye.body() != null && colours.contains(dye.body()) ? WHITE : NO_DYE);
    }

    /** Returns the opaque dye colour at the housing's brightness, or zero for no dye. */
    public static int bodyTint(@Nullable DyeColor colour, boolean unlit, float unlitShade) {
        if (colour == null) {
            return NO_DYE;
        }
        int lit = ARGB.opaque(colour.getTextureDiffuseColor());
        return unlit ? ARGB.scaleRGB(lit, unlitShade) : lit;
    }

    /** Returns the translucent glass colour, or zero for no dye. */
    public static int glassTint(@Nullable DyeColor colour) {
        return colour == null
                ? NO_DYE
                : ARGB.color(MachineDye.GLASS_ALPHA, colour.getTextureDiffuseColor());
    }

    @Override
    public int color(BlockState state) {
        return NO_DYE;
    }

    @Override
    public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return tint.applyAsInt(cache.dye(pos), state);
    }

    /** Leaves breaking and walking particles in the colours of the texture. */
    @Override
    public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return WHITE;
    }

    @Override
    public Set<Property<?>> relevantProperties() {
        return properties;
    }
}
