package net.dumbcode.projectnublar.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.BreakingItemParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStackTemplate;

/** A chip of shell with the species tint and the motion of a vanilla item fragment. */
public final class EggShellBitParticle extends BreakingItemParticle {
    private static final int WHITE = 0xFFFFFF;
    private static final float RANDOM_SPEED_FACTOR = 0.1F;

    private EggShellBitParticle(
            ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
    }

    static int colour(ItemStackTemplate stack) {
        var data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        Integer tint = data == null ? null : data.getColor(0);
        return tint == null ? WHITE : tint;
    }

    /** Picks the shell sprite from the item model on the client game thread. */
    public static final class Provider
            extends BreakingItemParticle.ItemParticleProvider<ItemParticleOption> {
        @Override
        public EggShellBitParticle createParticle(
                ItemParticleOption options,
                ClientLevel level,
                double x,
                double y,
                double z,
                double xSpeed,
                double ySpeed,
                double zSpeed,
                RandomSource random) {
            ItemStackTemplate stack = options.getItem();
            var bit = new EggShellBitParticle(level, x, y, z, getSprite(stack, level, random));
            // Vanilla's constructor that adds the supplied velocity is private.
            bit.xd = bit.xd * RANDOM_SPEED_FACTOR + xSpeed;
            bit.yd = bit.yd * RANDOM_SPEED_FACTOR + ySpeed;
            bit.zd = bit.zd * RANDOM_SPEED_FACTOR + zSpeed;
            int rgb = colour(stack);
            bit.setColor(ARGB.redFloat(rgb), ARGB.greenFloat(rgb), ARGB.blueFloat(rgb));
            return bit;
        }
    }
}
