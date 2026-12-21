package net.dumbcode.projectnublar.client.machine;

import java.util.Objects;
import java.util.Set;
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
 * A thread-safe tint for one zone of an idle machine. Section builds read the client's cache at the
 * master position. The renderer uses the same colour rules for the moving model.
 */
public final class MachineDyeTint implements BlockTintSource {
    private static final int NO_DYE = 0;
    private static final int WHITE = -1;

    private final MachineDyeCache cache;
    private final MachineDye.Zone zone;
    private final float unlitShade;
    private final @Nullable BooleanProperty powered;
    private final Set<Property<?>> properties;

    private MachineDyeTint(
            MachineDyeCache cache,
            MachineDye.Zone zone,
            float unlitShade,
            @Nullable BooleanProperty powered) {
        this.cache = Objects.requireNonNull(cache, "cache");
        this.zone = zone;
        this.unlitShade = unlitShade;
        this.powered = powered;
        this.properties = powered == null ? Set.of() : Set.of(powered);
    }

    /** Tints the body and darkens it only when the given power property exists and is false. */
    public static MachineDyeTint body(
            MachineDyeCache cache, float unlitShade, @Nullable BooleanProperty powered) {
        return new MachineDyeTint(cache, MachineDye.Zone.BODY, unlitShade, powered);
    }

    /** Tints the glass at the same brightness with or without power. */
    public static MachineDyeTint glass(MachineDyeCache cache) {
        return new MachineDyeTint(cache, MachineDye.Zone.GLASS, 1.0F, null);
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
        MachineDye dye = cache.dye(pos);
        if (zone == MachineDye.Zone.GLASS) {
            return glassTint(dye.glass());
        }
        boolean unlit = powered != null && !state.getValueOrElse(powered, Boolean.TRUE);
        return bodyTint(dye.body(), unlit, unlitShade);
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
