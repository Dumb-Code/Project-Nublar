package net.dumbcode.projectnublar.client.vehicle;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ARGB;

/**
 * A particle of a vehicle. It can be born in the middle of a tick: a car at top speed goes 1.4
 * blocks in a tick, and what it leaves behind must not show ahead of the drawn wheel. It also fades
 * smoothly between two ticks.
 *
 * <p>Client thread only.
 */
abstract class VehicleParticle extends SingleQuadParticle {
    private final float startOpacity;

    /** The part of its first tick that is over when it is born. */
    private float born;

    /**
     * Makes a particle that is born at once.
     *
     * @param level the level that it is in
     * @param x its place
     * @param y its place
     * @param z its place
     * @param sprite its picture
     * @param argb its colour, with the opacity at birth in the high byte
     * @param sizeBlocks the side of its picture, in blocks
     * @param lifeTicks how long it lives
     */
    @SuppressWarnings("checkstyle:parameternumber")
    protected VehicleParticle(
            ClientLevel level,
            double x,
            double y,
            double z,
            TextureAtlasSprite sprite,
            int argb,
            double sizeBlocks,
            int lifeTicks) {
        super(level, x, y, z, sprite);
        lifetime = lifeTicks;
        friction = 1.0F;
        // The game counts from the middle of a picture to its edge.
        quadSize = (float) sizeBlocks / 2.0F;
        startOpacity = ARGB.alphaFloat(argb);
        setAlpha(startOpacity);
        setColor(ARGB.redFloat(argb), ARGB.greenFloat(argb), ARGB.blueFloat(argb));
    }

    /**
     * Lets the particle fly from its place at a moment of the running tick. Until then it does not
     * show. Call it once, before the game has ticked the particle.
     *
     * @param partOfTick the part of the tick that is over at that moment, 0 to 1
     */
    void bornAt(double partOfTick) {
        born = (float) partOfTick;
        xo = x - xd * partOfTick;
        yo = y - yd * partOfTick;
        zo = z - zd * partOfTick;
        setPos(xo + xd, yo + yd, zo + zd);
    }

    /**
     * Lets the particle show from a moment of the running tick on, and sets where it is drawn at
     * the begin of the tick. Its place stays the one at the end of the tick.
     */
    void bornOnTheWay(double partOfTick, double oldX, double oldY, double oldZ) {
        born = (float) partOfTick;
        xo = oldX;
        yo = oldY;
        zo = oldZ;
    }

    /** Returns the age in ticks at a moment of the running tick. */
    float ageAt(float partialTick) {
        return Math.max(0.0F, age + partialTick - born);
    }

    /** Returns the part of the life that is over at a moment of the running tick, 0 to 1. */
    private float lifeAt(float partialTick) {
        return Math.min(1.0F, ageAt(partialTick) / lifetime);
    }

    /**
     * Returns the opacity as a share of that at birth.
     *
     * @param life the part of the life that is over, 0 to 1
     */
    protected float fade(float life) {
        return 1.0F - life * life;
    }

    @Override
    public final void extract(QuadParticleRenderState state, Camera camera, float partialTick) {
        if (age == 0 && partialTick < born) {
            return;
        }
        setAlpha(startOpacity * fade(lifeAt(partialTick)));
        draw(state, camera, partialTick);
    }

    /** Draws the particle; it is born and has its opacity. As the game does it, to the camera. */
    protected void draw(QuadParticleRenderState state, Camera camera, float partialTick) {
        super.extract(state, camera, partialTick);
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }
}
