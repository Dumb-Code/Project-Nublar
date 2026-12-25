package net.dumbcode.projectnublar.client.machine;

import java.util.Objects;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.MachineDyeCache;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The Basic Generator's opaque block tint and the colour helpers for renderer passes. */
public final class MachineDyeTint implements BlockTintSource {
    private static final int NO_DYE = 0;
    private static final int WHITE = -1;

    private final MachineDyeCache cache;

    private MachineDyeTint(MachineDyeCache cache) {
        this.cache = Objects.requireNonNull(cache, "cache");
    }

    /** Reads frame paint from the thread-safe cache during a section build. */
    public static MachineDyeTint body(MachineDyeCache cache) {
        return new MachineDyeTint(cache);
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
        return WHITE;
    }

    @Override
    public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        DyeColor body = cache.dye(pos).body();
        return body == null ? WHITE : bodyTint(body, false, 1.0F);
    }

    /** Leaves breaking and walking particles in the colours of the texture. */
    @Override
    public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return WHITE;
    }
}
