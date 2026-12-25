package net.dumbcode.projectnublar.client.vehicle;

import java.util.Objects;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;

/** A spark from a tyre or from under a body that hit the ground. It glows and falls. */
final class SparkParticle extends VehicleParticle {
    /** A spark falls faster by 5 blocks per second in each second. The game counts in this unit. */
    private static final float FALL = 5.0F / 400.0F / 0.04F;

    private SparkParticle(
            ClientLevel level,
            double x,
            double y,
            double z,
            VehicleParticleOptions options,
            TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite, options.argb(), options.sizeBlocks(), options.lifeTicks());
        gravity = FALL;
    }

    @Override
    protected int getLightCoords(float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    /**
     * Makes sparks that fly with the speed that the caller gives.
     *
     * @param sprites the picture of a spark
     */
    record Provider(SpriteSet sprites) implements ParticleProvider<VehicleParticleOptions> {
        /** Binds the picture. */
        Provider {
            Objects.requireNonNull(sprites, "sprites");
        }

        @Override
        public SparkParticle createParticle(
                VehicleParticleOptions options,
                ClientLevel level,
                double x,
                double y,
                double z,
                double speedX,
                double speedY,
                double speedZ,
                RandomSource random) {
            SparkParticle spark = new SparkParticle(level, x, y, z, options, sprites.get(random));
            spark.setParticleSpeed(speedX, speedY, speedZ);
            return spark;
        }
    }
}
