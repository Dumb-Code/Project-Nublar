package net.dumbcode.projectnublar.client.particle;

import java.util.Objects;
import net.dumbcode.projectnublar.particle.DustPuffOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;

/** A tinted puff that rises, breaks into specks and fades on the client game thread. */
public final class DustPuffParticle extends SingleQuadParticle {
    /** A small upward pull (start value). Vanilla subtracts gravity from vertical speed. */
    private static final float RISE_GRAVITY = -0.02F;

    /** Fraction of velocity retained each tick (start value). */
    private static final float FRICTION = 0.96F;

    /** Shortest puff lifetime in ticks (guess). */
    private static final int MIN_LIFETIME_TICKS = 30;

    /** Longest puff lifetime in ticks (guess). */
    private static final int MAX_LIFETIME_TICKS = 50;

    /** Only the last third of the lifetime fades. */
    private static final float FADE_DIVISOR = 3.0F;

    private final SpriteSet sprites;
    private final float startAlpha;

    private DustPuffParticle(
            ClientLevel level,
            double x,
            double y,
            double z,
            DustPuffOptions options,
            SpriteSet sprites,
            int lifetimeTicks) {
        super(level, x, y, z, sprites.first());
        this.sprites = sprites;
        this.lifetime = lifetimeTicks;
        this.gravity = RISE_GRAVITY;
        this.friction = FRICTION;
        this.quadSize *= options.scale();

        int argb = options.argb();
        this.setColor(ARGB.redFloat(argb), ARGB.greenFloat(argb), ARGB.blueFloat(argb));
        this.startAlpha = ARGB.alphaFloat(argb);
        this.setAlpha(this.startAlpha);
    }

    /** Draws the puff with its current opacity on the particle atlas. */
    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    @Override
    public void tick() {
        super.tick();
        // Vanilla reaches the last entry only at zero alpha. The JSON repeats dust_3 there
        // so the fourth sprite is visible throughout the last quarter.
        this.setSpriteFromAge(this.sprites);
        float fadeTicks = this.lifetime / FADE_DIVISOR;
        float opacity = Math.clamp((this.lifetime - this.age) / fadeTicks, 0.0F, 1.0F);
        this.setAlpha(this.startAlpha * opacity);
    }

    /**
     * Creates puffs with the velocity supplied by the caller.
     *
     * @param sprites the age-ordered frames bound by the particle atlas
     */
    public record Provider(SpriteSet sprites) implements ParticleProvider<DustPuffOptions> {
        /** Binds the sprite set for all puffs from this provider. */
        public Provider {
            Objects.requireNonNull(sprites, "sprites");
        }

        @Override
        public DustPuffParticle createParticle(
                DustPuffOptions options,
                ClientLevel level,
                double x,
                double y,
                double z,
                double xSpeed,
                double ySpeed,
                double zSpeed,
                RandomSource random) {
            int ticks = random.nextIntBetweenInclusive(MIN_LIFETIME_TICKS, MAX_LIFETIME_TICKS);
            DustPuffParticle puff = new DustPuffParticle(level, x, y, z, options, sprites, ticks);
            // The vanilla constructor that takes velocity adds a random kick.
            puff.setParticleSpeed(xSpeed, ySpeed, zSpeed);
            return puff;
        }
    }
}
