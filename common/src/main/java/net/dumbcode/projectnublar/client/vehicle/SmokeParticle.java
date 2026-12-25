package net.dumbcode.projectnublar.client.vehicle;

import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ParticleLimit;
import net.minecraft.util.RandomSource;

/**
 * A puff of smoke or dust of a vehicle: the mod's dust sprites in the colour of its options. All of
 * them share one limit, so a long drift never fills the game with smoke.
 */
class SmokeParticle extends VehicleParticle {
    /** The most puffs of all vehicles that live at a time. The game itself counts them. */
    static final ParticleLimit LIMIT = new ParticleLimit(300);

    private static final Optional<ParticleLimit> LIMITED = Optional.of(LIMIT);

    private final SpriteSet sprites;
    private final float sizeBlocks;
    private final float birthShare;
    private SmokeRule.Spread spread = SmokeRule.Spread.TYRE;

    /** Whether it has come out of an exhaust. */
    private boolean fromExhaust;

    /** The part of the speed upward that it has from the exhaust, in blocks per tick. */
    private double blownUp;

    /** How fast it rises when it is free of the vehicle, in blocks per tick. */
    private double rise;

    SmokeParticle(
            ClientLevel level,
            double x,
            double y,
            double z,
            VehicleParticleOptions options,
            SpriteSet sprites) {
        super(
                level,
                x,
                y,
                z,
                sprites.first(),
                options.argb(),
                options.sizeBlocks(),
                options.lifeTicks());
        this.sprites = sprites;
        sizeBlocks = options.sizeBlocks();
        birthShare = options.birthShare();
        roll = random.nextFloat() * 2.0F - 1.0F;
        oRoll = roll;
    }

    /** Sets how the puff spreads; it does as the smoke of a tyre until then. */
    void spreadAs(SmokeRule.Spread spread) {
        this.spread = spread;
    }

    /**
     * Lets the puff out of the exhaust of a car. In its first tick it is drawn in the opening,
     * which moves with the car. Then it leaves with the speed that it has and with the speed of the
     * opening, and loses both, while it grows and begins to rise.
     *
     * @param before the outlet at the begin of the running tick
     * @param now the outlet at its end; the puff stands there
     * @param risePerTick how fast it rises when it is free, in blocks per tick
     * @param partOfTick the part of the tick that is over at its birth, 0 to 1
     */
    void leaveExhaust(
            SmokeRule.Outlet before, SmokeRule.Outlet now, double risePerTick, double partOfTick) {
        bornOnTheWay(partOfTick, before.x, before.y, before.z);
        // Two puffs of one tick have another age, so they keep another part of the speed and part.
        double kept = Math.pow(SmokeRule.KEPT_SPEED, 1.0 - partOfTick);
        xd += kept * (now.x - before.x);
        yd += kept * (now.y - before.y);
        zd += kept * (now.z - before.z);
        fromExhaust = true;
        friction = (float) SmokeRule.KEPT_SPEED;
        blownUp = yd;
        rise = risePerTick;
    }

    @Override
    public void tick() {
        if (fromExhaust) {
            yd = blownUp + rise * SmokeRule.grown(ageAt(1.0F));
            blownUp *= SmokeRule.KEPT_SPEED;
        }
        super.tick();
        setSpriteFromAge(sprites);
    }

    @Override
    public float getQuadSize(float partialTick) {
        double width =
                SmokeRule.width(sizeBlocks, birthShare, spread, ageAt(partialTick), lifetime);
        return (float) width / 2.0F;
    }

    @Override
    public Optional<ParticleLimit> getParticleLimit() {
        return LIMITED;
    }

    /**
     * Makes puffs that fly with the speed that the caller gives.
     *
     * @param sprites the pictures from a cloud to specks
     */
    record Provider(SpriteSet sprites) implements ParticleProvider<VehicleParticleOptions> {
        /** Binds the pictures. */
        Provider {
            Objects.requireNonNull(sprites, "sprites");
        }

        @Override
        public SmokeParticle createParticle(
                VehicleParticleOptions options,
                ClientLevel level,
                double x,
                double y,
                double z,
                double speedX,
                double speedY,
                double speedZ,
                RandomSource random) {
            SmokeParticle puff = new SmokeParticle(level, x, y, z, options, sprites);
            puff.setParticleSpeed(speedX, speedY, speedZ);
            return puff;
        }
    }
}
